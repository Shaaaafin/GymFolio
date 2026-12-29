<p align="center">
  <img src="assets/brand/gymfolio_logo.svg" alt="GymFolio logo" width="96" height="96" />
</p>

<h1 align="center">GymFolio</h1>

<p align="center">
  A lightweight, 100% offline Android strength-training, cardio, and body-composition tracker built by <strong>Shafin</strong>.
</p>

<p align="center">
  <a href="https://shaaaafin.github.io/GymFolio/"><strong>Try the Interactive UI Demo →</strong></a>
</p>

## Highlights

- **100% Offline & Private** — Zero `INTERNET` permissions; all data stays on your device.
- **Material 3 + Material You** — System / Light / Dark themes, Pure black (AMOLED) mode, Dynamic color on Android 12+, and vibrant accent presets.
- **Metric & Reps-First Logging** — Strictly `kg` and `cm`, with `Reps` first and optional `Weight (kg)`.
- **Flexible Routines** — No forced weekday schedules; rotate freely through your own plans.
- **473 Bundled Illustrations** — Aligned 2-frame black & white exercise vectors (independent Dark/Light art setting).
- **Interactive Muscle Heatmap** — Tap muscles to inspect sets and exercises, with full-screen zoom and pan.
- **Auto Body Composition** — BMI, estimated body fat % (US Navy `cm` formula), lean mass, fat mass, FFMI, and WHtR alongside 20 body measurements.
- **Portable Data** — Markdown (`.md`) and `.json` workout import/export for backup and easy routine sharing.

## Interactive UI Demo

The browser demo in [`demo/`](demo/) is deployed to GitHub Pages via [`.github/workflows/pages.yml`](.github/workflows/pages.yml):

- Live URL: <https://shaaaafin.github.io/GymFolio/>

## Documentation

- [Software Requirements Specification (SRS)](docs/SRS.md)
- [Agile Sprint Backlog](docs/AGILE_BACKLOG.md)

## Build & Test

Requires JDK 21 and the Android SDK (API 35 / 36).

```bash
./gradlew testDebugUnitTest assembleDebug
```

## License & Credits

GymFolio source code is Copyright © 2026 Shafin, licensed under the **GNU General Public License v3.0 or later (`GPL-3.0-or-later`)** — see [LICENSE](LICENSE).

Third-party bundled artwork retains its respective licenses:

- **Body diagram geometry (`MIT`)** — MuscleMap by Melih Colpan via openGym.
- **Exercise illustrations (`CC BY-SA 4.0`)** — 473 aligned 2-frame monochrome vectors from Everkinetic and Workout Guide (Bryl Lim).
