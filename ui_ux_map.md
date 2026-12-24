# UI/UX Screen Map and Wireframe Specification: GymLedger

## 1. Document Control and UX Design Principles

| Attribute | Details |
| :--- | :--- |
| **Document Title** | GymLedger — UI/UX Screen Map & Wireframe Specification |
| **Version** | 1.0 |
| **Date** | December 24, 2026 |
| **Upstream Baselines** | GymLedger BRD v1.0, HLD v1.0, LLD v1.0 |
| **Design Systems** | Android: Material 3 (Jetpack Compose) \| Web/PWA: Responsive Token-Matched UI |
| **Scope** | Navigation architecture, design tokens, and zone-by-zone wireframe specs for Onboarding, Dashboard, Workout Planner, Active Workout Logger, Rest Timer, and Workout Summary. |

### Core Gym-Floor UX Principles
1. **Thumb-Zone Ergonomics:** Primary actions (*Start Workout*, *Complete Set*, *+2.5 / -2.5*, *Skip Rest*) live in the bottom 55% of the mobile viewport for one-handed use between sets.
2. **Three-Tap Set Logging (`BR-004`):** Pre-filled previous-session values allow a lifter to adjust weight/reps and mark a set complete in $\le 3$ interactions.
3. **Zero Blocking Spinners (`NFR-003`):** Every interaction renders optimistically in $\le 100\text{ ms}$ with immediate local persistence.
4. **High-Contrast Gym Readability (`NFR-007`):** Default dark-mode-ready palette with WCAG 2.1 AA contrast ($\ge 4.5:1$ text, $\ge 3:1$ controls), tabular numerals (`font-variant-numeric: tabular-nums`) for aligned weights/timers, and minimum touch targets of $44 \times 44\text{ dp/px}$ ($48\text{ dp}$ preferred on active set controls).

### Core Design Tokens

| Token Category | Specification |
| :--- | :--- |
| **Typography** | Sans-serif system stack (Roboto on Android, Inter/System UI on Web). Scale: Display `28 sp` (Timer/KPI), Title `20 sp` (Screen Header), Section `16 sp` Bold, Body `14 sp`, Numeric Input `18 sp` Bold Tabular, Caption `12 sp`. Supports `150%` dynamic font scaling without clipping. |
| **Semantic Colors** | Primary Action (High-contrast Electric Blue / Emerald), Completed Set Surface (Subtle Green tint `#1E3A2F` dark / `#E8F5E9` light), Warm-up Badge (Amber), Skipped Set (Muted Gray), Destructive/Abandon (Crimson Red), PR Highlight (Gold). |
| **Spacing & Grid** | `4 dp/px` base grid; `16 dp` outer screen margins; `12 dp` card padding; `8 dp` vertical gap between set rows. |

## 2. Global Navigation Architecture and Screen Map

### Screen Flow Diagram

```mermaid
flowchart TD
    Launch["App Launch"] --> CheckOnb{"Onboarding Done?"}
    CheckOnb -- No --> Onb["SCR-01..04: Onboarding (4 Steps / Skip)"]
    Onb --> Dash
    CheckOnb -- Yes --> CheckCrash{"IN_PROGRESS Session?"}
    CheckCrash -- Yes --> Recovery["SCR-09B: Resume Workout Banner / Modal"]
    Recovery --> Logger
    CheckCrash -- No --> Dash["SCR-05: Dashboard (Tab 1)"]

    subgraph PrimaryTabs["Primary Navigation (Mobile Bottom Bar / Desktop Sidebar)"]
        Dash
        Planner["SCR-06: Workout Planner (Tab 2)"]
        History["History & Analytics (Tab 3)"]
        Library["Exercise Library (Tab 4)"]
        Settings["Settings & Data (Tab 5)"]
    end

    Dash -->|"Start Planned / Empty"| Logger["SCR-09: Active Workout Logger"]
    Planner -->|"Create / Edit"| PlanEdit["SCR-07: Routine Editor"]
    PlanEdit -->|"Assign Days"| Sched["SCR-08: Schedule Configurator"]
    Planner -->|"Start Routine"| Logger

    Logger <-->|"Persistent Overlay"| TimerBar["CMP-01: Rest Timer Dock"]
    TimerBar <-->|"Expand"| TimerSheet["CMP-02: Rest Timer Sheet"]
    Logger -->|"Swap Exercise (P2)"| AltSheet["Exercise Alternatives Sheet"]
    Logger -->|"Finish Workout"| Summary["SCR-10: Workout Summary"]
    Summary -->|"Done"| Dash
```

### Navigation Shell Behavior
* **Mobile (`< 600 dp/px`):** 5-item bottom navigation bar (`Home`, `Plans`, `History`, `Exercises`, `Settings`). Hidden when inside full-screen **Active Workout Logger** (`SCR-09`); users can minimize `SCR-09` into a sticky top/bottom `"Workout in Progress — 14:22"` pill to browse Library or Calculators without ending the session.
* **Tablet / Desktop (`>= 600 px`):** Persistent left navigation rail (`72 px` icon rail on tablet; `240 px` labeled sidebar on desktop). Active Workout Logger expands to a 2-column layout (Left: Exercise & Set Table; Right: Rest Timer, Previous History & Notes).

## 3. Screen Specification: First-Launch Onboarding (`SCR-01` – `SCR-04`)

*Goal:* Complete or skip in $< 45\text{ seconds}$ with zero login/registration (`FR-001` – `FR-004`).

| Step | Screen ID | Layout & Controls | Validation & Defaults |
| :--- | :--- | :--- | :--- |
| **Step 1: Welcome & Level** | `SCR-01` | Top bar: Progress indicator (`1/4`) + right-aligned `Skip` button. Hero headline (*"Your offline strength ledger"*). Optional text field: `Display Name` (max 50 chars). 3 single-select radio cards: `Beginner`, `Intermediate`, `Advanced`. Sticky bottom CTA: `Continue`. | `Skip` applies defaults (`Beginner`, `General Fitness`, `kg`, `3 days/wk`) and routes directly to `SCR-05`. |
| **Step 2: Goal & Units** | `SCR-02` | Progress (`2/4`) + `Back` / `Skip`. 4 single-select goal chips (`Strength`, `Hypertrophy`, `General Fitness`, `Endurance`). Segmented toggle: **Preferred Weight Unit** (`kg` \| `lb`). | Default `kg`, `General Fitness`. |
| **Step 3: Weekly Target** | `SCR-03` | Progress (`3/4`). Interactive 1–7 pill selector (*"How many days per week do you plan to train?"*). Helper caption noting this drives weekly consistency tracking. | Default `3 days/week`. |
| **Step 4: Starter Split** | `SCR-04` | Progress (`4/4`). Optional template cards: `Push/Pull/Legs (3/6d)`, `Upper/Lower (4d)`, `Full Body (3d)`, `Bro Split (5d)`, or `Start Blank`. Primary CTA: `Finish Setup`. | Selecting a template clones it into `workout_plans` locally; `Start Blank` leaves planner empty. |

## 4. Screen Specification: Dashboard (`SCR-05`)

### Zone-by-Zone Wireframe Layout (Populated State)

| Zone | Component & Content | Interaction & Edge States |
| :--- | :--- | :--- |
| **1. Top App Bar** | Greeting (`"Hi, Priya"` or `"GymLedger"` if no name) + subtle offline-ready indicator (no sync spinner) + quick Settings/Calculator icon. | — |
| **2. Alert / Recovery Slot** *(Conditional)* | **Priority A:** Active Workout Resume Banner (if `IN_PROGRESS` session exists).<br>**Priority B:** Missed Session Card (`FR-018`): *"Missed Upper Body A yesterday"* with 3 compact action chips: `Do Missed Today`, `Shift Week +1d`, `Skip`. | Dismissible; never blocks primary hero CTA. |
| **3. Hero Card: Today's Workout** | Displays scheduled routine name (e.g., `"Push Day A"`), exercise count (`5 exercises • Est. 45–60 min`), preview list of first 3 exercises, and full-width primary CTA: **`Start Workout`**. Secondary text button below: **`Quick Start Empty Workout`**. | On rest days, displays *"Rest Day — Recovery counts"* with `Start Any Routine` and `Quick Start Empty Workout` buttons. |
| **4. Weekly Schedule & Consistency Strip** | 7-day horizontal pill row (`M T W T F S S`) showing completed checkmarks, today highlight, and planned dots. Right side shows **`3 / 4 workouts this week`** and **`4-week streak`**. | Tapping any day previews that day's scheduled or completed workout. |
| **5. Recent Activity List** | Compact list of up to 3 most recent completed workouts (Title, Date, Duration, Total Volume). | Tapping a row opens that session's Historical Detail view. |
| **6. Phase 2 Summary Cards** *(Phase 2)* | Two side-by-side summary tiles: **Recent Personal Records** (latest 3 PR badges) and **Weekly Muscle Volume** (top 3 trained muscle groups). | Hidden in MVP; tapping navigates to Analytics tab. |

### New-User Empty State (`FR-008`)
When `completedSessions == 0`: Hide Zones 4, 5, and 6 completely. Replace Zone 3 with a clean Welcome Card containing 3 stacked action buttons: (1) **`Create Your First Routine`** (Primary), (2) **`Start a Quick Empty Workout`** (Secondary), and (3) **`Browse 100+ Exercises`** (Tertiary).

## 5. Screen Specification: Workout Planner (`SCR-06` – `SCR-08`)

### 5.1 Planner Overview (`SCR-06`)
* **Top Bar:** Title `"Workout Plans"` + `+ New Routine` button (and Free Tier counter pill `2 / 3 Active` when Phase 2 monetization is active).
* **Segment Filter:** `My Routines` \| `Starter Templates`.
* **Routine Cards:** Each card displays Routine Name, Split Tag (`Upper/Lower`), Assigned Schedule (`Mon, Thu` or `Rotation Day 1`), Exercise Count, Overflow Menu (`Edit`, `Duplicate`, `Schedule`, `Delete`), and a direct **`Start`** button.

### 5.2 Routine Editor (`SCR-07`)
* **Sticky Header:** `Cancel`, Title `"Edit Routine"`, Primary **`Save`** button (disabled with inline hint if name is empty or exercise count is 0).
* **Metadata Section:** Routine Name input (max 80 chars), Split Type dropdown (`PPL`, `Upper/Lower`, `Full Body`, `Bro Split`, `Custom`), Routine Notes expandable field.
* **Exercise Sequence List:**
  * Each exercise card features: Left drag handle (`≡`) + accessible Up/Down reorder buttons, Exercise Name + Equipment chip, Trash icon (remove), Target Sets stepper (`3`), Target Rep Range inputs (`8` – `12`), Optional Target Weight (`60 kg`), and Rest Override pill (`120s`).
* **Bottom Sticky Action:** **`+ Add Exercise`** button opening a searchable, multi-filter Exercise Picker bottom sheet (`Muscle`, `Equipment`, `Type`, plus `+ Create Custom Exercise`).

### 5.3 Schedule Configurator (`SCR-08`)
* **Mode Toggle:** `Fixed Weekdays` vs. `Rotating Sequence`.
* **Fixed Weekdays View:** 7 weekday rows (`Mon`–`Sun`), each tapping to assign a saved routine or `Rest Day`.
* **Rotating Sequence View:** Ordered list (`Day 1: Push`, `Day 2: Pull`, `Day 3: Legs`) with drag handles and helper text: *"Missed days automatically hold your place in the rotation."*

## 6. Screen Specification: Active Workout Logger (`SCR-09`)

This is the highest-frequency screen in GymLedger. Every control is engineered for zero friction under physical fatigue.

### Zone-by-Zone Wireframe Layout

| Zone | Component & Exact Controls | Ergonomic & Functional Rules |
| :--- | :--- | :--- |
| **1. Sticky Top Header** | Left: Minimize chevron (`v`, returns to tabs while keeping workout live). Center: Routine Name + live elapsed duration (`24:18`). Right: Prominent **`Finish`** button + overflow menu (`Add Workout Note`, `Plate Calculator`, `Abandon Workout`). | Zero accidental back-navigation loss; tapping system Back minimizes instead of abandoning. |
| **2. Exercise Card Header** | Exercise Name (tappable to view form instructions/mistakes), Pinned Exercise Note chip (editable), Overflow menu (`Find Alternative` [P2], `Set Rest Timer`, `Exercise History`, `Remove Exercise`). | Inline **Progressive Overload Chip (Phase 2)** appears right below header (e.g., *"Hit 3×12 @ 60 kg last time -> Try 62.5 kg"*) with `Accept` / `Dismiss` buttons. |
| **3. Set Logging Grid** *(Core Table)* | Column headers: `Set` \| `Previous` \| `kg` (or `lb`) \| `Reps` \| `[RPE/RIR]` *(optional)* \| `Done`.<br>**Each Set Row (`min-height: 52 dp`):**<br>• **Set Badge (`44×44`):** Displays `1`, `2`, `3` (Working) or amber `W` (Warm-up). Tapping toggles `Working <-> Warm-up <-> Skipped`.<br>• **Previous Column:** Muted read-only reference (`60 × 10` or `—`). Tapping pre-fills current row.<br>• **Weight Input:** Numeric box (`18 sp` bold tabular) pre-filled with previous/target placeholder; tapping focuses numeric keypad + opens quick stepper bar (`-2.5`, `+2.5`, `-1.25`, `+1.25`).<br>• **Reps Input:** Numeric box (`18 sp` bold tabular) with quick `-1` / `+1` steppers.<br>• **Complete Checkmark (`48×48`):** 1-tap toggle. On complete: row highlights green, haptic tick fires, atomic DB write executes, and Rest Timer auto-starts (`FR-027`). | Swipe-left on set row (or overflow icon) deletes set -> triggers confirmation or 5s `Undo` snackbar (`FR-025`).<br>**Desktop Web Shortcuts:** `Tab` moves Weight -> Reps -> Checkmark; `Enter` completes set and advances focus to next set. |
| **4. Exercise Footer** | Full-width subtle **`+ Add Set`** button (clones previous set's weight/reps as defaults). | — |
| **5. Bottom Scroll Footer** | **`+ Add Exercise`** button (for unplanned additions mid-workout) and **`Abandon Workout`** (red ghost button, requires confirmation dialog). | — |
| **6. Persistent Rest Timer Dock** | Docked directly above keyboard/bottom edge whenever timer is `RUNNING` or `PAUSED` (`CMP-01`). | Never covers the active set row being typed into (scroll padding auto-adjusts). |

### Active Logger Modals & States
* **Crash Recovery Modal (`SCR-09B`):** Triggered on app launch when an `IN_PROGRESS` session exists. Displays *"Unfinished workout found: Upper Body A (4 sets logged at 6:15 PM)"* with **`Resume Workout`** (Primary) and **`Discard Session`** (Destructive, requires confirm).
* **Finish Workout Validation Modal (`FR-026`):**
  * If `0` completed sets: Blocks finish and offers `Continue Logging` or `Abandon Workout`.
  * If `> 0` pending sets remain: Prompts `Discard Uncompleted Sets & Finish` vs. `Mark Pending as Skipped & Finish`.

## 7. Component Specification: Rest Timer (`CMP-01` & `CMP-02`)

### 7.1 Collapsed Persistent Dock (`CMP-01`)
* **Height:** `56 dp/px`, floating pill or full-width bottom bar with linear progress indicator along top edge.
* **Elements:** Left: Countdown clock (`01:42`, bold tabular) + current exercise label. Right: `-15s` button, `+15s` button, `Skip` button. Tapping the clock body expands `CMP-02`.
* **Cross-Screen Persistence:** Remains anchored across `Dashboard`, `Exercise Library`, and `Calculators` while an active workout is minimized.

### 7.2 Expanded Rest Timer Sheet (`CMP-02`)
* **Center Visual:** Circular countdown ring (`220 dp` diameter) with large `36 sp` tabular readout (`01:42`) and `"Next: Set 3 — 60 kg × 10"` context cue.
* **Primary Controls:** `-15s`, `Pause / Resume` (primary `56 dp` circle), `+15s`.
* **Secondary Row:** `Reset` and `Skip Rest`.
* **Quick Preset Chips:** `30s`, `60s`, `90s`, `120s`, `180s` (tapping immediately resets countdown to preset).
* **Platform Disclosures:**
  * *Android Foreground Notification:* Ongoing low-priority notification displaying live native countdown chronometer + `Skip` and `+15s` action buttons; fires high-priority chime/vibrate alert at `0:00`.
  * *Web/PWA Notice:* If notification permission is denied or on iOS Safari mobile browser, renders a subtle 1-line caption at bottom of sheet: *"Keep screen awake or tab open for audio alerts; timer stays accurate if backgrounded."*

## 8. Screen Specification: Post-Workout Summary (`SCR-10`)

| Zone | Component & Content | Rules & Edge Cases |
| :--- | :--- | :--- |
| **1. Celebration Header** | Workout Name, Date & Time, Total Duration (`52 min`), and Phase 2 **New PR Banner** (e.g., `"2 New Personal Records!"` with gold badge list) if achieved. | Calm, motivating copy—no exaggerated outcome claims. |
| **2. 4-Card KPI Grid** | `Total Volume` (`2,745 kg`), `Working Sets` (`8`), `Working Reps` (`96`), `Exercises` (`3`). Phase 2 adds delta badge vs. previous session of same routine (`+180 kg`). | Strictly excludes `Warm-up` and `Skipped` sets (`FR-032`). |
| **3. Exercise Breakdown List** | Per-exercise card listing each completed working set (`60 kg × 10`, `60 kg × 10`), exercise subtotal volume, inline PR pill (Phase 2), and subtle muted count of excluded warm-up/skipped sets (e.g., *"+1 warm-up set excluded from volume"*). Bodyweight exercises display `"Bodyweight"` instead of `0 kg`. | — |
| **4. Workout Notes & Done CTA** | Editable workout notes box (allows post-session reflection) + sticky bottom **`Done`** button returning to Dashboard. | — |

## 9. Responsive Breakpoint and Accessibility Matrix

| Attribute | Mobile (`< 600 dp/px`) | Tablet (`600–1024 px`) | Desktop Web (`> 1024 px`) |
| :--- | :--- | :--- | :--- |
| **Navigation** | 5-tab Bottom Bar | Left Navigation Rail (`72 px`) | Left Sidebar (`240 px`) |
| **Dashboard Grid** | Single-column vertical stack | 2-column grid (Hero + Schedule top; Recent + Stats bottom) | 2-column dashboard (`max-width: 1120 px` centered) |
| **Active Workout Logger** | Single-column exercise cards + bottom Timer Dock | Single-column wide set table + bottom Timer Dock | Split pane: Left `65%` Set Table; Right `35%` Rest Timer + Exercise History/Notes |
| **Input Ergonomics** | Numeric soft keypad + large `+`/`-` steppers | Touch + hardware keyboard | Full keyboard Tab/Enter flow + hover tooltips |
| **Screen Reader Labels** | Every checkmark announces `"Mark Set 2 of Barbell Bench Press, 60 kilograms for 10 reps, complete"`. Timer announces remaining time on focus, never spamming live-region updates every second (announces at `0:10` and `0:00` only). | Same | Same + full ARIA landmark roles (`nav`, `main`, `dialog`) |