<p align="center">
  <img src="assets/krizscan-icon.png" alt="KrizScan App Icon" width="120" height="120" />
</p>

<h1 align="center">KrizScan</h1>

<p align="center">
  <strong>Local-First, Privacy-Focused Pro Document Scanner for Android</strong>
</p>

<p align="center">
  <a href="https://altkriz.github.io/KrizScan/"><img src="https://img.shields.io/badge/Website-KrizScan%20Pages-00A896?style=flat-square" alt="Website" /></a>
  <a href="https://altkriz.github.io/KrizScan/privacy.html"><img src="https://img.shields.io/badge/Privacy-Policy-0B5ED7?style=flat-square" alt="Privacy Policy" /></a>
  <a href="https://github.com/altkriz/KrizScan/releases"><img src="https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%E2%80%9336)-00A896?style=flat-square" alt="Platform" /></a>
  <a href="https://kotlinlang.org/"><img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square" alt="Kotlin" /></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/UI-Jetpack%20Compose%20(Material%203)-4285F4?style=flat-square" alt="Jetpack Compose" /></a>
  <a href="https://opencv.org/"><img src="https://img.shields.io/badge/Engine-OpenCV%204.13%20%2B%20ML%20Kit-009688?style=flat-square" alt="OpenCV + ML Kit" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="MIT License" /></a>
</p>

<p align="center">
  <a href="https://altkriz.github.io/KrizScan/"><strong>App Website</strong></a> &nbsp;&bull;&nbsp;
  <a href="https://altkriz.github.io/KrizScan/privacy.html"><strong>Privacy Policy</strong></a> &nbsp;&bull;&nbsp;
  <a href="https://github.com/altkriz/KrizScan/releases"><strong>Download Latest APK</strong></a>
</p>

**KrizScan** (`com.kriztech.scan`) turns your Android phone into a fast, office-grade document scanner—**100% on-device with no cloud uploads, no accounts, and no subscriptions**. Capture crisp 300 DPI scans, extract text offline with ML Kit OCR, add handwritten signatures, stamps, or watermarks, compress PDFs under strict portal upload limits (`< 500 KB`), and organize everything locally in folders.

---

## Screenshots

<table>
  <tr>
    <td align="center">
      <img src="assets/screenshots/home.jpg" alt="KrizScan Home Workspace" width="180" /><br />
      <sub><strong>Home Workspace</strong></sub>
    </td>
    <td align="center">
      <img src="assets/screenshots/camera.jpg" alt="KrizScan Smart Camera" width="180" /><br />
      <sub><strong>Smart Camera &amp; Live Lock</strong></sub>
    </td>
    <td align="center">
      <img src="assets/screenshots/files.jpg" alt="KrizScan Files Library" width="180" /><br />
      <sub><strong>Local Files &amp; OCR Search</strong></sub>
    </td>
    <td align="center">
      <img src="assets/screenshots/tools.jpg" alt="KrizScan Tools Hub" width="180" /><br />
      <sub><strong>Offline Tools Hub</strong></sub>
    </td>
    <td align="center">
      <img src="assets/screenshots/settings.jpg" alt="KrizScan Settings" width="180" /><br />
      <sub><strong>Themes &amp; PDF Settings</strong></sub>
    </td>
  </tr>
</table>

---

## Key Features

### Smart Camera & Live Document Detection
- **Real-Time Edge Detection & Auto-Capture** — Powered by CameraX `ImageAnalysis` + OpenCV 4-corner quadrilateral tracking with stability lock and haptic feedback.
- **6 Specialized Capture Modes:**
  - **Docs** — Standard auto-detected office document scan.
  - **Single** — Quick single-page capture.
  - **Batch** — Rapid multi-page scanning with a live page-stack counter.
  - **ID Card** — Guided Front + Back capture automatically composed onto a clean A4 sheet.
  - **Book** — Captures a 2-page open book spread and splits it automatically into 2 crisp pages.
  - **QR & OCR** — Instant on-device QR/barcode decoding and live text extraction via ML Kit.
- **400% Precision Corner Loupe** — Magnified live crosshair loupe while dragging corners, plus edge dragging, aspect-ratio presets, and OpenCV cubic homography perspective correction.

### Pro Document Editor & Simple Edit Mode
- **Realistic Office-Scanner Filters** — Live miniature previews including **Original**, **Magic Color**, **Lighten**, **Clean Text**, **Office B&W**, **Grayscale**, and 20+ presets featuring background flattening, shadow removal, CLAHE local contrast, and crisp ink sharpening.
- **Fine Controls & History** — Brightness/Contrast sliders, Auto-Enhance toggle, **Apply to All Pages**, and full **Undo / Redo** history stack.
- **Sign & Stamp** — Draw and save reusable handwritten signatures locally, or place customizable office stamps (*APPROVED*, *CONFIDENTIAL*, *PAID*, *COPY*, etc.) directly onto pages.
- **Custom Watermarks & Text Overlays** — Add diagonal or positioned text watermarks with custom opacity across single or all pages.
- **On-Device OCR Text Extraction** — Extract, copy, share, and index text completely offline via Google ML Kit so documents become searchable inside KrizScan.
- **Page Management** — Add pages from Camera or Gallery, rotate 90°, reorder pages, or delete individual pages.
- **Simple / Pro Editor Toggle** — Switch effortlessly between a clean streamlined Simple Edit bar and the full Pro toolbar.

### Live PDF Compressor & Size Preview
- **Native JPEG-Stream PDF 1.4 Engine (`/DCTDecode`)** — Produces compact, universally compatible PDFs that are 5×–10× smaller than uncompressed Android PDFs.
- **Live Estimated File Size Preview** — See real KB/MB estimates and savings percentages before exporting.
- **One-Tap Compression Presets:**
  - **Compact (`< 500 KB`)** — Adaptive compressor tuned to keep single and multi-page PDFs under 500 KB for strict web portals and government forms.
  - **Balanced (`200 DPI`)** — Sharp everyday sharing and email attachments.
  - **300 DPI Print** — Maximum clarity for printing and archival storage.
- **Flexible Formats** — Choose **Fit to Image**, **A4**, **US Letter**, or **Legal**, and export as **PDF**, **JPG**, **PDF + JPG**, or **Quick Share PDF**.

### Share-to-KrizScan (Multi-Image & PDF Import)
- **Share from Anywhere** — Select one or multiple images (or PDFs) in **Google Photos, Gallery, WhatsApp, Telegram, Files, Downloads, or Chrome** and share directly to **Edit & PDF in KrizScan**.
- **Modern Image Support** — Handles JPEG, PNG, WebP, HEIC, and EXIF rotation automatically via Android `ImageDecoder` and opens batches directly in **Simple Edit** mode with a quick multi-page switcher.
- **PDF Import & Merge** — Open one or multiple existing PDFs to edit, filter, sign, reorder, compress, or merge into a single PDF.

### Local Workspace, Organization & UX
- **100% Local & Private** — All scans, thumbnails, signatures, and OCR indexes stay on your device—no cloud tab, no login, no document uploads.
- **Folders & Instant Search** — Organize scans into built-in (*Work*, *Personal*, *Receipts*, *ID Cards*, *Tax*) or custom folders, with instant search across filenames, folder tags, and extracted OCR text (plus voice search and sorting).
- **Modern Material 3 Interface** — Clean Light Mode by default with **Light / Dark / System** theme switching in Settings, custom typography (*Plus Jakarta Sans* + *Inter*), and a floating pill bottom navigation bar with a raised center Smart Scan button.
- **Inbox Mode (SAF)** — Optionally mirror every export into a chosen local folder via Storage Access Framework.
- **Accessibility Mode** — Spoken camera cues (TTS), haptic feedback, and hardware volume-key shutter.
- **In-App Updates & Diagnostics** — GitHub Releases update checker plus Firebase Analytics & Crashlytics (strictly non-PII stability telemetry; zero document data ever leaves the device).

---

## Tech Stack

- **Language & UI:** Kotlin 2.0.21, Jetpack Compose, Material Design 3, Edge-to-Edge WindowInsets
- **Camera & Vision:** CameraX 1.4.1, OpenCV 4.13.0 (corner detection, homography warp, CLAHE & shadow cleanup)
- **On-Device ML:** Google ML Kit Text Recognition (`16.0.1`) & Barcode/QR Scanning (`17.3.0`)
- **PDF & Imaging:** Pure-Kotlin PDF 1.4 `/DCTDecode` encoder, Android `PdfRenderer` & `ImageDecoder`
- **Diagnostics:** Firebase BoM (`33.7.0`), Firebase Analytics, Firebase Crashlytics
- **SDK Targets:** `minSdk = 26` (Android 8.0) • `compileSdk = 36` • `targetSdk = 36`

---

## Building Locally

### Prerequisites
- **JDK 17**
- Android SDK Platform **36**
- Your own Firebase config file placed at `app/google-services.json` (excluded from Git via `.gitignore`)

### Debug Build
```bash
./gradlew :app:assembleDebug
```

### Signed Release APK & AAB
```bash
RELEASE_STORE_FILE=path/to/your-release.jks \
RELEASE_KEY_ALIAS=krizscan \
RELEASE_STORE_PASSWORD=your_store_password \
RELEASE_KEY_PASSWORD=your_key_password \
./gradlew :app:assembleRelease :app:bundleRelease
```

Outputs are generated at:
- `app/build/outputs/apk/release/app-release.apk`
- `app/build/outputs/bundle/release/app-release.aab`

---

## Project Architecture

```text
app/src/main/java/com/kriztech/scan/
├── MainActivity.kt          # Entry point, Share/View multi-URI importer, volume-key shutter
├── App.kt                   # Root scaffold, floating pill bottom nav + center Smart Scan dock
├── DocViewModel.kt          # Session state, Undo/Redo stack, Simple/Pro edit mode, folders
├── A11y.kt                  # Accessibility Mode (TTS + haptic feedback)
├── data/
│   ├── AppSettings.kt       # Theme, DPI, filter, PDF & Inbox preferences
│   ├── HistoryStore.kt      # Local document metadata, folder & OCR index store
│   └── PdfOptions.kt        # Page formats (Fit/A4/Letter/Legal) & compression presets
├── scan/
│   ├── Cleanup.kt           # OpenCV quad corner detector + realistic scanner cleanup
│   ├── WarpTarget.kt        # Projective warp target sizing
│   ├── BitmapUtil.kt        # ImageDecoder loader, EXIF rotation, OpenCV cubic homography
│   ├── ImageFilters.kt      # Magic Color, Clean Text, Office B&W & 20+ filter presets
│   ├── AutoEnhance.kt       # Hardware-accelerated auto-levels pass
│   ├── CropGeometry.kt      # Corner/edge drag & right-angle snap geometry
│   ├── DocumentComposer.kt  # Dual-side ID Card A4 composer & Book spread splitter
│   ├── OcrEngine.kt         # On-device ML Kit OCR & QR/Barcode engine
│   ├── SignatureOverlay.kt  # Handwritten signatures, office stamps & local signature vault
│   ├── PdfExporter.kt       # Pure-Kotlin PDF 1.4 /DCTDecode writer & live size estimator
│   ├── PdfImport.kt         # PdfRenderer page extractor
│   ├── Exporter.kt          # Unified PDF/JPG export & Inbox mirror pipeline
│   └── MediaSaver.kt        # Scoped MediaStore & SAF file writer
├── ui/
│   ├── HomeScreen.kt        # Workspace, Quick Tools 4×2 grid, folders & recent docs
│   ├── CameraScreen.kt      # Smart Camera with live edge tracking & 6 capture modes
│   ├── CropOverlay.kt       # Interactive quad cropper with 400% Precision Corner Loupe
│   ├── EditorScreen.kt      # Pro & Simple Document Editor with live filter previews
│   ├── ExportCompressDialog.kt # Live PDF size preview & <500 KB / Balanced / 300 DPI presets
│   ├── SignStampDialog.kt   # Signature pad & custom stamp creator
│   ├── OcrSheet.kt          # Offline OCR extraction & copy/share sheet
│   ├── ReorderDialog.kt     # Multi-page thumbnail reorder, rotate & add dialog
│   ├── DocumentsScreen.kt   # Local Files browser with folder & OCR search
│   ├── ToolsScreen.kt       # Dedicated offline tools hub
│   ├── SettingsScreen.kt    # Theme switcher, defaults, Inbox Mode, Accessibility & About
│   └── UpdateDialog.kt      # GitHub Releases updater dialog
├── update/Updater.kt        # GitHub Releases version check & APK installer
└── util/
    ├── ShareUtil.kt         # Secure FileProvider sharing
    └── FirebaseBridge.kt    # Privacy-safe Firebase Analytics & Crashlytics bridge
```

---

## Repository, Website & Releases

- **App Landing Page:** [altkriz.github.io/KrizScan](https://altkriz.github.io/KrizScan/) (`index.html`)
- **Privacy Policy (Play Store):** [altkriz.github.io/KrizScan/privacy.html](https://altkriz.github.io/KrizScan/privacy.html) (`privacy.html`)
- **Repository:** [github.com/altkriz/KrizScan](https://github.com/altkriz/KrizScan)
- **Developer:** [@altkriz](https://github.com/altkriz)

## Third-Party Libraries & Licenses

- **OpenCV 4.13.0** (Apache 2.0) — Document edge detection, perspective homography, and image cleanup
- **AndroidX CameraX, Jetpack Compose & Material 3** (Apache 2.0)
- **Google ML Kit** (On-device Text Recognition & Barcode Scanning)
- **Firebase Android SDK** (Analytics & Crashlytics)

## License

MIT — see [LICENSE](LICENSE) for details.
