# LuckyPet POS — Brand Guidelines

## Product identity
- Product name: **LuckyPet POS**
- Descriptor: **Pet Care Point of Sale**
- Positioning: an offline-first Android point-of-sale application for pet grooming, pet boarding, retail items, payments, and daily operations.
- Brand personality: friendly, reliable, clear, practical, and professional.

## Visual direction
- Primary blue: `#0878E8` — trust, clarity, and digital operations.
- Deep blue: `#073B8C` — navigation, contrast, and professional surfaces.
- Accent yellow: `#FFC900` — warmth, energy, and important actions.
- White: `#FFFFFF` — readable surfaces and contrast.
- Mascots: friendly golden dog and grey-white cat, paired with a pet-record/paw symbol.

## Supplied artwork usage
1. The square dog-and-cat artwork is the preferred launcher/app icon source.
2. The transparent dog-cat-and-receipt artwork is the preferred wide brand/splash illustration and promotional artwork.
3. Keep the original artwork proportions. Do not stretch, recolor, crop the mascots, or place important details outside the safe area.
4. For Android launcher icons, use an adaptive-icon-safe crop with the faces and paw details centered.
5. For Android 12+ native splash, use a centered square mark on a solid primary-blue background; use the wide artwork on an in-app welcome/splash surface or promotional material.

## Commercial presentation
- Use the product name consistently as **LuckyPet POS** in the app, screenshots, documentation, APK listing, and promotional material.
- Use the descriptor **Pet Care Point of Sale** where a short explanation is needed.
- Describe current functionality accurately. Do not advertise modules as available until their implementation and acceptance tests are complete.
- Keep the offline-first promise explicit: core operational data is stored locally on the device; do not imply cloud sync.

## Current implementation note
The Android project currently has a vector paw fallback for the launcher and Android 12+ splash. The supplied raster artwork is packaged separately in `LuckyPet_POS_Brand_Assets.zip` for adding to Android drawable resources; the repository's binary upload route is not available through the connected GitHub text-file actions in this session.


## Implementasi Android — 17 Desember 2026
- App header dan Dashboard menampilkan simbol dual-pet dan wordmark LuckyPet POS secara eksplisit.
- AndroidX SplashScreen menggunakan latar biru utama dan simbol brand; Android 12+ menampilkan native system splash, versi sebelumnya memakai kompatibilitas AndroidX.
- Launcher memakai adaptive icon dengan latar biru dan mark dual-pet, bukan paw generik.
- Mark vector yang sekarang ada di app adalah solusi branding sementara yang mengikuti palet/pet direction. Artwork raster resmi dari LuckyPet_POS_Brand_Assets.zip belum terpasang; wajib mengganti vector dengan artwork asli yang disediakan pemilik sebelum rilis final.
