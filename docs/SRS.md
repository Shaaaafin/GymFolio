# GymFolio — Software Requirements Specification (SRS)

**Version:** 1.0 (Sprint 0 Baseline)  
**Author:** Shafin  
**Status:** Approved · Package `com.shafin.gymfolio` · Logo: `assets/brand/gymfolio_logo.svg`  
**Reference UI Prototype:** `gymmate_material3_google_ui.html` (`demo/index.html`)

---

## 1. Overview & Product Goals

**GymFolio** is a minimalist, 100% offline, native Android strength-training, activity-history, and full-body measurement tracker designed for calm, one-handed use in the gym.

### 1.1 Goals
- Log multiple custom routines and ordered workouts with **zero weekday bindings**.
- Track **Reps first, Weight (`kg`, optional) second** across every screen and export.
- Visualize muscle activation with an interactive, expandable, zoomable **anatomical heatmap** (Male & Female, unified muscle sets).
- Track all **20 body measurements** across 14 categories in **`cm` / `kg`**, with **auto-estimated Body Fat % (US Navy formula)**, **BMI**, **Lean/Fat Mass**, **FFMI**, and **Waist-to-Height Ratio**.
- Own 100% of user data offline via **JSON backup/restore** and **AI-ready Markdown (`.md`)** export/import.
- Feel genuinely native on Android using **Material 3 + Material You (`Dynamic color`)**, while keeping the signature raised center **`Start`** circle / slash-split **`Resume / End`** capsule.

### 1.2 Explicit Non-Goals
- **Zero `INTERNET` permission** — no accounts, no cloud sync, no analytics, no ads.
- **No imperial units** — strictly metric (`kg` and `cm`); no `lbs` or `in` toggles.
- **No built-in routines or weekday schedules** on fresh install (empty state guides user to create, import from AI, or import GymMane `.json`).
- **No seasonal themes, badges/streaks gamification bloat, or social feeds.**
- **No GPLv3 source code copied** from GymMane.

---

## 2. Target Architecture & Tech Stack

| Layer | Technology | Rationale |
|---|---|---|
| Language | Kotlin 2.x | Native, minimal overhead, null-safe |
| UI | Jetpack Compose + Material 3 | Native Material You `Dynamic color`, fluid animations, edge-to-edge |
| Local DB | Room (SQLite, WAL mode, FK constraints) | ACID transactions, crash-proof draft autosave, fast indexed queries |
| Preferences | Jetpack DataStore (Preferences) | Lightweight typed storage for theme, accent, art theme, rest timer |
| Navigation | Navigation Compose + Predictive Back | Full-screen destinations (`←`) vs modal bottom sheets |
| Widgets | Jetpack Glance | Material You 2×1 & 4×1 Home Screen widgets |
| File Pickers | Storage Access Framework (`SAF`) + `PickVisualMedia` | Zero storage/gallery permissions |
| Min / Target SDK | API 26 (Android 8.0) / API 35 (Android 15) | Broad compatibility + Android 12+ Dynamic Color + Android 15 edge-to-edge |
| Target APK Size | ~5–8 MB (release, R8 shrunk) | Compact compressed vector assets, lazy path decoding |

---

## 3. Functional Requirements

### FR-1: Fresh-Install Onboarding
- Full-screen minimalist canvas (no bottom bar or top bar).
- Fields: `Name`, `Age (yrs)`, `Weight (kg)`, `Height (cm)`, `Body figure (Male | Female)`.
- Actions: `Skip` (top-right), `Continue`, and `Restore from backup (.json)`.
- Ships with **zero** pre-loaded routines.

### FR-2: Navigation & Center Action Control
- 4 bottom navigation destinations: **`Home` · `Plans` · `Stats` · `Exercises`**.
- Signature raised center **`Start`** disc (`58dp`, half protruding above bottom bar top edge):
  - **Tap:** Starts the next queued workout in the default plan (or opens Quick Picker if none set).
  - **Long-press:** Opens Quick Workout Picker bottom sheet.
- When a workout is minimized:
  - Center disc morphs into a diagonal `/` slash-split capsule (`150×52dp`, half protruding above bottom bar):
    - Left **`Resume`**: immediately reopens the active workout (**no prompt**).
    - Right **`End`**: opens confirmation sheet (`Cancel` | `Yes, End` | `Save & Complete Workout Instead`).
  - Live elapsed stopwatch sits underneath the capsule.
  - Persistent silent ongoing Android notification (native `Chronometer`) + Live Update chip when backgrounded/minimized.

### FR-3: Home Screen (Google Material 3 Calm Layout)
- **Canvas-merged utility bar:** `26dp` GymFolio logo + uppercase date eyebrow (e.g. `SUN · DEC 27`) on the left, borderless Settings icon (and live stopwatch resume chip when a workout is minimized) on the right — no double app-title header.
- **Airy editorial greeting:** `Welcome, <Name>` (falling back to **`Welcome stranger`** when no name is set) in Headline Medium + quiet 1-line motivational subtitle.
- **Floating open 21-day strip:** Google Calendar-style borderless day rail placed directly on the canvas (no outer card box), 3-letter weekday labels, circular date badges, and tiny dot + muted short workout name beneath logged days (no `"Past"` / `"Upcoming"` labels, no redundant `▶` pill on Today).
- **Single Hero `Up next` card (`28dp` tonal surface):** Rotation pill (`UP NEXT · X OF Y`) + plan name, workout title, exercise/set counts, chevron, and up to 3 tonal exercise preview chips (`+N` overflow). No duplicate `Start` pill button or duplicate body silhouette — tapping opens the muscle/exercise preview sheet (which includes `Start <Day>`), while the raised center `Start` disc remains the sole primary accent CTA.
- **Balanced 2-tile Glance row:**
  - **`This week`** (`24dp` tonal card → Stats: Muscles): logged 7-day set count + the single compact muscle heatmap silhouette on Home.
  - **`Body`** (`24dp` tonal card → Stats: Body): current weight (`kg`), delta, `+` quick-log icon button, and 1-line auto body-composition summary (`Est. ~XX% BF · BMI XX.X`).
- Brief celebration banner after completing a workout (time, sets, volume, PRs).
- Intentional empty state on fresh install with clear primary CTAs.

### FR-4: Plans, Rotation Queue & Importers
- Multiple user-created routines (no weekday names).
- Routine chips + `+ New Routine` (supports `Manual` or **`Import from AI`** full-routine Markdown parser).
- **`✎` Plan Options** sheet (hidden behind the pen icon on the plan title — never exposed delete/default/export buttons on the card face):
  - Rename plan
  - `Set as default plan` / `Remove from default`
  - `Export Overview (.md) for AI`
  - 2-step confirmed `Delete "<plan>"` (no `"Remove all plans"` action)
- Single bottom `+ Add Workout` button supporting manual creation, **AI Markdown workout import**, and **GymMane `.json` workout import** (reference rotation from Shafin's GymMane exports: *Upper A*, *Lower A*, *Pull, Shoulders and Arms*, *Push*, *Lower B*).
- Rotation queue automatically advances after completing a workout day.

### FR-5: Exercise Catalog & Illustrations
- **473** bundled exercises with **aligned 2-frame black & white vector illustrations** (`CC BY-SA 4.0`):
  - **65** original verbatim **Everkinetic** 2-frame pairs (centered horizontally, floor-aligned vertically, pure `#FFF`/`#333` two-tone).
  - **408** **Workout Guide** 2-frame fallback pairs (middle frame dropped to eliminate bold pulsing, `PathFillType.EvenOdd` to eliminate solid-white fill bugs).
- **Black & White illustration theme (`Auto` | `Dark` | `Light`)** in **Settings**: defaults to **`Auto`** (follows the app's Dark/Light theme), with manual `Dark` or `Light` override kept sticky when selected.
- **Smart search** expanding common gym abbreviations (`db`, `bb`, `bw`, `kb`, `tri`, `bi`, `ohp`, `rdl`, `lat`, `delt`, `quad`, `ham`, `glute`, `ab`, `trap`) across name, equipment, group, and primary/secondary muscles.
- **`Recently used`** strip pinned at top of Workout Builder picker.
- Full-screen **Exercise Demo** page (`←` back) with animated frames, Pause/Play, form cues, and interactive muscle heatmap.
- **Custom Exercises** with optional default weight (`kg`) and optional user photo/GIF via Android Photo Picker (`PickVisualMedia`).

### FR-6: Active Workout Logging
- Strict **reps-first** input order: **`Reps`** left, **`Weight (kg, opt.)`** right, `48dp` sweat-proof touch targets.
- Exercise cards:
  - Incomplete exercise cards display a subtle **`1.5dp` accent outline**.
  - Completed exercise cards (all sets marked done) smoothly dim with reduced saturation and a **`✓ Done`** badge, remaining fully editable.
- Footer shows **`${done}/${total} done`** (no total volume `kg` readout) + **`Complete Workout`** CTA.
- Top-right **`⋮` overflow menu** containing:
  - `Mark all sets done` / `Clear all done marks`
  - `Show / Hide muscle map`
  - `End workout`
- Muscle map card carries its own **`Hide`** pill on the card header (not in the app top bar).
- **Live stopwatch** in top bar + crash-proof auto-save to Room on every keystroke/toggle.
- **Optional Auto Rest Timer** — **OFF by default**; when enabled in Settings, marks-done starts a compact countdown chip (`−15s` / `+15s` / `Skip`) with optional soft haptic finish.
- **Snackbar `Undo`** when removing an added set.
- Confirm dialog before completing workout (with optional checkbox to update routine template if sets were added/removed), followed by a brief celebration banner on Home showing time, sets, volume, and PRs.

### FR-7: Interactive Anatomical Muscle Heatmap
- MIT-licensed `MuscleMap` geometry (Male & Female, Front & Back).
- Unified muscle groups (e.g., Forearms highlight together Front + Back).
- Weighted effective sets: **`Primary = 1.0`**, **`Secondary = 0.5`**.
- Palette toggle: **Red Heat** | **Accent**.
- Tap any muscle to open a contributor breakdown bottom sheet (`sets`, `primary/secondary role`, `effective pts`).
- Top-right **Expand (`⤢`)** button opens a full-screen interactive overlay with **`Both | Front | Back`** toggle, **`− / 1.0× / +`** zoom (`1.0×–3.5×`, tap to reset), pinch-zoom, and drag-to-pan; tapping any zoomed muscle opens its breakdown sheet right on top.

### FR-8: Stats (`HorizontalPager` — 4 Silent Sub-Pages)
1. **Progress:** Group by `Workout Day` or `Muscle`, sparklines, expandable area chart toggling `Max Weight (kg)` and `Est. 1RM (Epley)`.
2. **Muscles:** `7D | 30D | All`, interactive expandable heatmap, ranked effective-set bars.
3. **Body:**
   - **Body Composition (Estimated)** card calculated automatically from logged measurements:
     - **BMI** + category (`Underweight` / `Normal` / `Overweight` / `Obese`)
     - **Est. Body Fat % (US Navy cm formula)** — male: neck/waist/height; female: neck/waist/hips/height (clamped `3%–55%`, no manual BF% input needed)
     - **Lean Mass (kg)** & **Fat Mass (kg)**
     - **FFMI** (Fat-Free Mass Index)
     - **Waist-to-Height Ratio (WHtR)** + band (`Healthy` / `Elevated` / `High`)
   - Interactive **Body Guide** SVG with curved circumference tape-measure wrap bands and end-cap ticks.
   - All **20 measurements** across **14 categories** (`Weight`, `Height`, `Neck`, `Shoulders`, `Chest`, `Waist`, `Hips`, `Biceps L/R`, `Forearms L/R`, `Wrists L/R`, `Thighs L/R`, `Calves L/R`, `Ankles L/R`), tapping any row opens its trend chart.
4. **History:** Serial chronological feed combining strength workouts **and** cardio/miscellaneous activities (duration, optional distance `km`, notes), filter pills (`All | Workouts | Cardio & Misc`), `+ Add Activity / Workout`, and toggleable **`Month View`** calendar.

### FR-9: Settings (Full-Screen Material 3 Page)
- **`Appearance`**:
  - `Theme`: `System | Light | Dark` (+ **`Pure black (AMOLED)`** switch when Dark is active, no redundant subtitle)
  - `Dynamic color` switch (Android 12+ wallpaper palette extraction)
  - `Accent color`: 5 vibrant presets (`Lime #a3e635`, `Green #30d158`, `Blue #0a84ff`, `Orange #ff9f0a`, `Purple #bf5af2`)
  - `Exercise illustrations`: `Auto | Dark | Light` (follows app theme on `Auto`, or stays sticky on custom `Dark`/`Light`)
  - `Body figure`: `Male | Female`
  - `Heatmap palette`: `Red heat | Accent`
- **`Workout`**:
  - `Auto rest timer` switch (**default: `false` / OFF**) + duration (`60s | 90s | 120s`)
- **`Data & backup`**:
  - `Export for AI (.md)` (includes profile, measurements, BMI/BF%/Lean/FFMI/WHtR, routines, serial history, PRs, 30d muscle balance)
  - `Back up data (.json)` (versioned `schemaVersion` via SAF)
  - `Restore from backup (.json)` (validated atomically inside single Room `@Transaction`)
  - `Height unit`: `cm | ft` (display & input in centimeters or feet/inches; stored canonically in `cm` for Body Composition formulas)
  - `Weight & body`: `Metric (kg · cm)`
- **`About`**:
  - Clean `GymFolio` title (no version/offline pill) + humble note from **Shafin**
  - Open-source attributions (`MuscleMap` MIT; `Everkinetic` & `Workout Guide` CC BY-SA 4.0)

### FR-10: Material You Home Screen Widgets (Jetpack Glance)
- `2×1` Compact and `4×1` Wide widgets displaying the next queued workout from the default routine with a one-tap **Start** action, tinted automatically by Material You wallpaper colors.

---

## 4. Room Database Schema (Baseline v1)

| Entity | Key Columns | Constraints / Notes |
|---|---|---|
| `RoutineEntity` | `id`, `name`, `isDefault`, `lastCompletedDayId`, `createdAt`, `sortOrder` | At most one `isDefault = true` enforced in repository |
| `WorkoutDayEntity` | `id`, `routineId`, `name`, `sortOrder`, `lastPerformedIso`, `lastDelta` | FK → `RoutineEntity.id` (`CASCADE`) |
| `TemplateExerciseEntity` | `id`, `workoutDayId`, `exerciseId`, `note`, `sortOrder` | FK → `WorkoutDayEntity.id` (`CASCADE`) |
| `TemplateSetEntity` | `id`, `templateExerciseId`, `reps`, `weightKg` (nullable), `sortOrder` | FK → `TemplateExerciseEntity.id` (`CASCADE`) |
| `ExerciseEntity` | `id`, `artKey`, `name`, `equipment`, `muscleGroup`, `defaultWeightKg`, `primaryMusclesJson`, `secondaryMusclesJson`, `cuesJson`, `customMediaUri`, `isCustom` | Pre-populated from bundled 473-item catalog on DB create |
| `HistoryLogEntity` | `id`, `kind` (`workout`/`activity`), `dateIso`, `timestampMs`, `title`, `routineName`, `durationSec`, `distanceKm`, `notes`, `category`, `prsJson`, `deltaText` | Indexed on `dateIso DESC, timestampMs DESC` |
| `LoggedExerciseEntity` | `id`, `historyLogId`, `exerciseId`, `sortOrder` | FK → `HistoryLogEntity.id` (`CASCADE`) |
| `LoggedSetEntity` | `id`, `loggedExerciseId`, `reps`, `weightKg` (nullable), `sortOrder` | FK → `LoggedExerciseEntity.id` (`CASCADE`) |
| `BodyMeasurementEntity` | `dateIso` (PK), `weightKg`, `heightCm`, `neckCm`, `shouldersCm`, `chestCm`, `waistCm`, `hipsCm`, `bicepLCm`, `bicepRCm`, `forearmLCm`, `forearmRCm`, `wristLCm`, `wristRCm`, `thighLCm`, `thighRCm`, `calfLCm`, `calfRCm`, `ankleLCm`, `ankleRCm` | Derived metrics (BMI, Navy BF%, Lean/Fat, FFMI, WHtR) computed dynamically, never stale |
| `ActiveDraftEntity` | `singletonId` (PK=1), `dayId`, `dayName`, `routineName`, `startedAtMs`, `restEndAtMs`, `payloadJson` | Single-row crash-proof autosave draft |

---

## 5. Non-Functional Requirements
- **Privacy:** Zero `INTERNET` permission; zero third-party telemetry SDKs; all files imported/exported through Android system pickers.
- **Performance:** Cold start `< 300 ms` on mid-range device; 60/120 fps LazyColumn scrolling; vector paths lazy-cached in LRU memory map.
- **Design:** Pure Material 3 tonal surfaces (`22dp` card radius, `28dp` bottom sheets, no noisy card borders); `tnum` tabular numerals on all weights, reps, timers, and measurements; `48dp` minimum touch targets.
- **Licensing:** Strictly clean-room Kotlin/Compose code. Ship MIT notice (`MuscleMap`) and CC BY-SA 4.0 notice (`Everkinetic` & `Workout Guide`) in **About**. Zero GPLv3 code.
