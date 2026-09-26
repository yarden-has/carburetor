# Carburetor Brand & Visual Identity Guide

## 1. Brand Philosophy & Metaphor

**Carburetor** is a contextual meal logging and postprandial glucose reference app engineered for Type 1 Diabetics.

### The Automotive Metaphor
* **In an internal combustion engine:** A carburetor meters the air-fuel ratio. If the mixture is too rich, fuel is wasted and performance bogs down; if it is too lean, the engine stumbles, knocks, or stalls.
* **In Type 1 Diabetes:** Food (carbohydrates) is the incoming fuel, insulin is the metering regulator, and postprandial blood glucose is the engine readout. The app's purpose is to help the user achieve perfect calibration—avoiding postprandial spikes ("running rich") and hypoglycemia ("running lean").

---

## 2. Color Palette Tokens

The official palette is **High-Octane Amber & Charcoal (Palette 2)**, pairing deep automotive charcoal tones with vibrant combustion amber, tachometer orange, and crisp platinum highlights.

### Brand Tokens

| Token Name (XML / Compose) | Hex Code | Role & Usage |
|---|---|---|
| `brand_charcoal` / `BrandCharcoal` | `#18181B` | App icon background, deep dark theme surfaces |
| `brand_charcoal_dark` / `BrandCharcoalDark` | `#121214` | Primary dark background / system bars |
| `brand_charcoal_surface` / `BrandCharcoalSurface` | `#27272A` | Elevated cards, borders, cutouts |
| `brand_amber` / `BrandAmber` | `#F59E0B` | Primary brand accent, air cleaner, headers, pulleys |
| `brand_amber_light` / `BrandAmberLight` | `#FDE68A` | High-light bevels, spark accents |
| `brand_orange` / `BrandOrange` | `#EA580C` | Deep combustion orange, intake flanges, filter body |
| `brand_orange_light` / `BrandOrangeLight` | `#FB923C` | Air cleaner top plate, exhaust collector highlights |
| `engine_white` / `EngineWhite` | `#FFFFFF` | Cylinder bank top faces, timing cover, primary highlights |
| `engine_slate_light` / `EngineSlateLight` | `#E2E8F0` | Beveled valve cover face, intake valley |
| `engine_slate` / `EngineSlate` | `#94A3B8` | Cylinder head lower walls, oil pan |
| `engine_slate_dark` / `EngineSlateDark` | `#64748B` | Mechanical shadow contours |

* **XML resource:** `app/src/main/res/values/colors.xml`
* **Compose tokens:** `com.carburetor.app.theme.Color.kt`

---

## 3. App Icon & Vector Assets

The visual identity is based on the **1A-2 Dynamic 3/4 Isometric V-Engine** design, combining clean flat silhouette planes with clear automotive hardware recognition (round carburetor air cleaner, angled cylinder banks, valve cover ports, exhaust pipes, and crankshaft pulley).

### Asset Manifest

1. **Adaptive Launcher Foreground**:
   * Location: [`ic_launcher_foreground.xml`](file:///C:/Projects/carburetor/app/src/main/res/drawable/ic_launcher_foreground.xml)
   * Size: 108dp × 108dp
   * Safe zone: Strictly contained within the central 66–72dp diameter circle to ensure zero clipping across OEM masks (circles, squircles, rounded squares).

2. **Adaptive Launcher Background**:
   * Location: [`ic_launcher_background.xml`](file:///C:/Projects/carburetor/app/src/main/res/drawable/ic_launcher_background.xml)
   * Fill: `@color/brand_charcoal` (`#18181B`)

3. **Android 13+ Material You Monochrome Layer**:
   * Location: [`ic_launcher_monochrome.xml`](file:///C:/Projects/carburetor/app/src/main/res/drawable/ic_launcher_monochrome.xml)
   * Uses pure white (`#FFFFFF`) with calibrated alpha channels so Android's dynamic system theme tints the engine icon seamlessly.

4. **In-App Vector Logo**:
   * Location: [`ic_carburetor_logo.xml`](file:///C:/Projects/carburetor/app/src/main/res/drawable/ic_carburetor_logo.xml)
   * Complete standalone squircle badge for in-app headers, splash screens, or about dialogs.

5. **Reference Graphics**:
   * Detailed 3D Hero Render: `docs/branding/assets/carburetor_detailed_engine.jpg`
   * Flat Isometric App Icon Mockup: `docs/branding/assets/carburetor_app_icon_mockup.jpg`
