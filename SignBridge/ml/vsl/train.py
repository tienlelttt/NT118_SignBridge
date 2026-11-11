"""Huấn luyện mô hình nhận dạng ký hiệu VSL theo chuỗi (VieSign, giao thức signer-independent SI447).

Chế độ:
  bench  : train = người ký nhóm train (447 lớp + lớp phụ của chính họ), chọn epoch theo val, báo cáo test.
  final  : train = người ký nhóm train + val, số epoch lấy từ bench, báo cáo test, XUẤT TFLite cho app.
  fewshot: giấu hẳn --holdout lớp khỏi huấn luyện, đo "dạy ký hiệu mới" bằng embedding trên người ký test.

python -I -X utf8 train.py --data <npy_dir> --meta <thư mục csv VieSign10K> --mode bench
"""
import argparse
import csv
import json
import os
import time
from collections import Counter, defaultdict

import sys

import numpy as np
import tensorflow as tf

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))  # chạy được với python -I
from vsl_common import T, N_POINTS, augment, build_deploy, build_model, keep_classes, resample, trim

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "..", "app", "src", "main", "assets")
TEST_RES = os.path.join(HERE, "..", "..", "app", "src", "test", "resources")


def load_meta(meta_dir):
    with open(os.path.join(meta_dir, "ISLR_447_all_rows.csv"), encoding="utf-8-sig") as f:
        rows = list(csv.DictReader(f))
    with open(os.path.join(meta_dir, "signer_assignment.csv"), encoding="utf-8-sig") as f:
        group = {r["Signer"]: r["benchmark_split"] for r in csv.DictReader(f)}
    si = sorted({r["Meaning"] for r in rows if r["split_signer_independent"] != "excluded"})
    return rows, group, si


def load_seq(data_dir, vid):
    p = os.path.join(data_dir, "video_raw", vid + ".npy")
    if not os.path.exists(p):
        p = os.path.join(data_dir, vid + ".npy")
    if not os.path.exists(p):
        return None
    s = np.load(p).astype(np.float32)
    s = trim(s)
    return s if len(s) >= 4 else None


def batches(seqs, labels, n_cls, bs, rng):
    while True:
        order = rng.permutation(len(seqs))
        for i in range(0, len(order) - bs + 1, bs):
            idx = order[i:i + bs]
            x = np.stack([resample(augment(seqs[j], rng)) for j in idx])
            y = np.zeros((bs, n_cls), np.float32)
            y[np.arange(bs), [labels[j] for j in idx]] = 1
            yield x, y


def eval_arrays(seqs):
    return np.stack([resample(s) for s in seqs]).astype(np.float32)


def topk_metrics(probs, y, n_eval, train_counts=None):
    from sklearn.metrics import f1_score
    p = probs[:, :n_eval]
    order = np.argsort(-p, axis=1)
    res = {f"top{k}": float(np.mean([y[i] in order[i, :k] for i in range(len(y))])) for k in (1, 3, 5, 10)}
    res["macro_f1"] = float(f1_score(y, order[:, 0], average="macro", labels=list(range(n_eval))))
    if train_counts is not None:
        for name, lo, hi in (("head", 6, 10 ** 9), ("medium", 3, 5), ("tail", 1, 2)):
            m = np.array([lo <= train_counts.get(c, 0) <= hi for c in y])
            if m.any():
                res[f"top1_{name}"] = float(np.mean(order[m, 0] == np.array(y)[m]))
                res[f"n_{name}"] = int(m.sum())
    return res


def load_core(classes):
    """Chỉ số các lớp thuộc bộ từ giao tiếp cốt lõi (core_vocab.txt) trong danh sách lớp của mô hình."""
    with open(os.path.join(HERE, "core_vocab.txt"), encoding="utf-8") as f:
        words = {l.strip().replace(" ", "_") for l in f if l.strip() and not l.startswith("#")}
    return np.array([i for i, c in enumerate(classes) if c in words])


def core_metrics(probs, y, core_idx):
    """Nhận dạng giới hạn trong bộ cốt lõi (chế độ Phiên dịch): mẫu có nhãn cốt lõi, chỉ chọn trong lớp cốt lõi."""
    y = np.array(y)
    m = np.isin(y, core_idx)
    p = probs[m][:, core_idx]
    p = p / p.sum(1, keepdims=True)
    pos = {c: i for i, c in enumerate(core_idx)}
    yy = [pos[v] for v in y[m]]
    res = topk_metrics(p, yy, len(core_idx))
    res["n"] = int(m.sum())
    res["auto_accept"] = calibrate(p, yy, len(core_idx))
    return res


def calibrate(probs, y, n_eval, margin=0.25):
    """Ngưỡng tự nhận từ trong app (TranslateFragment.AUTO_ACCEPT): tỉ lệ được tự nhận và độ đúng khi tự nhận."""
    p = probs[:, :n_eval]
    srt = np.sort(p, axis=1)
    top, second, arg = srt[:, -1], srt[:, -2], p.argmax(1)
    out = {}
    for t in (0.3, 0.4, 0.5, 0.6, 0.7, 0.8):
        acc = (top >= t) & (top - second >= margin)
        out[str(t)] = {"tự_nhận": round(float(acc.mean()), 3),
                       "đúng_khi_tự_nhận": round(float((arg[acc] == np.array(y)[acc]).mean()), 3) if acc.any() else None}
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--data", required=True)
    ap.add_argument("--meta", required=True)
    ap.add_argument("--mode", choices=["bench", "final", "fewshot"], default="bench")
    ap.add_argument("--epochs", type=int, default=160)
    ap.add_argument("--bs", type=int, default=64)
    ap.add_argument("--holdout", type=int, default=40)
    ap.add_argument("--out", default=os.path.join(HERE, "out"))
    ap.add_argument("--seed", type=int, default=42)
    ap.add_argument("--tag", help="tên file trọng số/báo cáo (mặc định = mode); dùng khi chạy nhiều seed")
    ap.add_argument("--eval-only", action="store_true", help="không train: nạp <tag>.weights.h5 rồi đánh giá")
    ap.add_argument("--members", help="ghép mô hình: danh sách tag cách nhau dấu phẩy (dùng với --eval-only)")
    ap.add_argument("--no-export", action="store_true", help="không xuất asset cho app (vd. khi train trên Kaggle)")
    ap.add_argument("--init", help="khởi tạo từ trọng số pretrain (vd. asl_pretrain.weights.h5); lớp đầu ra lệch số lớp được bỏ qua")
    ap.add_argument("--extra", help="thư mục dữ liệu đóng góp (import_contrib.py): thêm vào TRAIN, test giữ nguyên")
    ap.add_argument("--extra-csv", default="contrib.csv", help="file nhãn trong --extra (vd. contrib_mapped.csv)")
    a = ap.parse_args()
    tag = a.tag or a.mode
    if a.members and not a.eval_only:
        ap.error("--members chỉ dùng với --eval-only (ghép các mô hình đã train)")
    os.makedirs(a.out, exist_ok=True)
    rng = np.random.default_rng(a.seed)
    tf.keras.utils.set_random_seed(a.seed)

    rows, group, si = load_meta(a.meta)
    if a.extra:  # người đóng góp = người ký mới, chỉ dùng để huấn luyện (nhãn phải có trong từ vựng mô hình)
        with open(os.path.join(a.extra, a.extra_csv), encoding="utf-8") as f:
            extra = [dict(r, split_signer_independent="contrib") for r in csv.DictReader(f)]
        rows = rows + extra
        group.update({r["Signer"]: "train" for r in extra})
        print(f"Dữ liệu đóng góp: {len(extra)} mẫu, {len({r['Signer'] for r in extra})} người", flush=True)
    train_groups = {"train"} if a.mode in ("bench", "fewshot") else {"train", "val"}
    holdout = set()
    if a.mode == "fewshot":
        holdout = set(np.random.default_rng(7).choice(si, a.holdout, replace=False))
    core = [c for c in si if c not in holdout]
    aux = sorted({r["Meaning"] for r in rows if group.get(r["Signer"]) in train_groups} - set(si))
    classes = core + aux
    cidx = {c: i for i, c in enumerate(classes)}

    def collect(cond):
        seqs, ys, metas = [], [], []
        for r in rows:
            if cond(r):
                s = load_seq(a.extra if r["split_signer_independent"] == "contrib" else a.data, r["ID_video"])
                if s is not None:
                    seqs.append(s)
                    ys.append(r["Meaning"])
                    metas.append(r)
        return seqs, ys, metas

    tr_s, tr_y, _ = collect(lambda r: group.get(r["Signer"]) in train_groups and r["Meaning"] in cidx)
    # Lớp phụ chỉ giữ khi thực sự nạp được mẫu (video hỏng/thiếu landmark thì bỏ), để mọi nhãn xuất ra đều có quỹ đạo mẫu
    have = set(tr_y)
    missing_core = [c for c in core if c not in have]
    if missing_core:
        print(f"CẢNH BÁO: {len(missing_core)} lớp chính không có mẫu huấn luyện: {missing_core[:10]}", flush=True)
    aux = [c for c in aux if c in have]
    classes = core + aux
    cidx = {c: i for i, c in enumerate(classes)}
    keep = [i for i, y in enumerate(tr_y) if y in cidx]
    tr_s, tr_y = [tr_s[i] for i in keep], [tr_y[i] for i in keep]
    va_s, va_y, _ = collect(lambda r: r["split_signer_independent"] == "val" and r["Meaning"] in cidx)
    te_s, te_y, te_m = collect(lambda r: r["split_signer_independent"] == "test" and r["Meaning"] in cidx)
    tr_l = [cidx[c] for c in tr_y]
    si_train_counts = Counter(cidx[r["Meaning"]] for r in rows
                              if r["split_signer_independent"] == "train" and r["Meaning"] in cidx)
    print(f"[{a.mode}] lớp: {len(core)} chính + {len(aux)} phụ | train {len(tr_s)} val {len(va_s)} test {len(te_s)}",
          flush=True)

    model, full = build_model(len(classes))
    if a.init:  # học chuyển giao: mọi lớp trừ đầu ra (số lớp khác) lấy từ mô hình pretrain
        model.load_weights(a.init, skip_mismatch=True)
        print("Khởi tạo từ", a.init, flush=True)
    steps = max(1, len(tr_s) // a.bs)
    sched = tf.keras.optimizers.schedules.CosineDecay(1e-4, decay_steps=steps * a.epochs, warmup_target=1.5e-3,
                                                      warmup_steps=steps * 5)
    model.compile(optimizer=tf.keras.optimizers.AdamW(sched, weight_decay=0.05),
                  loss=tf.keras.losses.CategoricalCrossentropy(label_smoothing=0.1), metrics=["accuracy"])
    print(f"Tham số: {model.count_params():,}", flush=True)

    va_x = eval_arrays(va_s) if va_s else None
    best = {"top1": -1, "epoch": 0}
    gen = batches(tr_s, tr_l, len(classes), a.bs, rng)
    ckpt = os.path.join(a.out, f"{tag}.weights.h5")
    t0 = time.time()
    for ep in range(1, 0 if a.eval_only else a.epochs + 1):
        h = model.fit(gen, steps_per_epoch=steps, epochs=1, verbose=0)
        if va_x is not None and a.mode != "final" and (ep % 5 == 0 or ep == a.epochs):
            m = topk_metrics(model.predict(va_x, verbose=0), [cidx[c] for c in va_y], len(core))
            if m["top1"] > best["top1"]:
                best = {"top1": m["top1"], "epoch": ep, **m}
                model.save_weights(ckpt)
            print(f"ep {ep:3d} loss {h.history['loss'][0]:.3f} val top1 {m['top1']:.3f} top5 {m['top5']:.3f} "
                  f"({time.time() - t0:.0f}s)", flush=True)
        elif ep % 10 == 0:
            print(f"ep {ep:3d} loss {h.history['loss'][0]:.3f} ({time.time() - t0:.0f}s)", flush=True)
    if a.members:  # ghép nhiều mô hình đã train (cùng danh sách lớp): trung bình xác suất + embedding
        fulls = []
        for t in a.members.split(","):
            m_, f_ = build_model(len(classes))
            m_.load_weights(os.path.join(a.out, f"{t.strip()}.weights.h5"))
            fulls.append(f_)
        full = build_deploy(fulls)
        model = tf.keras.Model(full.input, full.outputs[0])
    elif a.mode == "final" and not a.eval_only:
        model.save_weights(ckpt)
    else:
        model.load_weights(ckpt)

    te_x = eval_arrays(te_s)
    te_p = model.predict(te_x, verbose=0)
    te_l = [cidx[c] for c in te_y]
    report = {"mode": a.mode, "classes_core": len(core), "classes_aux": len(aux), "train": len(tr_s),
              "test": len(te_s), "best_val": best, "test_metrics": topk_metrics(te_p, te_l, len(core), si_train_counts),
              "auto_accept": calibrate(te_p, te_l, len(core))}

    # Bộ từ cốt lõi; lưu xác suất để thử ghép mô hình (ensemble.py)
    core_idx = load_core(classes)
    report["core_test"] = core_metrics(te_p, te_l, core_idx)
    saved = {"te": te_p, "te_y": np.array(te_l), "core_idx": core_idx}
    if va_x is not None and a.mode != "final":  # chọn ngưỡng trên val (không nhìn test), test chỉ để báo cáo
        va_p = model.predict(va_x, verbose=0)
        va_l = [cidx[c] for c in va_y]
        report["auto_accept_val"] = calibrate(va_p, va_l, len(core))
        saved.update(va=va_p, va_y=np.array(va_l))
    np.savez(os.path.join(a.out, f"probs_{tag}.npz"), **saved)
    if a.mode == "fewshot":
        report["fewshot"] = fewshot_eval(full, a.data, rows, holdout, rng)

    if a.mode == "final" and not a.no_export:
        # Lớp phụ không có tên (mvsl_*: học chuyển giao từ Multi-VSL) không đưa vào app
        shown = [i for i, c in enumerate(classes) if not c.startswith("mvsl_")]
        out_model, out_classes, out_p = full, classes, te_p
        if len(shown) < len(classes):
            out_model, out_classes = keep_classes(full, shown), [classes[i] for i in shown]
            out_p = te_p[:, shown] / te_p[:, shown].sum(1, keepdims=True)
            report["hidden_classes"] = len(classes) - len(shown)
        report["export"] = export(out_model, out_classes, set(core), te_x, out_p, te_s)
        report["refs"] = export_refs(out_model, out_classes, tr_s, tr_y)
    print(json.dumps(report, ensure_ascii=False, indent=1))
    with open(os.path.join(a.out, f"report_{tag}.json"), "w", encoding="utf-8") as f:
        json.dump(report, f, ensure_ascii=False, indent=1)


def fewshot_eval(model, data, rows, holdout, rng):
    """Lớp chưa từng huấn luyện, người ký test: K mẫu làm "dạy", phần còn lại làm truy vấn."""
    by_cls = defaultdict(list)
    for r in rows:
        if r["Meaning"] in holdout:
            s = load_seq(data, r["ID_video"])
            if s is not None:
                by_cls[r["Meaning"]].append((r["Signer"], s))
    out = {}
    for k in (1, 3, 5):
        protos, queries = {}, []
        for c, items in by_cls.items():
            if len(items) <= k:
                continue
            idx = rng.permutation(len(items))
            sup = [items[i][1] for i in idx[:k]]
            protos[c] = model.predict(eval_arrays(sup), verbose=0)[1].mean(0)
            queries += [(c, items[i][1]) for i in idx[k:]]
        names = list(protos)
        P = np.stack([protos[c] / np.linalg.norm(protos[c]) for c in names])
        E = model.predict(eval_arrays([q[1] for q in queries]), verbose=0)[1]
        sims = E @ P.T
        pred = sims.argmax(1)
        ok = np.array([names[p] == q[0] for p, q in zip(pred, queries)])
        best = sims.max(1)
        thr = {}
        for t in (0.6, 0.7, 0.75, 0.8, 0.85, 0.9):
            acc = best >= t
            thr[str(t)] = {"chấp_nhận": float(acc.mean()), "đúng_khi_chấp_nhận": float(ok[acc].mean()) if acc.any() else None}
        out[f"{k}-shot"] = {"lớp": len(names), "truy_vấn": len(queries), "top1": float(ok.mean()), "ngưỡng": thr}
    return out


def normalize_xy(seq):
    """Giống Preprocess: tâm = giữa hai vai, 1 đơn vị = bề rộng vai (trung bình các khung thấy vai)."""
    from vsl_common import SH_L, SH_R
    sh = seq[:, [SH_L, SH_R], :2]
    ok = ~np.isnan(sh).any(axis=(1, 2))
    if ok.any():
        c = sh[ok].mean(axis=(0, 1))
        sc = np.linalg.norm(sh[ok, 0] - sh[ok, 1], axis=-1).mean()
    else:
        c = np.nanmean(seq[..., :2].reshape(-1, 2), axis=0)
        sc = 0.3
    return (seq[..., :2] - c) / max(sc, 1e-3)


def export_refs(model, classes, seqs, labels, frames=32):
    """Mỗi lớp: mẫu huấn luyện gần tâm embedding nhất (đại diện điển hình) -> vsl_refs.bin cho hình động."""
    import struct
    by = defaultdict(list)
    for s, y in zip(seqs, labels):
        by[y].append(s)
    out = bytearray(b"VSLR") + struct.pack(">iiii", 1, len(classes), frames, N_POINTS)
    for c in classes:
        cand = by[c]
        if cand:
            emb = model.predict(eval_arrays(cand), verbose=0)[1]
            best = cand[int(np.argmax(emb @ emb.mean(0)))]
            xy = normalize_xy(best)[np.arange(frames) * len(best) // frames]
            q = np.where(np.isnan(xy), -128, np.clip(np.round(xy * 32), -127, 127)).astype(np.int8)
        else:  # chỉ xảy ra với lớp chính thiếu mẫu (đã cảnh báo): app hiện chữ thay cho hình động
            q = np.full((frames, N_POINTS, 2), -128, np.int8)
        name = c.replace("_", " ").encode("utf-8")
        out += struct.pack(">i", len(name)) + name + q.tobytes()
    with open(os.path.join(ASSETS, "vsl_refs.bin"), "wb") as f:
        f.write(out)
    return {"refs_kb": round(len(out) / 1024), "classes": len(classes)}


def export(model, classes, core, te_x, te_p, te_s):
    conv = tf.lite.TFLiteConverter.from_keras_model(model)
    conv.optimizations = [tf.lite.Optimize.DEFAULT]
    conv.target_spec.supported_types = [tf.float16]
    conv.target_spec.supported_ops = [tf.lite.OpsSet.TFLITE_BUILTINS]
    blob = conv.convert()
    path = os.path.join(ASSETS, "vsl_model.tflite")
    with open(path, "wb") as f:
        f.write(blob)
    with open(os.path.join(ASSETS, "vsl_labels.txt"), "w", encoding="utf-8") as f:
        for c in classes:  # nhãn \t 1 = đã đánh giá trên người ký lạ (giao thức SI447), 0 = lớp phụ
            f.write(f"{c.replace('_', ' ')}\t{1 if c in core else 0}\n")
    interp = tf.lite.Interpreter(model_content=blob)
    interp.allocate_tensors()
    inp = interp.get_input_details()[0]
    outs = {d["name"]: d for d in interp.get_output_details()}
    probs_out = max(outs.values(), key=lambda d: d["shape"][-1] if d["shape"][-1] != 256 else -1)
    agree, times, tfl_top = 0, [], []
    n = min(300, len(te_x))
    for i in range(n):
        interp.set_tensor(inp["index"], te_x[i:i + 1])
        t = time.perf_counter()
        interp.invoke()
        times.append((time.perf_counter() - t) * 1000)
        pr = interp.get_tensor(probs_out["index"])[0]
        tfl_top.append((int(pr.argmax()), float(pr.max())))
        agree += int(pr.argmax() == te_p[i].argmax())
    # Mẫu cho instrumented test trên Android (LiteRT thật + tiền xử lý Java): chuỗi thô -> nhãn TFLite Python
    dev = os.path.join(HERE, "..", "..", "app", "src", "androidTest", "assets")
    os.makedirs(dev, exist_ok=True)
    with open(os.path.join(dev, "vsl_device_fixture.json"), "w", encoding="utf-8") as f:
        json.dump([{"raw": np.nan_to_num(te_s[i], nan=-999).round(5).tolist(),
                    "label": classes[tfl_top[i][0]].replace("_", " "), "prob": round(tfl_top[i][1], 4)}
                   for i in range(min(20, n))], f, ensure_ascii=False)
    # Bộ mẫu đối chiếu cho unit test Java: chuỗi thô (chưa cắt) -> tensor đã cắt + lấy mẫu lại
    os.makedirs(TEST_RES, exist_ok=True)
    fx = []
    for i in range(3):
        raw = te_s[i]
        pad = np.full((3, N_POINTS, 3), np.nan, np.float32)
        raw_padded = np.concatenate([pad, raw, pad])
        fx.append({"raw": np.nan_to_num(raw_padded, nan=-999).round(5).tolist(),
                   "expected": np.nan_to_num(resample(trim(raw_padded)), nan=-999).round(5).tolist()})
    with open(os.path.join(TEST_RES, "vsl_preprocess_fixture.json"), "w", encoding="utf-8") as f:
        json.dump(fx, f)
    return {"tflite_kb": round(len(blob) / 1024), "tflite_vs_keras_agree": f"{agree}/{n}",
            "latency_ms_pc_median": round(float(np.median(times)), 2),
            "outputs": {k: v["shape"].tolist() for k, v in outs.items()}, "input": inp["shape"].tolist()}


if __name__ == "__main__":
    main()
