"""Utilitas bersama untuk pipeline ML TrashLens.

Modul ini memuat path repo, daftar label, dan pembaca kontrak model.
"""

from __future__ import annotations

import hashlib
import json
import os
from dataclasses import dataclass
from pathlib import Path
from typing import Any

REPO_ROOT = Path(__file__).resolve().parent.parent
ML_DIR = REPO_ROOT / "ml"
CONTRACT_DIR = REPO_ROOT / "ml-contract"
MANIFEST_PATH = CONTRACT_DIR / "model_manifest.json"
LABELS_PATH = CONTRACT_DIR / "labels.txt"
GOLDEN_PATH = CONTRACT_DIR / "golden" / "cases.jsonl"
GOLDEN_IMAGE_DIR = CONTRACT_DIR / "golden" / "images"
MODEL_PATH = CONTRACT_DIR / "model.tflite"

LABELS: list[str] = [
    "cardboard",
    "glass",
    "metal",
    "paper",
    "plastic",
    "trash",
]

INPUT_SHAPE: list[int] = [1, 224, 224, 3]
INPUT_DTYPE = "float32"
OUTPUT_COUNT = len(LABELS)


@dataclass(frozen=True)
class ModelContract:
    """Kontrak model yang dibaca dari ``ml-contract/model_manifest.json``."""

    raw: dict[str, Any]

    @property
    def asset_name(self) -> str:
        return str(self.raw["model"]["asset_name"])

    @property
    def sha256(self) -> str:
        return str(self.raw["model"]["sha256"])

    @property
    def labels(self) -> list[str]:
        return [str(item) for item in self.raw["labels"]]

    @property
    def input_shape(self) -> list[int]:
        return [int(item) for item in self.raw["input"]["shape"]]

    @property
    def input_dtype(self) -> str:
        return str(self.raw["input"]["dtype"])

    @property
    def value_range(self) -> tuple[float, float]:
        values = self.raw["preprocessing"]["valueRange"]
        return float(values[0]), float(values[1])

    @property
    def confidence_threshold(self) -> float:
        return float(self.raw["policy"]["confidence_threshold"])

    @property
    def max_input_bytes(self) -> int:
        return int(self.raw["policy"]["max_input_bytes"])

    @property
    def max_input_dimension(self) -> int:
        return int(self.raw["policy"]["max_input_dimension"])


def load_contract() -> ModelContract:
    """Membaca kontrak model dari disk."""
    with MANIFEST_PATH.open("r", encoding="utf-8") as handle:
        return ModelContract(json.load(handle))


def sha256_file(path: Path) -> str:
    """Menghitung digest SHA-256 berkas."""
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def read_labels() -> list[str]:
    """Membaca daftar label dari ``ml-contract/labels.txt``."""
    with LABELS_PATH.open("r", encoding="utf-8") as handle:
        return [line.strip() for line in handle if line.strip()]


def write_json(path: Path, payload: Any) -> None:
    """Menulis JSON dengan indentasi stabil."""
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8") as handle:
        json.dump(payload, handle, indent=2, ensure_ascii=False)
        handle.write("\n")


def relpath(path: Path) -> str:
    """Mengubah path menjadi path relatif terhadap root repo."""
    return os.path.relpath(path, REPO_ROOT).replace(os.sep, "/")
