# Soil Moisture Monitor

Aplikasi Android native (Java) untuk memantau kelembapan tanah dari ESP8266 melalui
Firebase Realtime Database. Dashboard memakai Material Design 3, arsitektur MVVM,
Repository Pattern, dan custom gauge view.

## Fitur

- Gauge 240° dengan animasi nilai, arc berwarna, tick, dan indikator bergerak.
- Nilai ADC mentah ditampilkan tanpa simbol `%`.
- Status ESP8266, LED Basah, LED Kering, dan waktu pembaruan terakhir.
- Mode operasi Otomatis/Manual dengan penulisan atomik `updateChildren()` ke
  `pengaturan/mode_operasi`. Pemilihan mode tidak mengubah `pengaturan/pompa_manual`
  maupun status ON/OFF pompa.
- Switch izin otomatis dengan tampilan kanan = nyala/Aktif dan kiri = mati/Nonaktif.
  Nilai `pengaturan/relay_aktif` dibaca terbalik: `false` = nyala, `true` = mati.
- Switch pompa manual yang hanya mengirim perintah ke `pengaturan/pompa_manual`;
  status pompa aktual selalu dibaca dari `aktuator/pompa`.
- Penguncian kontrol manual saat `sensor/tanah_banjir` bernilai `true`.
- Listener Firebase real-time dan cache offline.
- Saat perangkat offline, data terakhir tetap ditampilkan dan ditandai sebagai data terakhir.
- Loading, error, offline, dan empty state.
- Tema navy blue, royal blue, putih, abu-abu muda, hijau, dan oranye.

## Cara Menjalankan

1. Buka folder project ini di Android Studio.
2. Pastikan JDK 17 atau 21 dipakai (Android Studio JBR sudah cukup).
3. Sync Gradle.
4. Jalankan konfigurasi `app` pada emulator atau perangkat Android (minSdk 24).

Project memakai `compileSdk 36` dan `targetSdk 36`. Android SDK Platform 36 perlu terpasang.

Repository Maven Central dapat diblokir pada sebagian jaringan. `settings.gradle`
memakai mirror Aliyun sebagai fallback pertama; `mavenCentral()` tetap tersedia.

## Konfigurasi Firebase

Aplikasi **tidak** memakai `google-services.json`. Firebase diinisialisasi secara
programatik di:

`app/src/main/java/com/projek/bsoilapp/data/FirebaseProvider.java`

Nilai konfigurasi ada di `app/build.gradle`:

- `FIREBASE_DATABASE_URL` = `https://projectiotbr-default-rtdb.asia-southeast1.firebasedatabase.app`
- `FIREBASE_PROJECT_ID` = `projectiotbr`
- `FIREBASE_API_KEY` = placeholder Web API key publik

Placeholder API key hanya untuk bootstrap `FirebaseApp`; Realtime Database tidak
memakai Database Secret. Ganti placeholder dengan Web API Key dari Firebase Console
jika project memakai fitur Firebase lain atau aturan yang membutuhkan auth.

Jika ingin memakai `google-services.json`, tambahkan plugin `com.google.gms.google-services`
dan file konfigurasi dari Firebase Console, lalu hapus inisialisasi manual atau biarkan
`FirebaseProvider` memakai app default yang sudah dibuat Google Services.

### Aturan database untuk pengembangan

Aturan berikut membuat node `soil_moisture/device_001` dapat dibaca dan ditulis tanpa
login. Gunakan hanya untuk prototipe/kelas, bukan produksi.

```json
{
  "rules": {
    "soil_moisture": {
      "device_001": {
        ".read": true,
        ".write": true
      }
    }
  }
}
```

Jika aturan menolak penulisan, switch akan kembali ke posisi sebelumnya dan aplikasi
menampilkan pesan kesalahan.

## Struktur Database

```json
{
  "soil_moisture": {
    "device_001": {
      "aktuator": {
        "led_basah": false,
        "led_kering": true,
        "pompa": false
      },
      "pengaturan": {
        "batas_banjir": 800,
        "batas_kering": 50,
        "relay_aktif": true,
        "mode_operasi": "otomatis",
        "pompa_manual": false
      },
      "sensor": {
        "kondisi": "Kering",
        "nilai_sensor": 16,
        "tanah_banjir": false,
        "tanah_basah": false,
        "tanah_kering": true
      },
      "status": {
        "koneksi": "online",
        "pembaruan_terakhir": 1797228792
      }
    }
  }
}
```

Path yang dipakai aplikasi:

- `soil_moisture/device_001/sensor` (`nilai_sensor`, `kondisi`, `tanah_kering`,
  `tanah_basah`, `tanah_banjir`)
- `soil_moisture/device_001/aktuator` (`pompa`, `led_basah`, `led_kering`)
- `soil_moisture/device_001/status` (`koneksi`, `pembaruan_terakhir`)
- `soil_moisture/device_001/pengaturan/relay_aktif`
- `soil_moisture/device_001/pengaturan/mode_operasi` (`otomatis` atau `manual`)
- `soil_moisture/device_001/pengaturan/pompa_manual`

Aplikasi hanya menulis ke tiga field `pengaturan` di atas. Aplikasi tidak pernah
menulis ke `aktuator/pompa` dan tidak mengubah nilai sensor. `pembaruan_terakhir`
boleh berupa epoch detik atau milidetik; repository menormalkannya ke detik.
Empat listener node (`sensor`, `aktuator`, `pengaturan`, `status`) dipakai agar
tidak ada listener ganda, ditambah listener `.info/connected` untuk status koneksi
Firebase.

## Arsitektur MVVM

```text
UI (MainActivity, SoilGaugeView, StatusItemAdapter)
        │ observe LiveData / kirim aksi
        ▼
DashboardViewModel
        │
        ▼
SoilRepository ──────► Firebase Realtime Database
        │
        ▼
Model (DeviceSnapshot, SensorData, ActuatorState,
       DeviceStatus, MonitoringSettings, DashboardUiState)
```

- `model` menyimpan data domain dan UI state.
- `repository` menjadi satu-satunya jalur baca/tulis Firebase.
- `viewmodel` menyimpan snapshot terakhir, status koneksi, status izin otomatis,
  mode operasi, perintah pompa manual, dan status loading tiap penulisan.
- `ui` merender state dan meneruskan aksi pengguna.
- `adapter` merender daftar status perangkat.

## Struktur File

```text
BSoilApp/
├── build.gradle
├── settings.gradle
├── gradle/libs.versions.toml
└── app/
    ├── build.gradle
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/projek/bsoilapp/
        │   ├── data/FirebaseProvider.java
        │   ├── model/ActuatorState.java
        │   ├── model/DashboardUiState.java
        │   ├── model/DeviceSnapshot.java
        │   ├── model/DeviceStatus.java
        │   ├── model/MonitoringSettings.java
        │   ├── model/SensorData.java
        │   ├── model/StatusItem.java
        │   ├── repository/SoilRepository.java
        │   ├── ui/MainActivity.java
        │   ├── ui/adapter/StatusItemAdapter.java
        │   ├── ui/gauge/SoilGaugeView.java
        │   ├── util/Event.java
        │   ├── util/UiFormat.java
        │   └── viewmodel/DashboardViewModel.java
        └── res/
            ├── color/switch_thumb_tint.xml
            ├── color/switch_track_tint.xml
            ├── drawable/ (background, icon, dan launcher assets)
            ├── layout/activity_main.xml
            ├── layout/item_device_status.xml
            ├── values/colors.xml
            ├── values/dimens.xml
            ├── values/strings.xml
            ├── values/themes.xml
            ├── values-sw600dp/dimens.xml
            └── xml/ (backup rules)
```

## Catatan Sensor

`nilai_sensor` adalah nilai ADC mentah ESP8266 (0–1023), bukan persentase. Gauge
memakai skala 0–1023 untuk posisi jarum/indikator, tetapi angka yang ditampilkan
adalah nilai mentah. Label `Basah`/`Kering` diambil dari `sensor/kondisi`.

## Alur Mode Operasi

- **Otomatis**: switch `relay_aktif` menentukan izin sistem otomatis ESP8266. Logika
  sensor (Kering/Basah/Banjir) dijalankan oleh ESP8266. Aplikasi hanya menampilkan
  status aktual `aktuator/pompa`.
- **Manual**: pengguna mengubah switch manual yang menulis `pengaturan/pompa_manual`.
  Switch ON menulis `true`; switch OFF menulis `false` tanpa pembalikan nilai.
  ESP8266 membaca perintah itu dan memperbarui `aktuator/pompa`. Status pompa di
  aplikasi tetap berasal dari `aktuator/pompa`, bukan dari posisi switch.
- **Perpindahan mode**: hanya menulis `mode_operasi` lewat `updateChildren()`.
  `pompa_manual` dan status ON/OFF pompa tidak diubah oleh pemilihan mode.
- **Banjir**: bila sensor melaporkan Banjir, switch manual dinonaktifkan dan perintah
  manual ditolak. ESP8266 tetap menjadi pengaman utama yang mematikan pompa dan
  mengubah `pompa_manual` menjadi `false`.
#   s m a r t g a r d e n a p p  
 