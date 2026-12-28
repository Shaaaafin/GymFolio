# GymFolio — Agile Product Backlog & Sprint Plan

**Methodology:** Iterative Agile Sprints (vertical, testable slices)  
**Baseline Spec:** [SRS.md](./SRS.md)  
**Target Stack:** Kotlin · Jetpack Compose (Material 3 / Material You) · Room · DataStore · Glance

---

## Definition of Ready (DoR)
- Story has clear Acceptance Criteria linked to `SRS.md`.
- Required assets (vector paths, body map geometry, strings) are verified and licensed.
- Schema impact (if any) is documented.

## Definition of Done (DoD)
- Code compiles cleanly with zero warnings in touched modules.
- Unit tests cover business logic (rotation queue, US Navy BF%/BMI, 1RM, Markdown/JSON parsers, muscle set weighting).
- Verified visually in both **Dark (AMOLED & Tonal)** and **Light** themes, plus independent B&W art themes.
- Strictly metric (`kg`/`cm`), reps-first, zero `INTERNET` permission in merged `AndroidManifest.xml`.

---

## Sprint Roadmap

### Sprint 0 — Requirements, UX Prototyping & Architecture *(COMPLETED)*
| ID | Story | Points | Status | Deliverable |
|---|---|---|---|---|
| GM-001 | Finalize interactive UI prototype (openGym baseline + Material 3 Google Edition) | 5 | Done | `gymfolio_material3_google_ui.html` |
| GM-002 | Audit, align & deduplicate 473 2-frame B&W illustrations (`65` EK + `408` 2-frame fallback, `EvenOdd`) | 5 | Done | `scratch/hybrid_anims.json` |
| GM-003 | Finalize MIT `MuscleMap` male/female front/back paths & tape-measure guide landmarks | 3 | Done | `scratch/body-paths.json` |
| GM-004 | Seed & verify Shafin's 5-day rotation (*Upper A, Lower A, Pull SA, Push, Lower B*) | 2 | Done | Prototype verified (`7, 7, 10, 7, 7`) |
| GM-005 | Author formal SRS & Agile Sprint Backlog | 3 | Done | `docs/SRS.md`, `docs/AGILE_BACKLOG.md` |

---

### Sprint 1 — Android Scaffold, Theme System, Room DB & Asset Pipeline *(COMPLETED)*
**Goal:** Buildable Material 3 Android app with working navigation shell, Settings preferences, Room schema, and bundled offline assets.
| ID | Story | Points | Acceptance Criteria |
|---|---|---|---|
| GM-101 | Initialize Gradle Kotlin DSL Android project (API 26–35, Compose BOM, Room, DataStore, Navigation) | 3 | `./gradlew assembleDebug` passes; zero `INTERNET` permission |
| GM-102 | Implement Material 3 Theme (`System/Light/Dark`, `Pure black AMOLED`, `Dynamic color` API 31+, 5 vibrant accents) | 3 | Live switching persisted via DataStore |
| GM-103 | Build Room database v1 + DAOs + unit-tested repository layer | 5 | All 10 entities, FKs, WAL mode, singleton `ActiveDraftEntity` |
| GM-104 | Bundle compressed 473-exercise catalog, aligned 2-frame vectors (`EvenOdd`), & MIT `MuscleMap` paths | 5 | Lazy LRU vector loader; independent B&W art theme renderer |
| GM-105 | Build 4-tab Navigation shell + raised center `Start` disc / slash-split `Resume / End` capsule | 3 | Exact half-protrusion geometry; smooth spring transition |
| GM-106 | Build Full-Screen Material 3 Settings (`Appearance`, `Workout` with Auto Rest Timer **OFF by default**, `Data & backup`, `About Shafin`) | 3 | Matches `SRS.md` FR-9 verbatim |

---

### Sprint 2 — Onboarding, Plans, Rotation Queue & Importers *(COMPLETED)*
**Goal:** Fresh install flows cleanly into custom plan creation and importing Shafin's GymMane `.json` or AI `.md` workouts.
| ID | Story | Points | Acceptance Criteria |
|---|---|---|---|
| GM-201 | Minimalist Fresh-Install Onboarding (Name, Age, Weight, Height, Body Figure, Skip, Restore JSON) | 3 | Shown once; zero built-in routines |
| GM-202 | Plans tab + `✎` Plan Options (`Rename`, `Set/Remove default`, `Export .md`, 2-step `Delete`) | 5 | No destructive buttons exposed on card face |
| GM-203 | Full-screen Workout Builder (reps-first, optional kg, Smart Search, `Recently used` strip) | 5 | Handles custom sets & exercises |
| GM-204 | AI Markdown parser (single workout + full routine) & GymMane workout `.json` importer | 5 | Parses Shafin's 5 workouts accurately with unit tests |
| GM-205 | Home screen (editorial greeting, 21-day strip, `Up next` card, empty state) | 3 | Rotation auto-advances on workout completion |

---

### Sprint 3 — Active Workout, Stopwatch, Draft Recovery & Ongoing Notification *(COMPLETED)*
**Goal:** Sweat-proof, crash-proof workout logging with zero lost sets.
| ID | Story | Points | Acceptance Criteria |
|---|---|---|---|
| GM-301 | Active Workout UI (`1.5dp` accent outline on pending cards, dimmed + `✓ Done` completed cards, `${done}/${total} done` footer) | 5 | `48dp` targets; reps-first; PR badge |
| GM-302 | Top-right `⋮` overflow menu (`Mark/Clear all sets done`, `Show/Hide map`, `End workout`) + `Hide` pill on map card | 2 | Confirmed completion dialog + optional template sync |
| GM-303 | Live stopwatch + crash-proof `ActiveDraftEntity` autosave + Predictive Back minimize | 5 | Exact state restored after process death |
| GM-304 | Optional Auto Rest Timer (**OFF by default**) + soft haptic finish + Snackbar `Undo` on set removal | 3 | Countdown chip `−15s/+15s/Skip` only when active |
| GM-305 | Silent ongoing Android notification (`Chronometer`) + Live Update resume shortcut | 3 | Zero battery polling; one-tap Resume |

---

### Sprint 4 — Anatomical Heatmaps, Full-Screen Zoom & Exercise Library *(COMPLETED)*
**Goal:** Crisp interactive muscle visualization and full exercise browsing/creation.
| ID | Story | Points | Acceptance Criteria |
|---|---|---|---|
| GM-401 | Interactive Compose `MuscleMap` renderer (Male/Female, unified groups, Red Heat / Accent, `1.0/0.5` weighting) | 5 | Tap opens contributor breakdown sheet |
| GM-402 | Full-screen zoomable/pannable Body Map overlay (`Both | Front | Back`, `1.0×–3.5×`, pinch/drag) | 5 | Tap-vs-drag threshold; breakdown opens cleanly on top |
| GM-403 | Exercises tab + full-screen Exercise Demo (2-frame B&W animation, cues, muscle map) + Smart Search | 3 | Pause/Play works; independent art theme applied |
| GM-404 | Custom Exercise creator with `PickVisualMedia` photo/GIF attachment | 3 | Zero storage/gallery permissions |

---

### Sprint 5 — Stats (`HorizontalPager`), Auto Body Composition & History *(COMPLETED)*
**Goal:** Complete analytics, estimated body fat / BMI, body guide, and unified strength + cardio history.
| ID | Story | Points | Acceptance Criteria |
|---|---|---|---|
| GM-501 | Silent 4-page `HorizontalPager` (`Progress · Muscles · Body · History`) with edge-safe swipe | 2 | No swipe helper text or dot clutter |
| GM-502 | `Progress` tab (`By Workout Day` / `By Muscle`, sparklines, expandable `Max Weight` & `Est. 1RM` area chart) | 5 | Accurate Epley 1RM calculation |
| GM-503 | `Body` tab: 20 measurements + interactive curved tape-band Body Guide + live US Navy BF%, BMI, Lean/Fat Mass, FFMI, WHtR | 5 | No manual BF% input; formula unit tests pass |
| GM-504 | `History` serial chronological feed (strength + cardio/misc) + `+ Add Activity` + toggleable `Month View` calendar | 5 | Edit/delete with 2-step confirmation |

---

### Sprint 6 — Backups, AI Export, Glance Widgets, Polish & Release Build *(COMPLETED — ALL SPRINTS DONE)*
**Goal:** Production-ready, signed, tiny offline APK.
| ID | Story | Points | Acceptance Criteria |
|---|---|---|---|
| GM-601 | SAF `.md` AI Overview export (includes BMI/BF%/FFMI/WHtR, routines, history, PRs, 30d muscle balance) | 3 | Valid clean Markdown |
| GM-602 | Atomic versioned `.json` Backup & Restore via SAF inside Room `@Transaction` | 5 | Invalid files safely rejected without partial writes |
| GM-603 | Jetpack Glance `2×1` & `4×1` Material You Home Screen Widgets | 3 | One-tap launches next queued workout |
| GM-604 | Haptics, Accessibility pass, R8 shrinking & cold-start benchmark | 3 | APK ~5–8 MB; cold start `< 300 ms`; zero `INTERNET` perm |
| GM-605 | On-device QA walkthrough & release APK signing guide | 2 | Signed installable APK built |
