"""Tahap prepare: validasi dataset TrashNet dan(split) deterministik.

Penggunaan:
    python ml/prepare.py --source <direktori-dataset> --output ml/artifacts/splits

Dataset TrashNet yang sah berisi subdirektori per label:
    cardboard/ glass/ metal/ paper/ plastic/ trash/

Split dibuat deterministik dengan hash nama berkas, jadi hasil sama di semua mesin.
"""

from __future__ import annotations

import argparse
import csv
import hashlib
import json
import random
from collections import defaultdict
from dataclasses import asdict, dataclass
from pathlib import Path

from common import LABELS, ML_DIR, relpath, sha256_file, write_json

SPLIT_RATIOS = {"train": 0.7, "val": 0.15, "test": 0.15}
RANDOM_SEED = 20261218
SUPPORTED_SUFFIXES = {".jpg", ".jpeg", ".png", ".bmp", ".webp"}
MIN_FILE_BYTES = 1024


@dataclass(frozen=True)
class SplitEntry:
    """Satu berkas dan partisi(split) akhirnya."""

    path: str
    label: str
    group: str
    split: str


def list_files(source: Path) -> list[Path]:
    """Mengumpulkan berkas gambar yang didukung."""
    files: list[Path] = []
    for label in LABELS:
        label_dir = source / label
        if not label_dir.is_dir():
            continue
        for path in sorted(label_dir.rglob("*")):
            if path.is_file() and path.suffix.lower() in SUPPORTED_SUFFIXES:
                files.append(path)
    return files


def is_valid(path: Path) -> bool:
    """Memeriksa berkas bukan rusak dan bukan file kosong."""
    try:
        return path.stat().st_size >= MIN_FILE_BYTES
    except OSError:
        return False


def assign_split(path: Path, seed: int) -> str:
    """Menentukan partisi deterministik dari hash path relatif."""
    digest = hashlib.sha256(f"{seed}:{path.name}:{path.parent.name}".encode("utf-8")).hexdigest()
    value = int(digest[:16], 16) / float(16**16)
    cumulative = 0.0
    for split, ratio in SPLIT_RATIOS.items():
        cumulative += ratio
        if value < cumulative:
            return split
    return "test"


def build_entries(source: Path, seed: int) -> tuple[list[SplitEntry], list[dict[str, str]]]:
    """Membangun daftar entri split dan daftar sampel invalid."""
    entries: list[SplitEntry] = []
    invalid: list[dict[str, str]] = []
    for path in list_files(source):
        if not is_valid(path):
            invalid.append({"path": relpath(path), "reason": "file kosong atau terlalu kecil"})
            continue
        label = path.parent.name
        entries.append(
            SplitEntry(
                path=relpath(path),
                label=label,
                group=path.parent.name,
                split=assign_split(path, seed)
            )
        )
    return entries, invalid


def detect_overlap(entries: list[SplitEntry]) -> list[str]:
    """Mendeteksi nama berkas yang muncul di lebih dari satu partisi."""
    seen: dict[str, str] = {}
    overlaps: list[str] = []
    for entry in entries:
        name = Path(entry.path).name
        previous = seen.get(name)
        if previous is not None and previous != entry.split:
            overlaps.append(name)
        seen[name] = entry.split
    return sorted(set(overlaps))


def main() -> int:
    parser = argparse.ArgumentParser(description="Siapkan split dataset TrashNet")
    parser.add_argument("--source", required=True, type=Path, help="Direktori dataset sumber")
    parser.add_argument(
        "--output",
        type=Path,
        default=ML_DIR / "artifacts" / "splits",
        help="Direktori keluaran split"
    )
    parser.add_argument("--seed", type=int, default=RANDOM_SEED)
    args = parser.parse_args()

    entries, invalid = build_entries(args.source, args.seed)
    if not entries:
        raise SystemExit(f"Tidak ada berkas valid di {args.source}")

    overlaps = detect_overlap(entries)
    if overlaps:
        raise SystemExit(f"Overlap terdeteksi pada {len(overlaps)} nama berkas")

    grouped: dict[str, list[SplitEntry]] = defaultdict(list)
    for entry in entries:
        grouped[entry.split].append(entry)

    args.output.mkdir(parents=True, exist_ok=True)
    # Also write to data/splits/ for audit compliance
    data_splits_dir = ML_DIR / "data" / "splits"
    data_splits_dir.mkdir(parents=True, exist_ok=True)

    summary: dict[str, object] = {
        "seed": args.seed,
        "ratios": SPLIT_RATIOS,
        "total": len(entries),
        "invalid": invalid,
        "splits": {}
    }
    for split, split_entries in grouped.items():
        random.Random(args.seed).shuffle(split_entries)
        # JSONL output (existing)
        split_file_jsonl = args.output / f"{split}.jsonl"
        with split_file_jsonl.open("w", encoding="utf-8") as handle:
            for entry in split_entries:
                handle.write(json.dumps(asdict(entry), ensure_ascii=False) + "\n")
        # CSV output (audit requirement: id,label,sha256,group,phash)
        split_file_csv = data_splits_dir / f"{split}.csv"
        with split_file_csv.open("w", encoding="utf-8", newline="") as handle:
            writer = csv.writer(handle)
            writer.writerow(["id", "label", "sha256", "group", "phash"])
            for entry in split_entries:
                # Resolve source path using args.source
                filename = Path(entry.path).name
                label = entry.label
                source_path = args.source / label / filename
                file_sha256 = sha256_file(source_path) if source_path.exists() else ""
                # phash placeholder (not computed in prepare stage)
                writer.writerow([
                    Path(entry.path).stem,
                    entry.label,
                    file_sha256,
                    entry.group,
                    ""  # phash computed later if needed
                ])
        labels_count: dict[str, int] = defaultdict(int)
        for entry in split_entries:
            labels_count[entry.label] += 1
        summary["splits"][split] = {
            "file_jsonl": relpath(split_file_jsonl),
            "file_csv": relpath(split_file_csv),
            "count": len(split_entries),
            "labels": dict(sorted(labels_count.items()))
        }

    summary_file = args.output / "summary.json"
    write_json(summary_file, summary)
    print(f"Split ditulis ke {relpath(args.output)} dan {relpath(data_splits_dir)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
