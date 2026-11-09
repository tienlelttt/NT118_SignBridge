"""Phần dùng chung giữa huấn luyện và xuất mô hình. Mọi bước tiền xử lý PHẢI giống VslLandmarks.java:
cắt bỏ khung đầu/cuối không có tay -> lấy mẫu lại về T khung theo chỉ số gần nhất -> đưa vào mô hình.
Chuẩn hoá (tâm vai, tỉ lệ vai, toạ độ cục bộ bàn tay, vận tốc) nằm TRONG đồ thị TFLite.
"""
import numpy as np
import tensorflow as tf

T = 64
N_POINTS = 53
L_HAND, R_HAND, POSE = slice(0, 21), slice(21, 42), slice(42, 53)
SH_L, SH_R = 42 + 5, 42 + 6
# Cặp trái/phải trong 11 điểm Pose (mũi, mắt T/P, miệng T/P, vai, khuỷu, cổ tay) để lật gương
POSE_SWAP = [0, 2, 1, 4, 3, 6, 5, 8, 7, 10, 9]
FLIP_PERM = np.array(list(range(21, 42)) + list(range(0, 21)) + [42 + i for i in POSE_SWAP])


def has_hand(seq):
    return ~np.isnan(seq[:, 0, 0]) | ~np.isnan(seq[:, 21, 0])


def trim(seq):
    """Bỏ khung đầu/cuối không thấy bàn tay nào (như bộ tách ký hiệu trong app)."""
    idx = np.flatnonzero(has_hand(seq))
    return seq[idx[0]:idx[-1] + 1] if len(idx) else seq


def resample(seq, t=T):
    """Lấy mẫu lại theo chỉ số gần nhất: an toàn với NaN, Java cài đặt y hệt (floor(i * n / t))."""
    n = len(seq)
    return seq[(np.arange(t) * n // t)]


# ---------------- Tăng cường dữ liệu (chỉ khi huấn luyện, trên toạ độ thô) ----------------

def augment(seq, rng):
    s = seq.copy()
    n = len(s)
    # cắt ngẫu nhiên tối đa 10% mỗi đầu + đổi tốc độ 0.75..1.3
    if n > 12:
        a = rng.integers(0, max(1, n // 10))
        b = n - rng.integers(0, max(1, n // 10))
        s = s[a:b]
    new_n = max(8, int(len(s) * rng.uniform(0.75, 1.3)))
    s = s[np.minimum((np.arange(new_n) * len(s) / new_n).astype(int), len(s) - 1)]
    sh = s[:, [SH_L, SH_R], :2]
    c = np.nanmean(sh.reshape(-1, 2), axis=0) if not np.all(np.isnan(sh)) else np.nanmean(s[..., :2].reshape(-1, 2), axis=0)
    if np.any(np.isnan(c)):
        c = np.array([0.5, 0.5], np.float32)
    xy = s[..., :2] - c
    if rng.random() < 0.5:  # người thuận tay trái
        xy[..., 0] = -xy[..., 0]
        s = s[:, FLIP_PERM]
        xy = xy[:, FLIP_PERM]
    ang = np.deg2rad(rng.uniform(-15, 15))
    rot = np.array([[np.cos(ang), -np.sin(ang)], [np.sin(ang), np.cos(ang)]], np.float32)
    sc = rng.uniform(0.8, 1.2) * np.array([rng.uniform(0.9, 1.1), 1.0], np.float32)
    shear = rng.uniform(-0.1, 0.1)
    xy = xy @ rot.T
    xy[..., 0] += shear * xy[..., 1]
    xy = xy * sc + c + rng.uniform(-0.08, 0.08, 2)
    s[..., :2] = xy
    s[:, :42, 2] *= sc[1]
    s[..., :2] += rng.normal(0, 0.003, s[..., :2].shape)
    # mất tay ngẫu nhiên vài khung như MediaPipe ngoài đời
    for hand in (L_HAND, R_HAND):
        drop = rng.random(len(s)) < 0.05
        s[drop, hand] = np.nan
    return s.astype(np.float32)


# ---------------- Tiền xử lý trong đồ thị ----------------

class Preprocess(tf.keras.layers.Layer):
    """(B, T, 53, 3) toạ độ thô, NaN = không thấy -> (B, T, 318) đặc trưng."""

    def call(self, x):
        valid = tf.equal(x, x)
        x0 = tf.where(valid, x, tf.zeros_like(x))
        vf = tf.cast(valid[..., 0], tf.float32)                       # (B,T,53)
        xy = x0[..., :2]
        sh_ok = vf[:, :, SH_L] * vf[:, :, SH_R]                         # (B,T)
        mid = (xy[:, :, SH_L] + xy[:, :, SH_R]) / 2.0
        width = tf.norm(xy[:, :, SH_L] - xy[:, :, SH_R] + 1e-6, axis=-1)
        cnt = tf.reduce_sum(sh_ok, axis=1, keepdims=True)              # (B,1)
        center_sh = tf.reduce_sum(mid * sh_ok[..., None], axis=1) / tf.maximum(cnt, 1.0)
        scale_sh = tf.reduce_sum(width * sh_ok, axis=1, keepdims=True) / tf.maximum(cnt, 1.0)
        all_cnt = tf.reduce_sum(vf, axis=[1, 2])[:, None]
        center_all = tf.reduce_sum(xy * vf[..., None], axis=[1, 2]) / tf.maximum(all_cnt, 1.0)
        use_sh = tf.cast(cnt > 0, tf.float32)
        center = use_sh * center_sh + (1 - use_sh) * center_all        # (B,2)
        scale = use_sh * tf.maximum(scale_sh, 1e-3) + (1 - use_sh) * 0.3  # (B,1)
        scale3 = scale[:, :, None, None]
        xyn = (xy - center[:, None, None, :]) / scale3 * vf[..., None]
        z = x0[:, :, :42, 2:3] / scale3 * vf[:, :, :42, None]
        feats = [tf.reshape(xyn, [-1, T, N_POINTS * 2]), tf.reshape(z, [-1, T, 42])]
        for start in (0, 21):
            h = xyn[:, :, start:start + 21]
            hv = vf[:, :, start]                                        # cả bàn tay cùng có/không
            palm = tf.norm(h[:, :, 9] - h[:, :, 0] + 1e-6, axis=-1, keepdims=True)[..., None]
            local = (h - h[:, :, :1]) / tf.maximum(palm, 1e-3) * hv[..., None, None]
            feats.append(tf.reshape(local, [-1, T, 42]))
            prev = tf.concat([h[:, :1], h[:, :-1]], axis=1)
            pv = tf.concat([hv[:, :1], hv[:, :-1]], axis=1)
            feats.append(tf.reshape((h - prev) * (hv * pv)[..., None, None], [-1, T, 42]))
            feats.append(hv[..., None])
        return tf.concat(feats, axis=-1)










# ---------------- Ghép nhiều mô hình (ensemble) ----------------
# Đã thử TTA lật gương: không cải thiện (train đã tăng cường bằng lật gương) nên không dùng.





