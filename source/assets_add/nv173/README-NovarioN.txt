NovarioN — feature and security overview (shipped inside the APK)
==================================================================
NovarioN is an Android music player by Nova (Natanael Simarmata),
based on the open-source Metrolist project (GPL-3.0; see Licences &
credits in the app). Official repository:
https://github.com/NatanaelSimarmata/NovarioN
Official builds are always signed with the same certificate; the app
shows the SHA-256 fingerprint of the installed copy's signing
certificate in Tentang > (long-press version) > Lisensi & kredit >
Asal-usul & tanda tangan, read from Android at runtime. An APK with a
different fingerprint is not Nova's build. This file
documents what the app actually contains, so its capabilities can be
verified from the APK itself: class names, native libraries and assets
named below are present in this package. Nothing here is a marketing
claim; known limits are stated where they exist.

MUSIC SOURCES
- YouTube Music streaming, search, radio, playlists, downloads and
  offline playback (ExoPlayer/Media3 pipeline).
- Per-song audio-quality source chain ("Kualitas audio"): for High,
  a strictly matched JioSaavn AAC 320 stream is tried before the best
  YouTube stream; for Ultra/Lossless, the user's own lossless file
  (local music / WebDAV / SMB) first, then Internet Archive FLAC/WAV,
  then JioSaavn 320, then YouTube. A strict title/artist/duration match
  is required, otherwise it falls back instead of playing a wrong song.
- Spotify-style catalogue browsing uses the Deezer free API for
  metadata/previews and is labelled as such in the app.
- Local music: phone files and user-granted folders (SAF), plus
  user-configured WebDAV and SMB2/3 servers (Musik lokal).
- Synced lyrics from LRCLIB and other lyric providers, with optional
  translation; AI-generated chords (piano/guitar) are labelled in the
  app as AI-made and may be inaccurate.

AUDIO PIPELINE AND NATIVE LIBRARIES
Native libraries ship for all four ABIs (arm64-v8a, armeabi-v7a, x86,
x86_64), stored uncompressed for direct mapping:
- libnvdsd.so   NovarioN's own dedicated DSD decoder (JNI + C):
                uncompressed DSD in .dsf/.dff (1-2 channels) decoded
                natively to PCM 24-bit at 176.4/192 kHz.
- libnvff.so    FFmpeg 7.1.1 (audio-only, LGPL-2.1-or-later) decoding
                formats Android cannot play itself: DST-compressed and
                multichannel DSD (detected by libnvdsd, decoded here),
                APE, WavPack, TTA, WMA, AIFF, ALAC. DSD/DST is decoded
                to PCM (the app labels it "DSD -> PCM, not bit-exact");
                NovarioN does not claim native DSD bitstream output.
- libnvusb.so   NovarioN's own USB Audio Class 1/2 driver (exclusive
                mode, Android mixer bypassed, no root) for USB DACs.
                It is off by default, experimental, and any failure
                falls back to the normal Android audio path.
- libnva3d.so   "Dol by Amura" Audio 3D: Google Resonance Audio with
                SADIE HRTF, OpenAL Soft, Eigen, pffft, fmt.
- libnvlame.so  LAME 3.100 MP3 encoder (MP4 -> MP3 conversion).
- libquickjs.so QuickJS (YouTube signature solver), plus AndroidX
                graphics-path and DataStore counter libraries.
- Bit-perfect USB DAC with Auto / Android 14 / Driver modes and DAC
  format negotiation: the Android 14 path uses the platform
  MIXER_BEHAVIOR_BIT_PERFECT mixer attributes when the DAC/phone offer
  them, the Driver path uses libnvusb above. While a bit-perfect path
  is really engaged, NovarioN's own EQ, sound styles, spatial audio,
  normalisation, crossfade/AutoMix and tempo/pitch are bypassed. If
  the DAC cannot take the stream format, the app labels the result as
  not bit-perfect instead of pretending.
- DSP: equalizer with presets, bass/virtualizer, sound styles,
  tempo/pitch, crossfade and Smart AutoMix, loudness normalisation.

CAST
- Chromecast playback through NovarioN's own Cast sender: TLS control
  channel to the receiver, and a short-lived tokenised HTTP server on
  the phone's LAN address that serves the current song to the receiver
  on the same local network. The server stops with the Cast session.

AI
- AI assistant (Gemini via Firebase AI Logic, protected by Firebase
  App Check / Play Integrity): play songs and collections, volume, EQ,
  tempo/pitch and sound-style control, voice input. No Gemini API key
  is embedded in the APK; requests carry the signed-in user's token.
- Optional on-device vocal removal: SCNet, SCNet-large and Mel-Band
  RoFormer models are NOT inside the APK; they download only on
  request, are SHA-256 checked, run locally with ONNX Runtime, and can
  be deleted again (see assets/nv131/README-AI.txt).

NETWORK SECURITY
- Internet traffic is HTTPS only: the network security config sets
  cleartextTrafficPermitted=false as the base rule, with cleartext
  allowed only for localhost, 127.0.0.1 and *.local names (the
  loopback playlist proxy and LAN discovery). Streams, lyrics, AI,
  account sync and artwork all use HTTPS endpoints.
- The two deliberate cleartext exceptions are local-network only and
  user-initiated: (1) the Cast media server above, reachable only on
  the LAN with a per-session token; (2) a WebDAV server the user
  configured with an http:// address — NovarioN's WebDAV client
  resolves the host and refuses plain HTTP unless every resolved
  address is loopback/private/link-local, so an http:// WebDAV address
  on the public internet is rejected with a "use https" error.
  Credentials are never resent after an https -> http redirect.
- SMB is a user-configured file-sharing protocol (not HTTP); use it
  on a trusted LAN or VPN. WebDAV over HTTPS verifies certificates
  and hostname by default; trusting a self-signed home-NAS
  certificate is an explicit per-server opt-in and is enforced
  LAN-only in code (every resolved address must be private, exactly
  like plain HTTP above), so it cannot be aimed at a public host.
  The Cast control channel likewise trusts the receiver's self-signed
  certificate only after the same private-address check.

ACCOUNTS, SYNC AND BACKUP HYGIENE
- Optional Google-linked NovarioN account syncs library data
  (favourites, playlists, history, streak) over HTTPS; guests keep
  everything on the phone. Manual backup/restore (Cadangkan) is
  user-controlled.
- WebDAV/SMB server passwords are encrypted with AES-256-GCM using a
  non-exportable Android Keystore key; only ciphertext is stored.
- Android cloud backup / device transfer excludes credentials and
  re-downloadable data: Firebase auth tokens, Spotify auth and the
  user's Spotify API key, the ListenBrainz token, local-server
  settings, the settings store that holds the YouTube session cookie,
  the WebView profile, downloads/caches and the optional AI model
  packs. On top of that the manifest sets allowBackup=false, so
  Android cloud backup / device transfer does not copy app data at
  all; the in-app Cadangkan backup is the user-controlled path.
- The manifest declares 19 permissions, each tied to a visible
  feature (playback, microphone for recognition/voice, camera for QR,
  media library, notifications, overlay for Dynamic Island, install
  for in-app updates). The app is not debuggable; legacy storage
  permissions are capped to old Android versions (maxSdk 32/28).

INTERFACE AND UI/UX SETTINGS
- Settings > Appearance > "Display & interface" (Tampilan &
  antarmuka) holds real, persisted interface settings; defaults keep
  the previous look: display density (Compact / Comfortable / Roomy,
  applied on top of Display size through the Compose density),
  card corners (Sharp / Soft / Round), interface animation
  (Full / Reduced / Off, driving the iOS-style motion preference and
  NovarioN sheet animations), glass effect (Full / Soft / Off,
  driving glass blur and lens; Efficient mode still forces glass
  and motion off), touch vibration, clearer text (stronger
  secondary text/dividers) and bigger touch targets (own menu and
  settings rows at least 56dp tall, 64dp when enabled).
- The settings hub, choice sheets and menus use consistent cards,
  spacing and type sizes, with content descriptions on tappable
  rows. Search keeps its black style. Bottom-navigation labels stay
  hidden and the library grid cell stays Small by design (locked
  choices, not duplicated as settings).

PERMISSION RATIONALE (OPTIONAL PERMISSIONS)
The same "Display & interface" page explains these in the app.
Each is optional, is requested only when the user opens the feature
that needs it, and the app keeps working if it is refused; all can
be changed in the phone Settings > Apps > NovarioN > Permissions.
- Camera: only for scanning a QR code (for example a shared list or
  sync code). Scanning takes and uploads no photo.
- Microphone: only for Penelusuran Lagu (recognising a song playing
  around the user), humming/singing search and voice input to the
  AI. Listening starts only on tap and stops on leaving.
- Display over other apps (overlay): only for Dynamic Island and
  the Penelusuran Lagu effect floating above other apps. Without
  it, both stay inside NovarioN.

VIDEO TEMPLATES
- Built-in lyric video templates render the same drawing code in
  preview and MP4 export. "Lirik Multi-UI & Koran Editorial 3D"
  (1:1, exports at 1080x1080) uses 9 scenes for short songs and
  scales up to 40 scenes for long songs (calendar, notes, weather,
  chat, gallery, magazine, ticket, sticky notes and browser scenes
  among others), with scene boundaries snapped to lyric/beat
  points, a moving camera (zoom/pan/tilt) in every scene and the
  lyric inside the UI elements (search box, file names, code,
  newspaper headline).
- Galeri Template holds the user's own templates and templates
  shared by other users. (Template import from external links was
  removed in 1.23 r32.)
- Dynamic Island has four positions (Mengambang, Menempel di atas,
  Menempel di samping, Menyatu di tepi) that share one sizing
  rule: the collapsed pill and the expanded card use the same
  size logic and the same "Ukuran pulau" slider in every position,
  including landscape fullscreen.

HONEST LIMITS
- The USB DAC driver and bit-perfect output depend on the DAC and
  phone; both report honestly when unavailable and fall back safely.
- DSD/DST playback is decoded to PCM, not sent as a native DSD
  bitstream. JioSaavn/Internet Archive matches are best-effort and
  fall back to YouTube when no exact match exists. AI chords and AI
  answers can be wrong and are labelled as AI-generated.

Ringkasan (Bahasa Indonesia): NovarioN adalah pemutar musik Android
berbasis Metrolist (GPL-3.0) dengan streaming YouTube Music, rantai
sumber kualitas audio (file lossless sendiri, Internet Archive,
JioSaavn 320, YouTube), musik lokal WebDAV/SMB, dekoder DSD khusus (libnvdsd) +
FFmpeg untuk DST/APE/WavPack/TTA/WMA/ALAC, bit-perfect USB DAC, driver USB
sendiri (eksperimental, fallback aman), Audio 3D, Cast, lirik sinkron,
asisten AI Gemini dan penghilang vokal AI opsional di perangkat.
Pengaturan > Tampilan > "Tampilan & antarmuka" berisi setingan
antarmuka nyata yang tersimpan (kepadatan, sudut kartu, animasi,
efek kaca, getaran sentuh, teks lebih jelas, target sentuh besar;
default = tampilan sebelumnya), plus penjelasan izin opsional
kamera (pindai QR), mikrofon (Penelusuran Lagu/suara AI) dan
tampil di atas aplikasi lain (Dynamic Island) yang hanya diminta
saat fiturnya dibuka. Trafik internet HTTPS saja; HTTP hanya untuk jaringan lokal (Cast dan
server WebDAV LAN milik pengguna). Kata sandi server terenkripsi
AES-256-GCM dengan kunci Android Keystore, dan token/kredensial
dikecualikan dari backup Android.
