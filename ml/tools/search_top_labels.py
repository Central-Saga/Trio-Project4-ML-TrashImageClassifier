"""Pencarian input gambar yang memprediksi tiap label sebagai teratas.

Dipakai untuk membuat golden case per kelas. Random search pada gambar noise
halus + tekstur berwarna.

Penggunaan:
    PYTHONPATH=C:\\tflib python ml/tools/search_top_labels.py
"""

from __future__ import annotations

import sys
from collections import Counter
from pathlib import Path

import numpy as np

REPO_ROOT = Path(__file__).resolve().parents[2]
MODEL_PATH = REPO_ROOT / "ml-contract" / "model.tflite"

LABELS = ["cardboard", "glass", "metal", "paper", "plastic", "trash"]


def smooth_noise(rng: np.random.Generator, size: int = 224, block: int = 8) -> np.ndarray:
    """Membuat noise RGB halus dengan blok acak."""
    small = rng.integers(0, 256, size=(size // block, size // block, 3), dtype=np.uint8)
    ys = np.linspace(0, size // block - 1, size)
    xs = np.linspace(0, size // block - 1, size)
    yi = ys.astype(np.int32)
    xi = xs.astype(np.int32)
    img = np.zeros((size, size, 3), dtype=np.float32)
    for y in range(size):
        row = small[yi[y]]
        for x in range(size):
            img[y, x] = row[xi[x]]
    return img


def main() -> int:
    from ai_edge_litert.interpreter import Interpreter

    interpreter = Interpreter(model_path=str(MODEL_PATH))
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()[0]
    output_details = interpreter.get_output_details()[0]

    rng = np.random.default_rng(20261218)
    counter: Counter[str] = Counter()
    total = int(sys.argv[1]) if len(sys.argv) > 1 else 4000

    for i in range(total):
        if i % 4 == 0:
            img = rng.uniform(0, 255, size=(224, 224, 3)).astype(np.float32)
        elif i % 4 == 1:
            img = smooth_noise(rng, 224, 8)
        elif i % 4 == 2:
            img = smooth_noise(rng, 224, 16)
        else:
            base = rng.uniform(0, 255, size=(1, 1, 3))
            img = np.clip(base + rng.normal(0, 25, size=(224, 224, 3)), 0, 255).astype(np.float32)
        interpreter.set_tensor(input_details["index"], img[None, ...])
        interpreter.invoke()
        probs = interpreter.get_tensor(output_details["index"])[0]
        counter[LABELS[int(np.argmax(probs))]] += 1

    print(dict(counter))
    return 0


if __name__ == "__main__":
    sys.exit(main())
