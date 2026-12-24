# QA Test Plan & End-to-End User Walkthrough: GymLedger

## 1. Document Control and Scope

| Attribute | Details |
| :--- | :--- |
| **Document Title** | GymLedger — End-to-End QA Test Plan & User Walkthrough (UAT) |
| **Version** | 1.0 |
| **Date** | December 24, 2026 |
| **Traceability Baselines** | GymLedger BRD v1.0, HLD v1.0, LLD v1.0 |
| **Platforms Covered** | Native Android (API 26–35, Kotlin/Compose/Room) & Web/PWA (Chrome, Edge, Firefox, Safari) |
| **Scope** | Functional test suite, offline/crash-recovery torture tests, calculation parity, OEM timer matrix, NFR/security checks, Go/No-Go gates, and a complete gym-floor end-to-end user walkthrough. |

## 2. Test Environment and Device Matrix

| Layer | Target Configurations | Key Focus Areas |
| :--- | :--- | :--- |
| **Android Devices** | 1. Mid-range Android 10/11 (4 GB RAM, Snapdragon 6-series)<br>2. Xiaomi HyperOS / MIUI (Android 13/14)<br>3. Samsung One UI (Android 14/15)<br>4. Foldable / Tablet (landscape & split-screen) | Cold-start $\le 1.5\text{ s}$, OEM battery throttling on Foreground Service rest timer, adaptive Compose layouts, Room WAL crash recovery. |
| **Web / PWA Browsers** | 1. Desktop Chrome & Firefox (latest)<br>2. Android Chrome (Installed PWA via "Add to Home Screen")<br>3. iOS Safari (Mobile Web & Home Screen PWA) | Service Worker offline boot, IndexedDB persistence (`storage.persist()`), mobile numeric keypad ergonomics, Safari background timer limitations. |
| **Network Conditions** | 1. Strict Airplane Mode (Zero Wi-Fi/Cellular)<br>2. Flaky 2G/3G toggle mid-session<br>3. Online (for initial PWA cache & Phase 2 Play Billing only) | Zero network errors, zero blocking spinners, clean offline paywall fallback. |

## 3. End-to-End Functional Test Case Suite

### 3.1 Onboarding, Dashboard & Exercise Library (MVP)

| Test ID | Linked AC / FR | Preconditions | Test Steps | Expected Result | Platform |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-001** | AC-001 / FR-001–004 | Fresh install / cleared site data. | 1. Launch app.<br>2. Enter optional name, select `Intermediate`, `Strength`, `kg`, `4 days/week`, pick `Upper/Lower` starter split.<br>3. Finish onboarding. | Lands on Dashboard in $\le 4$ screens with zero login/email prompts; units default to `kg`; starter split routines appear in Planner. | Both |
| **TC-002** | AC-001 / FR-001, FR-008 | Fresh install. | 1. Launch app and tap `Skip` on Step 1.<br>2. Inspect Dashboard empty state. | Defaults applied (`Beginner`, `General Fitness`, `kg`, `3 days/week`). Dashboard hides empty charts and shows CTAs: Create Routine, Quick Start, Exercise Library. | Both |
| **TC-003** | AC-002 / FR-010–012 | Seed DB loaded; Airplane Mode ON. | 1. Open Exercise Library.<br>2. Type `"bench"` in search.<br>3. Apply filters: `Chest` + `Dumbbell` + `Compound`. | Search returns matching exercises in $\le 200\text{ ms}$; multi-filter returns only Dumbbell Compound Chest exercises; tapping any exercise shows instructions, mistakes, and suggested reps. | Both |
| **TC-004** | FR-013, SEC-006 | Exercise Library open. | 1. Create custom exercise `"Landmine Press"` (`Shoulders`, `Barbell`, `Compound`).<br>2. Archive it after logging 1 workout with it. | Custom exercise appears in search/planner; archiving hides it from future pickers while preserving historical workout entries intact. | Both |

### 3.2 Workout Planner & Schedule Behavior (MVP)

| Test ID | Linked AC / FR | Preconditions | Test Steps | Expected Result | Platform |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-005** | AC-003 / FR-014–017 | Planner tab open; Airplane Mode ON. | 1. Create routine `"Push A"`.<br>2. Add 3 exercises, reorder Exercise 3 to position 1, set `3×8–12`, `60 kg`, `120s` rest.<br>3. Assign to Mon/Thu.<br>4. Force-close & relaunch app. | Routine persists with exact exercise order, targets, rest overrides, and weekday schedule. | Both |
| **TC-006** | FR-014 | Routine `"Push A"` exists. | 1. Duplicate `"Push A"` -> rename `"Push B"`.<br>2. Attempt to save a routine with empty name or 0 exercises. | Duplicate copies all exercises/targets cleanly; empty-name or 0-exercise save is blocked with inline validation. | Both |
| **TC-007** | FR-018 | `"Push A"` scheduled for yesterday with 0 completed sessions. | 1. Open Dashboard today.<br>2. Verify missed-session banner.<br>3. Test `Do Missed Session` and `Shift Week Forward`. | Yesterday's plan is never auto-deleted; `Do Missed` starts `"Push A"` today without altering recurring weekdays; `Shift Week Forward` offsets remaining days cleanly. | Both |

### 3.3 Active Workout Logger, Rest Timer & Crash Recovery (MVP)

| Test ID | Linked AC / FR | Preconditions | Test Steps | Expected Result | Platform |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-008** | AC-004 / FR-019–023 | `"Push A"` saved; prior session exists (`60 kg × 10`); Airplane Mode ON. | 1. Start `"Push A"`.<br>2. Verify inline `Prev: 60 kg × 10`.<br>3. Log Set 1 (`Warm-up`, `40 kg × 10`), Set 2 (`Working`, tap `+2.5` -> `62.5 kg × 10`, complete), Set 3 (`Skipped`).<br>4. Add exercise note & RPE `8.5`. | Each tap responds visually in $\le 100\text{ ms}$; numeric keypad opens; sets persist immediately to local DB. | Both |
| **TC-009** | AC-005 / FR-024 | Active workout in progress with 4 completed sets. | 1. Android: `adb shell am kill <pkg>` (or swipe away from recents).<br>2. Web: Hard-close browser tab.<br>3. Relaunch GymLedger. | App detects `IN_PROGRESS` session and displays `"Resume Active Workout"` prompt; resuming restores all 4 completed sets, notes, and elapsed duration with zero data loss. | Both |
| **TC-010** | FR-025, FR-026 | Active workout in progress. | 1. Attempt to delete a completed set.<br>2. Attempt to finish with 0 completed sets.<br>3. Attempt to finish with 2 pending sets remaining.<br>4. Attempt to abandon workout. | Set deletion shows confirmation or 5s Undo; 0-set finish is blocked with helpful prompt; pending sets prompt `Discard` vs `Mark Skipped`; abandon requires confirmation. | Both |
| **TC-011** | AC-006 / FR-027–030 | Active workout; auto-start timer ON (`90s` default, `180s` Squat override). | 1. Complete Squat Set 1.<br>2. Navigate to Exercise Library.<br>3. Tap `Pause`, wait 10s, tap `Resume`, tap `+15s`.<br>4. Lock screen for 60s and unlock.<br>5. Let timer hit `0:00`. | Timer starts at `180s`, stays visible in persistent bar across screens, pauses/resumes accurately, displays exact wall-clock remaining time ($\pm 1\text{ s}$) after unlock, and fires local alert at `0:00`. | Both (Alert caveat on Web background) |

### 3.4 Workout Summary & History (MVP)

| Test ID | Linked AC / FR | Preconditions | Test Steps | Expected Result | Platform |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-012** | AC-007 / FR-031–032 | Active session with: 1 Warm-up (`60×10`), 1 Working (`100×5`), 1 Skipped (`100×5`), 1 Bodyweight (`0×12`). | 1. Tap `Finish Workout`.<br>2. Inspect Workout Summary. | `Total Volume = 500 kg` (Warm-up & Skipped excluded; Bodyweight = `0 kg` labeled `"Bodyweight"`), `Completed Working Sets = 2`, `Total Working Reps = 17`. Matches `GTV-01`. | Both |
| **TC-013** | AC-008 / FR-034–036 | $\ge 3$ completed workouts in History. | 1. Search History by exercise name.<br>2. Open a historical workout and edit a set from `100 kg` to `105 kg`.<br>3. Delete a different historical workout (confirm). | Search filters accurately; edited workout recalculates `totalVolumeKg` immediately; deleted workout is permanently removed from History and Calendar view. | Both |

### 3.5 Phase 2: PRs, Overload Assistant, Analytics, Calculators, Alternatives, Portability & Billing

| Test ID | Linked AC / FR | Preconditions | Test Steps | Expected Result | Platform |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **TC-014** | AC-010 / FR-041–042 | Session 1 logged `80 kg × 5` working. | 1. Log Session 2 with Warm-up `100 kg × 5` and Working `90 kg × 5`.<br>2. Verify Summary PR badges.<br>3. Delete Session 2 from History.<br>4. Check PR table. | Warm-up `100 kg` does NOT trigger PR; Working `90 kg` triggers `MAX_WEIGHT` PR; deleting Session 2 deterministically restores `80 kg` PR (`GTV-10`). | Both |
| **TC-015** | AC-011 / FR-043–045 | Last session hit `3×12 @ 60 kg` on Compound lift (target `8–12`, 3 days ago). | 1. Start new session with same exercise.<br>2. Inspect suggestion chip.<br>3. Test `Accept`, `Ignore`, and `Disable Suggestions` in Settings.<br>4. Repeat with a 25-day gap. | Chip suggests `62.5 kg` with transparent reason (`GTV-07`) and non-medical disclaimer; `Accept` pre-fills target; `Disable` hides globally; 25-day gap suppresses suggestion (`GTV-08`). | Both |
| **TC-016** | AC-012 / FR-046–049 | Calculators screen open. | 1. e1RM: test `100×5`, `100×1`, `60×15`.<br>2. Plate Calc: test `100 kg` (20 kg bar), `61 kg` (20 kg bar), `15 kg` (20 kg bar).<br>3. Unit conversion: `135 lb` -> `kg` -> `lb`. | Matches `GTV-02` (`116.67`), `GTV-03` (`100.00`), `GTV-04` (`90.00` + high-rep warning), `GTV-05` (`[25, 15]`), `GTV-06` (`[20]`, remainder `1.0`), error on `15 kg < 20 kg`, zero drift on `GTV-09`. | Both |
| **TC-017** | FR-050–051 | Active workout with `"Barbell Bench Press"`. | 1. Tap `Find Alternative`.<br>2. Filter by `Dumbbell`.<br>3. Swap for *current session only*. | Shows chest alternatives with non-medical disclaimer; current session updates while underlying routine template remains unchanged. | Both |
| **TC-018** | AC-013 / FR-053–055 | Populated DB (routines, custom exercises, history, PRs). | 1. Export JSON backup & CSV.<br>2. Open CSV in spreadsheet viewer.<br>3. Trigger `Reset App Data` (type `DELETE`).<br>4. Import JSON backup (also test cross-platform Android -> Web).<br>5. Attempt importing a corrupted JSON file. | Reset clears 100% of local data; valid JSON import restores all records with identical volume/PR totals; corrupted JSON fails safely leaving local DB untouched. | Both |
| **TC-019** | AC-014 / MON-001–004 | Free-tier Android build with 3 active routines. | 1. Tap `Create Routine` (4th routine).<br>2. Test while Offline -> tap Upgrade.<br>3. Go Online -> complete Play Billing test purchase.<br>4. Enable Airplane Mode -> relaunch app -> create 4th routine. | 4th routine shows paywall; offline upgrade shows clean connectivity notice; post-purchase cached entitlement unlocks 4th routine and advanced analytics 100% offline. | Android |

## 4. Non-Functional, OEM Timer, and Security QA Checklist

| Check ID | Category | Verification Procedure | Pass Threshold |
| :--- | :--- | :--- | :--- |
| **NFR-QA-01** | Cold Start (`NFR-001`) | Measure cold launch to interactive Dashboard across 5 runs on mid-range Android & cached mobile PWA. | $\le 1.5\text{ s}$ (Android) / $\le 2.0\text{ s}$ (Web) |
| **NFR-QA-02** | Scale & Latency (`NFR-002`, `NFR-010`) | Load synthetic fixture of `1,000` sessions / `20,000` sets; log a set and open Analytics + History search. | Set commit $\le 150\text{ ms}$; Analytics/Search $\le 500\text{ ms}$ |
| **NFR-QA-03** | OEM Timer Matrix (`RSK-003`) | Run 3-minute rest timer with screen locked on Stock Android, Samsung One UI, and Xiaomi HyperOS. | Foreground notification stays alive; alert fires within $\pm 2\text{ s}$ of `0:00` (with battery guidance if restricted). |
| **NFR-QA-04** | Battery & Size (`NFR-008`, `NFR-009`) | Profile 60-min active workout battery drain; inspect release AAB and PWA precache manifest. | Battery $\le 5\%$/hr; APK/AAB $\le 25\text{ MB}$; PWA precache $\le 5\text{ MB}$ |
| **NFR-QA-05** | Accessibility (`NFR-007`) | Run Android Accessibility Scanner & Lighthouse Accessibility audit; test `150%` system font scale and TalkBack/VoiceOver. | Contrast $\ge 4.5:1$, touch targets $\ge 44\text{ dp/px}$, zero clipped text or unlabeled buttons. |
| **SEC-QA-01** | Zero Data Transmission (`SEC-002`) | Proxy device traffic (e.g., Charles/mitmproxy) during onboarding, planning, logging, and summary. | **0 bytes** of workout, profile, or routine data transmitted to any external endpoint. |
| **SEC-QA-02** | XSS & Malicious Import (`SEC-006`) | Import JSON containing `<script>alert(1)</script>` in routine/note names and negative/NaN numbers. | Script tags escaped harmlessly as plain text on Web; out-of-bounds numbers rejected before DB write. |

## 5. Release Go/No-Go Exit Criteria

* **MVP Release Gate:** 100% pass on `TC-001`–`TC-013`, `GTV-01`, `GTV-09`, `NFR-QA-01`–`05`, and `SEC-QA-01`; zero P0/P1 defects; 100% Airplane Mode pass on Android and Web PWA.
* **Phase 2 Release Gate:** 100% pass on `TC-014`–`TC-019`, `GTV-01`–`GTV-10`, cross-platform Android <-> Web JSON round-trip, and Google Play Billing sandbox purchase/restore verification.

## 6. End-to-End User Walkthrough Script (Gym-Floor UAT Simulation)

Use this single continuous 15-minute script to validate the full user experience end-to-end before release sign-off.

### Act 1: Cold Install & Setup (Online -> Offline Transition)
1. **Install & Launch:** Install GymLedger on an Android device (or open the Web PWA URL and select *Add to Home Screen*). Verify cold launch opens Onboarding in $< 2\text{ s}$ with no login screen.
2. **Onboarding:** Enter `"Priya"` (optional), select `Intermediate`, `Hypertrophy`, `kg`, `4 days/week`, and choose `Start Blank`. Confirm arrival on Dashboard empty state.
3. **Go Offline:** Turn on **Airplane Mode** now. Keep Airplane Mode ON for Acts 2 through 5.

### Act 2: Building a Routine
4. **Create Routine:** From the Dashboard empty state, tap **Create Your First Routine**. Name it `"Upper Body A"` (`Upper/Lower` split).
5. **Add & Configure Exercises:**
   * Search `"Bench"` -> filter `Chest` + `Barbell` -> add **Barbell Bench Press** (`3 sets × 8–10 reps`, `60 kg`, `120s` rest).
   * Search `"Row"` -> add **Seated Cable Row** (`3 sets × 10–12 reps`, `45 kg`, `90s` rest).
   * Search `"Lateral"` -> add **Dumbbell Lateral Raise** (`3 sets × 12–15 reps`, `7.5 kg`, `60s` rest).
6. **Reorder & Schedule:** Drag **Seated Cable Row** above **Barbell Bench Press** and back again to verify ordering. Assign `"Upper Body A"` to today's weekday and tap **Save**. Return to Dashboard and confirm `"Upper Body A"` appears as Today's Planned Workout.

### Act 3: Active Gym Session (Logging, Timer, Swap & Crash Recovery)
7. **Start Workout:** Tap **Start Upper Body A** on Dashboard.
8. **Log Warm-Up & Working Sets:**
   * On **Barbell Bench Press**, mark Set 1 as `Warm-up`, enter `40 kg × 10`, and tap Complete. Verify rest timer does/doesn't interfere and warm-up badge is distinct.
   * On Set 2 (`Working`), enter `60 kg × 10` and tap Complete. Verify the persistent bottom Rest Timer auto-starts at `2:00` (`120s` override).
9. **Background Timer Check:** Navigate to the **Exercise Library** tab while the timer counts down, then lock the phone screen for 30 seconds. Unlock and confirm the timer shows `~1:25–1:30` (exact wall-clock delta). Tap `+15s`, then tap `Skip`.
10. **Simulate Crash Recovery:** Complete Set 3 (`60 kg × 10`) and Set 4 (`60 kg × 10`). Now **force-kill the app** (or close the browser tab). Reopen GymLedger -> verify the **"Resume Active Workout"** prompt appears -> tap **Resume** -> confirm all 4 sets on Barbell Bench Press are intact.
11. **Mid-Workout Equipment Swap (Phase 2):** Suppose the Cable Row machine is occupied. Tap **Find Alternative** on Seated Cable Row -> filter `Dumbbell` -> select **One-Arm Dumbbell Row** -> choose *Swap for This Session Only*. Log `3 × 12 @ 20 kg`.
12. **Skip & Finish:** Mark Dumbbell Lateral Raise Set 1 `Skipped`, complete Sets 2–3 (`7.5 kg × 15`), add workout note `"Bench felt strong"`, and tap **Finish Workout**.

### Act 4: Post-Workout Summary, History & Typo Recalculation
13. **Verify Summary:** Inspect the Workout Summary screen. Confirm:
    * Warm-up set (`40×10`) and Skipped set are excluded from `Total Volume`.
    * Bench (`3×10×60 = 1,800 kg`) + Row (`3×12×20 = 720 kg`) + Lateral Raise (`2×15×7.5 = 225 kg`) = **`2,745 kg` Total Volume**.
    * New PR badges appear (Phase 2).
14. **Edit Historical Typo:** Go to **History**, open `"Upper Body A"`, accidentally edit Bench Set 2 to `600 kg` -> save (verify volume & PR jump), then correct it back to `60 kg` -> save. Confirm volume returns to `2,745 kg` and the false `600 kg` PR disappears completely.

### Act 5: Progressive Overload (Session 2) & Calculators (Phase 2)
15. **Verify Overload Suggestion:** Start `"Upper Body A"` a second time. Confirm Bench Press shows `Prev: 60 kg × 10` inline and surfaces the transparent rule chip: *"Hit all working sets at 10 reps last session — consider 62.5 kg × 8–10 today."* Tap **Accept** and verify target updates to `62.5 kg`.
16. **Verify Barbell Plate Calculator:** Open the **Barbell Plate Calculator**, enter `62.5 kg` (20 kg bar), and confirm per-side plate breakdown `[20, 1.25]` kg. Abandon this test session (verify confirmation prompt).

### Act 6: Backup Export, Wipe & Cross-Platform Restore (Phase 2)
17. **Export:** Open **Settings -> Data Management -> Export Full Backup (JSON)** and save `gymledger_backup_YYYYMMDD.json`. Also export **CSV** and verify clean columns.
18. **Destructive Wipe:** Tap **Reset App Data**, type `DELETE`, and confirm the app resets cleanly to First-Launch Onboarding with 0 workouts.
19. **Restore & Parity Check:** Skip onboarding, go to **Settings -> Import Backup (JSON)**, select the exported file (optionally transfer it to the **Web PWA** to test Android -> Web portability), review the preview (`1 routine, 1 workout`), and tap **Import**. Confirm `"Upper Body A"`, workout history, notes, and `2,745 kg` volume restore identically.