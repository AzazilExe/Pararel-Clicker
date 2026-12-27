# Pararel Clicker

Source Android ARM64 dari 3.26 AppOps 10. Workflow mengompilasi Java dan C, membuat APK, memeriksa tanda tangan dan alignment, lalu mengunggah APK ke GitHub Actions.

## GitHub Actions

1. Ekstrak ZIP. Letakkan isi folder langsung di root repositori. Pastikan `.github/workflows/build.yml`, `build.sh`, dan `AndroidManifest.xml` ikut masuk. Folder .github biasanya tersembunyi.
2. Commit lalu push ke GitHub. Workflow berjalan pada setiap push di semua branch. Jika satu push berisi beberapa commit, APK dibuat dari commit terakhir pada push itu.
3. Buka Actions → Build APK → pilih run → Artifacts → Pararel-Clicker-N. Ekstrak ZIP artifact untuk mendapatkan Pararel-Clicker.apk.

Untuk menjalankan ulang secara manual, pilih Run workflow setelah file workflow ada pada branch utama. Pastikan GitHub Actions diaktifkan untuk repo.

## Tanda tangan

Tanpa secrets, runner membuat kunci uji sementara. APK dengan kunci berbeda tidak bisa dipasang sebagai pembaruan atas instalasi lama. Simpan profil penting sebelum mencopot aplikasi karena data lokal bisa hilang.

Untuk menggunakan kunci tetap pada branch utama, buka Settings → Secrets and variables → Actions → New repository secret. Masukkan tiga nilai berikut hanya di GitHub Secrets. Gunakan keystore dengan satu entri kunci.

- `KEYSTORE_BASE64` berisi keystore dalam Base64 satu baris. Di Linux, gunakan `base64 -w 0 release.jks`.
- `KEYSTORE_PASSWORD` berisi password keystore.
- `KEY_PASSWORD` bersifat opsional bila password kunci sama dengan password keystore.

Untuk memperbarui APK yang telah terpasang, gunakan kunci yang menandatangani APK tersebut. Kunci asli tidak disertakan. Lindungi branch utama dan tinjau perubahan skrip sebelum memberikan akses secrets. Branch lain selalu menggunakan kunci uji.

## Build lokal di Linux x86_64

Siapkan JDK 21, Python 3.12, zip, unzip, Android SDK Platform 35, Build Tools 35.0.0, dan ANDROID_HOME. Jalankan dalam virtual environment Python.

```sh
python3 -m pip install ziglang==0.13.0
bash build.sh
```

Hasil berada di `build/Pararel-Clicker.apk`. JAR Shizuku di deps disertakan bersama lisensinya. Versi aplikasi dapat diubah di AndroidManifest.xml.

## Pengaturan overlay

Hanya ada satu Hold. Geser untuk memindahkan, ketuk untuk mengatur diameter 24–96 dp dengan langkah 2 dp. Diameter awal 64 dp. Tombol − dan + mengatur 0–6 target dengan diameter tetap 48 dp.

Ketuk target bernomor di mode Edit, masukkan Delay dalam milidetik (bilangan bulat minimal 5), lalu tekan Done di keyboard atau Back pada overlay. Setiap target punya jeda sendiri, awalnya 50 ms. Jeda dari pelepasan hingga klik berikutnya diacak ±5 ms dari angka yang dimasukkan. Durasi tekan 45–55 ms dan jeda awal Hold 100 ms.

Gunakan Save dan Load untuk menyimpan atau memulihkan posisi, ukuran Hold dan jeda tiap target. Saat membuka profil lama hanya Hold pertama beserta targetnya yang dimuat. Jika menyimpan ulang ke slot itu, data Hold lain dalam slot akan tergantikan.
