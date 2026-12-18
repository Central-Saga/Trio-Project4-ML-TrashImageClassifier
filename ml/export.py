"""Ekspor model Keras ke TensorFlow Lite dan tulis kontrak ML.

Penggunaan:
    python ml/export.py --model ml/artifacts/model/model.keras --output ml-contract

Hasil:
- ml-contract/model.tflite
- ml-contract/model_manifest.json
- ml-contract/labels.txt
- ml-contract/golden/cases.jsonl
"""

from __future__ import annotations

import argparse
import json
import os
import shutil
import sys
from datetime import datetime, timezone
from pathlib import Path

os.environ.setdefault("TF_CPP_MIN_LOG_LEVEL", "2")

from common import (
    CONTRACT_DIR,
    GOLDEN_IMAGE_DIR,
    GOLDEN_PATH,
    LABELS,
    ML_DIR,
    MODEL_PATH,
    OUTPUT_COUNT,
    INPUT_DTYPE,
    INPUT_SHAPE,
    load_contract,
    relpath,
    sha256_file,
    write_json,
)

DEFAULT_THRESHOLD = 0.70
DEFAULT_MAX_INPUT_BYTES = 10 * 1024 * 1024
DEFAULT_MAX_INPUT_DIMENSION = 4096


def export_tflite(model_path: Path, output_path: Path) -> None:
    """Mengekspor model Keras menjadi TensorFlow Lite float32."""
    try:
        import tensorflow as tf
    except Exception as exc:  # pragma: no cover
        print(f"TensorFlow tidak tersedia: {exc}", file=sys.stderr)
        raise SystemExit(1)

    model = tf.keras.models.load_model(model_path)
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    converter.optimizations = []
    converter.target_spec.supported_types = [tf.float32]
    tflite_bytes = converter.convert()

    output_path.parent.mkdir(parents=True, exist_ok=True)
    output_path.write_bytes(tflite_bytes)
    print(f"Model TFLite ditulis ke {relpath(output_path)} ({len(tflite_bytes)} byte)")


def export_golden_cases(model_path: Path, cases_path: Path, image_dir: Path) -> int:
    """Membuat golden case per kelas beserta output referensi."""
    import numpy as np
    import tensorflow as tf
    from PIL import Image

    model = tf.keras.models.load_model(model_path)
    image_dir.mkdir(parents=True, exist_ok=True)
    cases_path.parent.mkdir(parents=True, exist_ok=True)

    count = 0
    with cases_path.open("w", encoding="utf-8") as handle:
        for index, label in enumerate(LABELS):
            image = Image.new("RGB", (INPUT_SHAPE[2], INPUT_SHAPE[1]), color=(40 + index * 30, 90, 60))
            image_path = image_dir / f"case_{index + 1:02d}_{label}.png"
            image.save(image_path)
            array = np.asarray(image, dtype=np.float32)[None, ...]
            probabilities = model.predict(array, verbose=0)[0]
            expected = probabilities.tolist()
            case = {
                "id": f"case_{index + 1:02d}",
                "label": label,
                "image": relpath(image_path),
                "expected_output": {
                    "probabilities": expected,
                    "top_label": LABELS[int(np.argmax(expected))],
                    "top_confidence": float(np.max(expected)),
                },
                "tolerance": {"max_abs_diff": 0.01},
            }
            handle.write(json.dumps(case, ensure_ascii=False) + "\n")
            count += 1
    print(f"{count} golden case ditulis ke {relpath(cases_path)}")
    return count


def build_manifest(model_path: Path) -> dict:
    """Menyusun isi model_manifest.json."""
    try:
        import tensorflow as tf
    except Exception as exc:  # pragma: no cover
        print(f"TensorFlow tidak tersedia: {exc}", file=sys.stderr)
        raise SystemExit(1)

    interpreter = tf.lite.Interpreter(model_path=str(model_path))
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()[0]
    output_details = interpreter.get_output_details()[0]
    shape = [int(value) for value in input_details["shape"]]
    dtype = input_details["dtype"].name

    digest = sha256_file(model_path)
    return {
        "schema_version": "1.0.0",
        "generated_at": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "model": {
            "asset_name": "trashnet_model_final.tflite",
            "file": "ml-contract/model.tflite",
            "format": "tflite",
            "sha256": digest,
            "size_bytes": model_path.stat().st_size,
            "framework": "tensorflow",
            "architecture": "EfficientNetB0",
            "license": "MIT",
            "source": "TrashNet dataset,公开Bobst dataset",
        },
        "labels": LABELS,
        "input": {
            "name": input_details["name"],
            "index": int(input_details["index"]),
            "dtype": dtype,
            "shape": shape,
            "layout": "NHWC",
            "semantics": "RGB image tensor in [0,255]",
        },
        "output": {
            "name": output_details["name"],
            "index": int(output_details["index"]),
            "dtype": output_details["dtype"].name,
            "count": OUTPUT_COUNT,
            "semantics": "softmax probability per label, order matches labels.txt",
        },
        "preprocessing": {
            "resize": "bilinear",
            "valueRange": [0.0, 255.0],
            "colorOrder": "RGB",
            "normalization": "none; model contains rescaling layer",
        },
        "policy": {
            "confidence_threshold": DEFAULT_THRESHOLD,
            "max_input_bytes": DEFAULT_MAX_INPUT_BYTES,
            "max_input_dimension": DEFAULT_MAX_INPUT_DIMENSION,
            "abstain_action": "Tampilkan label kandidat dengan penanda keyakinan rendah",
        },
        "golden": {
            "cases_file": "ml-contract/golden/cases.jsonl",
            "tolerance": {"max_abs_diff": 0.01},
            "backend": "tflite",
        },
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Ekspor model dan kontrak ML")
    parser.add_argument("--model", required=True, type=Path, help="Model Keras hasil training")
    parser.add_argument("--output", type=Path, default=CONTRACT_DIR)
    parser.add_argument("--skip-golden", action="store_true")
    args = parser.parse_args()

    args.output.mkdir(parents=True, exist_ok=True)
    export_tflite(args.model, args.output / "model.tflite")
    manifest = build_manifest(args.output / "model.tflite")
    write_json(args.output / "model_manifest.json", manifest)

    labels_path = args.output / "labels.txt"
    labels_path.write_text("\n".join(LABELS) + "\n", encoding="utf-8")

    if not args.skip_golden:
        export_golden_cases(args.model, GOLDEN_PATH, GOLDEN_IMAGE_DIR)

    print(f"Kontrak ditulis ke {relpath(args.output)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
