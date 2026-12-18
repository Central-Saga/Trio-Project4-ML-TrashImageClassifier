# THIRD_PARTY_NOTICES

Repo ini memakai dependensi pihak ketiga berikut. Setiap lisensi mengikuti
lisensi asli masing-masing pemilik.

## Data dan model

| Komponen | Versi / Sumber | Lisensi | Keterangan |
|---|---|---|---|
| TrashNet dataset (mirror HuggingFace `garythung/trashnet`) | commit dataset, 6 kelas | MIT | Sumber foto untuk golden case dan evaluasi model |
| Bobst dataset (TrashNet asli) | 6 kelas | CC-BY 4.0 | Sumber asli dataset TrashNet |
| `ml-contract/model.tflite` | SHA-256 `cf419fd9f21265abcb6b985499bae05865e538288802a25814b47600f62a4c62` | MIT | Model EfficientNetB0 hasil ekspor training TrashNet |
| `ml-contract/golden/images/*.png` | 6 foto asli TrashNet | MIT (mirror) / CC-BY 4.0 (asli) | Golden case, satu foto per label, dipilih dari dataset asli |
| TensorFlow | 2.17.0 | Apache-2.0 | Training, evaluasi, dan ekspor model |
| TensorFlow Lite | 2.17.0 | Apache-2.0 | Runtime inferensi on-device di Android |

## Android dan Kotlin

| Komponen | Lisensi |
|---|---|
| Android Gradle Plugin, AndroidX (Compose, Lifecycle, Navigation, Hilt Navigation) | Apache-2.0 |
| Kotlin, kotlinx.coroutines | Apache-2.0 |
| Dagger Hilt | Apache-2.0 |
| Jetpack Compose | Apache-2.0 |
| Google TFLite runtime (`org.tensorflow:tensorflow-lite`) | Apache-2.0 |
| JUnit 4 | Eclipse Public License 1.0 |
| Robolectric | MIT |
| MockK | Apache-2.0 |
| ktlint | Apache-2.0 |
| detekt | Apache-2.0 |

## Python

| Komponen | Lisensi |
|---|---|
| NumPy | BSD-3-Clause |
| Pillow | MIT-CMU |
| scikit-learn | BSD-3-Clause |
| TensorFlow (CPU) | Apache-2.0 |

## Catatan

- Foto golden case berasal dari dataset TrashNet yang berlisensi MIT pada mirror
  HuggingFace dan CC-BY 4.0 pada dataset asli Bobst. Atribusi tetap disertakan.
- Model `.tflite` Serializable di repo ini berasal dari pipeline training
  TrashNet di folder `ml/`.
- Teks lisensi lengkap tiap dependensi tersedia pada repositori masing-masing.
