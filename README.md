# Pararel Clicker

Source Android ARM64 dari 3.26 AppOps 22 (com.pararelclicker). Workflow mengompilasi Java dan C, membuat APK, memeriksa tanda tangan dan alignment, lalu mengunggah APK ke GitHub Actions.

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

## Urutan klik

Setiap kali Hold ditekan, urutan langsung dimulai dari target 1. Target berikutnya ditekan setelah target aktif dilepas dan jeda target tersebut selesai. Setelah target terakhir, urutan kembali ke 1. Melepas Hold menghentikan urutan.

## Pengaturan overlay

Hanya ada satu Hold. Geser untuk memindahkan, ketuk untuk mengatur diameter 24–96 dp dengan langkah 2 dp. Diameter awal 64 dp. Tombol − dan + mengatur jumlah target tanpa batas tetap dari aplikasi. Target baru muncul di tengah layar dengan diameter 48 dp. Jika ditambahkan berturut-turut, target akan bertumpuk sampai digeser.

Di aplikasi, atur Click delay dan Press duration dengan dua input angka bulat minimal 5 ms. Nilai kosong atau di bawah 5 otomatis menjadi 5 ms saat selesai mengedit di aplikasi maupun overlay. Tekan Next lalu Done untuk menyimpan. Click delay bawaan 50 ms dan Press duration bawaan 25 ms. Nilai diacak secara terpisah ±5 ms untuk setiap sentuhan. Delay dihitung sejak sentuhan dilepas.

Di mode Edit, ketuk target bernomor untuk mengisi Delay dan Press dalam milidetik, minimal 5. Repeat menentukan jumlah klik per target per putaran (default dan minimum 1). Delay berlaku setiap kali klik dilepas, termasuk antarulangan. Repeat disimpan dalam profil. Tekan Done pada keyboard atau Back di overlay. Nilai yang sama dengan pengaturan aplikasi kembali mengikuti nilai bawaan. Perubahan berlaku saat Hold berikutnya.

Gunakan Save dan Load untuk menyimpan atau memulihkan posisi, ukuran Hold dan pengaturan waktu khusus tiap target. Saat membuka profil lama hanya Hold pertama beserta targetnya yang dimuat. Jika menyimpan ulang ke slot itu, data Hold lain dalam slot akan tergantikan.
