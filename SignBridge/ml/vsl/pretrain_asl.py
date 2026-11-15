"""Pretrain bộ mã hoá ký hiệu trên Google ASL Signs (đã chuyển bằng asl_convert.py), cùng kiến trúc với mô hình VSL.
Trọng số dùng để khởi tạo khi train VSL: train.py --init <out>/asl_pretrain.weights.h5 (lớp đầu ra khác số lớp được bỏ qua).

python -I -X utf8 pretrain_asl.py <asl_lm_dir> [--epochs 30] [--out out]
"""
import argparse
import csv
import json
import os
import sys
import time

import numpy as np
import tensorflow as tf

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from train import batches, eval_arrays, load_seq, topk_metrics  # noqa: E402
from vsl_common import build_model  # noqa: E402


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("data")
    ap.add_argument("--epochs", type=int, default=30)
    ap.add_argument("--bs", type=int, default=128)
    ap.add_argument("--out", default=os.path.join(os.path.dirname(os.path.abspath(__file__)), "out"))
    ap.add_argument("--seed", type=int, default=42)
    a = ap.parse_args()
    os.makedirs(a.out, exist_ok=True)
    tf.keras.utils.set_random_seed(a.seed)
    rng = np.random.default_rng(a.seed)
    rows = list(csv.DictReader(open(os.path.join(a.data, "asl.csv"), encoding="utf-8")))
    signs = sorted({r["Meaning"] for r in rows})
    sidx = {s: i for i, s in enumerate(signs)}
    people = sorted({r["Signer"] for r in rows})
    val_people = set(people[-2:])  # kiểm tra trên người ký lạ, chỉ để biết pretrain có học được không
    tr, va = ([], []), ([], [])
    for r in rows:
        s = load_seq(a.data, r["ID_video"])
        if s is not None:
            d = va if r["Signer"] in val_people else tr
            d[0].append(s)
            d[1].append(sidx[r["Meaning"]])
    print(f"ASL: {len(signs)} ký hiệu, train {len(tr[0])}, val {len(va[0])} ({len(val_people)} người lạ)", flush=True)
    model, _ = build_model(len(signs))
    steps = len(tr[0]) // a.bs
    sched = tf.keras.optimizers.schedules.CosineDecay(1e-4, decay_steps=steps * a.epochs, warmup_target=1.5e-3,
                                                      warmup_steps=steps * 2)
    model.compile(optimizer=tf.keras.optimizers.AdamW(sched, weight_decay=0.05),
                  loss=tf.keras.losses.CategoricalCrossentropy(label_smoothing=0.1))
    gen = batches(tr[0], tr[1], len(signs), a.bs, rng)
    va_x = eval_arrays(va[0])
    t0, hist = time.time(), []
    for ep in range(1, a.epochs + 1):
        h = model.fit(gen, steps_per_epoch=steps, epochs=1, verbose=0)
        if ep % 5 == 0 or ep == a.epochs:
            m = topk_metrics(model.predict(va_x, verbose=0, batch_size=256), va[1], len(signs))
            hist.append({"epoch": ep, "loss": round(h.history["loss"][0], 4), "val_top1": round(m["top1"], 4)})
            print(f"ep {ep} loss {h.history['loss'][0]:.3f} val top1 {m['top1']:.3f} ({time.time() - t0:.0f}s)", flush=True)
    model.save_weights(os.path.join(a.out, "asl_pretrain.weights.h5"))
    json.dump({"signs": len(signs), "train": len(tr[0]), "val": len(va[0]), "history": hist},
              open(os.path.join(a.out, "report_asl_pretrain.json"), "w"), indent=1)


if __name__ == "__main__":
    main()
