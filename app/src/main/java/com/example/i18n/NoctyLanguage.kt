package com.example.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class NoctyLanguage(val code: String, val label: String) {
    INDONESIAN("id", "Bahasa Indonesia"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): NoctyLanguage =
            entries.firstOrNull { it.code == code } ?: INDONESIAN
    }
}

@Immutable
interface NoctyStrings {
    val language: NoctyLanguage
    val loginHeadline: String
    val loginSubtitle: String
    val continueWithGoogle: String
    val signInWithEmail: String
    val continueAsGuest: String
    val emailAuthTitleSignIn: String
    val emailAuthTitleSignUp: String
    val emailLabel: String
    val passwordLabel: String
    val displayNameLabel: String
    val submitSignIn: String
    val submitSignUp: String
    val switchToSignUp: String
    val switchToSignIn: String
    val cancel: String
    val save: String
    val close: String
    val back: String
    val navHome: String
    val navExplore: String
    val navLibrary: String
    val navTwin: String
    val navProfile: String
    val navSearchOrb: String
    val exploreTitle: String
    val exploreSubtitle: String
    val followersLabel: String
    val followingLabel: String
    val streakLabel: String
    val cardSongLabel: String
    val greetingMorning: String
    val greetingAfternoon: String
    val greetingEvening: String
    val greetingMidnight: String
    val quickPlayTitle: String
    val picksForYou: String
    val topHitsIndonesia: String
    val globalTop50: String
    val moodFilterTitle: String
    val allMoods: String
    val recentlyPlayed: String
    val loadingCatalog: String
    val retryLoad: String
    val searchPlaceholder: String
    val browseChannels: String
    val recentSearches: String
    val clearHistory: String
    val searchResults: String
    val noSearchResults: String
    val tryAnotherKeyword: String
    val libraryTitle: String
    val filterAll: String
    val filterPlaylists: String
    val filterLiked: String
    val filterLocalAudio: String
    val createPlaylist: String
    val playlistNameHint: String
    val importLocalAudio: String
    val emptyLibraryHint: String
    val addToPlaylist: String
    val nowPlaying: String
    val artworkTab: String
    val vinylTab: String
    val lyricsTab: String
    val syncedLyricsLabel: String
    val searchingLyrics: String
    val noLyricsAvailable: String
    val sleepTimerTitle: String
    val sleepTimerOff: String
    val upNextQueue: String
    val dspControlTitle: String
    val eqPresetLabel: String
    val playbackSpeedLabel: String
    val pitchLockLabel: String
    val audioQualityTitle: String
    val zenFocusTitle: String
    val zenFocusSubtitle: String
    val lyricCardTitle: String
    val shareLyricCard: String
    val lyricWhisperTitle: String
    val lyricWhisperPlaceholder: String
    val artistProfileTitle: String
    val topTracksByArtist: String
    val twinTitle: String
    val twinSubtitle: String
    val twinNicknameLabel: String
    val twinCreateRoom: String
    val twinJoinRoom: String
    val twinRoomCodePlaceholder: String
    val twinPublicToggle: String
    val twinPublicRoomsTitle: String
    val twinNoPublicRooms: String
    val twinServerUrlLabel: String
    val twinLeaveRoom: String
    val twinEndRoom: String
    val twinConnected: String
    val twinLocalSync: String
    val twinQueueTitle: String
    val twinPendingRequests: String
    val twinChatTitle: String
    val twinChatPlaceholder: String
    val twinSendPulse: String
    val twinAddCurrentTrack: String
    val twinSyncNow: String
    val twinApprove: String
    val twinReject: String
    val editProfile: String
    val share: String
    val recap: String
    val slipNocty: String
    val slipNoctyTitle: String
    val profileTabRecent: String
    val profileTabSpace: String
    val spaceEditingMode: String
    val spaceAddSticker: String
    val spaceAddPhoto: String
    val spaceAddQuote: String
    val spaceUpdatedBadge: String
    val nowPlayingStatusPrefix: String
    val minutesListened: String
    val twinFriends: String
    val dailyStreak: String
    val favoriteTracks: String
    val noFavoritesYet: String
    val editProfileTitle: String
    val changePhoto: String
    val usernameLabel: String
    val bioLabel: String
    val moodTagsHint: String
    val settingsTitle: String
    val settingsSectionAccount: String
    val settingsShowNowPlaying: String
    val settingsPublicTwinDefault: String
    val settingsSectionAppearance: String
    val settingsGlassIntensity: String
    val appLanguageLabel: String
    val themeModeLabel: String
    val themeSystem: String
    val themeDark: String
    val themeLight: String
    val settingsSectionAudio: String
    val settingsGapless: String
    val settingsCrossfade: String
    val settingsNormalization: String
    val settingsSectionAndroid: String
    val settingsBackgroundKeepAlive: String
    val settingsDynamicIslandOverlay: String
    val settingsGrantOverlayPermission: String
    val settingsLockScreenWidget: String
    val settingsSectionStorage: String
    val settingsCacheUsed: String
    val settingsClearCache: String
    val settingsCacheCleared: String
    val signOut: String
    val guestModeBadge: String
    val syncedAccountBadge: String
    val recapTitle: String
    val recapSubtitle: String
    val recapTopMood: String
    val recapTopTrack: String
    val recapAuraInsight: String
    val shareProfileText: String
    val authErrorInvalidInput: String
    val bufferingLabel: String
    val resolvingStreamLabel: String
    val settingsCatAccountSub: String
    val settingsCatAppearanceSub: String
    val settingsCatAudioSub: String
    val settingsCatIslandSub: String
    val settingsCatStorageSub: String
    val settingsSectionIslandLock: String
    val settingsSectionStorageUpdates: String
    val settingsDeviceDetectedLabel: String
    val settingsLockScreenPreview: String
    val settingsCheckUpdates: String
    val settingsCheckingUpdates: String
    val settingsUpToDate: String
    val settingsUpdateAvailable: String
    val settingsDownloadUpdate: String
    val profileWeeklyHighlightTitle: String
    val profileListeningTimeLabel: String
    val profileOpenSlipButton: String
    val profileWhispersTitle: String
    val profileAddWhisperAction: String
    val studioTitle: String
    val studioSubtitle: String
    val studioTabDsp: String
    val studioTabAmbient: String
    val studioTabLyricCard: String
    val studioQuickEffects: String
    val studioBassBoostLabel: String
    val studioReverbLabel: String
    val studioAmbientDesc: String
    val studioMuteAll: String
    val settingsActivateAllPermissions: String
    val settingsPermissionsActiveSuffix: String
    val settingsPermissionCenterTitle: String
    val settingsPermissionCenterSubtitle: String
    val settingsPermNotificationTitle: String
    val settingsPermNotificationDesc: String
    val settingsPermAccessibilityTitle: String
    val settingsPermAccessibilityDesc: String
    val settingsPermMediaAudioTitle: String
    val settingsPermMediaAudioDesc: String
    val settingsPermBatteryTitle: String
    val settingsPermBatteryDesc: String
    val settingsPermGrantedBadge: String
    val settingsPermGrantButton: String
    val settingsHapticFeedback: String
    val settingsDataSaver: String
    val settingsProfileBackgroundTitle: String
    val profileBgTrackCover: String
    val profileBgArtistMv: String
    val profileBgUploadPhoto: String
    val profileBgUploadVideo: String
    val profileBgAnimatedGradient: String
    val settingsAccessibilityEnableBtn: String
    val settingsAccessibilityActiveBadge: String
    val settingsIslandModelTitle: String
    val settingsIslandModelCapsule: String
    val settingsIslandModelSpectrum: String
    val settingsIslandModelMinimal: String
    val settingsIslandModelLyrics: String
    val settingsIslandModelNotch: String
    val settingsIslandNotifTitle: String
    val settingsIslandNotif3s: String
    val settingsIslandNotif5s: String
    val settingsIslandNotifStay: String
    val settingsIslandMaterialTitle: String
    val settingsIslandMaterialOled: String
    val settingsIslandMaterialGlass: String
    val settingsIslandCalibrationTitle: String
    val settingsIslandCalibrationReset: String
    val settingsIslandTestNotifBtn: String
    val settingsLockStyleTitle: String
    val settingsLockStyleGlass: String
    val settingsLockStyleFullArt: String
    val settingsShieldTitle: String
    val settingsShieldDesc: String
    val settingsShieldOpenBtn: String
    val settingsAboutTitle: String
    val settingsAboutDesc: String
    val settingsChangelogTitle: String
    val downloadOfflineLabel: String
    val downloadedLabel: String
    val downloadingLabel: String
    val studioTabSlip: String
    val studioTabDepth: String
    val studioTabAura: String
    val studioTabWhisper: String
    val controlPanelTitle: String
    val twinCardMusic: String
    val twinCardLyrics: String
    val twinCardPicture: String
    val pickCutoutSticker: String
    val officialMvTab: String
    val switchMvSource: String
    val mvLoadingLabel: String
    val mvUnavailableLabel: String
    val copyLink: String
    val linkCopiedLabel: String
    val vibeShuffle: String
    val resetOffset: String
    val speedAndPitchLabel: String
    val eqFlatLabel: String
    val eqBassHeavyLabel: String
    val eqTrebleLabel: String
    val eqVocalLabel: String
    val eqSliderBass: String
    val eqSliderVocal: String
    val eqSliderTreble: String
    val continueListening: String
    val streakDaysSuffix: String
    val moodStatusLabel: String
    val moodStatusHint: String
    val livePreviewLabel: String
    val bgSectionTitle: String
    val bgTabSongCover: String
    val bgTabSystemPresets: String
    val bgTabDeviceGallery: String
    val bgSearchCoverHint: String
    val bgSyncCurrentTrackBtn: String
    val bgBlurLabel: String
    val bgBrightnessLabel: String
    val bgMonochromeLabel: String
    val bgColoredLabel: String
    val editProfileSectionIdentity: String
    val editProfileCropCircleHint: String
    val openIslandSettingsLabel: String
    val artworkGlassCardLabel: String
    val artworkFullBleedLabel: String
    val loudnessBoostLabel: String
    val permPromptTitle: String
    val permPromptSubtitle: String
    val permGrantNowButton: String
    val permLaterButton: String
    val permStatusAllowedBadge: String
    val permStatusNeededBadge: String
    val settingsPermOverlayTitle: String
    val settingsPermOverlayDesc: String
    val lockScreenSwipeUnlock: String
}

object IndonesianStrings : NoctyStrings {
    override val language = NoctyLanguage.INDONESIAN
    override val loginHeadline = "Rasakan musik dalam kaca cair."
    override val loginSubtitle = "Katalog musik asli, pemutar latar tanpa henti, Equalizer 5-Band, dan Nocty Twin."
    override val continueWithGoogle = "Lanjutkan dengan Google"
    override val signInWithEmail = "Masuk dengan Email"
    override val continueAsGuest = "Masuk Mode Tamu"
    override val emailAuthTitleSignIn = "Masuk ke NOCTY"
    override val emailAuthTitleSignUp = "Buat Akun NOCTY"
    override val emailLabel = "Alamat Email"
    override val passwordLabel = "Kata Sandi"
    override val displayNameLabel = "Nama Tampilan"
    override val submitSignIn = "Masuk"
    override val submitSignUp = "Daftar"
    override val switchToSignUp = "Belum punya akun? Daftar"
    override val switchToSignIn = "Sudah punya akun? Masuk"
    override val cancel = "Batal"
    override val save = "Simpan"
    override val close = "Tutup"
    override val back = "Kembali"
    override val navHome = "Beranda"
    override val navExplore = "Jelajah"
    override val navLibrary = "Koleksi"
    override val navTwin = "Twin"
    override val navProfile = "Profil"
    override val navSearchOrb = "Cari lagu"
    override val exploreTitle = "Jelajah"
    override val exploreSubtitle = "Temukan tangga lagu, kurasi suasana, dan rilisan terbaru."
    override val followersLabel = "Pengikut"
    override val followingLabel = "Mengikuti"
    override val streakLabel = "Streak"
    override val cardSongLabel = "Lagu"
    override val greetingMorning = "Selamat pagi"
    override val greetingAfternoon = "Selamat siang"
    override val greetingEvening = "Selamat sore"
    override val greetingMidnight = "Selamat malam"
    override val quickPlayTitle = "Putar Cepat"
    override val picksForYou = "Pilihan Buatmu"
    override val topHitsIndonesia = "Top Hits Indonesia"
    override val globalTop50 = "Global Top 50"
    override val moodFilterTitle = "Jelajahi Suasana"
    override val allMoods = "Semua"
    override val recentlyPlayed = "Baru Diputar"
    override val loadingCatalog = "Memuat katalog musik asli..."
    override val retryLoad = "Muat Ulang"
    override val searchPlaceholder = "Cari lagu, artis, atau album..."
    override val browseChannels = "Kanal & Tangga Lagu"
    override val recentSearches = "Pencarian Terakhir"
    override val clearHistory = "Hapus"
    override val searchResults = "Hasil Pencarian"
    override val noSearchResults = "Tidak ada lagu yang cocok"
    override val tryAnotherKeyword = "Coba kata kunci judul lagu atau artis lain."
    override val libraryTitle = "Musik Saya"
    override val filterAll = "Semua"
    override val filterPlaylists = "Playlist"
    override val filterLiked = "Lagu Disukai"
    override val filterLocalAudio = "Audio Lokal"
    override val createPlaylist = "Buat Playlist"
    override val playlistNameHint = "Nama playlist baru..."
    override val importLocalAudio = "Pindai / Tambah Audio Lokal"
    override val emptyLibraryHint = "Belum ada item di kategori ini. Tambahkan lagu favorit atau pilih file audio perangkat."
    override val addToPlaylist = "Tambah ke Playlist"
    override val nowPlaying = "Sedang Diputar"
    override val artworkTab = "Sampul"
    override val vinylTab = "Vinyl"
    override val lyricsTab = "Lirik"
    override val syncedLyricsLabel = "Lirik Tersinkronisasi"
    override val searchingLyrics = "Mencari lirik di LRCLIB..."
    override val noLyricsAvailable = "Lirik belum ditemukan untuk lagu ini."
    override val sleepTimerTitle = "Timer Tidur (Fade-out)"
    override val sleepTimerOff = "Matikan Timer"
    override val upNextQueue = "Antrean Lagu"
    override val dspControlTitle = "Equalizer 5-Band & DSP"
    override val eqPresetLabel = "Preset Audio"
    override val playbackSpeedLabel = "Kecepatan Putar"
    override val pitchLockLabel = "Pitch Lock (Nada Tetap)"
    override val audioQualityTitle = "Kualitas Audio"
    override val zenFocusTitle = "Zen Focus Mode"
    override val zenFocusSubtitle = "Mode fokus minimalis bebas distraksi"
    override val lyricCardTitle = "Lyric Card Generator"
    override val shareLyricCard = "Bagikan Kartu Lirik"
    override val lyricWhisperTitle = "Lyric Whisper"
    override val lyricWhisperPlaceholder = "Tulis bisikan atau catatan rasa pada lirik ini..."
    override val artistProfileTitle = "Profil Artis"
    override val topTracksByArtist = "Lagu Populer"
    override val twinTitle = "Nocty Twin"
    override val twinSubtitle = "Dengar lagu serentak dalam ruang kaca privat bersama teman."
    override val twinNicknameLabel = "Nama Panggilan"
    override val twinCreateRoom = "Buat Ruang Twin"
    override val twinJoinRoom = "Gabung Kode"
    override val twinRoomCodePlaceholder = "Kode NCTY..."
    override val twinPublicToggle = "Tampilkan di daftar ruang publik"
    override val twinPublicRoomsTitle = "Ruang Publik Aktif"
    override val twinNoPublicRooms = "Belum ada ruang publik aktif saat ini."
    override val twinServerUrlLabel = "URL Server Twin (/ws/twin)"
    override val twinLeaveRoom = "Keluar"
    override val twinEndRoom = "Tutup Ruang"
    override val twinConnected = "Terhubung Real-time"
    override val twinLocalSync = "Mode Lokal / Siaga"
    override val twinQueueTitle = "Antrean Bersama"
    override val twinPendingRequests = "Permintaan Lagu"
    override val twinChatTitle = "Obrolan Ruang"
    override val twinChatPlaceholder = "Tulis pesan atau sapa..."
    override val twinSendPulse = "Kirim Heart Pulse"
    override val twinAddCurrentTrack = "Tambah Lagu Ini"
    override val twinSyncNow = "Sinkronkan"
    override val twinApprove = "Terima"
    override val twinReject = "Tolak"
    override val editProfile = "Edit Profil"
    override val share = "Bagikan"
    override val recap = "Weekly Aura"
    override val slipNocty = "Slip Nocty"
    override val slipNoctyTitle = "NOCTY Audio Receipt"
    override val profileTabRecent = "RECENT"
    override val profileTabSpace = "SPACE"
    override val spaceEditingMode = "EDITING MODE"
    override val spaceAddSticker = "Stiker"
    override val spaceAddPhoto = "Foto Space"
    override val spaceAddQuote = "Kutipan"
    override val spaceUpdatedBadge = "space update"
    override val nowPlayingStatusPrefix = "Now Playing on NOCTY"
    override val minutesListened = "Menit Dengar"
    override val twinFriends = "Teman Twin"
    override val dailyStreak = "Streak Harian"
    override val favoriteTracks = "Favorit"
    override val noFavoritesYet = "Ketuk ikon hati di pemutar untuk menyimpan lagu favorit."
    override val editProfileTitle = "Edit Profil"
    override val changePhoto = "Ganti Foto Profil"
    override val usernameLabel = "Username (@handle)"
    override val bioLabel = "Bio Singkat"
    override val moodTagsHint = "Pilih hingga 4 label suasana"
    override val settingsTitle = "Pengaturan NOCTY"
    override val settingsSectionAccount = "Akun & Privasi Sosial"
    override val settingsShowNowPlaying = "Tampilkan status Now Playing ke teman"
    override val settingsPublicTwinDefault = "Ruang Nocty Twin publik secara default"
    override val settingsSectionAppearance = "Tampilan & Bahasa"
    override val settingsGlassIntensity = "Intensitas Kaca & Blur"
    override val appLanguageLabel = "Bahasa Aplikasi"
    override val themeModeLabel = "Tema Tampilan"
    override val themeSystem = "Ikuti Sistem"
    override val themeDark = "Dark Liquid Glass"
    override val themeLight = "Light Mode"
    override val settingsSectionAudio = "Audio & Pemutaran"
    override val settingsGapless = "Gapless Playback"
    override val settingsCrossfade = "Crossfade Transisi"
    override val settingsNormalization = "Volume Normalization"
    override val settingsSectionAndroid = "Integrasi Sistem Android"
    override val settingsBackgroundKeepAlive = "Pemutaran Latar Tanpa Putus (Media3 + WakeLock)"
    override val settingsDynamicIslandOverlay = "Floating Dynamic Island Overlay"
    override val settingsGrantOverlayPermission = "Izin Display Over Other Apps"
    override val settingsLockScreenWidget = "Kontrol Widget Lock Screen"
    override val settingsSectionStorage = "Penyimpanan & Cache"
    override val settingsCacheUsed = "Kapasitas cache terpakai"
    override val settingsClearCache = "Clear Cache"
    override val settingsCacheCleared = "Cache berhasil dibersihkan"
    override val signOut = "Keluar Akun"
    override val guestModeBadge = "Mode Tamu"
    override val syncedAccountBadge = "Tersinkron Supabase"
    override val recapTitle = "Weekly Aura & Recap"
    override val recapSubtitle = "Jejak audio & suasana mendengarmu minggu ini."
    override val recapTopMood = "Aura Dominan"
    override val recapTopTrack = "Lagu Andalan"
    override val recapAuraInsight = "Rotasimu memadukan rilisan populer pilihan dan suasana malam yang tenang."
    override val shareProfileText = "Dengarkan musik bersamaku di NOCTY"
    override val authErrorInvalidInput = "Masukkan email valid dan kata sandi minimal 6 karakter."
    override val bufferingLabel = "Memuat stream audio..."
    override val resolvingStreamLabel = "Menghubungkan jalur audio..."
    override val settingsCatAccountSub = "Profil, status dengar & privasi Twin"
    override val settingsCatAppearanceSub = "Dark Liquid Glass, intensitas blur & bahasa"
    override val settingsCatAudioSub = "Equalizer 5-Band, kualitas Hi-Fi & crossfade"
    override val settingsCatIslandSub = "Deteksi perangkat otomatis, overlay & layar kunci"
    override val settingsCatStorageSub = "Pemindai MediaStore, cache & cek pembaruan"
    override val settingsSectionIslandLock = "Dynamic Island & Layar Kunci"
    override val settingsSectionStorageUpdates = "Penyimpanan & Pembaruan Aplikasi"
    override val settingsDeviceDetectedLabel = "Perangkat Terdeteksi"
    override val settingsLockScreenPreview = "Buka Kartu Pemutar Layar Kunci Kaca"
    override val settingsCheckUpdates = "Cek Pembaruan Aplikasi"
    override val settingsCheckingUpdates = "Memeriksa versi terbaru..."
    override val settingsUpToDate = "NOCTY sudah menggunakan versi terbaru"
    override val settingsUpdateAvailable = "Pembaruan tersedia"
    override val settingsDownloadUpdate = "Unduh Pembaruan"
    override val profileWeeklyHighlightTitle = "Sorotan Mingguan"
    override val profileListeningTimeLabel = "Total waktu dengar minggu ini"
    override val profileOpenSlipButton = "Buka Slip Nocty"
    override val profileWhispersTitle = "Bisikan Lirik & Komentar"
    override val profileAddWhisperAction = "Tulis Bisikan"
    override val studioTitle = "Nocty Studio"
    override val studioSubtitle = "DSP, Ambient Soundscape & Pembuat Kartu Lirik"
    override val studioTabDsp = "Audio & DSP"
    override val studioTabAmbient = "Ambient"
    override val studioTabLyricCard = "Kartu Lirik"
    override val studioQuickEffects = "Efek Cepat Studio"
    override val studioBassBoostLabel = "Bass Boost"
    override val studioReverbLabel = "Ruang Reverb"
    override val studioAmbientDesc = "Campurkan suara latar alami bersamaan dengan musik yang sedang diputar."
    override val studioMuteAll = "Bisukan Semua"
    override val settingsActivateAllPermissions = "Aktifkan Semua Izin"
    override val settingsPermissionsActiveSuffix = "Izin Aktif"
    override val settingsPermissionCenterTitle = "Pusat Izin Sistem"
    override val settingsPermissionCenterSubtitle = "Aktifkan 4 izin inti agar Dynamic Island, musik offline, dan pemutaran latar berjalan mulus."
    override val settingsPermNotificationTitle = "Notifikasi & Media"
    override val settingsPermNotificationDesc = "Menampilkan kontrol pemutar di panel notifikasi & layar kunci."
    override val settingsPermAccessibilityTitle = "Layanan Aksesibilitas (Dynamic Island)"
    override val settingsPermAccessibilityDesc = "Merender kapsul / notch Dynamic Island & morph notifikasi di atas semua aplikasi."
    override val settingsPermMediaAudioTitle = "Akses Audio Lokal (MediaStore)"
    override val settingsPermMediaAudioDesc = "Memindai file MP3, FLAC, M4A, dan WAV offline di penyimpanan HP."
    override val settingsPermBatteryTitle = "Perlindungan Latar Belakang"
    override val settingsPermBatteryDesc = "Mencegah sistem mematikan layanan audio saat layar HP mati."
    override val settingsPermGrantedBadge = "Aktif"
    override val settingsPermGrantButton = "Aktifkan"
    override val settingsHapticFeedback = "Getar Haptic Feedback"
    override val settingsDataSaver = "Mode Hemat Kuota"
    override val settingsProfileBackgroundTitle = "Latar Belakang Profil"
    override val profileBgTrackCover = "Cover Lagu"
    override val profileBgArtistMv = "MV Artis"
    override val profileBgUploadPhoto = "Upload Foto"
    override val profileBgUploadVideo = "Upload Video"
    override val profileBgAnimatedGradient = "Gradiasi Bergerak"
    override val settingsAccessibilityEnableBtn = "Aktifkan Layanan Aksesibilitas"
    override val settingsAccessibilityActiveBadge = "Aksesibilitas Aktif"
    override val settingsIslandModelTitle = "Geometri Dynamic Island"
    override val settingsIslandModelCapsule = "Pil Klasik"
    override val settingsIslandModelSpectrum = "Kapsul Spektrum"
    override val settingsIslandModelMinimal = "Minimalis Compact"
    override val settingsIslandModelLyrics = "Lirik Mini"
    override val settingsIslandModelNotch = "Notch Cekung"
    override val settingsIslandNotifTitle = "Notifikasi & Auto-Revert"
    override val settingsIslandNotif3s = "3 Detik"
    override val settingsIslandNotif5s = "5 Detik"
    override val settingsIslandNotifStay = "Tetap Terlihat"
    override val settingsIslandMaterialTitle = "Material Kaca Island"
    override val settingsIslandMaterialOled = "Hitam OLED"
    override val settingsIslandMaterialGlass = "Liquid Glass Blur"
    override val settingsIslandCalibrationTitle = "Kalibrasi Posisi Kamera (X)"
    override val settingsIslandCalibrationReset = "Reset"
    override val settingsIslandTestNotifBtn = "Uji Morph Notifikasi"
    override val settingsLockStyleTitle = "Gaya Pemutar Layar Kunci"
    override val settingsLockStyleGlass = "Glass Frosted Card"
    override val settingsLockStyleFullArt = "Full-Art Live Notification"
    override val settingsShieldTitle = "Perlindungan Multi-Merek HP"
    override val settingsShieldDesc = "Buka pengaturan baterai & autostart khusus Xiaomi/HyperOS, Oppo/Realme, Vivo, dan Samsung agar audio tidak putus."
    override val settingsShieldOpenBtn = "Buka Pengaturan Baterai HP"
    override val settingsAboutTitle = "Tentang Nocty"
    override val settingsAboutDesc = "NOCTY Audio — Pemutar musik kaca cair iOS 26 untuk Android dengan Media3 ExoPlayer, Equalizer DSP, Ambient Soundscape, Dynamic Island Aksesibilitas, dan Nocty Twin."
    override val settingsChangelogTitle = "Catatan Pembaruan"
    override val downloadOfflineLabel = "Simpan Offline"
    override val downloadedLabel = "Tersimpan"
    override val downloadingLabel = "Mengunduh..."
    override val studioTabSlip = "Slip Nocty"
    override val studioTabDepth = "Depth Collage"
    override val studioTabAura = "Weekly Aura"
    override val studioTabWhisper = "Lyric Whisper"
    override val controlPanelTitle = "Panel Kontrol Audio"
    override val twinCardMusic = "Music"
    override val twinCardLyrics = "Lyrics"
    override val twinCardPicture = "Picture"
    override val pickCutoutSticker = "Stiker Foto Cutout"
    override val officialMvTab = "Official MV"
    override val switchMvSource = "Sumber MV"
    override val mvLoadingLabel = "Memuat Video Musik Resmi..."
    override val mvUnavailableLabel = "Video musik tidak tersedia untuk lagu ini."
    override val copyLink = "Salin Tautan"
    override val linkCopiedLabel = "Tautan lagu disalin"
    override val vibeShuffle = "Vibe Shuffle"
    override val resetOffset = "0.0s"
    override val speedAndPitchLabel = "Kecepatan & Nada"
    override val eqFlatLabel = "Datar"
    override val eqBassHeavyLabel = "Bass Kuat"
    override val eqTrebleLabel = "Treble"
    override val eqVocalLabel = "Vokal"
    override val eqSliderBass = "Bass"
    override val eqSliderVocal = "Vokal"
    override val eqSliderTreble = "Treble"
    override val continueListening = "Lanjutkan"
    override val streakDaysSuffix = "hari berturut-turut"
    override val moodStatusLabel = "Status Mood / Tautan"
    override val moodStatusHint = "Contoh: Lagi muter tengah malam • link.nocty.app"
    override val livePreviewLabel = "Pratinjau Langsung"
    override val bgSectionTitle = "Latar Belakang Profil"
    override val bgTabSongCover = "Cari Sampul Lagu"
    override val bgTabSystemPresets = "Rekomendasi Sistem"
    override val bgTabDeviceGallery = "Galeri Perangkat"
    override val bgSearchCoverHint = "Cari lagu untuk pakai sampul album..."
    override val bgSyncCurrentTrackBtn = "Pakai Sampul Lagu Sedang Diputar"
    override val bgBlurLabel = "Blur Kaca"
    override val bgBrightnessLabel = "Kecerahan / Gelap Latar"
    override val bgMonochromeLabel = "Monokrom Editorial"
    override val bgColoredLabel = "Berwarna"
    override val editProfileSectionIdentity = "Identitas & Suasana"
    override val editProfileCropCircleHint = "Otomatis dipotong melingkar untuk avatar NOCTY"
    override val openIslandSettingsLabel = "Tampilan Notifikasi & Island"
    override val artworkGlassCardLabel = "Kotak Kaca"
    override val artworkFullBleedLabel = "Full Bleed"
    override val loudnessBoostLabel = "Loudness Enhancer"
    override val permPromptTitle = "Aktifkan Izin Penting NOCTY"
    override val permPromptSubtitle = "Beri izin notifikasi media dan baterai tanpa batas sekali ini saja agar audio latar dan layar kunci berjalan mulus tanpa henti."
    override val permGrantNowButton = "Izinkan Sekarang"
    override val permLaterButton = "Nanti Saja"
    override val permStatusAllowedBadge = "Diizinkan"
    override val permStatusNeededBadge = "Perlu Izin"
    override val settingsPermOverlayTitle = "Overlay Dynamic Island Melayang"
    override val settingsPermOverlayDesc = "Menampilkan kapsul Dynamic Island kaca real-time di atas semua aplikasi."
    override val lockScreenSwipeUnlock = "Geser ke atas untuk membuka"
}

object EnglishStrings : NoctyStrings {
    override val language = NoctyLanguage.ENGLISH
    override val loginHeadline = "Hear music in liquid glass."
    override val loginSubtitle = "Real music catalog, gapless background playback, 5-Band EQ, and Nocty Twin."
    override val continueWithGoogle = "Continue with Google"
    override val signInWithEmail = "Sign in with Email"
    override val continueAsGuest = "Enter Guest Mode"
    override val emailAuthTitleSignIn = "Sign in to NOCTY"
    override val emailAuthTitleSignUp = "Create NOCTY Account"
    override val emailLabel = "Email Address"
    override val passwordLabel = "Password"
    override val displayNameLabel = "Display Name"
    override val submitSignIn = "Sign In"
    override val submitSignUp = "Sign Up"
    override val switchToSignUp = "New to NOCTY? Create account"
    override val switchToSignIn = "Already have an account? Sign in"
    override val cancel = "Cancel"
    override val save = "Save"
    override val close = "Close"
    override val back = "Back"
    override val navHome = "Home"
    override val navExplore = "Explore"
    override val navLibrary = "Library"
    override val navTwin = "Twin"
    override val navProfile = "Profile"
    override val navSearchOrb = "Search music"
    override val exploreTitle = "Explore"
    override val exploreSubtitle = "Discover live charts, curated moods, and nocturnal picks."
    override val followersLabel = "Followers"
    override val followingLabel = "Following"
    override val streakLabel = "Streak"
    override val cardSongLabel = "Track"
    override val greetingMorning = "Good morning"
    override val greetingAfternoon = "Good afternoon"
    override val greetingEvening = "Good evening"
    override val greetingMidnight = "Good night"
    override val quickPlayTitle = "Quick Play"
    override val picksForYou = "Picks For You"
    override val topHitsIndonesia = "Top Hits Indonesia"
    override val globalTop50 = "Global Top 50"
    override val moodFilterTitle = "Browse Moods"
    override val allMoods = "All"
    override val recentlyPlayed = "Recently Played"
    override val loadingCatalog = "Loading real music catalog..."
    override val retryLoad = "Reload"
    override val searchPlaceholder = "Search songs, artists, or albums..."
    override val browseChannels = "Channels & Charts"
    override val recentSearches = "Recent Searches"
    override val clearHistory = "Clear"
    override val searchResults = "Search Results"
    override val noSearchResults = "No matching tracks found"
    override val tryAnotherKeyword = "Try searching another song title or artist."
    override val libraryTitle = "My Music"
    override val filterAll = "All"
    override val filterPlaylists = "Playlists"
    override val filterLiked = "Liked Songs"
    override val filterLocalAudio = "Local Audio"
    override val createPlaylist = "New Playlist"
    override val playlistNameHint = "Playlist name..."
    override val importLocalAudio = "Scan / Pick Local Audio"
    override val emptyLibraryHint = "Nothing here yet. Heart tracks or pick local audio files from your device."
    override val addToPlaylist = "Add to Playlist"
    override val nowPlaying = "Now Playing"
    override val artworkTab = "Cover"
    override val vinylTab = "Vinyl"
    override val lyricsTab = "Lyrics"
    override val syncedLyricsLabel = "Synced Lyrics"
    override val searchingLyrics = "Fetching lyrics from LRCLIB..."
    override val noLyricsAvailable = "No lyrics found for this track yet."
    override val sleepTimerTitle = "Sleep Timer (Fade-out)"
    override val sleepTimerOff = "Turn Off"
    override val upNextQueue = "Up Next"
    override val dspControlTitle = "5-Band Equalizer & DSP"
    override val eqPresetLabel = "Audio Preset"
    override val playbackSpeedLabel = "Playback Speed"
    override val pitchLockLabel = "Pitch Lock"
    override val audioQualityTitle = "Audio Quality"
    override val zenFocusTitle = "Zen Focus Mode"
    override val zenFocusSubtitle = "Distraction-free minimalist listening canvas"
    override val lyricCardTitle = "Lyric Card Generator"
    override val shareLyricCard = "Share Lyric Card"
    override val lyricWhisperTitle = "Lyric Whisper"
    override val lyricWhisperPlaceholder = "Leave a quiet thought on this lyric..."
    override val artistProfileTitle = "Artist Profile"
    override val topTracksByArtist = "Top Tracks"
    override val twinTitle = "Nocty Twin"
    override val twinSubtitle = "Listen in real-time sync inside a frosted glass room."
    override val twinNicknameLabel = "Nickname"
    override val twinCreateRoom = "Create Twin Room"
    override val twinJoinRoom = "Join Code"
    override val twinRoomCodePlaceholder = "NCTY code..."
    override val twinPublicToggle = "List in public room directory"
    override val twinPublicRoomsTitle = "Active Public Rooms"
    override val twinNoPublicRooms = "No active public rooms right now."
    override val twinServerUrlLabel = "Twin Server URL (/ws/twin)"
    override val twinLeaveRoom = "Leave"
    override val twinEndRoom = "End Room"
    override val twinConnected = "Live Synced"
    override val twinLocalSync = "Local / Standby"
    override val twinQueueTitle = "Shared Queue"
    override val twinPendingRequests = "Track Requests"
    override val twinChatTitle = "Room Chat"
    override val twinChatPlaceholder = "Say something..."
    override val twinSendPulse = "Send Heart Pulse"
    override val twinAddCurrentTrack = "Queue Current"
    override val twinSyncNow = "Sync Playback"
    override val twinApprove = "Approve"
    override val twinReject = "Reject"
    override val editProfile = "Edit Profile"
    override val share = "Share"
    override val recap = "Weekly Aura"
    override val slipNocty = "Slip Nocty"
    override val slipNoctyTitle = "NOCTY Audio Receipt"
    override val profileTabRecent = "RECENT"
    override val profileTabSpace = "SPACE"
    override val spaceEditingMode = "EDITING MODE"
    override val spaceAddSticker = "Sticker"
    override val spaceAddPhoto = "Photo"
    override val spaceAddQuote = "Quote"
    override val spaceUpdatedBadge = "space update"
    override val nowPlayingStatusPrefix = "Now Playing on NOCTY"
    override val minutesListened = "Minutes"
    override val twinFriends = "Twin Friends"
    override val dailyStreak = "Day Streak"
    override val favoriteTracks = "favorites"
    override val noFavoritesYet = "Tap the heart button in the player to save favorites."
    override val editProfileTitle = "Edit Profile"
    override val changePhoto = "Change Photo"
    override val usernameLabel = "Username (@handle)"
    override val bioLabel = "Short Bio"
    override val moodTagsHint = "Select up to 4 mood tags"
    override val settingsTitle = "NOCTY Settings"
    override val settingsSectionAccount = "Account & Social Privacy"
    override val settingsShowNowPlaying = "Show Now Playing status to friends"
    override val settingsPublicTwinDefault = "Public Nocty Twin room by default"
    override val settingsSectionAppearance = "Appearance & Language"
    override val settingsGlassIntensity = "Liquid Glass & Blur Intensity"
    override val appLanguageLabel = "App Language"
    override val themeModeLabel = "Theme Mode"
    override val themeSystem = "Follow System"
    override val themeDark = "Dark Liquid Glass"
    override val themeLight = "Light Mode"
    override val settingsSectionAudio = "Audio & Playback"
    override val settingsGapless = "Gapless Playback"
    override val settingsCrossfade = "Crossfade Transition"
    override val settingsNormalization = "Volume Normalization"
    override val settingsSectionAndroid = "Android System Integration"
    override val settingsBackgroundKeepAlive = "Uninterrupted Background Playback (Media3 + WakeLock)"
    override val settingsDynamicIslandOverlay = "Floating Dynamic Island Overlay"
    override val settingsGrantOverlayPermission = "Display Over Other Apps Permission"
    override val settingsLockScreenWidget = "Lock Screen Controls"
    override val settingsSectionStorage = "Storage & Cache"
    override val settingsCacheUsed = "Cache storage used"
    override val settingsClearCache = "Clear Cache"
    override val settingsCacheCleared = "Cache cleared"
    override val signOut = "Sign Out"
    override val guestModeBadge = "Guest Mode"
    override val syncedAccountBadge = "Supabase Synced"
    override val recapTitle = "Weekly Aura & Recap"
    override val recapSubtitle = "Your nocturnal listening footprint this week."
    override val recapTopMood = "Dominant Aura"
    override val recapTopTrack = "Top Track"
    override val recapAuraInsight = "Your rotation blends trending chart hits with late-night sonic calm."
    override val shareProfileText = "Listen together with me on NOCTY"
    override val authErrorInvalidInput = "Enter a valid email and at least 6 characters for password."
    override val bufferingLabel = "Buffering audio stream..."
    override val resolvingStreamLabel = "Connecting audio stream..."
    override val settingsCatAccountSub = "Profile, listening status & Twin privacy"
    override val settingsCatAppearanceSub = "Liquid Glass theme, blur intensity & language"
    override val settingsCatAudioSub = "5-Band Equalizer, Hi-Fi quality & crossfade"
    override val settingsCatIslandSub = "Auto device detection, overlay & lock screen"
    override val settingsCatStorageSub = "MediaStore scanner, cache & app updates"
    override val settingsSectionIslandLock = "Dynamic Island & Lock Screen"
    override val settingsSectionStorageUpdates = "Storage & App Updates"
    override val settingsDeviceDetectedLabel = "Detected Device"
    override val settingsLockScreenPreview = "Open Glass Lock Screen Player Card"
    override val settingsCheckUpdates = "Check for App Updates"
    override val settingsCheckingUpdates = "Checking latest release..."
    override val settingsUpToDate = "NOCTY is already up to date"
    override val settingsUpdateAvailable = "Update available"
    override val settingsDownloadUpdate = "Download Update"
    override val profileWeeklyHighlightTitle = "Weekly Highlight"
    override val profileListeningTimeLabel = "Listening time this week"
    override val profileOpenSlipButton = "Open Slip Nocty"
    override val profileWhispersTitle = "Lyric Whispers & Notes"
    override val profileAddWhisperAction = "Add Whisper"
    override val studioTitle = "Nocty Studio"
    override val studioSubtitle = "DSP Engine, Ambient Soundscape & Lyric Card Maker"
    override val studioTabDsp = "Audio & DSP"
    override val studioTabAmbient = "Ambient"
    override val studioTabLyricCard = "Lyric Card"
    override val studioQuickEffects = "Quick Studio Modes"
    override val studioBassBoostLabel = "Bass Boost"
    override val studioReverbLabel = "Spatial Reverb"
    override val studioAmbientDesc = "Blend procedural nocturnal soundscapes concurrently alongside your music."
    override val studioMuteAll = "Mute All"
    override val settingsActivateAllPermissions = "Enable All Permissions"
    override val settingsPermissionsActiveSuffix = "Permissions Active"
    override val settingsPermissionCenterTitle = "System Permission Center"
    override val settingsPermissionCenterSubtitle = "Grant all 4 core permissions for Dynamic Island overlays, offline scanning, and uninterrupted background audio."
    override val settingsPermNotificationTitle = "Notifications & Media"
    override val settingsPermNotificationDesc = "Shows playback notification & lock screen media transport."
    override val settingsPermAccessibilityTitle = "Accessibility Service (Dynamic Island)"
    override val settingsPermAccessibilityDesc = "Draws Dynamic Island capsule/notch & notification morphing across apps."
    override val settingsPermMediaAudioTitle = "Local Audio Access (MediaStore)"
    override val settingsPermMediaAudioDesc = "Scans offline MP3, FLAC, M4A, and WAV files on your device."
    override val settingsPermBatteryTitle = "Background Battery Protection"
    override val settingsPermBatteryDesc = "Keeps Media3 audio alive without aggressive OEM background killing."
    override val settingsPermGrantedBadge = "Active"
    override val settingsPermGrantButton = "Enable"
    override val settingsHapticFeedback = "Haptic Feedback"
    override val settingsDataSaver = "Data Saver Mode"
    override val settingsProfileBackgroundTitle = "Profile Background"
    override val profileBgTrackCover = "Track Cover"
    override val profileBgArtistMv = "Artist MV"
    override val profileBgUploadPhoto = "Upload Photo"
    override val profileBgUploadVideo = "Upload Video"
    override val profileBgAnimatedGradient = "Animated Gradient"
    override val settingsAccessibilityEnableBtn = "Enable Accessibility Service"
    override val settingsAccessibilityActiveBadge = "Accessibility Active"
    override val settingsIslandModelTitle = "Dynamic Island Geometry"
    override val settingsIslandModelCapsule = "Classic Pill"
    override val settingsIslandModelNotch = "Concave Notch"
    override val settingsIslandMaterialTitle = "Island Surface Material"
    override val settingsIslandMaterialOled = "OLED Black"
    override val settingsIslandMaterialGlass = "Liquid Glass Blur"
    override val settingsIslandCalibrationTitle = "Camera Position Calibration (X)"
    override val settingsIslandCalibrationReset = "Reset"
    override val settingsIslandTestNotifBtn = "Test Notification Morph"
    override val settingsLockStyleTitle = "Lock Screen Player Style"
    override val settingsLockStyleGlass = "Glass Frosted Card"
    override val settingsLockStyleFullArt = "Full-Art Live Notification"
    override val settingsShieldTitle = "Multi-Brand Battery Shield"
    override val settingsShieldDesc = "Open OEM battery & autostart controls for Xiaomi/HyperOS, Oppo/Realme, Vivo, or Samsung to prevent playback interruption."
    override val settingsShieldOpenBtn = "Open OEM Battery Settings"
    override val settingsAboutTitle = "About Nocty"
    override val settingsAboutDesc = "NOCTY Audio — iOS 26 Liquid Glass native Android music player with Media3 ExoPlayer, 5-Band DSP, Ambient Mixer, Accessibility Dynamic Island, and Nocty Twin."
    override val settingsChangelogTitle = "Release Changelog"
    override val downloadOfflineLabel = "Save Offline"
    override val downloadedLabel = "Offline Ready"
    override val downloadingLabel = "Caching..."
    override val studioTabSlip = "Slip Nocty"
    override val studioTabDepth = "Depth Collage"
    override val studioTabAura = "Weekly Aura"
    override val studioTabWhisper = "Lyric Whisper"
    override val controlPanelTitle = "Audio Control Panel"
    override val twinCardMusic = "Music"
    override val twinCardLyrics = "Lyrics"
    override val twinCardPicture = "Picture"
    override val pickCutoutSticker = "Photo Cutout Sticker"
    override val officialMvTab = "Official MV"
    override val switchMvSource = "MV Source"
    override val mvLoadingLabel = "Loading Official Music Video..."
    override val mvUnavailableLabel = "No music video stream found for this track."
    override val copyLink = "Copy Link"
    override val linkCopiedLabel = "Track link copied"
    override val vibeShuffle = "Vibe Shuffle"
    override val resetOffset = "0.0s"
    override val speedAndPitchLabel = "Speed & Pitch"
    override val eqFlatLabel = "Flat"
    override val eqBassHeavyLabel = "Heavy Bass"
    override val eqTrebleLabel = "Treble"
    override val eqVocalLabel = "Vocal"
    override val eqSliderBass = "Bass"
    override val eqSliderVocal = "Vocal"
    override val eqSliderTreble = "Treble"
    override val continueListening = "Continue"
    override val streakDaysSuffix = "days in a row"
    override val moodStatusLabel = "Mood Status / Link"
    override val moodStatusHint = "e.g. Late night listening • link.nocty.app"
    override val livePreviewLabel = "Live Preview"
    override val bgSectionTitle = "Profile Background"
    override val bgTabSongCover = "Search Song Cover"
    override val bgTabSystemPresets = "System Presets"
    override val bgTabDeviceGallery = "Device Gallery"
    override val bgSearchCoverHint = "Search tracks to use album artwork..."
    override val bgSyncCurrentTrackBtn = "Sync With Current Track Cover"
    override val bgBlurLabel = "Glass Blur"
    override val bgBrightnessLabel = "Background Dim / Brightness"
    override val bgMonochromeLabel = "Editorial Monochrome"
    override val bgColoredLabel = "Full Color"
    override val editProfileSectionIdentity = "Identity & Mood"
    override val editProfileCropCircleHint = "Automatically circular-cropped for NOCTY avatar"
    override val openIslandSettingsLabel = "Notification & Island Style"
    override val artworkGlassCardLabel = "Glass Card"
    override val artworkFullBleedLabel = "Full Bleed"
    override val loudnessBoostLabel = "Loudness Enhancer"
    override val permPromptTitle = "Enable Essential NOCTY Permissions"
    override val permPromptSubtitle = "Allow media notifications and unrestricted battery once so background playback and lock screen controls never stop."
    override val permGrantNowButton = "Allow Now"
    override val permLaterButton = "Not Now"
    override val permStatusAllowedBadge = "Allowed"
    override val permStatusNeededBadge = "Needs Permission"
    override val settingsPermOverlayTitle = "Floating Dynamic Island Overlay"
    override val settingsPermOverlayDesc = "Shows real-time glass Dynamic Island capsule over other apps."
    override val lockScreenSwipeUnlock = "Swipe up to unlock"
    override val settingsIslandModelSpectrum = "Spectrum Capsule"
    override val settingsIslandModelMinimal = "Minimal Compact"
    override val settingsIslandModelLyrics = "Mini Lyrics"
    override val settingsIslandNotifTitle = "Notifications & Auto-Revert"
    override val settingsIslandNotif3s = "3 Seconds"
    override val settingsIslandNotif5s = "5 Seconds"
    override val settingsIslandNotifStay = "Stay Visible"
}

fun stringsFor(language: NoctyLanguage): NoctyStrings =
    when (language) {
        NoctyLanguage.INDONESIAN -> IndonesianStrings
        NoctyLanguage.ENGLISH -> EnglishStrings
    }

val LocalNoctyStrings = staticCompositionLocalOf<NoctyStrings> { IndonesianStrings }
