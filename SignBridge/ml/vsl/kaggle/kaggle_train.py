# Notebook Kaggle (GPU T4/P100 miễn phí ~30 giờ/tuần, KHÔNG cần trả phí).
# Cách dùng: Kaggle → Datasets → New Dataset (Private) → upload signbridge-vsl.zip (từ make_bundle.py)
# → New Notebook → Add input = dataset đó → Settings: Accelerator = GPU, Internet = Off → dán file này vào 1 ô → Run All.
# Xong: tải /kaggle/working/signbridge_weights.zip về, giải nén vào SignBridge/ml/vsl/out/ rồi xuất TFLite trên máy
# (cùng phiên bản TF đã kiểm với LiteRT Android):
#   train.py --mode final --eval-only --members final_s0,final_s1,final_s2 --tag final_ens
import glob
import os
import shutil
import subprocess
import zipfile

import time

T0 = time.time()
SEEDS = [0, 1, 2]          # 3 mô hình để ghép
EPOCHS_BENCH = 300         # đường val vẫn còn tăng ở epoch 160 khi train trên CPU
BUDGET_H = 10.5            # phiên Kaggle tối đa 12 giờ: chừa thời gian nén và lưu kết quả
inputs = glob.glob("/kaggle/input/*/")
src = next(d for d in inputs if glob.glob(d + "**/train.py", recursive=True) or glob.glob(d + "*.zip"))
# Dữ liệu thêm (vd. mvsl_lm từ notebook Colab): input nào có contrib.csv thì dùng làm --extra
extra_dir = next((os.path.dirname(c) for d in inputs for c in glob.glob(d + "**/contrib.csv", recursive=True)), None)
work = "/kaggle/working/run"
os.makedirs(work, exist_ok=True)
zips = glob.glob(os.path.join(src, "*.zip"))
if zips:  # Kaggle thường tự giải nén; nếu chưa thì giải nén
    zipfile.ZipFile(zips[0]).extractall(work)
else:
    shutil.copytree(src, work, dirs_exist_ok=True)
os.chdir(os.path.join(work, "code"))
base = ["python", "train.py", "--data", "../lm", "--meta", "../meta", "--out", "/kaggle/working/out"]
if extra_dir:
    # Dữ liệu lớn gấp ~7 lần: ít epoch hơn (cùng số bước), 2 seed để vừa 12 giờ
    SEEDS, EPOCHS_BENCH = [0, 1], 100
    base += ["--extra", extra_dir]
    if os.path.exists(os.path.join(extra_dir, "contrib_mapped.csv")):  # đã gán tên từ bằng map_multivsl.py
        base += ["--extra-csv", "contrib_mapped.csv"]
    print("Dùng thêm dữ liệu:", extra_dir)
elif os.path.isdir("../extra"):
    base += ["--extra", "../extra"]


def run(args):
    if (time.time() - T0) / 3600 > BUDGET_H:
        print("Bỏ qua (sắp hết giờ phiên):", " ".join(args), flush=True)
        return False
    print(" ".join(args), flush=True)
    subprocess.run(base + args, check=True)
    return True


best = {}
for s in SEEDS:  # chọn số epoch theo val cho từng seed (không nhìn test)
    if run(["--mode", "bench", "--epochs", str(EPOCHS_BENCH), "--seed", str(s), "--tag", f"bench_s{s}"]):
        import json
        best[s] = json.load(open(f"/kaggle/working/out/report_bench_s{s}.json"))["best_val"]["epoch"]
if len(best) > 1:
    subprocess.run(["python", "ensemble.py"] + [f"bench_s{s}" for s in best], check=True,
                   env=dict(os.environ, VSL_OUT="/kaggle/working/out"))
for s in best:  # mô hình phát hành: train + val, cùng số epoch
    run(["--mode", "final", "--epochs", str(best[s]), "--seed", str(s), "--tag", f"final_s{s}", "--no-export"])
with zipfile.ZipFile("/kaggle/working/signbridge_weights.zip", "w") as z:
    for f in glob.glob("/kaggle/working/out/*"):
        if f.endswith((".h5", ".json", ".npz")):
            z.write(f, os.path.basename(f))
print("Xong: tải signbridge_weights.zip trong tab Output")
