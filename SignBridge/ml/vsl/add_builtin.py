"""Nạp một ký hiệu nhóm tự ghi (vd. SOS) thành ký hiệu CÓ SẴN của app, không cần huấn luyện lại mô hình.

Ghi mẫu: app → Cài đặt → bật "Đóng góp mẫu ký hiệu" → Học → nút + (Dạy ký hiệu mới) → nhập đúng tên, ra dấu 5 lần
→ Cài đặt → "Gửi dữ liệu đã đóng góp". Script tính embedding trung bình bằng chính vsl_model.tflite rồi ghi vào
assets/builtin_signs.tsv (nhãn <tab> 256 số). Đổi mô hình thì phải chạy lại vì embedding phụ thuộc mô hình.

python -I -X utf8 add_builtin.py <nhãn> <file.json.gz> [file.json.gz ...]
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import numpy as np
import tensorflow as tf

from import_contrib import load
from vsl_common import has_hand, resample, trim

ASSETS = os.path.join(HERE, "..", "..", "app", "src", "main", "assets")
OUT = os.path.join(ASSETS, "builtin_signs.tsv")
EMB = 256
MIN_SAMPLES = 5


def main(label, paths):
    label = label.strip()
    if not label or "\t" in label or "\n" in label:
        sys.exit("Nhãn không hợp lệ")
    key = label.lower().replace(" ", "_")
    seqs = [a for p in paths for _, lb, src, _, a in load(p) if lb == key and src == "teach" and has_hand(a).any()]
    if len(seqs) < MIN_SAMPLES:
        sys.exit(f'Chỉ có {len(seqs)} mẫu "{label}", cần ít nhất {MIN_SAMPLES}')
    with open(os.path.join(ASSETS, "vsl_labels.txt"), encoding="utf-8") as f:
        labels = [line.split("\t")[0].strip() for line in f if line.strip()]
    interp = tf.lite.Interpreter(model_path=os.path.join(ASSETS, "vsl_model.tflite"))
    interp.allocate_tensors()
    inp = interp.get_input_details()[0]["index"]
    outs = {d["shape"][1]: d["index"] for d in interp.get_output_details()}
    embs = []
    for i, s in enumerate(seqs):
        interp.set_tensor(inp, resample(trim(s))[None].astype(np.float32))
        interp.invoke()
        e = interp.get_tensor(outs[EMB])[0]
        embs.append(e / np.linalg.norm(e))
        p = interp.get_tensor(outs[len(labels)])[0]
        print(f"mẫu {i + 1}: {len(s)} khung, mô hình gốc đoán {labels[p.argmax()]} {p.max():.0%}")
    embs = np.array(embs)
    # so từng mẫu với trung bình các mẫu còn lại; app gợi ý từ 0,60 và tự nhận từ 0,65
    rest = embs.sum(0) - embs
    cos = (embs * rest).sum(1) / np.linalg.norm(rest, axis=1)
    print("độ khớp từng mẫu với các mẫu khác:", " ".join(f"{c:.2f}" for c in cos))
    if cos.min() < 0.65:
        print("CẢNH BÁO: có mẫu dưới 0,65, app có thể không tự nhận. Nên ghi lại cho đều tay.")
    proto = embs.mean(0)
    proto /= np.linalg.norm(proto)
    with open(OUT, encoding="utf-8") as f:
        lines = [line for line in f.read().splitlines() if line and line.split("\t")[0].lower() != label.lower()]
    lines.append("\t".join([label] + [f"{v:.6f}" for v in proto]))
    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    print(f'Đã nạp "{label}" ({len(seqs)} mẫu) -> {os.path.normpath(OUT)}')


if __name__ == "__main__":
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2:])
