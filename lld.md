# Low-Level Design (LLD): GymLedger

## 1. Document Control and Scope

| Attribute | Details |
| :--- | :--- |
| **Document Title** | GymLedger — Low-Level Design (LLD) |
| **Version** | 1.0 |
| **Date** | December 24, 2026 |
| **Upstream Baselines** | GymLedger BRD v1.0 & HLD v1.0 |
| **Target Audience** | Android Engineers (Kotlin/Compose/Room), Web Engineers (React/TS/IndexedDB), QA Engineers |
| **Scope** | Physical storage schemas, JSON Backup `v1.0` contract, repository & use-case interfaces, deterministic algorithms, state machines, platform internals, error contracts, and shared golden test vectors. |

## 2. Physical Database Schema Specification

### 2.1 Android Room (SQLite) Physical Schema (`DB_VERSION = 1`)

All timestamps are stored as `INTEGER` (UTC epoch milliseconds). All UUIDs are `TEXT` (UUIDv4). Booleans are `INTEGER` (`0` = false, `1` = true). Foreign keys are enforced via `PRAGMA foreign_keys = ON` and SQLite WAL mode is enabled.

| Table Name | Columns (Name : SQLite Type : Constraints) | Indexes & Cascades |
| :--- | :--- | :--- |
| **`user_profile`** | `id` TEXT PK (`"local_user"`), `display_name` TEXT NULL, `experience_level` TEXT NOT NULL (`BEGINNER`/`INTERMEDIATE`/`ADVANCED`), `primary_goal` TEXT NOT NULL (`STRENGTH`/`HYPERTROPHY`/`GENERAL`/`ENDURANCE`), `weekly_target_days` INTEGER NOT NULL CHECK(1..7), `onboarding_completed` INTEGER NOT NULL DEFAULT 0, `created_at` INTEGER NOT NULL | Single-row table. |
| **`muscle_groups`** | `id` TEXT PK (e.g., `"mg_chest"`), `name` TEXT NOT NULL UNIQUE, `category` TEXT NOT NULL | `UNIQUE(name)` |
| **`equipment`** | `id` TEXT PK (e.g., `"eq_barbell"`), `name` TEXT NOT NULL UNIQUE | `UNIQUE(name)` |
| **`exercises`** | `id` TEXT PK, `name` TEXT NOT NULL, `category` TEXT NOT NULL, `primary_muscle_id` TEXT NOT NULL FK(`muscle_groups.id`), `equipment_id` TEXT NOT NULL FK(`equipment.id`), `exercise_type` TEXT NOT NULL (`COMPOUND`/`ISOLATION`/`CARDIO`/`BODYWEIGHT`/`ISOMETRIC`), `starting_position` TEXT NULL, `execution_steps_json` TEXT NOT NULL (JSON array), `common_mistakes_json` TEXT NOT NULL (JSON array), `suggested_rep_min` INTEGER NULL, `suggested_rep_max` INTEGER NULL, `is_custom` INTEGER NOT NULL DEFAULT 0, `is_archived` INTEGER NOT NULL DEFAULT 0, `custom_rest_sec` INTEGER NULL | `IDX_ex_name(name COLLATE NOCASE)`, `IDX_ex_filter(primary_muscle_id, equipment_id, exercise_type)`, `IDX_ex_cat(category)` |
| **`exercise_secondary_muscles`** | `exercise_id` TEXT NOT NULL FK(`exercises.id`) ON DELETE CASCADE, `muscle_group_id` TEXT NOT NULL FK(`muscle_groups.id`) | `PK(exercise_id, muscle_group_id)` |
| **`exercise_alternatives`** | `exercise_id` TEXT NOT NULL FK(`exercises.id`) ON DELETE CASCADE, `alternative_id` TEXT NOT NULL FK(`exercises.id`) ON DELETE CASCADE | `PK(exercise_id, alternative_id)` |
| **`workout_plans`** | `id` TEXT PK, `name` TEXT NOT NULL, `split_type` TEXT NOT NULL (`PPL`/`UPPER_LOWER`/`FULL_BODY`/`BRO_SPLIT`/`CUSTOM`), `notes` TEXT NULL, `is_archived` INTEGER NOT NULL DEFAULT 0, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL | `IDX_plan_active(is_archived, updated_at DESC)` |
| **`workout_plan_exercises`** | `id` TEXT PK, `plan_id` TEXT NOT NULL FK(`workout_plans.id`) ON DELETE CASCADE, `exercise_id` TEXT NOT NULL FK(`exercises.id`), `order_index` INTEGER NOT NULL, `target_sets` INTEGER NOT NULL CHECK(`target_sets >= 1`), `target_rep_min` INTEGER NOT NULL CHECK(`target_rep_min >= 1`), `target_rep_max` INTEGER NOT NULL CHECK(`target_rep_max >= target_rep_min`), `target_weight_kg` REAL NULL CHECK(`target_weight_kg >= 0`), `rest_sec_override` INTEGER NULL CHECK(`rest_sec_override BETWEEN 10 AND 600`), `notes` TEXT NULL | `IDX_pe_plan_order(plan_id, order_index)` |
| **`workout_schedules`** | `id` TEXT PK, `plan_id` TEXT NOT NULL FK(`workout_plans.id`) ON DELETE CASCADE, `schedule_mode` TEXT NOT NULL (`WEEKDAY`/`ROTATION`), `day_of_week` INTEGER NULL CHECK(`day_of_week BETWEEN 1 AND 7`), `rotation_order` INTEGER NULL CHECK(`rotation_order >= 1`), `is_active` INTEGER NOT NULL DEFAULT 1 | `IDX_sched_day(schedule_mode, day_of_week)`, `IDX_sched_rot(schedule_mode, rotation_order)` |
| **`workout_sessions`** | `id` TEXT PK, `plan_id` TEXT NULL FK(`workout_plans.id`) ON DELETE SET NULL, `name` TEXT NOT NULL, `status` TEXT NOT NULL (`IN_PROGRESS`/`COMPLETED`/`ABANDONED`), `started_at` INTEGER NOT NULL, `completed_at` INTEGER NULL, `duration_sec` INTEGER NOT NULL DEFAULT 0, `total_volume_kg` REAL NOT NULL DEFAULT 0.0, `notes` TEXT NULL | `IDX_sess_status(status)`, `IDX_sess_date(started_at DESC)`, `IDX_sess_plan(plan_id, started_at DESC)` |
| **`workout_exercises`** | `id` TEXT PK, `session_id` TEXT NOT NULL FK(`workout_sessions.id`) ON DELETE CASCADE, `exercise_id` TEXT NOT NULL FK(`exercises.id`), `order_index` INTEGER NOT NULL, `notes` TEXT NULL | `IDX_we_sess(session_id, order_index)`, `IDX_we_ex(exercise_id)` |
| **`workout_sets`** | `id` TEXT PK, `workout_exercise_id` TEXT NOT NULL FK(`workout_exercises.id`) ON DELETE CASCADE, `set_number` INTEGER NOT NULL CHECK(`set_number >= 1`), `set_type` TEXT NOT NULL (`WARMUP`/`WORKING`), `status` TEXT NOT NULL (`PENDING`/`COMPLETED`/`SKIPPED`), `weight_kg` REAL NOT NULL DEFAULT 0.0 CHECK(`weight_kg >= 0`), `entered_weight` REAL NOT NULL DEFAULT 0.0 CHECK(`entered_weight >= 0`), `entered_unit` TEXT NOT NULL (`KG`/`LB`), `reps` INTEGER NOT NULL DEFAULT 0 CHECK(`reps >= 0`), `rpe` REAL NULL CHECK(`rpe BETWEEN 6.0 AND 10.0`), `rir` INTEGER NULL CHECK(`rir BETWEEN 0 AND 5`), `completed_at` INTEGER NULL | `IDX_set_we(workout_exercise_id, set_number)`, `IDX_set_status(status)` |
| **`personal_records`** | `id` TEXT PK, `exercise_id` TEXT NOT NULL FK(`exercises.id`) ON DELETE CASCADE, `record_type` TEXT NOT NULL (`MAX_WEIGHT`/`MAX_REPS_AT_WEIGHT`/`EST_1RM`/`MAX_VOLUME`), `value` REAL NOT NULL CHECK(`value > 0`), `reference_weight_kg` REAL NULL, `achieved_at` INTEGER NOT NULL, `session_id` TEXT NOT NULL FK(`workout_sessions.id`) ON DELETE CASCADE, `set_id` TEXT NULL FK(`workout_sets.id`) ON DELETE SET NULL | `UNIQUE(exercise_id, record_type, reference_weight_kg)` *(Note: `reference_weight_kg` is `0.0` for non-rep-at-weight PRs so SQLite unique constraint enforces 1 row per type)* |
| **`exercise_notes`** | `id` TEXT PK, `exercise_id` TEXT NOT NULL UNIQUE FK(`exercises.id`) ON DELETE CASCADE, `content` TEXT NOT NULL, `updated_at` INTEGER NOT NULL | `UNIQUE(exercise_id)` |

*Preferences Storage (Android DataStore):* `weight_unit` (`KG`/`LB`), `default_rest_sec` (`90`), `auto_start_timer` (`true`), `sound_enabled` (`true`), `vibrate_enabled` (`true`), `theme` (`SYSTEM`/`LIGHT`/`DARK`), `show_rpe_rir` (`false`), `overload_hints_enabled` (`true`), `default_bar_weight_kg` (`20.0`), `plate_inventory_json` (JSON array), `active_timer_end_epoch_ms` (`Long?`), `active_timer_paused_rem_ms` (`Long?`), `cached_entitlement_tier` (`FREE`/`PREMIUM`), `entitlement_verified_at` (`Long`).

### 2.2 Web IndexedDB Physical Schema (`DB_NAME = "gymledger_db"`, `VERSION = 1`)

| Object Store | KeyPath | Indexes | Notes |
| :--- | :--- | :--- | :--- |
| **`kv_settings`** | `key` | — | Stores `user_profile`, `user_settings`, `timer_state`, `last_backup_at`, `entitlement_cache`. |
| **`exercises`** | `id` | `name`, `category`, `primaryMuscleId`, `equipmentId`, `exerciseType`, `isCustom` | Stores `secondaryMuscleIds[]` and `alternativeIds[]` inline as arrays (no join tables needed). |
| **`workout_plans`** | `id` | `isArchived`, `updatedAt` | Embeds ordered `exercises: PlanExercise[]` array directly for atomic 1-read plan loads. |
| **`workout_schedules`** | `id` | `planId`, `[scheduleMode+dayOfWeek]`, `[scheduleMode+rotationOrder]` | Mirrors Room schedule table. |
| **`workout_sessions`** | `id` | `status`, `startedAt`, `[planId+startedAt]` | Top-level session metadata + pre-aggregated `totalVolumeKg`. |
| **`workout_exercises`** | `id` | `sessionId`, `exerciseId`, `[sessionId+orderIndex]` | Kept separate from sessions to enable fast `exerciseId` history lookups without scanning full sessions. |
| **`workout_sets`** | `id` | `workoutExerciseId`, `[workoutExerciseId+setNumber]`, `status` | Enables O(1) single-set atomic commits during active logging (`NFR-002`). |
| **`personal_records`** | `id` | `exerciseId`, `[exerciseId+recordType]`, `sessionId` | Recomputed via transaction on session completion/edit/delete. |
| **`exercise_notes`** | `exerciseId` | `updatedAt` | 1:1 pinned note per exercise. |

### 2.3 Seeding & Schema Migration Protocol
* **Idempotent Seeding:** On first launch (`seed_version < CURRENT_SEED_VERSION`), load bundled `seed_exercises_v1.json` (100+ exercises, 10 categories, muscles, equipment, alternatives) inside a single transaction using `INSERT OR IGNORE` / `put` only for non-custom IDs so user customizations are never overwritten.
* **Non-Destructive Migrations:** Every schema increment requires an explicit migration script (`Room Migration` / `IndexedDB onupgradeneeded`). Destructive fallback (`fallbackToDestructiveMigration`) is strictly prohibited in production builds.

## 3. Canonical JSON Backup (`v1.0`) & CSV Export Specification

### 3.1 JSON Backup Envelope (`gymledger_backup_YYYYMMDD.json`)
Both Android and Web export and import the exact same JSON structure:
* `schemaVersion`: `"1.0"` (string, required)
* `exportedAt`: ISO-8601 UTC timestamp string (required)
* `sourcePlatform`: `"android"` | `"web"` (required)
* `checksumSha256`: Hex SHA-256 hash of canonicalized `payload` string (required; verified on import)
* `payload`: Object containing:
  * `profile`: `UserProfile`
  * `settings`: `UserSettings` (excluding platform-local entitlement tokens and active timer state)
  * `customExercises`: `Exercise[]` (where `isCustom == true`)
  * `workoutPlans`: `WorkoutPlan[]` (each containing nested `exercises[]`)
  * `workoutSchedules`: `WorkoutSchedule[]`
  * `workoutSessions`: `WorkoutSession[]` (only `COMPLETED` sessions; nested `exercises[]` -> `sets[]`)
  * `exerciseNotes`: `ExerciseNote[]`

### 3.2 Import Validation & Conflict Resolution Rules
1. **Pre-Flight Validation:** Reject file immediately if size $> 50\text{ MB}$, JSON is malformed, `schemaVersion` is unsupported, `checksumSha256` fails, or required fields violate bounds (negative weights/reps, invalid enum values). Strip control characters and enforce max string lengths (`SEC-006`).
2. **Merge Mode:** Insert records whose UUID does not exist locally; skip existing UUIDs (preserving local edits); update `updatedAt`-newer `ExerciseNote` entries.
3. **Replace Mode:** Require explicit confirmation dialog; execute `DELETE ALL` on user tables followed by bulk insert inside a single database transaction. If any write fails, roll back completely.
4. **Post-Import Hook:** Always run `recomputeAllPersonalRecords()` after commit so PR cache matches imported history.

### 3.3 Flat CSV Export Columns (`gymledger_logs_YYYYMMDD.csv`)
One row per `COMPLETED` set (RFC 4180 compliant, UTF-8 with BOM for Excel compatibility):
`session_date_utc, session_name, duration_min, exercise_name, primary_muscle, equipment, set_number, set_type, weight_kg, entered_weight, entered_unit, reps, rpe, rir, set_volume_kg, set_notes`

## 4. Core Domain Contracts and Use-Case Interfaces

All domain operations return a typed discriminated result: `Result<T, DomainError>` where `DomainError` covers `ValidationError(field, message)`, `NotFound(entity, id)`, `StorageError(cause)`, `LimitExceeded(limit, tier)`, and `CorruptImport(reason)`.

### 4.1 Repository Contracts

| Repository | Key Operations |
| :--- | :--- |
| **`ExerciseRepository`** | `search(query, muscleId?, equipmentId?, type?, includeArchived)`: `List<Exercise>`; `getById(id)`; `getAlternatives(exerciseId, equipmentFilter?)`; `upsertCustom(exercise)`; `archiveCustom(id)`. |
| **`PlanRepository`** | `getAllActive()`: `List<WorkoutPlan>`; `getPlanWithExercises(planId)`; `savePlan(plan, exercises)` (checks Free Tier limit `<= 3` in Phase 2); `duplicatePlan(planId)`; `deletePlan(planId)`; `getScheduleForDate(localDate)`. |
| **`SessionRepository`** | `getInProgressSession()`: `SessionDetail?`; `createSession(planId?, name, exercises)`; `upsertSet(set)` (single-row immediate commit); `deleteSet(setId)`; `addExerciseToSession(sessionId, exerciseId)`; `completeSession(sessionId, summary, newPrs)` (atomic transaction); `abandonSession(sessionId)`; `getHistoryPage(offset, limit, filter?)`; `getLastCompletedExerciseSets(exerciseId, limitSessions)`. |
| **`AnalyticsRepository`** | `getPersonalRecords(exerciseId?)`; `replacePersonalRecordsForExercise(exerciseId, prs)`; `getVolumeTrend(rangeStart, rangeEnd)`; `getMuscleGroupSetCounts(weekStart, weekEnd, secondaryWeightFactor)`. |
| **`SettingsRepository`** | `observeSettings()`: `Stream<UserSettings>`; `updateSettings(patch)`; `resetAllLocalData()`. |

### 4.2 Core Use-Case Signatures
* `StartWorkoutUseCase(planId?: UUID, date: LocalDate) -> Result<SessionId>`: Blocks if another session is `IN_PROGRESS` (returns existing session ID to resume); otherwise instantiates `WorkoutSession`, copies plan exercises, and pre-fetches previous performance (`Prev: W × R`) per exercise.
* `LogSetUseCase(sessionId, workoutExerciseId, setId, weight, unit, reps, setType, status, rpe?, rir?) -> Result<LoggedSetOutcome>`: Validates bounds, converts to `weightKg`, commits atomically, and returns `{ shouldAutoStartTimer: Boolean, restDurationSec: Int }`.
* `FinishWorkoutUseCase(sessionId, uncompletedAction: DISCARD | MARK_SKIPPED) -> Result<WorkoutSummary>`: Requires $\ge 1$ `COMPLETED` set; computes totals, runs PR evaluation, commits transaction, and stops active rest timer.
* `EditHistoricalSessionUseCase(sessionId, mutatedSets) -> Result<WorkoutSummary>`: Updates sets, recalculates session `totalVolumeKg`, and triggers `RecomputeExercisePRsUseCase` for every modified exercise.

## 5. Detailed Algorithmic and Business Logic Specifications

### 5.1 Canonical Weight Storage & Unit Conversion
* Constants: `KG_TO_LB = 2.20462`, `LB_TO_KG = 0.453592`.
* On set save:
  * If `enteredUnit == KG`: `weightKg = round(enteredWeight, 4)`.
  * If `enteredUnit == LB`: `weightKg = round(enteredWeight * LB_TO_KG, 4)`.
* On display for `displayUnit`:
  * If `displayUnit == set.enteredUnit`: display `set.enteredWeight` (exact, zero drift).
  * Else if `displayUnit == LB`: display `round(set.weightKg * KG_TO_LB, 2)`.
  * Else: display `round(set.weightKg, 2)`.

### 5.2 Workout Volume & Summary Calculation
* **Eligible Set Filter:** `set.status == COMPLETED && set.setType == WORKING && set.weightKg > 0 && set.reps > 0`.
* **Session Total Volume (kg):** $\text{TotalVolumeKg} = \sum_{s \in \text{Eligible}} (s.\text{weightKg} \times s.\text{reps})$.
* **Edge Cases:**
  * `WARMUP`, `SKIPPED`, and `PENDING` sets contribute `0` to volume and `0` to completed working set count.
  * Pure bodyweight sets (`weightKg == 0`) are counted in `completedWorkingSets` and `totalWorkingReps`, and contribute `0` to `totalVolumeKg` (labeled `"Bodyweight"` in summary).
  * Duration = `max(0, floor((completedAt - startedAt) / 1000))`.

### 5.3 Estimated 1RM (Epley) & Validity Guards
* Inputs: `weight > 0`, `reps` integer in `[1, 30]`.
* Formula:
  * If `reps == 1`: $\text{e1RM} = \text{weight}$.
  * If `reps > 1`: $\text{e1RM} = \text{round}(\text{weight} \times (1 + \frac{\text{reps}}{30}), 2)$.
* **PR Eligibility Guard:** Only working sets with `1 <= reps <= 12` qualify for `EST_1RM` Personal Records. In the standalone 1RM Calculator, `11 <= reps <= 30` computes the value but renders an inline low-reliability warning banner.

### 5.4 Greedy Barbell Plate Calculator Algorithm
* Inputs: `targetWeight > 0`, `barWeight > 0`, `availablePlates` (sorted descending, e.g., `[25, 20, 15, 10, 5, 2.5, 1.25]`), optional per-plate pair counts.
* Validation: If `targetWeight < barWeight`, return `ValidationError("Target weight cannot be less than barbell weight")`.
* Algorithm:
  1. `perSideTarget = (targetWeight - barWeight) / 2.0`.
  2. Initialize `platesPerSide = []`, `remaining = perSideTarget`.
  3. For each `plate` in `availablePlates`: while `remaining + 1e-6 >= plate` (and pair count allows), append `plate` to `platesPerSide` and set `remaining -= plate`.
  4. `achievedWeight = barWeight + 2 * sum(platesPerSide)`.
  5. Return `{ platesPerSide, achievedWeight, remainderTotal: round(targetWeight - achievedWeight, 2), isExact: abs(targetWeight - achievedWeight) < 0.01 }`.

### 5.5 Personal Record (PR) Detection & Historical Recomputation
* **On Workout Completion (Incremental):** For each unique `exerciseId` in the session, filter eligible `COMPLETED` `WORKING` sets (`weightKg > 0 && reps > 0`) and compare against existing `personal_records`:
  1. `MAX_WEIGHT`: `max(set.weightKg)` > stored `MAX_WEIGHT.value`.
  2. `MAX_REPS_AT_WEIGHT`: For each distinct `weightKg`, `max(set.reps)` > stored `MAX_REPS_AT_WEIGHT.value` for that `reference_weight_kg`.
  3. `EST_1RM`: `max(epley(set.weightKg, set.reps))` for sets with `reps <= 12` > stored `EST_1RM.value`.
  4. `MAX_VOLUME`: `sum(set.weightKg * set.reps)` for that exercise in this session > stored `MAX_VOLUME.value`.
* **On Historical Edit or Delete (Deterministic Recomputation):** Delete all `personal_records` rows for the affected `exerciseId`, scan all remaining `COMPLETED` sessions for that `exerciseId` ordered by `startedAt ASC`, and replay the 4 checks above inside a single transaction.

### 5.6 Progressive Overload Rule Engine (`FR-043` – `FR-045`)
Evaluated per exercise when `settings.overloadHintsEnabled == true`:
1. Fetch the last `3` completed sessions containing `COMPLETED` `WORKING` sets for `exerciseId`.
2. **Guardrails (Suppress Suggestion):** Return `NONE` if `< 1` prior session exists, OR if `now - lastSession.completedAt > 21 days` (return-from-break safety), OR if `exercise.exerciseType` is `CARDIO` / `ISOMETRIC`.
3. **Rule 1 — Weight Increment:** Let `targetMax = planExercise.targetRepMax` (or `exercise.suggestedRepMax`). If **all** working sets in the last session met `set.reps >= targetMax` at `lastWeight`:
   * Increment = `exerciseType == COMPOUND ? (2.5 kg / 5 lb) : (1.25 kg / 2.5 lb)`.
   * Emit `SUGGEST_WEIGHT_INCREASE(newWeight, targetRange, reason = "Hit all sets at target rep ceiling on <date>")`.
4. **Rule 2 — Plateau Observation:** Else if `3` prior sessions exist and `max(weightKg)` AND `sum(reps)` are identical across all 3 sessions:
   * Emit `OBSERVE_PLATEAU(reason = "Max weight and total reps unchanged across last 3 sessions")`.
5. **Rule 3 — Rep Progression:** Else if the last session had at least 1 working set below `targetMax`:
   * Emit `SUGGEST_REP_INCREASE(lastWeight, reason = "Keep <lastWeight> and aim for +1 rep on your lowest set")`.

### 5.7 Skipped / Rescheduled Session Resolution (`FR-018`)
* **Weekday Mode:** When checking today's dashboard, if yesterday had a scheduled `planId` with zero `COMPLETED` sessions on that date, surface a dismissible card: *"Missed <Plan Name> yesterday"*.
  * `Do Missed Session`: Launches `StartWorkoutUseCase(missedPlanId)` for today without altering the recurring weekday schedule.
  * `Shift Week Forward`: Creates a 7-day temporary override mapping shifting remaining uncompleted weekdays by `+1 day` (stored in local settings, auto-expiring at week end).
  * `Skip & Continue`: Marks yesterday's miss as dismissed and displays today's normal plan.
* **Rotation Mode (`Day 1 -> Day 2 -> Day 3`):** Simply queries the `planId` of the most recent `COMPLETED` scheduled session and advances `(lastRotationOrder % totalRotationPlans) + 1`. Missed days never break rotation order.

## 6. State Machines and Lifecycle Specifications

### 6.1 Active Workout Session State Machine

```mermaid
stateDiagram-v2
    [*] --> IDLE
    IDLE --> IN_PROGRESS : StartWorkout (Plan or Empty)
    IN_PROGRESS --> IN_PROGRESS : LogSet / EditSet / AddExercise / AutoSave
    IN_PROGRESS --> RECOVERY_PROMPT : App Relaunch Detected IN_PROGRESS
    RECOVERY_PROMPT --> IN_PROGRESS : User Taps Resume
    RECOVERY_PROMPT --> ABANDONED : User Taps Discard (Confirmed)
    IN_PROGRESS --> COMPLETED : FinishWorkout (>= 1 Completed Set)
    IN_PROGRESS --> ABANDONED : AbandonWorkout (Confirmed)
    COMPLETED --> [*]
    ABANDONED --> [*]
```

* **Single Active Session Invariant:** At most one row in `workout_sessions` may have `status = IN_PROGRESS` at any time.

### 6.2 Rest Timer State Machine

| State | Persisted Fields | Transitions |
| :--- | :--- | :--- |
| **`IDLE`** | `endEpochMs = null`, `pausedRemMs = null` | `Start(durSec)` -> `RUNNING` (`endEpochMs = now + durSec * 1000`) |
| **`RUNNING`** | `endEpochMs = T`, `pausedRemMs = null` | `Pause()` -> `PAUSED` (`pausedRemMs = max(0, T - now)`, `endEpochMs = null`); `Adjust(deltaSec)` -> `endEpochMs = max(now, T + deltaSec * 1000)`; `Skip()/Reset()` -> `IDLE`; `now >= T` -> `COMPLETED` |
| **`PAUSED`** | `endEpochMs = null`, `pausedRemMs = R` | `Resume()` -> `RUNNING` (`endEpochMs = now + R`, `pausedRemMs = null`); `Skip()/Reset()` -> `IDLE` |
| **`COMPLETED`** | `endEpochMs = null`, `pausedRemMs = null` | Dispatches sound/vibration/notification once -> auto-transitions to `IDLE` |

## 7. Platform-Specific Low-Level Design

### 7.1 Android Native Internals
* **Concurrency:** All Room DAO writes run on `Dispatchers.IO`; pure calculation/overload use-cases run on `Dispatchers.Default`; UI collects `StateFlow` via `collectAsStateWithLifecycle()`.
* **Foreground Rest Timer Service (`RestTimerService`):**
  * Started via `ContextCompat.startForegroundService()` only when timer enters `RUNNING`.
  * Posts a low-intrusion ongoing notification (`IMPORTANCE_LOW`) with `setUsesChronometer(true)` and `setChronometerCountDown(true)` plus `Skip` and `+15s` notification action buttons.
  * Schedules completion via coroutine delay + `AlarmManager.setExactAndAllowWhileIdle()` fallback (where permitted) to fire a separate `IMPORTANCE_HIGH` completion notification channel with audio/vibration, then immediately calls `stopForeground(STOP_FOREGROUND_REMOVE)` and `stopSelf()`.
* **Play Billing Entitlement Cache:**
  * SKUs: `gymledger_pro_monthly`, `gymledger_pro_annual`, `gymledger_pro_lifetime`.
  * On `BillingClient.onBillingSetupFinished`, invoke `queryPurchasesAsync(SUBS)` and `queryPurchasesAsync(INAPP)`. Acknowledge unacknowledged purchases immediately and persist `cached_entitlement_tier = PREMIUM` and `entitlement_verified_at = now` in DataStore. Offline launches trust `cached_entitlement_tier` without blocking.

### 7.2 Web / PWA Internals
* **Route-Based Code Splitting:** Eagerly load `Dashboard`, `ActiveLogger`, and `Planner` chunks (`< 300 KB` gzipped); lazy-load `Analytics` (chart library), `Calculators`, and `Settings/Portability` chunks on navigation.
* **Service Worker Strategy:**
  * `install`: Precache app shell, manifest, icons, and `seed_exercises_v1.json`.
  * `fetch`: Cache-First for static hashed assets; Stale-While-Revalidate for `index.html` (ensuring offline launch always serves cached shell immediately).
  * Never call `clients.claim()` + forced `window.location.reload()` while `sessionStore.status === 'IN_PROGRESS'`.
* **IndexedDB Write Serialization:** Wrap set mutations in single-store readwrite transactions (`workout_sets`) to guarantee `< 50 ms` commit latency. On Safari/iOS, catch `QuotaExceededError` and guide the user to export JSON and clear unused browser storage.

## 8. Error Handling, Validation Rules, and Edge-Case Matrix

| Scenario | Validation / Handling Rule | User-Facing Behavior |
| :--- | :--- | :--- |
| **Negative or Non-Numeric Weight / Reps** | Reject at input parser & domain validator (`weight >= 0`, `reps >= 0`, `weight <= 2000 kg`, `reps <= 500`). | Input ignores invalid characters; Save/Complete button disabled with inline helper text. |
| **Finish Workout with 0 Completed Sets** | `FinishWorkoutUseCase` returns `ValidationError`. | Prompt: *"Complete at least one set to save this workout, or choose Abandon Workout."* |
| **Finishing with Pending Sets Remaining** | Detect `count(status == PENDING) > 0`. | Modal offering *"Discard Uncompleted Sets"* or *"Mark as Skipped & Finish"*. |
| **Corrupted / Tampered JSON Import** | Checksum or schema mismatch aborts before DB transaction begins. | Clear error banner: *"Backup file is invalid or corrupted. Your current data was not changed."* |
| **OS Notification Permission Denied** | Check permission before starting timer alert; never block timer start. | Timer runs visually in-app; non-blocking info chip offers 1-tap deep link to OS Notification Settings. |
| **Deleting Exercise Used in Past History** | Never hard-delete referenced exercises (`ON DELETE RESTRICT` or soft-archive). | Set `is_archived = 1`; hides exercise from future picker while preserving 100% of past workout history and PRs. |

## 9. Shared Golden Test Vectors (Cross-Platform Parity Suite)

Both Android (`JUnit`) and Web (`Vitest`) CI pipelines must assert exact equality against these canonical test vectors:

| Vector ID | Function | Input | Expected Output |
| :--- | :--- | :--- | :--- |
| **GTV-01** | `computeSessionVolume` | Sets: `[Warmup 60kg×10 COMPLETED, Working 100kg×5 COMPLETED, Working 100kg×5 SKIPPED, Working 0kg×12 COMPLETED]` | `totalVolumeKg = 500.0`, `completedWorkingSets = 2`, `totalWorkingReps = 17` |
| **GTV-02** | `calculateEpley1RM` | `weight = 100.0, reps = 5` | `116.67` (`isHighRepWarning = false`) |
| **GTV-03** | `calculateEpley1RM` | `weight = 100.0, reps = 1` | `100.00` (exact, not `103.33`) |
| **GTV-04** | `calculateEpley1RM` | `weight = 60.0, reps = 15` | `90.00` (`isHighRepWarning = true`, ineligible for `EST_1RM` PR) |
| **GTV-05** | `calculateBarbellPlates` | `target = 100 kg, bar = 20 kg, plates = [25, 20, 15, 10, 5, 2.5, 1.25]` | `platesPerSide = [25, 15]`, `achievedWeight = 100.0`, `isExact = true` |
| **GTV-06** | `calculateBarbellPlates` | `target = 61 kg, bar = 20 kg, plates = [20, 10, 5, 2.5]` | `platesPerSide = [20]`, `achievedWeight = 60.0`, `remainderTotal = 1.0`, `isExact = false` |
| **GTV-07** | `evaluateOverload` | Compound lift, target `8–12`, last session `3×12 @ 60 kg` (3 days ago) | `SUGGEST_WEIGHT_INCREASE(62.5 kg)` |
| **GTV-08** | `evaluateOverload` | Compound lift, target `8–12`, last session `3×12 @ 60 kg` (25 days ago) | `NONE` (suppressed due to $> 21\text{ day}$ gap) |
| **GTV-09** | `unitRoundTrip` | User enters `135 lb`, saves, views in `LB` -> switches to `KG` -> switches back to `LB` | `135 lb` -> `61.23 kg` -> `135 lb` (zero rounding drift) |
| **GTV-10** | `recomputePRsOnDelete` | Session 1: `80kg×5`; Session 2: `90kg×5` (deleted) | `MAX_WEIGHT` reverts deterministically to `80.0 kg` (Session 1) |