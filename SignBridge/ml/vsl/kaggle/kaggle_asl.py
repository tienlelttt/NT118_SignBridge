"""Chạy trọn trên Kaggle (GPU miễn phí): pretrain trên Google ASL Signs rồi tinh chỉnh VieSign, so sánh với không pretrain.

Notebook Kaggle: Add Input = (1) cuộc thi "asl-signs" (đã chấp nhận điều khoản), (2) dataset riêng chứa
signbridge-vsl.zip.part01..07 + code.zip. Accelerator = GPU. Ô duy nhất:
    import glob, subprocess; subprocess.run(["python", glob.glob("/kaggle/input/**/kaggle_asl.py", recursive=True)[0]], check=True)
(kaggle_asl.py nằm cạnh code.zip trong dataset). Kết quả: /kaggle/working/signbridge_weights.zip
"""
import glob
import json
import os
import subprocess
import time
import zipfile

T0 = time.time()
BUDGET_H = 11.0
W, OUT = "/kaggle/working/run", "/kaggle/working/out"
os.makedirs(W, exist_ok=True)
os.makedirs(OUT, exist_ok=True)

# 1. Ghép gói dữ liệu VieSign (upload thành các phần <10 MB) + code mới nhất
parts = sorted(glob.glob("/kaggle/input/**/signbridge-vsl.zip.part*", recursive=True))
assert parts, "Thiếu signbridge-vsl.zip.partNN trong input"
with open("/kaggle/working/bundle.zip", "wb") as f:
    for p in parts:
        f.write(open(p, "rb").read())
zipfile.ZipFile("/kaggle/working/bundle.zip").extractall(W)
code = glob.glob("/kaggle/input/**/code.zip", recursive=True)
if code:
    zipfile.ZipFile(code[0]).extractall(os.path.join(W, "code"))
asl = os.path.dirname(next(p for p in glob.glob("/kaggle/input/**/train.csv", recursive=True)
                           if os.path.isdir(os.path.join(os.path.dirname(p), "train_landmark_files"))))
os.chdir(os.path.join(W, "code"))
VIE = ["--data", "../lm", "--meta", "../meta", "--out", OUT]


def run(cmd):
    if (time.time() - T0) / 3600 > BUDGET_H:
        print("Bỏ qua (sắp hết giờ phiên):", " ".join(cmd), flush=True)
        return False
    print(">>", " ".join(cmd), f"({(time.time() - T0) / 60:.0f} phút)", flush=True)
    subprocess.run(["python"] + cmd, check=True)
    return True


def report(tag):
    return json.load(open(os.path.join(OUT, f"report_{tag}.json"), encoding="utf-8"))


# 2. ASL -> 53 điểm, pretrain
run(["asl_convert.py", asl, "/kaggle/working/asl_lm", "--workers", str(os.cpu_count() or 4)])
run(["pretrain_asl.py", "/kaggle/working/asl_lm", "--epochs", "30", "--out", OUT])
init = os.path.join(OUT, "asl_pretrain.weights.h5")

# 3. So sánh cùng seed: không pretrain vs có pretrain (chọn theo VAL người ký lạ, test chỉ để báo cáo)
run(["train.py"] + VIE + ["--mode", "bench", "--epochs", "160", "--seed", "0", "--tag", "bench_base"])
run(["train.py"] + VIE + ["--mode", "bench", "--epochs", "160", "--seed", "0", "--tag", "bench_asl", "--init", init])
base, pre = report("bench_base"), report("bench_asl")
summary = {k: {"val_top1": r["best_val"]["top1"], "test_top1": r["test_metrics"]["top1"],
               "test_top3": r["test_metrics"]["top3"], "core_top1": r["core_test"]["top1"]}
           for k, r in (("khong_pretrain", base), ("pretrain_asl", pre))}
better = pre["best_val"]["top1"] > base["best_val"]["top1"]
summary["chon_pretrain"] = better
print(json.dumps(summary, ensure_ascii=False, indent=1), flush=True)
json.dump(summary, open(os.path.join(OUT, "asl_comparison.json"), "w"), ensure_ascii=False, indent=1)

# 4. Mô hình phát hành (train + val) 3 seed, có pretrain nếu val tốt hơn
ep = str((pre if better else base)["best_val"]["epoch"])
for s in (0, 1, 2):
    run(["train.py"] + VIE + ["--mode", "final", "--epochs", ep, "--seed", str(s), "--tag", f"final_asl_s{s}",
                              "--no-export"] + (["--init", init] if better else []))

with zipfile.ZipFile("/kaggle/working/signbridge_weights.zip", "w") as z:
    for f in glob.glob(OUT + "/*"):
        if f.endswith((".h5", ".json")):
            z.write(f, os.path.basename(f))
print("Xong: tải signbridge_weights.zip trong tab Output", flush=True)
