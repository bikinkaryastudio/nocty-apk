# Changelog NOCTY

Semua pembaruan resmi aplikasi **NOCTY** dicatat di sini. Saat nomor `versionName` di `app/build.gradle.kts` dinaikkan dan di-push ke branch `main`, GitHub Actions akan otomatis merilis APK baru beserta catatan rilis versi terkait.

## v1.5.6
[BARU]
- Penampilan detail log error pemutar audio secara langsung (`errorCodeName | Exception: message`) di layar Now Playing untuk memudahkan diagnosis cepat.

[DIPERBAIKI]
- Penanganan keamanan thread (`Main Thread`) pada kontrol pemutar audio `ExoPlayer` / `MediaController` untuk mencegah error `ERROR_CODE_FAILED_RUNTIME_CHECK` (error dari v1.5.3–v1.5.5).
- Bypass sementara `TeeAudioProcessor` dan efek hardware DSP (`Equalizer`, `BassBoost`, `PresetReverb`, `LoudnessEnhancer`) saat memutar stream `OPUS 48 kHz` guna memastikan stabilitas audio (error dari v1.5.3–v1.5.5).
- Penghapusan pembungkus teks statis `"Gagal memutar ("` agar pesan exception asli tidak terpotong di layar (muncul sejak v1.5.5).

## [1.5.5] - 2026-12-17
### Yang Baru
- **Perbaikan Unduhan In-App Updater:** Dukungan redirect GitHub Releases otomatis (`followRedirects`), header `Accept: application/octet-stream`, pembersihan cache `.apk`/`.part` korup otomatis, validasi ukuran aktual terhadap `asset.size` & magic header ZIP `PK\x03\x04`, pemeriksaan `PackageArchiveInfo`, serta pesan error detail bila terjadi kegagalan.
- **Notifikasi Pembaruan Otomatis Real-Time:** Pengecekan pembaruan otomatis saat aplikasi kembali ke foreground (`ON_RESUME`) dan berkala tiap **15 menit** melalui `WorkManager` pada saluran `nocty_updates` (`IMPORTANCE_HIGH`), lengkap dengan deduplikasi `lastNotifiedVersionCode`, lencana merah Pusat Notifikasi In-App, serta deep link `nocty://update-prompt` langsung ke halaman **Penyimpanan & Pembaruan**.
- **Perbaikan Label Tombol Kartu Pembaruan di Pengaturan:** Label tombol aksi pada kartu pembaruan (`Cek Update`, `Update`, `Pasang`, `Batal`) kini tampil utuh dalam satu baris tanpa terpotong.

## [1.5.4] - 2026-12-17
### Yang Baru
- **Perbaikan Pemutar Audio & Rolling Buffer:** Perbaikan pemutar audio yang tertahan di *"Menghubungkan jalur audio..."* dengan timeout tegas 8 detik, rotasi fallback berurutan, *rolling buffer* pra-muat mulus, serta pesan error yang jelas beserta aksi coba ulang.
- **Tampilan Seek Bar Minimalis:** Penghapusan total efek gelombang (*wave*) di seluruh *seek bar* pemutar diperluas (*Now Playing*) dan kartu layar kunci.
- **Kembalinya Pengaturan Dynamic Island:** Penambahan kembali menu pengaturan **Dynamic Island** (toggle overlay, ukuran, posisi vertikal, dan mode kapsul/lirik) di halaman utama Pengaturan.
- **Menu Konteks iOS di Pencarian & Durasi Asli:** Penambahan menu konteks tekan lama ala iOS pada hasil pencarian (*Putar Sekarang*, *Putar Setelah Ini*, *Antrean*, *Favorit*, *Offline*, *Playlist*, *Artis*, dan *Bagikan*) serta perbaikan tampilan durasi lagu asli tanpa angka bawaan `3:25`.
- **Peningkatan In-App Updater:** Dukungan unduhan APK parsial/resumable (`HTTP Range`) agar unduhan dapat dilanjutkan saat jaringan terputus serta verifikasi integritas paket dan **SHA-256**.

## [1.5.3] - 2026-12-17
### Yang Baru
- **Perbaikan Koneksi Google Auth Supabase & Stabilitas Sinkronisasi Real-Time:** Pemisahan penuh antara **Supabase Auth Client** (Google Sign-In / sesi pengguna) dan **Supabase Voice & Twin Client** (query serta langganan real-time `twin_rooms` dan `twin_members`) agar autentikasi dan ruang Twin tetap stabil tanpa tertukar.
- **Lirik Tersinkronisasi Real-Time & Tap-to-Seek:** Pengguliran lirik otomatis ber-FPS tinggi di tampilan pemutar diperluas (*Now Playing*) dengan sorotan baris aktif yang halus, indikator progres baris langsung, penyesuaian *timing offset* cepat, tombol *Ikuti Lirik*, serta ketuk baris lirik untuk langsung melompat ke bagian lagu (*tap-to-seek*).

## [1.5.2] - 2026-12-16
### Yang Baru
- **Redesign Tab Sosial & Animasi DM:** Tata letak *Clean Dark Activity Dashboard* yang lebih lega dan modern serta animasi bubble **DM** berbasis *spring* yang lebih halus.
- **Twin Public Room & Statistik Real-Time:** Ruang publik real-time via Supabase (`twin_rooms` & `twin_members`) lengkap dengan **Sampul Room** (*Orb Social style*) serta dasbor statistik stream lagu terpopuler & grafik puncak pendengar aktif real-time.
- **Floating Expandable Voice Chat Pill:** Kontrol suara mengambang di dalam Twin Public Room yang dapat diperluas, dilengkapi *animated active speaker waveform rings* ber-FPS tinggi melalui Jetpack Compose `Canvas`.
- **Bottom Progressive Blur / Fade:** Efek gradasi kabur progresif di area navigasi bawah dan *Mini Player* agar konten scroll menyatu mulus tanpa potongan garis keras.
- **Peningkatan Material Liquid Glass Dynamic Island:** Penyempurnaan material kaca buram berlapis (*Liquid Glass*) dan kedalaman visual pada **System Dynamic Island Overlay**.

## [1.5.1] - 2026-12-16
### Yang Baru
- **Modal Progres Unduhan In-App (Dark Liquid Glass):** Dialog modal kaca gelap modern saat mengunduh pembaruan dengan bilah progres halus real-time, format ukuran lokal Indonesia (mis. `8,3 dari 62,4 MB`), dan tombol **Batal** yang langsung menghentikan proses serta membersihkan file sementara.
- **Streaming APK Langsung & Pemasangan FileProvider:** Unduhan OkHttp dengan progres akurat sejak paket pertama, sinkronisasi notifikasi status bar, serta peluncuran pemasang APK otomatis via `FileProvider` dengan penanganan izin sumber tidak dikenal.
- **Spotify Unlimited Sync & YouTube Music OAuth:** Sinkronisasi profil/playlist Spotify publik tanpa batas akun dan koneksi YouTube Music melalui Google OAuth (`youtube.readonly`) + YouTube Data API v3.
- **Social & Radio Polish:** Tata letak *Social* tanpa duplikasi tombol DM, empty state bersih berbasis data nyata, filter radio lebih akurat, dan penyesuaian inset *System Dynamic Island*.

## [1.5.0] - 2026-12-12
### Yang Baru
- **In-App Auto-Updater & Pemasangan Langsung:** Cek pembaruan otomatis dari GitHub Releases, pop-up iOS Liquid Glass interaktif, unduhan latar belakang dengan progres real-time (0%–100%), serta pemasangan APK langsung di dalam aplikasi tanpa uninstall versi lama.
- **NOCTY AI Radio DJ (Smart Token Saver):** Penyiar radio pribadi dengan preset suara cerdas, mini podcast pribadi, teks subtitle bersih, dan kartu roast 9:16 yang dapat dibagikan.
- **NOCTY Music Passport:** Pengalaman recap interaktif bergaya buku paspor 3D dengan identitas suara, cap kota musik, dan papan peringkat teman.
- **Sinkronisasi Spotify & YouTube Music 1-Ketuk:** Login aman via Chrome Custom Tabs (OAuth PKCE) dan Android Account Picker tanpa layar hitam WebView.
- **Infinite Mood Radio & Liquid Glass UI:** Antrean *Up Next* tanpa henti sesuai *vibe* lagu, mode StandBy/Ambient Clock, dan kontrol media sistem Media3.
