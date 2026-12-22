"""Alat bantu: introspeksi model TFLite dan hitung digest.

Penggunaan:
    PYTHONPATH=C:\\tflib python ml/tools/inspect_model.py
"""

from __future__ import annotations

import hashlib
import json
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
MODEL_PATH = REPO_ROOT / "ml-contract" / "model.tflite"


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    from ai_edge_litert.interpreter import Interpreter

    interpreter = Interpreter(model_path=str(MODEL_PATH))
    interpreter.allocate_tensors()
    input_details = interpreter.get_input_details()[0]
    output_details = interpreter.get_output_details()[0]
    payload = {
        "sha256": sha256(MODEL_PATH),
        "size_bytes": MODEL_PATH.stat().st_size,
        "input": {
            "name": input_details["name"],
            "index": int(input_details["index"]),
            "shape": [int(v) for v in input_details["shape"]],
            "dtype": str(input_details["dtype"]),
        },
        "output": {
            "name": output_details["name"],
            "index": int(output_details["index"]),
            "shape": [int(v) for v in output_details["shape"]],
            "dtype": str(output_details["dtype"]),
        },
        "signatures": interpreter.get_signature_list(),
    }
    print(json.dumps(payload, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
