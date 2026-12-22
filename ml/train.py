"""Pelatihan model TrashNet.

Penggunaan:
    python ml/train.py --data ml/artifacts/splits --output ml/artifacts/model

Menggunakan EfficientNetB0 dengan fine-tuning dua tahap:
1. Frozen backbone, hanya head baru.
2. Unfreeze tail backbone, learning rate rendah.
"""

from __future__ import annotations

import argparse
import json
import os
import sys
from dataclasses import dataclass
from pathlib import Path

os.environ.setdefault("TF_CPP_MIN_LOG_LEVEL", "2")

try:
    import numpy as np
    import tensorflow as tf
    from tensorflow import keras
    from tensorflow.keras import layers, callbacks, optimizers, metrics
except Exception as exc:  # pragma: no cover - lingkungan tanpa TF
    print(f"TensorFlow tidak tersedia: {exc}", file=sys.stderr)
    raise SystemExit(1)

from common import LABELS, relpath, write_json


@dataclass(frozen=True)
class TrainConfig:
    seed: int = 20261218
    image_size: int = 224
    batch_size: int = 32
    epochs_head: int = 10
    epochs_fine: int = 20
    lr_head: float = 1e-3
    lr_fine: float = 1e-5
    unfreeze_layers: int = 30
    label_smoothing: float = 0.05
    early_stop_patience: int = 5


def load_split(split_dir: Path, split_name: str) -> list[dict]:
    """Membaca split JSONL."""
    path = split_dir / f"{split_name}.jsonl"
    entries = []
    with path.open("r", encoding="utf-8") as handle:
        for line in handle:
            if line.strip():
                entries.append(json.loads(line))
    return entries


def create_dataset(
    entries: list[dict],
    config: TrainConfig,
    training: bool,
    label_to_index: dict[str, int],
) -> tf.data.Dataset:
    """Membangun tf.data.Dataset dari entri split."""
    paths = [str(entry["path"]) for entry in entries]
    labels = [label_to_index[entry["label"]] for entry in entries]

    def load_image(path_str: str, label: int):
        image = tf.io.read_file(path_str)
        image = tf.image.decode_image(image, channels=3, expand_animations=False)
        image = tf.image.resize(image, (config.image_size, config.image_size))
        image = tf.cast(image, tf.float32)
        if training:
            image = tf.image.random_flip_left_right(image)
            image = tf.image.random_brightness(image, 0.1)
            image = tf.image.random_contrast(image, 0.9, 1.1)
        return image, label

    dataset = tf.data.Dataset.from_tensor_slices((paths, labels))
    dataset = dataset.map(load_image, num_parallel_calls=tf.data.AUTOTUNE)
    if training:
        dataset = dataset.shuffle(len(paths), seed=config.seed)
    dataset = dataset.batch(config.batch_size).prefetch(tf.data.AUTOTUNE)
    return dataset


def build_model(config: TrainConfig, num_classes: int) -> keras.Model:
    """Membangun EfficientNetB0 dengan head klasifikasi."""
    base = keras.applications.EfficientNetB0(
        include_top=False,
        weights="imagenet",
        input_shape=(config.image_size, config.image_size, 3),
        pooling="avg",
    )
    base.trainable = False

    inputs = keras.Input(shape=(config.image_size, config.image_size, 3))
    x = layers.Rescaling(1.0 / 255.0)(inputs)  # Normalisasi ke [0,1] di layer
    x = base(x, training=False)
    x = layers.Dropout(0.3)(x)
    outputs = layers.Dense(num_classes, activation="softmax", dtype=tf.float32)(x)
    return keras.Model(inputs, outputs)


def train(config: TrainConfig, split_dir: Path, output_dir: Path) -> dict[str, float]:
    """Menjalankan pelatihan dua tahap."""
    label_to_index = {label: idx for idx, label in enumerate(LABELS)}
    num_classes = len(LABELS)

    train_entries = load_split(split_dir, "train")
    val_entries = load_split(split_dir, "val")

    train_ds = create_dataset(train_entries, config, True, label_to_index)
    val_ds = create_dataset(val_entries, config, False, label_to_index)

    model = build_model(config, num_classes)
    model.compile(
        optimizer=optimizers.Adam(config.lr_head),
        loss=keras.losses.SparseCategoricalCrossentropy(label_smoothing=config.label_smoothing),
        metrics=[metrics.SparseCategoricalAccuracy(name="acc")],
    )

    callbacks_list = [
        callbacks.EarlyStopping(
            monitor="val_loss",
            patience=config.early_stop_patience,
            restore_best_weights=True,
            verbose=1,
        ),
        callbacks.ModelCheckpoint(
            filepath=str(output_dir / "best_head.keras"),
            monitor="val_acc",
            mode="max",
            save_best_only=True,
            verbose=1,
        ),
    ]

    history_head = model.fit(
        train_ds,
        validation_data=val_ds,
        epochs=config.epochs_head,
        callbacks=callbacks_list,
        verbose=1,
    )

    base = model.layers[1]  # EfficientNetB0 layer
    base.trainable = True
    for layer in base.layers[:-config.unfreeze_layers]:
        layer.trainable = False

    model.compile(
        optimizer=optimizers.Adam(config.lr_fine),
        loss=keras.losses.SparseCategoricalCrossentropy(label_smoothing=config.label_smoothing),
        metrics=[metrics.SparseCategoricalAccuracy(name="acc")],
    )

    callbacks_list = [
        callbacks.EarlyStopping(
            monitor="val_loss",
            patience=config.early_stop_patience,
            restore_best_weights=True,
            verbose=1,
        ),
        callbacks.ModelCheckpoint(
            filepath=str(output_dir / "best_fine.keras"),
            monitor="val_acc",
            mode="max",
            save_best_only=True,
            verbose=1,
        ),
    ]

    history_fine = model.fit(
        train_ds,
        validation_data=val_ds,
        epochs=config.epochs_head + config.epochs_fine,
        initial_epoch=config.epochs_head,
        callbacks=callbacks_list,
        verbose=1,
    )

    output_dir.mkdir(parents=True, exist_ok=True)
    model.save(output_dir / "model.keras")

    metrics_summary = {
        "final_train_acc": float(history_fine.history["acc"][-1]),
        "final_val_acc": float(history_fine.history["val_acc"][-1]),
        "final_train_loss": float(history_fine.history["loss"][-1]),
        "final_val_loss": float(history_fine.history["val_loss"][-1]),
        "best_val_acc": max(history_fine.history["val_acc"]),
    }
    return metrics_summary


def main() -> int:
    parser = argparse.ArgumentParser(description="Latih model TrashNet")
    parser.add_argument("--data", required=True, type=Path, help="Direktori split (hasil prepare)")
    parser.add_argument("--output", required=True, type=Path, help="Direktori keluaran model")
    parser.add_argument("--config", type=Path, help="File konfigurasi JSON opsional")
    args = parser.parse_args()

    if args.config and args.config.exists():
        with args.config.open("r", encoding="utf-8") as handle:
            config = TrainConfig(**json.load(handle))
    else:
        config = TrainConfig()

    metrics_summary = train(config, args.data, args.output)
    write_json(args.output / "metrics.json", metrics_summary)
    print("Pelatihan selesai. Metrik:", json.dumps(metrics_summary, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
