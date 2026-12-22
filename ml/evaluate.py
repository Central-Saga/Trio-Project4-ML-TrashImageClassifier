"""Evaluasi model TrashNet pada partisi test menggunakan TFLite.

Penggunaan:
    python -m ml.evaluate --model ml-contract/model.tflite --split ml/ml/artifacts/splits/test.jsonl --output ml/artifacts/evaluation

Menghasilkan:
- pred.csv : prediksi per id test (kolom: id,label,pred,score)
"""

from __future__ import annotations

import argparse
import csv
import json
import sys
from pathlib import Path

import numpy as np

try:
    from ai_edge_litert.interpreter import Interpreter
    from PIL import Image
except Exception as exc:  # pragma: no cover
    print(f"Dependensi evaluasi tidak tersedia: {exc}", file=sys.stderr)
    raise SystemExit(1)


def load_entries_jsonl(path: Path) -> list[dict]:
    entries = []
    with path.open("r", encoding="utf-8") as handle:
        for line in handle:
            if line.strip():
                entries.append(json.loads(line))
    return entries


def main() -> int:
    parser = argparse.ArgumentParser(description="Evaluasi model TrashNet")
    parser.add_argument("--model", required=True, type=Path, help="Path model TFLite")
    parser.add_argument("--split", required=True, type=Path, help="Path JSONL split")
    parser.add_argument("--output", type=Path, default=Path("ml/artifacts/evaluation"), help="Direktori output")
    parser.add_argument("--image-size", type=int, default=224, help="Ukuran input model")
    args = parser.parse_args()

    # Load TFLite model
    interpreter = Interpreter(model_path=str(args.model))
    interpreter.allocate_tensors()

    input_details = interpreter.get_input_details()
    output_details = interpreter.get_output_details()
    
    # Load entries
    entries = load_entries_jsonl(args.split)
    if not entries:
        raise SystemExit(f"Tidak ada entry di {args.split}")

    labels = ["cardboard", "glass", "metal", "paper", "plastic", "trash"]

    # Prepare output
    args.output.mkdir(parents=True, exist_ok=True)
    predictions_file = args.output / "pred.csv"

    # Repo root to resolve relative paths in jsonl
    REPO_ROOT = Path(__file__).resolve().parent.parent

    with predictions_file.open("w", encoding="utf-8", newline="") as handle:
        writer = csv.writer(handle)
        writer.writerow(["id", "label", "pred", "score"])
        for entry in entries:
            # Preprocess
            img_path = (REPO_ROOT / "ml" / entry["path"]).resolve()
            if not img_path.exists():
                writer.writerow([Path(entry["path"]).stem, entry["label"], "", ""])
                continue

            # Load and preprocess
            img = Image.open(img_path).convert("RGB").resize((args.image_size, args.image_size))
            # Model has internal Rescaling(1./255), so pass [0,255] float32
            input_data = np.expand_dims(np.array(img, dtype=np.float32), 0)
            
            interpreter.set_tensor(input_details[0]["index"], input_data)
            interpreter.invoke()
            output_data = interpreter.get_tensor(output_details[0]["index"])
            
            pred_idx = int(np.argmax(output_data[0]))
            score = float(np.max(output_data[0]))
            
            writer.writerow([img_path.stem, entry["label"], labels[pred_idx], f"{score:.6f}"])

    print(f"Evaluasi selesai. Prediksi ditulis ke {predictions_file}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())