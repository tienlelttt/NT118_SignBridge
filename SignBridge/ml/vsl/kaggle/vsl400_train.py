# Notebook Kaggle B (GPU T4/P100 miễn phí): huấn luyện lại mô hình từ VSL với dữ liệu VSL400 (notebook A).
#
# Cách dùng: New Notebook → Add Input: (1) dataset signbridge-vsl, (2) Output của notebook A (thư mục v400_lm)
# → Settings: Accelerator = GPU, Internet = Off → dán file này vào 1 ô → Save Version (Run All).
# Người ký VSL400 chỉ vào TRAIN; test vẫn là 12 người ký lạ của VieSign nên số liệu so được với bản cũ.
# Bước 1 so công bằng (cùng seed): bench KHÔNG có VSL400 vs bench CÓ VSL400. Chỉ khi VSL400 giúp mới train bản phát hành.
# Xong: tải /kaggle/working/signbridge_v400.zip (tab Output), làm tiếp theo docs/HUONG_DAN_VSL400_KAGGLE.md mục 4.
import glob
import json
import os
import shutil
import subprocess
import sys
import time
import zipfile

T0 = time.time()
EXTRA_CSV = "contrib_known.csv"  # chỉ từ VieSign đã có (danh sách lớp không đổi); "contrib.csv" = thêm cả từ mới
SEEDS = [0, 1, 2]                # số mô hình ghép cho bản phát hành
EPOCHS_BASE = 300                # bench gốc (như kaggle_train.py)
MIN_GAIN = 0.01                  # VSL400 phải tăng ≥ 1 điểm top-1 trên test người ký lạ mới dùng
MIN_GAIN_TOP3 = 0.02             # …hoặc top-1 không giảm và top-3 tăng ≥ 2 điểm (app cho chọn từ gợi ý)
BUDGET_H = 10.5                  # phiên tối đa 12 giờ: chừa thời gian nén kết quả
INPUT = os.environ.get("V400_INPUT", "/kaggle/input")
WORK = os.environ.get("V400_WORK", "/kaggle/working")
OUT = os.path.join(WORK, "out")
EPOCHS_BASE = int(os.environ.get("V400_EPOCHS", EPOCHS_BASE))  # chạy thử trên máy: V400_EPOCHS=1

src = next((os.path.dirname(os.path.dirname(p)) for p in
            glob.glob(os.path.join(INPUT, "**", "code", "train.py"), recursive=True)), None)
if src is None:  # Kaggle chưa giải nén zip
    z = next(z for z in glob.glob(os.path.join(INPUT, "**", "*.zip"), recursive=True) if "signbridge" in z.lower())
    src = os.path.join(WORK, "sb")
    zipfile.ZipFile(z).extractall(src)
extra = next((os.path.dirname(c) for c in glob.glob(os.path.join(INPUT, "**", "v400_lm", EXTRA_CSV), recursive=True)),
             None)
assert extra, f"Chưa Add Input output của notebook A (thư mục v400_lm có {EXTRA_CSV})"
with open(os.path.join(extra, EXTRA_CSV), encoding="utf-8") as f:
    n_extra = sum(1 for _ in f) - 1
assert n_extra > 0, f"{EXTRA_CSV} trống: notebook A chưa trích được video nào"
# Cùng số bước cập nhật ×2 cho dữ liệu lớn hơn (bench gốc có ~4.2k mẫu train)
EPOCHS_V400 = max(1, min(EPOCHS_BASE, round(2 * EPOCHS_BASE * 4221 / (4221 + n_extra))))
print(f"Bundle: {src}\nVSL400: {extra} ({n_extra} mẫu) | epoch bench gốc {EPOCHS_BASE}, có VSL400 {EPOCHS_V400}",
      flush=True)
os.makedirs(OUT, exist_ok=True)
code = os.path.join(src, "code")
base = [sys.executable, "train.py", "--data", os.path.join(src, "lm"), "--meta", os.path.join(src, "meta"), "--out", OUT]
v400 = ["--extra", extra, "--extra-csv", EXTRA_CSV]


def run(args):
    if (time.time() - T0) / 3600 > BUDGET_H:
        print("Bỏ qua (sắp hết giờ phiên):", " ".join(args), flush=True)
        return False
    print(">>", " ".join(args), flush=True)
    subprocess.run(base + args, check=True, cwd=code, env=dict(os.environ, PYTHONUTF8="1"))
    return True


def rep(tag):
    with open(os.path.join(OUT, f"report_{tag}.json"), encoding="utf-8") as f:
        return json.load(f)


run(["--mode", "bench", "--epochs", str(EPOCHS_BASE), "--seed", "0", "--tag", "bench_base"])
run(["--mode", "bench", "--epochs", str(EPOCHS_V400), "--seed", "0", "--tag", "bench_v400"] + v400)
b, v = rep("bench_base"), rep("bench_v400")
summary = {}
for name, r in (("không VSL400", b), ("có VSL400", v)):
    t, c = r["test_metrics"], r["core_test"]
    summary[name] = {"447_top1": round(t["top1"], 4), "447_top3": round(t["top3"], 4),
                     "core_top1": round(c["top1"], 4), "core_top3": round(c["top3"], 4)}
    print(f"{name:13s} | 447 từ top1 {t['top1']:.3f} top3 {t['top3']:.3f} | cốt lõi top1 {c['top1']:.3f} "
          f"top3 {c['top3']:.3f} | epoch tốt nhất {r['best_val']['epoch']}", flush=True)
gain = v["test_metrics"]["top1"] - b["test_metrics"]["top1"]
gain3 = v["test_metrics"]["top3"] - b["test_metrics"]["top3"]
summary["gain_top1"], summary["gain_top3"] = round(gain, 4), round(gain3, 4)
if gain >= MIN_GAIN or (gain >= 0 and gain3 >= MIN_GAIN_TOP3):
    epoch = max(1, v["best_val"]["epoch"] or EPOCHS_V400)
    tags = [f"final_v400_s{s}" for s in SEEDS
            if run(["--mode", "final", "--epochs", str(epoch), "--seed", str(s), "--tag", f"final_v400_s{s}",
                    "--no-export"] + v400)]
    summary["final_members"], summary["final_epochs"] = tags, epoch
    print("Bản phát hành:", tags, flush=True)
else:
    print(f"VSL400 KHÔNG cải thiện đủ ({gain:+.3f} top-1, {gain3:+.3f} top-3): giữ mô hình hiện tại, không train bản phát hành.", flush=True)
with open(os.path.join(OUT, "v400_summary.json"), "w", encoding="utf-8") as f:
    json.dump(summary, f, ensure_ascii=False, indent=1)
with zipfile.ZipFile(os.path.join(WORK, "signbridge_v400.zip"), "w") as z:
    for f in glob.glob(os.path.join(OUT, "*")):
        if f.endswith((".h5", ".json", ".npz")):
            z.write(f, os.path.basename(f))
shutil.rmtree(os.path.join(WORK, "sb"), ignore_errors=True)  # không lưu lại bản giải nén vào Output
print(json.dumps(summary, ensure_ascii=False, indent=1))
print("Xong: tải signbridge_v400.zip trong tab Output")
