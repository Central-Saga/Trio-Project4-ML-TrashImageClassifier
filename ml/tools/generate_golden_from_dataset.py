"""Buat golden case dari foto TrashNet asli.

Ambil sampel foto nyata per label dari dataset TrashNet (HuggingFace
``garythung/trashnet``, lisensi MIT), jalankan model TFLite, lalu pilih satu
foto per label yang diprediksi benar sebagai label teratas.

Penggunaan:
    PYTHONPATH=C:\\tflib python ml/tools/generate_golden_from_dataset.py \
        --zip %TEMP%/trashnet-resized.zip
"""

from __future__ import annotations

import argparse
import io
import json
import sys
import zipfile
from pathlib import Path

import numpy as np
from PIL import Image

REPO_ROOT = Path(__file__).resolve().parents[2]
MODEL_PATH = REPO_ROOT / "ml-contract" / "model.tflite"
GOLDEN_DIR = REPO_ROOT / "ml-contract" / "golden" / "images"
CASES_PATH = REPO_ROOT / "ml-contract" / "golden" / "cases.jsonl"

LABELS = ["cardboard", "glass", "metal", "paper", "plastic", "trash"]
IMAGE_SIZE = 224
CANDIDATES_PER_LABEL = 40


def load_image(raw: bytes) -> Image.Image:
    """Decode byte JPEG/PNG lalu resize ke ukuran input model."""
    with Image.open(io.BytesIO(raw)) as handle:
        image = handle.convert("RGB")
        return image.resize((IMAGE_SIZE, IMAGE_SIZE), Image.BILINEAR)


def candidate_names(zip_file: zipfile.ZipFile, label: str) -> list[str]:
    """Kumpulkan nama berkas kandidat untuk satu label."""
    prefix = f"dataset-resized/{label}/"
    names = [
        info.filename
        for info in zip_file.infolist()
        if info.filename.startswith(prefix)
        and info.filename.lower().endswith((".jpg", ".jpeg", ".png"))
        and not info.filename.startswith("__MACOSX")
    ]
    names.sort()
    return names[:CANDIDATES_PER_LABEL]


def main() -> int:
    parser = argparse.ArgumentParser(description="Buat golden case dari dataset TrashNet")
    parser.add_argument("--zip", required=True, type=Path, help="Arsip dataset-resized.zip")
    args = parser.parse_args()

    from ai_edge_litert.interpreter import Interpreter

    interpreter = Interpreter(model_path=str(MODEL_PATH))
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()[0]
    output_details = interpreter.get_output_details()[0]

    GOLDEN_DIR.mkdir(parents=True, exist_ok=True)
    CASES_PATH.parent.mkdir(parents=True, exist_ok=True)

    cases: list[dict] = []
    with zipfile.ZipFile(args.zip) as zip_file:
        for label_index, label in enumerate(LABELS):
            best: dict | None = None
            for name in candidate_names(zip_file, label):
                raw = zip_file.read(name)
                try:
                    image = load_image(raw)
                except Exception:
                    continue
                array = np.asarray(image, dtype=np.float32)[None, ...]
                interpreter.set_tensor(input_details["index"], array)
                interpreter.invoke()
                probs = interpreter.get_tensor(output_details["index"])[0].tolist()
                top_index = int(np.argmax(probs))
                if top_index != label_index:
                    continue
                confidence = probs[label_index]
                if best is None or confidence > best["confidence"]:
                    best = {
                        "name": name,
                        "image": image,
                        "probs": probs,
                        "confidence": confidence,
                    }
            if best is None:
                print(f"Tidak ada kandidat top-1 untuk label {label}", file=sys.stderr)
                return 1

            file_name = f"golden_{label}.png"
            best["image"].save(GOLDEN_DIR / file_name)
            cases.append(
                {
                    "id": f"golden_{label}",
                    "label": label,
                    "image": f"ml-contract/golden/images/{file_name}",
                    "source": Path(best["name"]).name,
                    "expected_output": {
                        "probabilities": best["probs"],
                        "top_label": LABELS[int(np.argmax(best["probs"]))],
                        "top_confidence": float(np.max(best["probs"])),
                    },
                    "tolerance": {"max_abs_diff": 0.01},
                }
            )
            print(f"{label}: {best['name']} conf={best['confidence']:.4f}")

    with CASES_PATH.open("w", encoding="utf-8") as handle:
        for case in cases:
            handle.write(json.dumps(case, ensure_ascii=False) + "\n")

    print(f"{len(cases)} golden case ditulis ke {CASES_PATH.relative_to(REPO_ROOT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
