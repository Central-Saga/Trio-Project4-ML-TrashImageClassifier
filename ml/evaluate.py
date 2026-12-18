"""Evaluasi model TrashNet pada partisi test.

Penggunaan:
    python ml/evaluate.py --model ml/artifacts/model/model.keras --split ml/artifacts/splits/test.jsonl

Menghasilkan:
- metrics.json : akurasi, macro F1, confusion matrix, coverage
- predictions.csv : prediksi per id test
"""

from __future__ import annotations

import argparse
import csv
import json
import os
import sys
from pathlib import Path

os.environ.setdefault("TF_CPP_MIN_LOG_LEVEL", "2")

try:
    import numpy as np
    import tensorflow as tf
    from sklearn.metrics import confusion_matrix, f1_score
except Exception as exc:  # pragma: no cover
    print(f"Dependensi evaluasi tidak tersedia: {exc}", file=sys.stderr)
    raise SystemExit(1)

from common import LABELS, relpath, write_json


def load_entries(path: Path) -> list[dict]:
    entries = []
    with path.open("r", encoding="utf-8") as handle:
        for line in handle:
            if line.strip():
                entries.append(json.loads(line))
    return entries


def load_images(entries: list[dict], image_size: int) -> np.ndarray:
    images = []
    for entry in entries:
        image = tf.io.read_file(entry["path"])
        image = tf.image.decode_image(image, channels=3, expand_animations=False)
        image = tf.image.resize(image, (image_size, image_size))
        images.append(tf.cast(image, tf.float32).numpy())
    return np.stack(images)


def main() -> int:
    parser = argparse.ArgumentParser(description="Evaluasi model TrashNet")
    parser.add_argument("--model", required=True, type=Path)
    parser.add_argument("--split", required=True, type=Path)
    parser.add_argument("--output", type=Path, default=Path("ml/artifacts/evaluation"))
    parser.add_argument("--image-size", type=int, default=224)
    parser.add_argument(
        "--threshold",
        type=float,
        default=None,
        help="Ambang confidence dari kontrak model bila tidak diberikan",
    )
    args = parser.parse_args()

    from common import load_contract

    contract = load_contract()
    threshold = args.threshold if args.threshold is not None else contract.confidence_threshold

    entries = load_entries(args.split)
    images = load_images(entries, args.image_size)
    true_labels = [LABELS.index(entry["label"]) for entry in entries]

    model = tf.keras.models.load_model(args.model)
    probabilities = model.predict(images, verbose=0)
    predictions = probabilities.argmax(axis=1)
    confidences = probabilities.max(axis=1)

    args.output.mkdir(parents=True, exist_ok=True)
    predictions_file = args.output / "predictions.csv"
    with predictions_file.open("w", encoding="utf-8", newline="") as handle:
        writer = csv.writer(handle)
        writer.writerow(["id", "true_label", "predicted_label", "confidence", "abstained"])
        for entry, true_label, predicted, confidence in zip(
            entries, true_labels, predictions, confidences
        ):
            writer.writerow(
                [
                    entry["path"],
                    LABELS[true_label],
                    LABELS[int(predicted)],
                    f"{float(confidence):.6f}",
                    "true" if float(confidence) < threshold else "false",
                ]
            )

    covered = confidences >= threshold
    matrix = confusion_matrix(true_labels, predictions, labels=list(range(len(LABELS))))
    metrics_summary = {
        "threshold": threshold,
        "sample_count": len(entries),
        "accuracy": float((predictions == np.array(true_labels)).mean()),
        "macro_f1": float(f1_score(true_labels, predictions, average="macro", zero_division=0)),
        "coverage": float(covered.mean()),
        "abstain_rate": float(1.0 - covered.mean()),
        "labels": LABELS,
        "confusion_matrix": matrix.tolist(),
    }
    write_json(args.output / "metrics.json", metrics_summary)
    print(json.dumps(metrics_summary, indent=2))
    print(f"Prediksi: {relpath(predictions_file)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
