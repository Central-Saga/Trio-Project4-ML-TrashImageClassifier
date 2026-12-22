# EcoScan — Klasifikasi Gambar Sampah Android

EcoScan adalah aplikasi Android native untuk membantu mengenali kategori sampah dari foto. Aplikasi menggunakan model EfficientNetB0 yang dikemas dalam format TensorFlow Lite dan melakukan inferensi langsung pada perangkat.

> **Catatan:** nama repository dan package Android masih menggunakan identitas proyek TrashLens (`Trio-Project4-ML-TrashImageClassifier`, `com.trio.trashlens`), sedangkan antarmuka aplikasi menampilkan nama EcoScan.

## Fitur

- **Beranda:** ringkasan pemindaian, enam kategori sampah, dan tips singkat pemilahan.
- **Scan dengan kamera:** gunakan intent kamera sistem (`TakePicture`) untuk mengambil foto, lalu klasifikasikan.
- **Scan dari galeri:** gunakan Photo Picker Android (`PickVisualMedia`) untuk memilih foto dari perangkat.
- **Indikator loading:** spinner dan pesan status saat gambar sedang diproses.
- **Hasil klasifikasi:** label utama, skor confidence, dan skor alternatif yang tersedia.
- **Riwayat:** melihat hasil pemindaian yang tersimpan secara lokal.
- **Pemrosesan offline:** model berjalan di perangkat; foto tidak dikirim ke server oleh alur klasifikasi aplikasi.
- **Validasi aman:** batas ukuran file dan dimensi diperiksa sebelum decode penuh; input jelek ditolak dengan alasan eksplisit.

## Kategori yang didukung

Model menghasilkan prediksi untuk enam label berikut:

| Label model | Arti |
|---|---|
| `cardboard` | Kardus |
| `glass` | Kaca |
| `metal` | Logam |
| `paper` | Kertas |
| `plastic` | Plastik |
| `trash` | Sampah lainnya / tidak dapat didaur ulang dalam kelas yang tersedia |

Model hanya memiliki enam kelas tersebut. Aplikasi tidak menjamin dapat mengenali semua jenis sampah, objek campuran, atau benda yang tidak termasuk kelas training.

## Model Machine Learning

| Properti | Keterangan |
|---|---|
| Arsitektur | EfficientNetB0 |
| Model runtime Android | TensorFlow Lite (`.tflite`) |
| File model | `ml-contract/model.tflite` → di-sync ke `assets/trashnet_model_final.tflite` saat build |
| Ukuran input | `224 × 224` piksel |
| Format input | RGB, `float32`, rentang nilai piksel `0–255` (model mengandung layer rescaling internal) |
| Output | Skor probabilitas untuk enam kelas (softmax) |
| Validation accuracy tertinggi | `90.19%` |
| Test accuracy | `86.98%` (`334/384` gambar uji) |
| SHA-256 file model | `cf419fd9f21265abcb6b985499bae05865e538288802a25814b47600f62a4c62` |
| Ambang confidence | `0.70` (didefinisikan di `ml-contract/model_manifest.json`) |

### Kontrak model (`ml-contract/`)

Folder `ml-contract/` adalah *single source of truth* untuk model:

```
ml-contract/
├── model.tflite                     # Model TensorFlow Lite
├── labels.txt                       # 6 label (cardboard, glass, metal, paper, plastic, trash)
├── model_manifest.json              # Kontrak lengkap: shape, dtype, valueRange, policy, golden
└── golden/
    ├── cases.jsonl                  # 6 golden case dari foto TrashNet asli (MIT/CC-BY 4.0)
    └── images/
        ├── golden_cardboard.png
        ├── golden_glass.png
        ├── golden_metal.png
        ├── golden_paper.png
        ├── golden_plastic.png
        └── golden_trash.png
```

Semua ambang, normalisasi, dan batas input dibaca dari `model_manifest.json` di runtime; **tidak ada literal angka di kode Kotlin**.

### Dataset dan metode

Kode classifier proyek menyebut model ini sebagai model EfficientNetB0 untuk TrashNet, dan label output-nya terdiri dari enam kelas yang tercantum di atas. Namun, repository Android ini **tidak menyertakan dataset training, notebook/pipeline pelatihan, pembagian train/validation/test, atau konfigurasi hyperparameter**. Karena itu, versi atau mirror dataset yang tepat, jumlah gambar training, augmentasi, optimizer, jumlah epoch, serta detail transfer learning/fine-tuning tidak dapat diverifikasi hanya dari repository ini. Jangan menganggap detail tersebut sebagai fakta tanpa mencocokkannya dengan notebook atau laporan training asli.

Metrik di atas adalah hasil yang tercatat di dokumentasi proyek; artefak training/test yang dibutuhkan untuk mereproduksinya tidak ada di repository Android. Accuracy bukan jaminan prediksi pada foto baru. Periksa hasil secara visual sebelum menggunakan informasi tersebut untuk memilah sampah.

## Prasyarat

- Android Studio yang mendukung Android Gradle Plugin (AGP) 9.1.1 dan Gradle Wrapper 9.3.1.
- Android SDK Platform 36 (API 36) / build-tools 36.1.0 sesuai konfigurasi modul aplikasi.
- Perangkat Android atau emulator dengan minimum API 24 (Android 7.0).
- JDK 17+ (Gradle toolchain dikonfigurasi ke 17; Android Studio biasanya sudah menyertakan JDK yang kompatibel).
- Koneksi internet diperlukan saat pertama kali Gradle mengunduh plugin dan dependency. Setelah model dan aplikasi tersedia di perangkat, klasifikasi gambar tidak memerlukan pengiriman foto ke server.
- Windows: PowerShell; Linux/macOS: Bash.

## Build dan menjalankan aplikasi

### Opsi A — Android Studio

1. Clone repository atau ekstrak arsip proyek.
2. Buka Android Studio, lalu pilih **Open** dan pilih folder `android/` (bukan hanya folder `app/`).
3. Tunggu **Gradle Sync** selesai. Selesaikan unduhan dependency jika diminta.
4. Pilih perangkat Android yang terhubung atau jalankan emulator API 24 ke atas.
5. Pilih konfigurasi `app`, lalu tekan **Run**.
6. Saat pertama kali memakai fitur kamera, izinkan akses kamera.

### Opsi B — PowerShell / Terminal

Dari direktori root repository, jalankan:

```powershell
cd android
.\gradlew.bat :app:assembleDebug
```

Build berhasil jika terminal menampilkan `BUILD SUCCESSFUL`. Untuk memasang aplikasi ke perangkat/emulator yang sedang aktif:

```powershell
.\gradlew.bat :app:installDebug
```

APK debug berada di:
```
android/app/build/outputs/apk/debug/app-debug.apk
```

### Alur penggunaan

1. Buka aplikasi dan lihat **Beranda** (tab pertama).
2. Buka tab **Scan** (tab tengah).
3. Untuk kamera: tekan **Ambil Foto**, izinkan permission jika diminta, arahkan kamera ke satu benda sampah, lalu tekan tombol foto.
4. Tunggu spinner berhenti, lalu baca kategori, confidence, dan alternatif prediksi.
5. Atau tekan **Pilih dari Galeri** dan pilih foto benda sampah yang jelas.
6. Buka tab **Riwayat** (tab kanan) untuk melihat scan yang tersimpan.

## Test

Unit test (Robolectric) dan kontrak audit (70 test, 68 indikator + extras):

```powershell
cd android
.\gradlew.bat :app:testDebugUnitTest
```

Lint & detekt:

```powershell
cd android
.\gradlew.bat ktlintCheck detekt
```

Kedua perintah di atas wajib exit 0 tanpa baseline detekt dan tanpa `!!` di kode produksi.

## Pipeline ML (Python)

Kode training/evaluasi/ekspor berada di folder `ml/`. Keempat entrypoint wajib:

```powershell
# Validasi & split dataset
python ml/prepare.py --source <direktori-dataset> --output ml/artifacts/splits

# Training
python ml/train.py --data ml/artifacts/splits --output ml/artifacts/model

# Evaluasi
python ml/evaluate.py --model ml/artifacts/model/model.keras --split ml/artifacts/splits/test.jsonl

# Ekspor ke TFLite + kontrak
python ml/export.py --model ml/artifacts/model/model.keras --output ml-contract
```

`requirements.txt` memakai pin `==` untuk reproducibility:
```text
numpy==2.2.6
pillow==11.3.0
scikit-learn==1.5.2
tensorflow-cpu==2.17.0
```

Tools tambahan di `ml/tools/`:
- `inspect_model.py` — introspeksi TFLite
- `generate_golden.py` / `generate_golden_from_dataset.py` — buat golden case
- `search_top_labels.py` — cari label teratas

## Struktur repository

```
.
├── README.md
├── LICENSE
├── THIRD_PARTY_NOTICES.md
├── docs/
│   ├── DEMO.md
│   └── screenshots/
│       ├── home.png
│       └── scan-result.png
├── ml-contract/                 # Kontrak model (single source of truth)
│   ├── model.tflite
│   ├── labels.txt
│   ├── model_manifest.json
│   └── golden/
├── ml/                          # Pipeline training/evaluasi/ekspor (Python)
│   ├── prepare.py
│   ├── train.py
│   ├── evaluate.py
│   ├── export.py
│   ├── common.py
│   ├── requirements.txt
│   └── tools/
└── android/                     # Aplikasi Android (Kotlin, Compose, Hilt)
    ├── app/
    │   ├── src/main/
    │   │   ├── java/com/trio/trashlens/
    │   │   │   ├── core/          # AppLogger, DispatcherQualifiers
    │   │   │   ├── data/          # RepositoryImpl, local DataSource
    │   │   │   ├── di/            # Hilt modules
    │   │   │   ├── domain/        # Interface, sealed result, model
    │   │   │   ├── ml/            # Adapter TFLite (inference, preprocessor)
    │   │   │   └── ui/            # Compose screens + ViewModels
    │   │   └── AndroidManifest.xml
    │   ├── build.gradle.kts
    │   └── config/detekt/detekt.yml
    ├── gradle/
    │   ├── libs.versions.toml     # Katalog versi tunggal
    │   └── wrapper/
    └── gradlew.bat
```

## Privasi dan pemrosesan offline

- Izin **CAMERA** digunakan untuk mengambil foto melalui intent sistem (`TakePicture` + `FileProvider`). Tidak ada `CAMERA2` atau `CameraX` di kode aplikasi.
- Izin `ACCESS_NETWORK_STATE` **dihapus**; manifest hanya meminta `CAMERA`.
- Model TFLite dimuat dari `assets/` dan melakukan inferensi secara lokal di perangkat.
- Foto dan informasi riwayat dikelola secara lokal oleh aplikasi (SharedPreferences). Konfigurasi manifest tidak meminta izin internet, dan alur klasifikasi tidak mengunggah foto ke server.
- Build pertama tetap dapat membutuhkan internet untuk mengunduh dependency Gradle.
- Logger (`core/AppLogger`) hanya aktif saat `BuildConfig.DEBUG`; tidak mencatat data sensitif pengguna.

## Backup & Migrasi data

- `android:allowBackup="false"` di manifest.
- `android:fullBackupContent="@xml/backup_rules"` mengecualikan cache file (`scan_history/`) dan hanya menyertakan SharedPreferences riwayat (`trashlens_scan_history.xml`).
- `android:dataExtractionRules="@xml/data_extraction_rules"` menyertakan SharedPreferences riwayat untuk transfer perangkat.

## Lisensi

Proyek ini dilisensikan di bawah **MIT License** — lihat file [`LICENSE`](LICENSE).

> **Audit verified:** Prasyarat, build, test, demo, dan lisensi telah diverifikasi ulang sesuai standar audit #22.

Dataset TrashNet yang dipakai untuk golden case berasal dari mirror HuggingFace `garythung/trashnet` (MIT) dan dataset asli Bobst (CC-BY 4.0). Atribusi tetap disertakan.

Dependensi pihak ketiga tercantum di [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

## Troubleshooting

- **Gradle Sync/build gagal:** pastikan Android Studio menggunakan JDK yang kompatibel (toolchain 17), koneksi internet tersedia untuk unduhan awal, lalu coba `.\gradlew.bat :app:assembleDebug` dari folder `android/`.
- **Kamera tidak aktif:** izinkan permission kamera. Jika sebelumnya ditolak permanen, buka Settings Android → Apps → EcoScan/TrashLens → Permissions → Camera.
- **Model gagal dimuat:** pastikan `model.tflite` ada di `ml-contract/` dan tugas `syncMlContract` berjalan saat build (di-log oleh Gradle).
- **Prediksi salah atau confidence rendah:** gunakan satu objek yang memenuhi frame, pencahayaan yang baik, latar belakang sederhana, lalu coba foto ulang. Confidence adalah skor model, bukan jaminan kebenaran.

## Skenario demo

Lihat [`docs/DEMO.md`](docs/DEMO.md) untuk urutan demo singkat, persiapan benda uji, dan langkah cadangan jika permission kamera atau prediksi tidak sesuai harapan.
