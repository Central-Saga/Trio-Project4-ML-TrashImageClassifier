"""Membuat golden case representatif untuk tiap label TrashNet.

Mencari input gambar yang memproduksi probabilitas tertinggi untuk tiap label.
Menggunakan noise warna terstruktur (solid + gradient) dengan seed deterministik.

Penggunaan:
    PYTHONPATH=C:\\tflib python ml/tools/generate_golden.py
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

REPO_ROOT = Path(__file__).resolve().parents[2]
MODEL_PATH = REPO_ROOT / "ml-contract" / "model.tflite"
GOLDEN_DIR = REPO_ROOT / "ml-contract" / "golden" / "images"
CASES_PATH = REPO_ROOT / "ml-contract" / "golden" / "cases.jsonl"

LABELS = ["cardboard", "glass", "metal", "paper", "plastic", "trash"]
NUM_CANDIDATES = 2000
SEED = 20261218


def build_procedural_images(num_candidates: int, rng: np.random.Generator) -> dict[int, np.ndarray]:
    """Membangun kamus kandidat -> array RGB 224x224 float32 0-255."""
    candidates: dict[int, np.ndarray] = {}
    for i in range(num_candidates):
        kind = i % 18
        img = np.zeros((224, 224, 3), dtype=np.float32)
        if kind == 0:
            img[:, :] = rng.uniform(100, 200, size=(1, 1, 3))
        elif kind == 1:
            for y in range(224):
                img[y, :] = np.linspace(30, 200, 224)[:, None] + rng.normal(0, 5)
        elif kind == 2:
            cx, cy = 112, 112
            for y in range(224):
                for x in range(224):
                    d = np.sqrt((x - cx) ** 2 + (y - cy) ** 2)
                    img[y, x] = np.clip(255 - d * 1.5 + rng.normal(0, 10), 0, 255)
        elif kind == 3:
            img[:, :] = rng.uniform(0, 255, size=(1, 1, 3))
        elif kind == 4:
            img[:] = rng.uniform(120, 160, size=(1, 1, 3))
            noise = rng.normal(0, 30, size=(224, 224, 3))
            img = np.clip(img + noise, 0, 255)
        elif kind == 5:
            for c in range(3):
                img[:, :, c] = np.linspace(0, 255, 224)
        elif kind == 6:
            for x in range(224):
                img[:, x] = np.clip(
                    np.linspace(50, 200, 224)[:, None] + rng.normal(0, 15, 224)[:, None],
                    0,
                    255,
                )
        elif kind == 7:
            img[:, :] = [139, 69, 19]
        elif kind == 8:
            img[:, :] = [200, 200, 200]
        elif kind == 9:
            img[:, :] = [50, 50, 50]
        elif kind == 10:
            img[:, :] = [255, 255, 255]
        elif kind == 11:
            img[:, :] = [0, 0, 0]
        elif kind == 12:
            for y in range(224):
                img[y, :, 0] = np.clip(np.linspace(80, 180, 224) + rng.normal(0, 20), 0, 255)
                img[y, :, 1] = np.clip(np.linspace(60, 120, 224) + rng.normal(0, 15), 0, 255)
                img[y, :, 2] = np.clip(np.linspace(40, 80, 224) + rng.normal(0, 10), 0, 255)
        elif kind == 13:
            for x in range(224):
                img[:, x] = np.clip(
                    np.linspace(200, 240, 224)[:, None] + rng.normal(0, 5, 224)[:, None],
                    0,
                    255,
                )
        elif kind == 14:
            img[:] = rng.uniform(180, 220, size=(1, 1, 3))
        elif kind == 15:
            img[:] = rng.uniform(30, 80, size=(1, 1, 3))
        elif kind == 16:
            img[:] = [0, 120, 200]
        elif kind == 17:
            img[:] = [200, 120, 0]
        candidates[i] = np.clip(img, 0, 255).astype(np.float32)
    return candidates


def main() -> int:
    from ai_edge_litert.interpreter import Interpreter

    interpreter = Interpreter(model_path=str(MODEL_PATH))
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()[0]
    output_details = interpreter.get_output_details()[0]

    GOLDEN_DIR.mkdir(parents=True, exist_ok=True)
    CASES_PATH.parent.mkdir(parents=True, exist_ok=True)

    rng = np.random.default_rng(SEED)
    candidates = build_procedural_images(NUM_CANDIDATES, rng)

    # Per-label best candidate (max probability for that specific label index)
    best_per_label: dict[int, dict] = {idx: {"idx": -1, "probs": None, "conf": -1.0} for idx in range(len(LABELS))}

    for idx, array in candidates.items():
        interpreter.set_tensor(input_details["index"], array[None, ...])
        interpreter.invoke()
        output = interpreter.get_tensor(output_details["index"])[0]
        probs = output.tolist()
        for label_idx in range(len(LABELS)):
            if probs[label_idx] > best_per_label[label_idx]["conf"]:
                best_per_label[label_idx] = {"idx": idx, "probs": probs.copy(), "conf": probs[label_idx]}

    cases = []
    for label_idx, data in best_per_label.items():
        idx = data["idx"]
        probs = data["probs"]
        array = candidates[idx]
        png = Image.fromarray(array.astype(np.uint8))
        img_path = GOLDEN_DIR / f"golden_{idx:04d}_{LABELS[label_idx]}.png"
        png.save(img_path)
        cases.append(
            {
                "id": f"golden_{idx:04d}",
                "label": LABELS[label_idx],
                "image": f"ml-contract/golden/images/{img_path.name}",
                "expected_output": {
                    "probabilities": probs,
                    "top_label": LABELS[int(np.argmax(probs))],
                    "top_confidence": float(np.max(probs)),
                },
                "tolerance": {"max_abs_diff": 0.01},
            }
        )

    with CASES_PATH.open("w", encoding="utf-8") as handle:
        for case in cases:
            handle.write(json.dumps(case, ensure_ascii=False) + "\n")

    print(f"Ditulis {len(cases)} golden case ke {CASES_PATH.relative_to(REPO_ROOT)}")
    for case in cases:
        print(f"  {case['id']} -> {case['expected_output']['top_label']} ({case['expected_output']['top_confidence']:.4f})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
