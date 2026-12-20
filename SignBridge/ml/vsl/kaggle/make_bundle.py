"""Đóng gói landmark + metadata + code thành 1 file zip để upload làm Kaggle Dataset (riêng tư, miễn phí).

python -I -X utf8 make_bundle.py <lm_dir> <VieSign10K_dir> <out.zip> [--extra <contrib_dir>]
Chỉ chứa toạ độ khung xương (.npy) và CSV nhãn, KHÔNG chứa video.
"""
import os
import sys
import zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
CODE = ["vsl_common.py", "train.py", "ensemble.py", "core_vocab.txt", "extract_landmarks.py", "import_multivsl.py"]
MODELS = ["hand_landmarker.task", "pose_landmarker_lite.task"]  # đúng 2 mô hình MediaPipe của app
MVSL = ["train_1_1000_center_ord1.csv", "val_1_1000_center_ord1.csv", "test_1_1000_center_ord1.csv"]
META = ["ISLR_447_all_rows.csv", "ISLR_447classes_4252videos.csv", "signer_assignment.csv"]


def main(lm, meta, out, extra=None):
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        for f in CODE:
            z.write(os.path.join(HERE, "..", f), f"code/{f}")
        for f in META:
            z.write(os.path.join(meta, f), f"meta/{f}")
        for f in MODELS:
            z.write(os.path.join(HERE, "..", "..", "..", "app", "src", "main", "assets", f), f"models/{f}")
        mvsl = os.environ.get("MVSL_META", os.path.join(os.path.dirname(os.path.abspath(lm)), "multivsl_meta"))
        for f in MVSL:  # danh sách chia tập Multi-VSL (repo Etdihatthoc/Multi-VSL_WACV_2025, data/label_1_1000)
            if os.path.exists(os.path.join(mvsl, f)):
                z.write(os.path.join(mvsl, f), f"mvsl/{f}")
        n = 0
        for f in sorted(os.listdir(lm)):
            if f.endswith(".npy"):
                z.write(os.path.join(lm, f), f"lm/{f}")
                n += 1
        if extra:
            for f in sorted(os.listdir(extra)):
                if f.endswith(".npy") or f == "contrib.csv":
                    z.write(os.path.join(extra, f), f"extra/{f}")
    print(f"{out}: {n} chuỗi landmark, {os.path.getsize(out) / 1e6:.0f} MB")


if __name__ == "__main__":
    args = sys.argv[1:]
    extra = None
    if "--extra" in args:
        i = args.index("--extra")
        extra = args[i + 1]
        args = args[:i] + args[i + 2:]
    if len(args) != 3:
        sys.exit(__doc__)
    main(*args, extra=extra)
