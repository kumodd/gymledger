# High-Level Design (HLD): GymLedger

## 1. Document Control and Scope

| Attribute | Details |
| :--- | :--- |
| **Document Title** | GymLedger — High-Level System Architecture & Design (HLD) |
| **Version** | 1.0 |
| **Date** | December 24, 2026 |
| **Source Baseline** | GymLedger Business Requirements Document (BRD v1.0) |
| **Target Audience** | Android Engineers, Web/PWA Engineers, QA Engineers, Product Owner |
| **Scope** | System architecture, component decomposition, local persistence, runtime flows, cross-platform parity, security, and NFR engineering across MVP, Phase 2, and Phase 3. |

## 2. Architectural Goals and Constraints

### Core Architectural Principles
1. **Strict Zero-Backend / Local-First Execution (`BR-001`, `BR-003`):** Every read, write, calculation, and rule evaluation executes locally on-device. No custom backend servers, cloud databases, or paid external APIs exist anywhere in the runtime path.
2. **Write-Immediate Crash Resilience (`FR-024`, `NFR-004`):** Active workout mutations commit immediately to local transactional storage on every user interaction—never held solely in volatile UI state.
3. **Deterministic Domain Parity (`BR-005`, `NFR-012`):** Android (Kotlin) and Web/PWA (TypeScript) implement identical domain rules, calculation formulas, and canonical JSON backup schema (`v1.0`), verified against a shared suite of golden test vectors.
4. **Wall-Clock State Modeling (`FR-030`):** All time-sensitive mechanics (rest timers, workout duration) derive state from persisted UTC timestamps rather than in-memory tick counters, eliminating drift across OS sleep or browser suspension.
5. **Modular Phase Isolation (`BR-009`):** Phase 2 (analytics, PRs, overload engine, billing) and Phase 3 (optional on-device AI) plug into clean domain interfaces without bloating MVP install size or cold-start latency.

### Non-Negotiable Technical Constraints
* **Android:** Native Kotlin, Jetpack Compose, SQLite via Room, API 26+, APK/AAB $\le 25\text{ MB}$.
* **Web/PWA:** React, TypeScript, IndexedDB, Service Worker + Web App Manifest, precache $\le 5\text{ MB}$, served exclusively via static CDN hosting.
* **No Automatic Cross-Device Sync:** Portability is strictly user-initiated via schema-versioned JSON export/import.

## 3. System Context and High-Level Architecture

```mermaid
flowchart TB
    User["Gym User (Offline / Online)"]

    subgraph AndroidDevice["Android Device (Native App)"]
        A_UI["Jetpack Compose UI Layer"]
        A_VM["ViewModels / State Holders"]
        A_DOM["Domain & Calculation Engine"]
        A_DATA["Repository Layer + Room (SQLite)"]
        A_SVC["Foreground Service & Local Notifications"]
        A_BILL["Play Billing Client (Cached Entitlements)"]
        A_AI["Optional On-Device AI Adapter (Phase 3)"]
    end

    subgraph WebDevice["Web / Mobile Browser (Installable PWA)"]
        W_UI["React + TypeScript UI Layer"]
        W_STATE["State Store (Hooks / Context)"]
        W_DOM["Domain & Calculation Engine"]
        W_DATA["Repository Layer + IndexedDB"]
        W_SW["Service Worker & Cache Storage"]
        W_NOTIF["Web Audio & Notification API"]
        W_AI["Optional Web/ONNX Adapter (Phase 3)"]
    end

    subgraph ExternalOptional["External Distribution & Optional Store Services"]
        PlayStore["Google Play Store & Play Billing"]
        StaticCDN["Static Web Host / CDN (HTML/JS/CSS)"]
        LocalFS["User Local Storage (JSON / CSV Files)"]
    end

    User --> A_UI
    User --> W_UI

    A_UI --> A_VM --> A_DOM --> A_DATA
    A_VM --> A_SVC
    A_DOM -.-> A_AI
    A_BILL <--> PlayStore
    A_DATA <--> LocalFS

    W_UI --> W_STATE --> W_DOM --> W_DATA
    W_STATE --> W_NOTIF
    W_DOM -.-> W_AI
    W_SW -.-> StaticCDN
    W_DATA <--> LocalFS
```

### Boundary Responsibilities
* **Static CDN:** Serves immutable versioned PWA assets (`index.html`, JS/CSS bundles, seed exercise JSON). Once cached by the Service Worker, zero network traffic is required.
* **Google Play Billing:** Invoked only during Phase 2 upgrade/restore flows when online; entitlement status is cached locally for offline operation.
* **User Local Filesystem:** Serves as the sole bridge for backups and cross-device migration via `.json` (full backup) and `.csv` (spreadsheet export).

## 4. Shared Domain Architecture (Cross-Platform Parity Contract)

Both Android and Web implement the same 6 logical domain modules to guarantee identical behavior:

| Domain Module | Responsibility | Release |
| :--- | :--- | :--- |
| **1. Exercise Catalog Engine** | Loads local seed dataset (`100+` exercises), merges user custom exercises, executes multi-facet filtering (name, muscle, equipment, type), and resolves equipment-based alternatives. | MVP / P2 |
| **2. Routine & Schedule Engine** | Manages routine CRUD, exercise ordering, weekday vs. rotating schedules, and missed-session resolution (`Do Missed`, `Shift Forward`, `Continue Today`). | MVP |
| **3. Active Session State Machine** | Governs session lifecycle (`IDLE -> IN_PROGRESS -> COMPLETED / ABANDONED`), enforces pre-fill lookup from prior sessions, handles atomic set writes, and triggers crash recovery on startup. | MVP |
| **4. Rest Timer Coordinator** | Computes remaining time via `max(0, targetEndTimestamp - now)`, manages pause offsets, per-exercise overrides, and platform alert dispatch. | MVP |
| **5. Calculation & Analytics Engine** | Deterministic pure functions for: Working Volume $\sum(w \times r)$, Epley e1RM $w \times (1 + r/30)$ (capped/warned $>10$ reps), Unit Conversion ($1\text{ kg} = 2.20462\text{ lb}$), Greedy Barbell Plate Loading, PR detection/recomputation, and Weekly Muscle-Group Set Distribution. | MVP (Volume) / P2 (Full) |
| **6. Progressive Overload Rule Engine** | Transparent stateless evaluator inspecting the last 2–4 completed sessions per exercise to emit Rep Progression, Weight Increment (`+1.25–2.5 kg`), or 3-Session Plateau observations (suppressed if gap $> 21\text{ days}$). | Phase 2 |
| **7. Portability & Schema Validator** | Serializes/deserializes canonical `GymLedgerBackupV1` JSON, validates schema version/types/foreign keys, sanitizes strings, and executes `Merge` or `Replace` transactions. | Phase 2 |

## 5. Android Native Architecture

### Architectural Pattern: Clean Architecture + Unidirectional Data Flow (MVVM)
* **Presentation Layer (Jetpack Compose + Material 3):** Stateless composables observing `StateFlow<UiState>` from `ViewModel`s. Single-activity architecture with Jetpack Navigation Compose. Adaptive window-size layouts for phones, foldables, and tablets.
* **Domain Layer (Pure Kotlin):** Use-cases (`StartWorkoutUseCase`, `LogSetUseCase`, `ComputeSummaryUseCase`, `EvaluateOverloadUseCase`) with zero Android framework dependencies for fast JVM unit testing.
* **Data Layer (Room + DataStore):**
  * **Room (SQLite):** Primary relational store with foreign key constraints, WAL (Write-Ahead Logging) mode enabled for non-blocking reads/writes, and explicit `Migration(from, to)` classes.
  * **Preferences DataStore:** Lightweight key-value store for `UserSettings`, theme, active rest timer `targetEndTimestamp`, and cached entitlement flags.
* **Background Rest Timer Architecture:**
  * When an active workout starts a rest timer, Android starts a lightweight **Foreground Service** displaying an ongoing notification with a live `Chronometer` countdown (`setCountDown(true)`).
  * Upon expiration, the service triggers a high-priority local notification channel (sound + vibration) and stops itself cleanly to preserve battery (`NFR-008`).
  * If OEM battery managers kill the process, `targetEndTimestamp` in DataStore restores exact remaining time on relaunch.
* **Monetization Module (`MON-002`):** Wraps Google Play Billing Library v6+. Queries `queryPurchasesAsync()` on app launch when network is available, updating a signed/obfuscated local entitlement state in DataStore so offline premium checks never block UI.

## 6. Web / PWA Architecture

### Architectural Pattern: Feature-Modular React + TypeScript
* **Presentation Layer (React 18+ / TypeScript):** Responsive mobile-first layout (bottom nav on mobile, persistent sidebar on desktop) with WCAG AA contrast, large touch targets ($\ge 44\text{ px}$), and full keyboard navigation (`Tab`/`Enter`/arrow increment) for desktop lifters.
* **State Management:** Lightweight reactive state (e.g., Zustand or React Context + Reducer) synchronized with IndexedDB writes via repository hooks.
* **Persistence Layer (IndexedDB):**
  * Structured object stores mirroring the Room relational schema (via a typed wrapper such as Dexie.js or native IndexedDB transaction helper).
  * On first install/launch, calls `navigator.storage.persist()` (where supported) to reduce browser eviction risk.
  * Tracks `lastBackupTimestamp` to display a non-intrusive monthly backup reminder banner (`RSK-002`).
* **Offline & PWA Layer (Service Worker):**
  * **Precache (Cache-First):** App shell (`HTML`, `JS`, `CSS`, icons, fonts) and bundled `seed_exercises_v1.json`.
  * **Update Strategy:** Background check for new Service Worker version when online; displays non-blocking *"Update available — Reload"* toast (never force-reloading during an `IN_PROGRESS` workout).
* **Web Rest Timer Limitations & Design:**
  * Active tab uses `requestAnimationFrame` / `1s` UI refresh reading `targetEndTimestamp - Date.now()`.
  * Completion plays an in-tab Web Audio API chime (unlocked on first user tap) and fires the Web Notifications API if granted.
  * Explicitly discloses in Settings that mobile browsers (especially iOS Safari) suspend background tabs and may delay alerts until screen/tab focus resumes.

## 7. Logical Data Architecture and Storage Design

### Dual-Platform Physical Mapping

| Logical Entity | Android Room (SQLite Table) | Web IndexedDB (Object Store) | Primary Indexes (for `NFR-010`) |
| :--- | :--- | :--- | :--- |
| `UserProfile` / `UserSettings` | `user_profile`, `user_settings` (or DataStore) | `settings` store | `id` (PK) |
| `Exercise` | `exercises` (seeded on DB `onCreate`) | `exercises` store | `category`, `primaryMuscleId`, `equipmentId`, `name` |
| `WorkoutPlan` / `WorkoutPlanExercise` | `workout_plans`, `plan_exercises` (FK cascade) | `workout_plans` (with embedded ordered exercise array or separate store) | `isArchived`, `planId + orderIndex` |
| `WorkoutSchedule` | `workout_schedules` | `workout_schedules` | `dayOfWeek`, `rotationOrder` |
| `WorkoutSession` | `workout_sessions` | `workout_sessions` | `status`, `startedAt DESC`, `planId` |
| `WorkoutExercise` | `workout_exercises` | `workout_exercises` | `sessionId + orderIndex`, `exerciseId` |
| `WorkoutSet` | `workout_sets` | `workout_sets` | `workoutExerciseId`, `status` |
| `PersonalRecord` | `personal_records` | `personal_records` | `exerciseId + recordType` (Composite Unique) |
| `ExerciseNote` | `exercise_notes` | `exercise_notes` | `exerciseId` |

### Canonical Unit & Precision Strategy
* Every logged set stores `weightKg` (canonical decimal, 4 decimal places), `enteredWeight` (exact user input), and `enteredUnit` (`KG` or `LB`).
* **Rationale:** Displaying `enteredWeight` when the user's current unit matches `enteredUnit` eliminates floating-point drift (e.g., logging `135 lb` never displays as `134.99 lb`), while `weightKg` guarantees consistent volume sums and PR comparisons even if the user switches units mid-year.

### Canonical Backup Format (`GymLedgerBackupV1`)
* Top-level JSON envelope: `schemaVersion` (`"1.0"`), `exportedAt` (ISO-8601 UTC), `appPlatform` (`"android" | "web"`), `checksum` (SHA-256 of payload), and `data` object containing normalized arrays for all user entities (excluding static seed exercises unless customized).

## 8. Key Runtime Flows

### 8.1 Active Workout Logging & Crash Recovery (`FR-024`, `NFR-002`)

```mermaid
sequenceDiagram
    actor User
    participant UI as Active Logger UI
    participant VM as Session Coordinator
    participant DB as Local DB (Room / IndexedDB)
    participant Timer as Rest Timer

    User->>UI: Tap "Complete Set" (60 kg x 10)
    UI->>VM: dispatch(CompleteSet(setId, 60, 10, WORKING))
    VM-->>UI: Optimistic State Update (< 16 ms)
    VM->>DB: Atomic Write (status=COMPLETED, completedAt=now)
    DB-->>VM: Commit Ack (< 100 ms)
    VM->>Timer: Start(exerciseRestSec -> targetEndTimestamp)

    Note over User,DB: App Force-Killed / Browser Tab Closed
    User->>UI: Reopen GymLedger
    UI->>VM: AppInit()
    VM->>DB: Query workout_sessions WHERE status = IN_PROGRESS
    DB-->>VM: Return Active Session + All Committed Sets
    VM-->>UI: Show "Resume Active Workout" Prompt
```

### 8.2 Workout Completion, Summary & PR Recomputation (`FR-031`, `FR-041`, `FR-042`)

```mermaid
sequenceDiagram
    actor User
    participant UI as Active Logger / Summary UI
    participant Engine as Calculation & PR Engine
    participant DB as Local DB (Transaction)

    User->>UI: Tap "Finish Workout"
    UI->>Engine: FinalizeSession(sessionId, uncompletedHandling)
    Engine->>Engine: Filter status=COMPLETED & setType=WORKING
    Engine->>Engine: Compute Total Volume & Exercise Summaries
    Engine->>DB: Begin Atomic Transaction
    Engine->>DB: Update WorkoutSession (status=COMPLETED, duration, totalVolumeKg)
    Engine->>DB: Fetch Existing PRs for Session Exercises
    Engine->>Engine: Evaluate Max Weight, Max Reps, e1RM, Max Volume
    Engine->>DB: Upsert New PersonalRecords
    Engine->>DB: Commit Transaction
    DB-->>UI: Render Workout Summary + New PR Badges
```

### 8.3 JSON Backup Export & Validated Import (`FR-053`, `FR-054`, `SEC-006`)

```mermaid
sequenceDiagram
    actor User
    participant UI as Settings UI
    participant Port as Portability Module
    participant DB as Local DB

    User->>UI: Select JSON File to Import
    UI->>Port: ParseAndValidate(fileStream)
    Port->>Port: Verify JSON Syntax, schemaVersion, Checksum & Field Types
    alt Invalid or Corrupted File
        Port-->>UI: Return Validation Error (DB Untouched)
    else Valid Backup
        Port-->>UI: Show Preview (X Routines, Y Workouts, Z Custom Exercises)
        User->>UI: Confirm Mode (Merge or Replace All)
        UI->>Port: ExecuteImport(mode)
        Port->>DB: Single Atomic Transaction (Sanitize + Upsert/Replace)
        Port->>DB: Recompute PR Cache
        DB-->>UI: Import Complete Confirmation
    end
```

## 9. Monetization and Offline Entitlement Architecture

### Entitlement Gate Pattern (`MON-001` – `MON-004`)
All premium checks route through a single `EntitlementProvider` interface returning `EntitlementTier (FREE | PREMIUM)`:
* **Android (Phase 2):** `PlayBillingEntitlementProvider` queries Google Play Billing Library on startup (when online), validates purchase state (`PURCHASED` & acknowledged), and caches the status + `lastVerifiedTimestamp` locally. Offline users retain Premium access seamlessly via the local cache.
* **Web/PWA (Phase 2+):** Defaults to `FreeEntitlementProvider` in MVP. If Web monetization is enabled in Phase 2+, `SignedKeyEntitlementProvider` verifies an Ed25519-signed offline license key (issued externally via a Merchant of Record) against an embedded public key—requiring zero backend calls at runtime.
* **Feature Gating Behavior:** Gated actions (e.g., creating a 4th active routine, opening advanced e1RM/muscle-group charts, custom plate inventory) invoke a clean Paywall modal without ever blocking access to existing logged data or JSON export.

## 10. Phase 3 Optional On-Device AI Plug-In Architecture

To protect MVP install size ($\le 25\text{ MB}$ Android / $\le 5\text{ MB}$ Web) and startup time (`NFR-001`), Phase 3 intelligence uses a **lazy-loaded adapter pattern**:
* **Capability Detection:** Checks available device RAM, storage, and OS/browser APIs before displaying opt-in AI toggles in Settings.
* **Voice Logging (`AI-001`):** `VoiceInputAdapter` invokes OS offline STT (Android `SpeechRecognizer` offline pack) or an opt-in downloadable model, then feeds the raw transcript into a **deterministic grammar/regex parser** (e.g., `<exercise> <weight> <unit> <reps>`). Low-confidence parses fall back immediately to manual entry.
* **Natural-Language Search (`AI-005`):** Deterministic keyword/regex parser maps common phrases (*"deadlift over 100"*) to local Room/IndexedDB queries; optional lightweight on-device NLU model loads only if opted in.
* **Model Lifecycle (`SEC-008`):** Models download strictly on Wi-Fi after explicit user consent, undergo SHA-256 checksum verification, reside in app-managed cache with a 1-tap "Delete Model" button, and run 100% locally.

## 11. Security, Privacy, and Threat Model

| Threat / Risk | Architectural Control | Residual / Accepted Limitation |
| :--- | :--- | :--- |
| **Unauthorized Data Exfiltration (`SEC-002`)** | Zero network permissions required for core workout flows (Android `INTERNET` permission used only in Phase 2 for Play Billing); zero analytics SDKs. | None for workout data. |
| **Malicious JSON Import / XSS (`SEC-006`)** | Strict schema validation, numeric bounds checking, string length caps, and React/Compose auto-escaping (no raw HTML injection). | Plain-text JSON backups stored in user Downloads are readable by other apps with file access. |
| **Local Device Physical Access (`SEC-004`)** | Android app-private sandbox + OS full-disk encryption; Web origin-isolated IndexedDB. | No app-level PIN/vault; unlocked device or rooted OS / browser DevTools can inspect local storage. |
| **Client-Side Billing Tampering (`MON-002`)** | Play Billing library verification + ProGuard/R8 obfuscation on Android. | Without a backend receipt-validation server, rooted-device bypasses cannot be 100% eliminated; accepted per `BR-003`. |

## 12. Non-Functional Requirements (NFR) Engineering Strategy

| NFR Target | Engineering Strategy |
| :--- | :--- |
| **Startup $\le 1.5\text{ s}$ Android / $\le 2.0\text{ s}$ Web (`NFR-001`)** | Lazy-initialize non-Dashboard repositories; seed exercise library asynchronously on first-ever launch only; code-split Web routes (Analytics/Calculators loaded on demand). |
| **Set Logging $\le 100\text{ ms}$ (`NFR-002`)** | Optimistic UI state updates paired with indexed single-row writes on background IO dispatchers / Web Workers; avoid recalculating full-history analytics during active sessions. |
| **1,000+ Sessions Scalability (`NFR-010`)** | Composite indexes on `workout_sessions(startedAt)`, `workout_exercises(exerciseId)`, and `personal_records(exerciseId, recordType)`; pre-aggregated `totalVolumeKg` stored on `WorkoutSession`; paginated History queries (20 sessions/page). |
| **Battery $\le 5\%$/hr (`NFR-008`)** | Zero background polling; Foreground Service active *only* while rest timer is running; dark theme default option for OLED screens. |
| **Install Size $\le 25\text{ MB}$ / $\le 5\text{ MB}$ (`NFR-009`)** | Vector icons (Compose Icons / SVG), zero bundled exercise videos/images, R8 shrinking on Android, Vite/Rollup tree-shaking on Web. |

## 13. Cross-Platform Testing and Verification Strategy

1. **Shared Golden Test Vectors:** A platform-agnostic JSON fixture suite testing Volume, Epley e1RM, Unit Conversion, Plate Loading, PR detection/deletion recomputation, and Progressive Overload rules. Both Android (JUnit) and Web (Vitest/Jest) CI pipelines must pass 100% of identical vectors.
2. **Offline & Interruption QA Matrix:** Automated and manual test runs in Airplane Mode verifying full CRUD, mid-workout process death recovery (`adb shell am kill` / browser tab kill), and Service Worker cold offline boot.
3. **OEM Battery & Timer Matrix:** Physical device testing across stock Android, Samsung One UI, and Xiaomi HyperOS to validate Foreground Service timer notifications under screen lock.
4. **Migration & Backup Round-Trip Tests:** Automated tests exporting JSON from Android -> importing into Web -> exporting from Web -> importing back into Android, asserting bit-for-bit metric equality.

## 14. Architectural Decision Records (ADRs)

| ADR ID | Decision | Rationale | Trade-Off Accepted |
| :--- | :--- | :--- | :--- |
| **ADR-001** | **Store both `weightKg` (canonical) and `enteredWeight`/`enteredUnit` per set.** | Prevents floating-point display drift when switching between `kg` and `lb` while keeping analytics math uniform. | Minor extra storage per set (~12 bytes). |
| **ADR-002** | **Timestamp-based Rest Timer (`targetEndTimestamp`) instead of tick counters.** | Guarantees wall-clock accuracy across Android Doze mode and suspended Web browser tabs. | Requires platform-specific alert channels (Foreground Service vs. Web Audio/Notifications). |
| **ADR-003** | **Separate Native Android (Kotlin) and Web (React/TS) codebases sharing a JSON Schema & Golden Test Suite.** | Delivers best-in-class native Android timer/Compose ergonomics and lightweight Web PWA bundle without cross-platform framework bloat. | Domain logic must be implemented twice; mitigated by pure functions and shared golden test vectors. |
| **ADR-004** | **Deterministic Rule Engines for Overload, PRs, and Summaries (No Cloud LLM).** | Zero operating cost, instant offline execution, 100% explainable and auditable outputs with zero hallucination risk. | Less free-form conversational flexibility until optional Phase 3 on-device adapters. |
| **ADR-005** | **Client-Side Play Billing Cache (Android) & Deferred/Signed-Key Web Billing.** | Strictly preserves zero-backend constraint (`BR-003`) while enabling India-first monetization. | No server-side receipt validation; Web recurring subscriptions unavailable without a future lightweight backend. |