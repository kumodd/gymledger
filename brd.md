# Business Requirements Document (BRD): GymLedger

## 1. Document Control and Version History

| Attribute | Details |
| :--- | :--- |
| **Document Title** | GymLedger — Business Requirements Document (BRD) |
| **Product Name** | GymLedger |
| **Product Category** | Consumer Fitness & Strength-Training Workout Tracker |
| **Version** | 1.0 (Baseline Implementation-Ready Draft) |
| **Status** | Ready for Stakeholder Review (Product, UX, Android, Web, QA) |
| **Date** | December 24, 2026 |
| **Prepared By** | Product Management & Business Analysis |
| **Target Platforms** | Native Android (Kotlin/Jetpack Compose) & Web / Installable PWA (React/TypeScript) |

### Version History

| Version | Date | Author | Summary of Changes |
| :--- | :--- | :--- | :--- |
| 0.1 | 2026-12-24 | Product / BA | Initial requirements synthesis across all 14 functional modules and constraints. |
| 1.0 | 2026-12-24 | Product / BA | Completed consistency review, resolved zero-backend KPI/billing alignment, finalized IDs and Traceability Matrix. |

## 2. Executive Summary

**GymLedger** is an offline-first, privacy-respecting gym and strength-training workout tracker engineered for Android and Web (installable Progressive Web App). It enables gym-goers to plan routines, log sets, repetitions, and weights in seconds between sets, manage rest timers, track personal records, and analyze strength progression—entirely on-device.

Unlike cloud-dependent fitness platforms that require account registration, continuous internet connectivity, and recurring server infrastructure, GymLedger operates with **zero custom backend servers, zero cloud databases, zero mandatory accounts, and zero paid AI APIs**. All user data is stored locally using SQLite/Room on Android and IndexedDB on the Web.

Monetization follows a non-intrusive freemium model (no advertisements, no cloud paywalls) anchored by tentative India-first pricing hypotheses (₹79–₹129/month, ₹499–₹799/year, ₹999–₹1,499 lifetime). Development is structured across three releases: **MVP** (core offline planning, logging, rest timer, history, and summary), **Phase 2** (personal records, progressive overload assistant, analytics, exercise alternatives, and JSON/CSV export/import), and **Phase 3** (optional on-device intelligence).

## 3. Product Overview

| Field | Specification |
| :--- | :--- |
| **Product Name** | GymLedger |
| **Category** | Fitness and Gym Workout Tracking Application |
| **Tagline** | *Your personal strength-training and gym progress tracker.* |
| **Core Value Proposition** | Fast, frictionless, 100% offline workout logging and strength progression tracking with full local data ownership. |
| **Architecture Posture** | Local-first, serverless consumer application; static hosting only for Web/PWA distribution. |
| **Platforms** | Android (Native: Kotlin, Jetpack Compose, Room/SQLite) and Web/PWA (React, TypeScript, Service Workers, IndexedDB). |

## 4. Business Context and Problem Statement

### Problem Statement
Gym users frequently train in basements, commercial gyms, or areas with poor or unstable cellular connectivity. Existing workout trackers commonly suffer from:
1. **Connectivity Friction:** Mandatory logins, slow cloud sync spinners, or blocked access when offline.
2. **High Interaction Overhead:** Cluttered interfaces requiring excessive taps between sets, breaking training focus.
3. **Privacy & Subscription Fatigue:** Forced account creation, invasive telemetry, ad-heavy free tiers, or high subscription fees tied to cloud features users do not need.
4. **Fragmented Tracking:** Many lifters still fall back to paper notebooks or generic note apps, losing automated volume calculations, rest timers, and historical progression visibility.

### Business Opportunity
By delivering a fast, offline-first strength ledger with zero backend operating costs, GymLedger achieves near-zero marginal infrastructure cost per user. This enables sustainable, accessible India-first freemium pricing while establishing a modular foundation for a broader offline-first consumer fitness product family.

## 5. Product Vision and Objectives

### Product Vision
To become the most reliable, fastest, and most privacy-respecting personal strength-training ledger for everyday gym users—delivering structured planning, effortless set logging, and transparent progress insights without requiring cloud infrastructure, accounts, or paid AI services.

### Strategic Objectives
1. **Consistent Logging:** Enable users to record workouts reliably in any gym environment regardless of network status.
2. **Speed at the Rack:** Minimize interaction time during active workouts so logging a set takes seconds.
3. **Visible Progression:** Surface historical performance, training volume, and personal records clearly to reinforce habit formation.
4. **Habit Reinforcement:** Encourage consistent gym attendance through clear schedules, streaks, and non-intrusive feedback.
5. **Transparent Insights:** Provide personalized, rule-based, non-medical progression suggestions grounded strictly in user-recorded data.
6. **Zero-Backend Economics:** Operate with no mandatory user accounts, cloud databases, or recurring API/server costs.
7. **Sustainable Monetization:** Establish a clean freemium tier structure with optional premium analytics and planning tools.
8. **Portfolio Scalability:** Architect local data schemas and UX patterns cleanly enough to anchor a future suite of offline-first fitness apps.

## 6. Scope and Out-of-Scope Items

### In Scope
* **MVP:** First-launch onboarding, local profile/preferences, offline exercise library, custom workout planner & scheduler, high-speed active workout logger, rest timer, workout summary, workout history, local persistence (Room/IndexedDB), and full offline operation on Android and Web/PWA.
* **Phase 2:** Personal records engine, rule-based progressive overload assistant, progress analytics & muscle-group distribution, gym calculators, exercise alternatives, JSON/CSV export and import, and freemium monetization entitlements.
* **Phase 3:** Optional, user-triggered on-device AI/NLP enhancements (e.g., offline voice logging, natural-language workout parsing, local summaries) using zero paid cloud APIs.

### Explicitly Out of Scope
* Custom backend servers, cloud databases, or server-side workout processing.
* Mandatory user registration, email/password authentication, or social login.
* Automatic real-time cross-device synchronization (manual JSON export/import is the supported portability mechanism).
* Social feeds, leaderboards, community forums, or coach-client messaging.
* Video recording, video uploading, or cloud media hosting.
* Paid third-party LLM/AI APIs or mandatory subscription data APIs.
* Wearable OS companion apps (Wear OS / Apple Watch) and Apple iOS native builds (deferred to future considerations).
* Medical advice, injury rehabilitation protocols, nutrition/calorie tracking, or guaranteed training outcome claims.
* Third-party ad networks.

## 7. Stakeholder Analysis

| Stakeholder | Role / Interest | Key Concerns | Engagement Level |
| :--- | :--- | :--- | :--- |
| **Product Owner / Founder** | Product vision, scope, monetization, roadmap ownership | Zero-backend cost structure, India-first pricing viability, retention, clean MVP launch | Decision Maker |
| **End Users (Gym-Goers)** | Daily workout planning, logging, and progress tracking | Speed between sets, offline reliability, zero data loss, clear progression | Primary Beneficiary |
| **UI/UX Designer** | Information architecture, touch/keyboard ergonomics, accessibility | One-handed gym usability, low cognitive load, Android/Web visual consistency | Core Contributor |
| **Android Developer** | Native Kotlin/Compose app, Room DB, foreground timers, Play Billing | Background timer reliability under OEM battery limits, startup speed, DB migrations | Core Contributor |
| **Web / PWA Developer** | React/TypeScript SPA, Service Workers, IndexedDB, responsive UI | Offline caching, storage eviction mitigation, mobile browser keyboard handling | Core Contributor |
| **QA Engineer** | Functional, offline, calculation, persistence, and edge-case testing | Formula accuracy, crash recovery during active workouts, cross-platform parity | Core Contributor |
| **App Store / Platform Gatekeepers** | Google Play Store review & billing compliance | Play Billing policy compliance, foreground service permission justification, privacy disclosures | Regulatory / External |

## 8. Target Audience and User Personas

### Audience Segmentation Strategy
* **Initial Target Audience (MVP & Phase 2):** Beginner and Intermediate gym users, plus Busy Students/Working Professionals who train 3–5 days/week and need fast, distraction-free offline logging.
* **Secondary / Expanding Audience (Phase 2 & Phase 3):** Regular Bodybuilding Enthusiasts and Strength-Training Enthusiasts who demand granular volume analytics, RPE/RIR tracking, barbell plate math, and multi-routine periodization.

### User Personas

| Persona | Profile & Behavior | Goals | Challenges & Pain Points | Expected Features & Product Expectations |
| :--- | :--- | :--- | :--- | :--- |
| **1. Beginner Gym User** ("Rohan", 21, college student) | Trains 3x/week; follows basic Push/Pull/Legs or Full Body routines; unsure of exercise form and starting weights. | Build a consistent gym habit; learn proper exercise execution; avoid feeling lost on the gym floor. | Overwhelmed by complex apps; forgets last week's weights; poor gym Wi-Fi; intimidated by crowded equipment. | Guided onboarding, clear exercise instructions & common mistakes, simple routine templates, exercise alternatives when machines are occupied. Expects an uncluttered, non-intimidating UI. |
| **2. Intermediate Gym User** ("Priya", 27, software engineer) | Trains 4x/week (Upper/Lower); tracks progressive overload intentionally; uses phone between sets. | Increase strength steadily; track weekly volume and PRs; finish workouts within 60 minutes. | Slow apps that require login/sync; tedious weight/rep entry; losing track of rest periods. | Pre-filled previous session numbers, 1-tap set completion, auto-start rest timer, PR alerts, progressive overload suggestions. Expects sub-second responsiveness. |
| **3. Regular Bodybuilding Enthusiast** ("Vikram", 31, fitness enthusiast) | Trains 5–6x/week (PPL or Bro Split); focuses on hypertrophy, high set counts, and muscle-group balance. | Maximize target muscle volume; balance weekly sets per muscle group; track rep PRs and RIR. | Generic trackers ignore warm-up vs. working sets; hard to spot undertrained muscle groups or compare sessions. | Warm-up vs. working set tagging, RIR/RPE logging, muscle-group distribution charts, exercise-level notes, flexible routine duplication. Expects accurate volume math and zero data loss. |
| **4. Strength-Training Enthusiast** ("Arjun", 29, powerlifting hobbyist) | Trains 4x/week focused on compound lifts (squat, bench, deadlift, overhead press); tracks heavy singles to 5-rep sets. | Hit new 1RM and rep-max PRs; load barbells accurately; manage 3–5 minute rest intervals. | Manually calculating barbell plate loading; forgetting rest timer when switching apps; inaccurate 1RM estimates on high reps. | Barbell plate calculator, e1RM tracking, exercise-specific long rest timers, kg/lb conversion, detailed lift history. Expects mathematical transparency and reliable background timer alerts. |
| **5. Busy Student / Working Professional** ("Neha", 25, analyst) | Trains 3–4x/week early morning or late evening on tight schedules; occasionally skips or shifts workout days. | Stay consistent despite unpredictable work/exam schedules; get in and out of the gym efficiently. | Rigid calendar schedules that break when a day is missed; wasting time setting up workouts on the spot. | Quick-start unplanned workouts, flexible rescheduling/skipping without losing routine order, weekly consistency tracker, fast local startup. Expects zero friction and reliable offline access. |

## 9. Business Requirements

| ID | Requirement | Priority | Release |
| :--- | :--- | :--- | :--- |
| **BR-001** | GymLedger shall operate 100% offline for all core workout planning, logging, timing, and history workflows without requiring internet connectivity. | Must Have | MVP |
| **BR-002** | GymLedger shall require zero mandatory user account creation, login, or external authentication to access free-tier functionality. | Must Have | MVP |
| **BR-003** | GymLedger shall incur zero recurring custom backend server, cloud database, or paid third-party AI API operating costs. | Must Have | MVP |
| **BR-004** | GymLedger shall minimize active-workout logging friction so an experienced user can log a completed set in 3 or fewer interactions. | Must Have | MVP |
| **BR-005** | GymLedger shall support both Native Android and Web (installable PWA) platforms with consistent core domain logic and calculation formulas. | Must Have | MVP |
| **BR-006** | GymLedger shall retain all user workout records locally and provide user-initiated data portability (JSON/CSV export and JSON import) to mitigate local-only storage risks. | Should Have | Phase 2 |
| **BR-007** | GymLedger shall deliver transparent, rule-based strength progression insights and calculators without making medical claims or guaranteeing physical outcomes. | Should Have | Phase 2 |
| **BR-008** | GymLedger shall implement a non-intrusive freemium business model (zero third-party advertisements) supporting India-first pricing tiers without requiring a custom backend. | Should Have | Phase 2 |
| **BR-009** | GymLedger shall structure its local data model and feature modules cleanly so future optional on-device AI capabilities and companion fitness apps can be added without breaking core workflows. | Could Have | Phase 3 |

## 10. Functional Requirements

### 10.1 Onboarding and User Profile

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-001** | On first launch, the app shall present a lightweight, skippable onboarding flow (maximum 4 steps) requiring no email, phone number, or account registration. | MVP |
| **FR-002** | Onboarding shall allow users to select: display name (optional), fitness experience level (`Beginner`, `Intermediate`, `Advanced`), primary training goal (`Strength`, `Hypertrophy`, `General Fitness`, `Endurance`), preferred weight unit (`kg` or `lb`), and weekly training frequency target (`1–7` days/week). | MVP |
| **FR-003** | Onboarding shall allow optional selection of a starter workout split template (e.g., Push/Pull/Legs, Upper/Lower, Full Body) or starting with a blank planner. | MVP |
| **FR-004** | The app shall strictly avoid collecting unnecessary personal or sensitive data (no date of birth, gender, body photos, health diagnoses, or precise location). | MVP |
| **FR-005** | Users shall be able to view and modify all profile preferences and workout defaults (default rest timer, unit system, default bar weight) at any time from Settings. | MVP |

### 10.2 Dashboard

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-006** | The Dashboard shall display: Today's scheduled workout (if any) with a direct "Start Workout" action, a "Quick Start Empty Workout" action, the current week's workout schedule strip, weekly completed workout count vs. target, and a list of the 3 most recent completed workouts. | MVP |
| **FR-007** | The Dashboard shall display a training consistency indicator (weekly goal completion count and current active weekly streak). | MVP |
| **FR-008** | For new users with zero workout history (empty state), the Dashboard shall hide empty charts/metrics and present clear contextual calls-to-action: "Create Your First Routine", "Start a Quick Workout", or "Browse Exercise Library". | MVP |
| **FR-009** | In Phase 2, the Dashboard shall add summary cards for recent Personal Records (latest 3 PRs) and a compact weekly training volume / muscle-group summary. | Phase 2 |

### 10.3 Exercise Library

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-010** | The app shall bundle an offline, locally stored seed Exercise Library containing at least 100 standard gym exercises across 10 categories: `Chest`, `Back`, `Shoulders`, `Biceps`, `Triceps`, `Legs`, `Glutes`, `Core`, `Full Body`, and `Cardio`. | MVP |
| **FR-011** | Each exercise record shall store: name, category, primary muscle group, secondary muscle groups (0 or more), required equipment (e.g., `Barbell`, `Dumbbell`, `Machine`, `Cable`, `Bodyweight`, `Kettlebell`, `Resistance Band`, `Other`), exercise type (`Compound`, `Isolation`, `Cardio`, `Bodyweight`, `Isometric`), starting position, step-by-step execution instructions, common technique mistakes, suggested rep range (e.g., `8–12`), and linked alternative exercise IDs. | MVP |
| **FR-012** | Users shall be able to search exercises by name (case-insensitive substring match) and filter simultaneously by muscle group, equipment, and exercise type. | MVP |
| **FR-013** | Users shall be able to create, edit, and archive custom exercises locally; custom exercises shall integrate identically with routines, logging, and analytics. | MVP |

### 10.4 Workout Planner

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-014** | Users shall be able to create, edit, duplicate, archive, and delete custom workout routines (plans). Free-tier users may create up to 3 active custom routines; Premium users have unlimited routines (enforced upon Phase 2 monetization launch; unlimited during MVP). | MVP |
| **FR-015** | Within a routine, users shall be able to add exercises from the library, remove exercises, reorder exercises via drag-and-drop or up/down controls, define target sets, target rep range (single number or min–max), optional target weight, optional exercise-specific rest duration, and routine-level notes. | MVP |
| **FR-016** | The planner shall provide pre-built starter templates for common splits: `Push/Pull/Legs`, `Upper/Lower`, `Full Body`, `Bro Split`, and `Custom`. | MVP |
| **FR-017** | Users shall be able to assign routines to specific days of the week (e.g., Mon/Wed/Fri) or to a rotating sequence (Day 1 -> Day 2 -> Day 3). | MVP |
| **FR-018** | **Skipped / Rescheduled Session Behavior:** If a scheduled workout day passes without completion, the app shall mark it as `Skipped` (never auto-deleting the plan) and allow the user to either (a) perform the missed workout today ("Do Missed Session"), (b) shift the remaining weekly schedule forward by 1 day, or (c) continue with today's regularly scheduled workout. | MVP |

### 10.5 Active Workout and Workout Logger

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-019** | Users shall be able to start an active workout session from a scheduled routine, any saved routine, or as an unplanned ("Empty") workout. | MVP |
| **FR-020** | During an active session, users shall be able to add exercises, remove uncompleted exercises, reorder exercises, log weight and repetitions per set, add/delete sets, and mark each set as `Warm-up` or `Working` (and `Completed` or `Skipped`). | MVP |
| **FR-021** | Users shall be able to optionally record `RPE` (Rate of Perceived Exertion, 6.0–10.0 in 0.5 increments) or `RIR` (Reps in Reserve, 0–5 integers), plus exercise-level and workout-level notes. | MVP |
| **FR-022** | **Speed & Pre-fill Controls:** For each exercise in an active session, the logger shall display the user's most recent completed performance (e.g., `Prev: 60 kg × 10`) inline and optionally pre-fill input fields with the previous session's weight/reps (or routine target if no history exists) as editable placeholders/defaults. | MVP |
| **FR-023** | **Ergonomic Inputs:** Weight and rep inputs shall provide large touch targets ($\ge 44\text{ dp}$ / $44\text{ px}$), numeric keypad invocation, keyboard Tab/Enter navigation on desktop Web, and quick increment/decrement stepper controls (e.g., `-2.5 / +2.5 kg` or `-5 / +5 lb`, `-1 / +1 rep`). | MVP |
| **FR-024** | **Auto-Save & Crash Recovery:** Every set completion, edit, or note entry shall persist immediately to local storage (SQLite/IndexedDB). If the app crashes, is force-closed, or the browser tab refreshes, reopening GymLedger shall detect the `In-Progress` session and prompt the user to resume or discard it with zero lost logged sets. | MVP |
| **FR-025** | **Accidental Deletion Prevention:** Deleting a logged set with entered data, removing an exercise with completed sets, or abandoning an active workout shall require an explicit confirmation dialog or provide an immediate 5-second Undo snackbar. | MVP |
| **FR-026** | Users shall be able to explicitly `Finish Workout` (validating at least 1 completed set; prompting how to handle uncompleted sets: discard or mark skipped) or `Abandon Workout` (discarding the session after confirmation). | MVP |

### 10.6 Rest Timer

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-027** | Completing a set shall optionally auto-start a countdown rest timer (toggleable in Settings, enabled by default). | MVP |
| **FR-028** | Users shall be able to configure a global default rest duration (e.g., 90s), override rest durations per exercise (e.g., 180s for Barbell Squat, 60s for Bicep Curl), and select quick presets (`30s`, `60s`, `90s`, `120s`, `180s`) or adjust active timer by `-15s` / `+15s`. | MVP |
| **FR-029** | The timer shall support `Start`, `Pause`, `Resume`, `Skip`, and `Reset` controls and remain visible as a non-blocking persistent bar/pill while navigating across other app screens during an active workout. | MVP |
| **FR-030** | **Wall-Clock Accuracy & Alerts:** The timer shall calculate remaining time against a stored `targetEndTimestamp` (not tick counting) so sleep/background suspension never causes clock drift. When the timer reaches zero, it shall trigger a local notification/sound/vibration where permitted by the OS/browser (see Section 11 for platform-specific constraints). | MVP |

### 10.7 Workout Summary

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-031** | Immediately upon finishing a workout, the app shall display a Workout Summary screen showing: workout name, date, total duration (excluding paused time if applicable, or `endTime - startTime`), completed exercises count, completed working sets count, total working repetitions, total training volume, exercise-by-exercise breakdown, and workout notes. | MVP |
| **FR-032** | **Volume & Edge Case Rules:** Total training volume shall be computed strictly as $\sum (\text{Weight} \times \text{Reps})$ across `Completed` `Working` sets only. `Warm-up` sets, `Skipped` sets, `Incomplete` sets, cardio duration-only entries, and zero-weight bodyweight sets (unless external added weight is logged) shall contribute `0` to weight volume and be clearly labeled so totals are never distorted. | MVP |
| **FR-033** | In Phase 2, the Workout Summary shall highlight newly achieved Personal Records (PR badges) and show a delta comparison against the previous session of the same routine (e.g., `+320 kg volume vs. last Push Day`). | Phase 2 |

### 10.8 Workout History

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-034** | Users shall be able to browse all completed workouts in reverse chronological order and via a monthly calendar view highlighting training days. | MVP |
| **FR-035** | Users shall be able to filter history by date range or routine name, search history by exercise name or workout note, and open any historical workout to inspect full set-by-set details. | MVP |
| **FR-036** | Users shall be able to edit historical workout entries (weight, reps, set type, notes, duration) or delete a workout record (with confirmation). Editing or deleting a historical workout shall automatically recalculate affected analytics and Personal Records (Phase 2). | MVP |
| **FR-037** | Users shall be able to select two historical sessions of the same routine or exercise for side-by-side comparison. | Phase 2 |

### 10.9 Progress Analytics

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-038** | The app shall display time-series charts for: (a) Weight progression by exercise (heaviest working set and e1RM), (b) Total training volume per session/week, and (c) Weekly workout frequency and consistency streaks. | Phase 2 |
| **FR-039** | The app shall display a Muscle-Group Training Distribution breakdown (weekly completed working sets per primary muscle group, with optional 0.5x credit toggle for secondary muscle groups, clearly disclosed). | Phase 2 |
| **FR-040** | **Derived Metric Formulas & Disclaimers:** All derived analytics (e.g., e1RM, volume trends, consistency %) shall use documented deterministic formulas (Section 10.12) and display an inline disclaimer noting that estimated metrics (such as e1RM) are mathematical approximations, not guaranteed physical measurements. | Phase 2 |

### 10.10 Personal Records (PRs)

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-041** | For each exercise, the app shall automatically track 4 PR types across completed `Working` sets: (1) **Max Weight** (heaviest weight lifted for $\ge 1$ rep), (2) **Max Reps at Weight** (highest reps achieved at a specific weight), (3) **Estimated 1RM** (highest calculated e1RM from sets of $1–12$ reps), and (4) **Max Exercise Session Volume** (highest total working volume for that exercise in a single session). | Phase 2 |
| **FR-042** | **PR Exclusion & Integrity Rules:** `Warm-up` sets, `Skipped` sets, `In-Progress` or `Abandoned` workouts, and invalid entries ($\text{Weight} \le 0$ or $\text{Reps} \le 0$) shall never trigger PRs. If a historical workout holding a PR is edited or deleted, the PR engine shall deterministically recompute the next-best valid historical record. | Phase 2 |

### 10.11 Progressive Overload Assistant

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-043** | The app shall provide optional, rule-based progressive overload suggestions during workout planning and active logging based strictly on the user's last 2–4 completed sessions for that exercise. | Phase 2 |
| **FR-044** | **Transparent Rule Logic:**
* *Rep Progression:* If the user's previous working sets fell below the top of their target rep range (e.g., logged `8, 8, 7` for a `8–12` target), suggest keeping the same weight and aiming for `+1` rep on at least one set.
* *Weight Progression:* If the user met or exceeded the top of their target rep range across all working sets in the last session (or 2 consecutive sessions, configurable), suggest a small increment (`+2.5 kg` / `+5 lb` for compound lifts; `+1.25 kg` / `+2.5 lb` for isolation lifts).
* *Plateau Detection:* If both max weight and total working reps for an exercise remain unchanged across 3 consecutive completed sessions, surface a neutral observation ("Performance unchanged over last 3 sessions — consider reviewing rest, rep target, or exercise variation"). | Phase 2 |
| **FR-045** | Every suggestion shall display the exact underlying rule/data (e.g., *"Based on hitting 3×12 at 40 kg on Dec 20"*), include a non-medical disclaimer (never guaranteeing strength or hypertrophy), and allow the user to `Accept` (pre-fill target), `Ignore`, or globally `Disable Suggestions` in Settings. | Phase 2 |

### 10.12 Gym Calculators

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-046** | **Weight Conversion Calculator:** Convert between `kg` and `lb` using $1\text{ kg} = 2.20462\text{ lb}$ and $1\text{ lb} = 0.453592\text{ kg}$, rounded to 2 decimal places. Reject negative or non-numeric inputs. | Phase 2 |
| **FR-047** | **Barbell Plate Calculator:** Given a target total weight, barbell weight (default `20 kg` / `45 lb`, user-editable), and available plate inventory (default standard metric `[25, 20, 15, 10, 5, 2.5, 1.25]` kg or imperial `[45, 35, 25, 10, 5, 2.5]` lb), compute the greedy per-side plate breakdown. If the target is less than bar weight, display an error; if exact load is unachievable with available plates, display the closest achievable weight and remainder. | Phase 2 |
| **FR-048** | **Estimated 1RM Calculator:** Calculate e1RM using the Epley formula: $\text{e1RM} = w \times (1 + \frac{r}{30})$ for $r > 1$, and $\text{e1RM} = w$ for $r = 1$. Validate $w > 0$ and $1 \le r \le 30$; display a prominent accuracy warning when $r > 10$ (noting linear formulas lose reliability at high rep ranges). | Phase 2 |
| **FR-049** | **Training Volume Calculator:** Compute $\text{Sets} \times \text{Reps} \times \text{Weight}$ for quick ad-hoc planning; validate all inputs $> 0$. | Phase 2 |

### 10.13 Exercise Alternatives

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-050** | During routine planning or an active workout (e.g., when a machine is occupied), users shall be able to tap "Find Alternative" on any exercise to view matching local alternatives filtered by the same primary muscle group, exercise category, and available equipment. | Phase 2 |
| **FR-051** | Users shall be able to swap an exercise for the current session only or update the underlying routine template. The UI shall clearly state that alternatives are equipment/training-based equivalents, not medical or injury-rehabilitation substitutions. | Phase 2 |

### 10.14 Settings and Data Management

| ID | Requirement | Release |
| :--- | :--- | :--- |
| **FR-052** | Settings shall allow configuring: weight unit (`kg`/`lb`), default rest timer & auto-start toggle, notification sound/vibration preferences, theme (`Light`, `Dark`, `System`), RPE/RIR visibility toggle, progressive overload suggestions toggle, privacy notice, and app version/build info. | MVP |
| **FR-053** | **Data Export:** Users shall be able to export (a) a complete schema-versioned **JSON** backup (routines, custom exercises, workout history, PRs, settings) and (b) a flat **CSV** file of workout logs for external spreadsheet analysis. | Phase 2 |
| **FR-054** | **Data Import:** Users shall be able to import a GymLedger JSON backup file with schema validation, preview summary (record counts), and conflict-handling options (`Merge/Skip Duplicates` or `Replace All Local Data` with confirmation). Invalid or corrupted files shall fail safely without altering existing data. | Phase 2 |
| **FR-055** | **Local Data Deletion:** Users shall be able to delete all local workout data ("Reset App Data") via a two-step confirmation (e.g., typing `DELETE`), permanently clearing local Room/IndexedDB tables and resetting to onboarding. | MVP |

## 11. Platform Requirements

### Platform Architecture Summary

| Dimension | Android (Native) | Web / Installable PWA |
| :--- | :--- | :--- |
| **Technology Stack** | Kotlin, Jetpack Compose, Material 3 | React, TypeScript, Responsive CSS |
| **Local Persistence** | SQLite via Android Room (ACID transactions, relational integrity) | IndexedDB (via structured wrapper), Cache Storage API |
| **Offline Execution** | Native binary; 100% offline by default after install | Service Worker pre-caching app shell + static exercise seed data |
| **Screen Support** | Phones, foldables, tablets (adaptive Compose layouts) | Desktop, tablet, mobile browsers; installable home-screen PWA |

### Cross-Platform Consistency Matrix
* **Must Be Identical Across Both Platforms:** Domain data model (canonical entities & JSON export schema v1.0), seed exercise library content, volume/e1RM/PR/progressive overload formulas, unit conversion constants, and core user flows.
* **Platform-Specific Implementation & Realistic Limitations:**
  1. **Local Storage Persistence & Eviction:** Android Room data persists until app uninstall or manual app-data clear. Web/PWA IndexedDB is subject to browser storage quotas and OS eviction (notably Safari/WebKit clearing script-writable storage after prolonged inactivity unless installed to Home Screen and requesting `navigator.storage.persist()`). Web UI must prompt users periodically to export JSON backups.
  2. **Background Rest Timers & Notifications:** Android can run a Foreground Service with an ongoing notification (or exact alarms where granted) to alert the user reliably when the screen is locked—though aggressive OEM battery managers (Xiaomi MIUI/HyperOS, Samsung One UI, Vivo, Oppo) may still throttle background work unless users disable battery optimization. Web/PWA Service Workers are suspended when browsers are backgrounded or closed; Web rest timers must rely on wall-clock `targetEndTimestamp` recalculation upon tab focus, Web Audio/Notification APIs while active, and clearly inform users that background alerts are browser-dependent.
  3. **Input Ergonomics:** Android uses native soft-keyboard numeric layouts and haptic feedback. Web supports both touch targets on mobile browsers and full keyboard shortcuts (`Tab`, `Enter`, arrow keys) on desktop.
  4. **Monetization & Billing:** Android integrates directly with Google Play Billing Library (client-side cached entitlements). Web/PWA cannot use Play Billing and requires a separate client-verifiable licensing flow (see Section 17 and Section 25).

## 12. AI and Intelligent Feature Requirements

GymLedger's core functionality **must not depend on AI**. Conventional deterministic algorithms and rule-based logic shall be used wherever sufficient (including progressive overload, PR detection, calculators, and exercise alternatives). All AI features below are strictly **optional Phase 3 enhancements** running entirely on-device with zero paid cloud APIs.

| ID | Feature | User Problem Solved | Expected User Interaction | Is an AI Model Genuinely Necessary? | Possible On-Device Technology | Device & Performance Limitations | Privacy & Failure Handling | Target Release |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **AI-001** | **Offline Voice Workout Logging** | Hands are sweaty/chalky or holding equipment; typing weight/reps is inconvenient. | User taps mic button and speaks *"Bench press 60 kg for 8 reps"*; app displays parsed set for 1-tap confirmation. | **Partially.** On-device Speech-to-Text (STT) is needed for audio-to-text; parsing `"60 kg 8 reps"` should use deterministic regex/grammar rules rather than an LLM. | Android `SpeechRecognizer` (offline pack) or bundled Whisper-tiny/Vosk; Web Speech API (browser-dependent, often online—disable if strictly offline). | High RAM/battery impact for bundled Whisper models (40–150 MB download); noisy gym background music degrades accuracy. | Audio processed locally only, never uploaded. If STT fails or confidence is low, show raw transcript or fall back immediately to manual input. | Phase 3 |
| **AI-002** | **Natural-Language Workout Creation** | Building a multi-day routine manually takes multiple taps. | User types *"3 day full body dumbbell routine, 45 mins"* and reviews a generated draft plan. | **No for basic templates; optional for free-form text.** A rule-based template generator with equipment/day filters solves 80% of this without an LLM. Small local LLM only adds value for unstructured free-text parsing. | Deterministic template engine (preferred); optional quantized small on-device SLM (e.g., MediaPipe LLM Inference / WebGPU) if device supports it. | SLMs require 1–2 GB+ RAM and 500 MB–1.5 GB model download; impractical on budget Android phones or low-end browsers. | Explicit opt-in model download over Wi-Fi; zero data leaves device. On parse failure or unsupported device, fall back to guided template wizard. | Phase 3 |
| **AI-003** | **Local Workout Performance Summaries** | Users want plain-English weekly recaps instead of reading charts. | User taps "Weekly Recap" to read a 3-sentence summary of volume, PRs, and consistency. | **No.** Deterministic NLG templates (interpolating computed metrics, PRs, and streaks) produce faster, 100% accurate, hallucination-free summaries. | Rule-based template engine (MVP/Phase 2); optional local SLM paraphrasing only if desired in Phase 3. | Zero overhead with rule-based templates; local SLM introduces latency (3–10s) and hallucination risk on numbers. | 100% local computation. Never allow an LLM to compute numbers directly—only verbalize pre-verified metrics. | Phase 2 (Rule-based) / Phase 3 (Optional SLM) |
| **AI-004** | **Local Workout Recommendations** | Users want to know what weight/reps to attempt next or which muscle group is lagging. | Subtle inline card suggesting weight/rep progression or neglected muscle groups. | **No.** Transparent rule-based progressive overload and set-volume thresholds are safer, explainable, and preferred over opaque AI. | Deterministic rule engine (Section 10.11). | Negligible CPU/RAM; instant execution on all devices. | 100% local. User can dismiss or disable globally. | Phase 2 (Rule-based) |
| **AI-005** | **Natural-Language Search Across History** | Users want to ask *"When did I last deadlift over 100 kg?"* instead of applying multiple filters. | User types a query into History search; app returns matching sessions/sets. | **Partially.** Keyword/structured query parser handles most filters; lightweight on-device intent/entity parser can map phrases to local SQL/IndexedDB filters. | Rule-based query parser (regex + synonym dictionary) first; optional lightweight on-device NLU classifier (TFLite / ONNX Runtime Web). | Model size ~10–30 MB; latency < 200 ms. Must not degrade search on older Android devices. | Local query execution only. If intent cannot be mapped, gracefully fall back to standard keyword search with filter chips. | Phase 3 |

## 13. Data Requirements

### Core Entities

| ID | Entity | Purpose | Key Attributes & Types | Required / Optional & Validation Rules | Relationships |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **DATA-001** | **UserProfile** | Stores optional user training profile. | `id` (UUID), `displayName` (String), `experienceLevel` (Enum), `primaryGoal` (Enum), `weeklyTargetDays` (Int), `createdAt` (Timestamp) | `id`, `experienceLevel`, `primaryGoal` required; `displayName` optional ($\le 50$ chars); `weeklyTargetDays` $1–7$. | 1:1 with `UserSettings` |
| **DATA-002** | **UserSettings** | Persists app preferences & local entitlements cache. | `id` (UUID), `weightUnit` (Enum: `KG`/`LB`), `defaultRestSec` (Int), `autoStartTimer` (Bool), `soundEnabled` (Bool), `vibrateEnabled` (Bool), `theme` (Enum), `showRpeRir` (Bool), `overloadHintsEnabled` (Bool), `defaultBarWeightKg` (Decimal) | All fields required with defaults; `defaultRestSec` $10–600$; `defaultBarWeightKg` $> 0$. | 1:1 with `UserProfile` |
| **DATA-003** | **MuscleGroup** | Normalized lookup for anatomy categorization. | `id` (String), `name` (String), `category` (Enum: Chest, Back, Legs, etc.) | All required; unique `name`. | 1:N with `Exercise` (primary); M:N with `Exercise` (secondary) |
| **DATA-004** | **Equipment** | Normalized lookup for gym equipment. | `id` (String), `name` (String) | All required; unique `name`. | 1:N with `Exercise` |
| **DATA-005** | **Exercise** | Seeded or custom exercise definition. | `id` (UUID), `name` (String), `category` (Enum), `primaryMuscleId` (FK), `secondaryMuscleIds` (List<FK>), `equipmentId` (FK), `exerciseType` (Enum), `startingPosition` (Text), `executionSteps` (List<Text>), `commonMistakes` (List<Text>), `suggestedRepMin` (Int), `suggestedRepMax` (Int), `alternativeExerciseIds` (List<UUID>), `isCustom` (Bool), `isArchived` (Bool), `customRestSec` (Int) | `id`, `name`, `category`, `primaryMuscleId`, `equipmentId`, `exerciseType` required; `name` non-empty ($\le 100$ chars); `suggestedRepMin <= suggestedRepMax`. | N:1 `MuscleGroup`, N:1 `Equipment`, 1:N `WorkoutExercise`, 1:N `PersonalRecord` |
| **DATA-006** | **WorkoutPlan** | Reusable routine template. | `id` (UUID), `name` (String), `splitType` (Enum), `notes` (Text), `isArchived` (Bool), `createdAt` (Timestamp), `updatedAt` (Timestamp) | `id`, `name` required ($\le 80$ chars); `notes` optional ($\le 1000$ chars). | 1:N `WorkoutSchedule`, 1:N `WorkoutPlanExercise`, 1:N `WorkoutSession` |
| **DATA-007** | **WorkoutPlanExercise** | Ordered exercise prescription inside a routine. | `id` (UUID), `planId` (FK), `exerciseId` (FK), `orderIndex` (Int), `targetSets` (Int), `targetRepMin` (Int), `targetRepMax` (Int), `targetWeightKg` (Decimal), `restSecOverride` (Int), `notes` (Text) | `planId`, `exerciseId`, `orderIndex`, `targetSets` ($\ge 1$) required; `targetWeightKg` optional ($\ge 0$). | N:1 `WorkoutPlan`, N:1 `Exercise` |
| **DATA-008** | **WorkoutSchedule** | Maps plans to weekdays or rotating order. | `id` (UUID), `planId` (FK), `scheduleMode` (Enum: `WEEKDAY`/`ROTATION`), `dayOfWeek` (Int 1–7, nullable), `rotationOrder` (Int, nullable), `isActive` (Bool) | `planId`, `scheduleMode` required; `dayOfWeek` required if `WEEKDAY`; `rotationOrder` required if `ROTATION`. | N:1 `WorkoutPlan` |
| **DATA-009** | **WorkoutSession** | A single started, completed, or abandoned workout instance. | `id` (UUID), `planId` (FK, nullable), `name` (String), `status` (Enum: `IN_PROGRESS`/`COMPLETED`/`ABANDONED`), `startedAt` (Timestamp), `completedAt` (Timestamp, nullable), `durationSec` (Int), `totalVolumeKg` (Decimal), `notes` (Text) | `id`, `name`, `status`, `startedAt` required; `completedAt >= startedAt` when `COMPLETED`; `totalVolumeKg >= 0`. | N:1 `WorkoutPlan` (optional), 1:N `WorkoutExercise` |
| **DATA-010** | **WorkoutExercise** | An exercise performed within a specific session. | `id` (UUID), `sessionId` (FK), `exerciseId` (FK), `orderIndex` (Int), `notes` (Text) | `id`, `sessionId`, `exerciseId`, `orderIndex` required. | N:1 `WorkoutSession`, N:1 `Exercise`, 1:N `WorkoutSet` |
| **DATA-011** | **WorkoutSet** | Individual set logged during a workout. | `id` (UUID), `workoutExerciseId` (FK), `setNumber` (Int), `setType` (Enum: `WARMUP`/`WORKING`), `status` (Enum: `PENDING`/`COMPLETED`/`SKIPPED`), `weightKg` (Decimal), `enteredWeight` (Decimal), `enteredUnit` (Enum: `KG`/`LB`), `reps` (Int), `rpe` (Decimal, nullable), `rir` (Int, nullable), `completedAt` (Timestamp, nullable) | `setNumber >= 1`, `weightKg >= 0`, `reps >= 0`; `rpe` between `6.0` and `10.0` (0.5 step); `rir` `0–5`. Storing both `weightKg` (canonical) and `enteredWeight`/`enteredUnit` prevents floating-point rounding drift when switching units. | N:1 `WorkoutExercise` |
| **DATA-012** | **PersonalRecord** | Cached best performance per exercise and record type. | `id` (UUID), `exerciseId` (FK), `recordType` (Enum: `MAX_WEIGHT`/`MAX_REPS_AT_WEIGHT`/`EST_1RM`/`MAX_VOLUME`), `value` (Decimal), `referenceWeightKg` (Decimal, nullable), `achievedAt` (Timestamp), `sessionId` (FK), `setId` (FK, nullable) | `exerciseId`, `recordType`, `value > 0`, `achievedAt`, `sessionId` required. | N:1 `Exercise`, N:1 `WorkoutSession` |
| **DATA-013** | **ExerciseNote** | Persistent exercise-level cue/note pinned across sessions. | `id` (UUID), `exerciseId` (FK), `content` (Text), `updatedAt` (Timestamp) | `exerciseId`, `content` (non-empty, $\le 500$ chars) required. | N:1 `Exercise` |

### Conceptual Entity-Relationship Diagram

```mermaid
erDiagram
    UserProfile ||--|| UserSettings : "has preferences"
    MuscleGroup ||--o{ Exercise : "primary muscle"
    Equipment ||--o{ Exercise : "requires"
    Exercise ||--o{ ExerciseNote : "has pinned notes"
    WorkoutPlan ||--o{ WorkoutPlanExercise : "contains"
    Exercise ||--o{ WorkoutPlanExercise : "referenced in"
    WorkoutPlan ||--o{ WorkoutSchedule : "scheduled by"
    WorkoutPlan ||--o{ WorkoutSession : "instantiates"
    WorkoutSession ||--o{ WorkoutExercise : "records"
    Exercise ||--o{ WorkoutExercise : "performed as"
    WorkoutExercise ||--o{ WorkoutSet : "logs"
    Exercise ||--o{ PersonalRecord : "tracks"
    WorkoutSession ||--o{ PersonalRecord : "achieved in"
```

## 14. Privacy and Security Requirements

| ID | Requirement |
| :--- | :--- |
| **SEC-001** | **Local-Only Workout Storage:** All user profile settings, routines, workout logs, notes, and PRs shall be stored exclusively on the user's device (Android Room SQLite / Web IndexedDB). |
| **SEC-002** | **Zero Workout Data Transmission:** GymLedger shall never transmit workout logs, routine names, personal notes, or training history to any external server, analytics vendor, or third-party API. |
| **SEC-003** | **Data Minimization:** The app shall not request sensitive OS permissions unrelated to core functionality (no contacts, SMS, camera, precise GPS location, or background location). Optional microphone permission applies strictly if Phase 3 offline voice logging is enabled by the user. |
| **SEC-004** | **Local Platform Protection & Realistic Limitations:** On Android, database files shall reside in private app-internal storage (protected by OS sandboxing and device full-disk/file-based encryption). On Web/PWA, data resides in origin-scoped IndexedDB. **Documented Limitation:** Because there is no app-level password or cloud vault, anyone with unlocked access to the user's device or browser profile can view local data, and rooted Android devices or local browser DevTools can inspect local storage. |
| **SEC-005** | **Uninstall & Storage Clearing Disclosure:** The Privacy & Data Management screen shall explicitly inform users that uninstalling the Android app or clearing browser site data/cache permanently deletes all local workout history unless a manual JSON backup was exported beforehand. |
| **SEC-006** | **User-Controlled Export/Import Security:** Exported JSON and CSV files are stored in plain text on user-chosen local storage; the UI shall advise users to store backup files securely. Imported JSON files shall be strictly parsed and sanitized (preventing XSS on Web or malformed schema injection) before writing to local storage. |
| **SEC-007** | **Complete Local Data Erasure:** The "Reset App Data" action (FR-055) shall purge all tables/object stores and cached preferences immediately and irreversibly. |
| **SEC-008** | **Optional On-Device AI Privacy (Phase 3):** Any optional local AI model download shall require explicit user opt-in, disclose model file size, verify checksum integrity upon download, and execute all inference strictly offline on-device. |

## 15. Non-Functional Requirements

| ID | Category | Measurable Requirement |
| :--- | :--- | :--- |
| **NFR-001** | **Startup Performance** | Cold start to interactive Dashboard shall complete in $\le 1.5\text{ seconds}$ on mid-range Android devices (e.g., Snapdragon 6-series, 4 GB RAM) and $\le 2.0\text{ seconds}$ on mobile Web/PWA from cached service worker. |
| **NFR-002** | **Active Workout Responsiveness** | Tapping set completion, incrementing weight/reps, or opening the rest timer during an active workout shall respond visually in $\le 100\text{ ms}$ (P95) and commit to local storage in $\le 150\text{ ms}$ without UI thread blocking. |
| **NFR-003** | **Offline Availability** | 100% of MVP and Phase 2 features (excluding optional store billing verification and initial PWA asset fetch) shall function identically in Airplane Mode with zero network errors or blocking spinners. |
| **NFR-004** | **Data Integrity & Crash Recovery** | Zero committed sets shall be lost upon unexpected OS process termination, low-battery shutdown, or browser tab reload; all multi-table writes (e.g., completing a session + updating PRs) shall execute atomically inside database transactions. |
| **NFR-005** | **Reliability** | Android crash-free session rate target $\ge 99.5\%$ (measured via Google Play Console vitals). |
| **NFR-006** | **Usability** | A first-time user shall be able to complete onboarding, create a 3-exercise routine, and log 1 completed set within 3 minutes without external documentation (validated via moderated usability testing). |
| **NFR-007** | **Accessibility** | Meet WCAG 2.1 Level AA color contrast ($\ge 4.5:1$ normal text, $\ge 3:1$ large text/UI controls), minimum touch target size $44 \times 44\text{ dp/px}$, full screen-reader labels (TalkBack / ARIA), and dynamic font scaling up to $150\%$ without text clipping. |
| **NFR-008** | **Battery Efficiency** | A 60-minute active workout session (periodic screen-on logging + background rest timer) shall consume $\le 5\%$ battery on a standard 4,500 mAh Android device. |
| **NFR-009** | **Storage Efficiency** | Base Android APK/AAB install size $\le 25\text{ MB}$; PWA initial precache $\le 5\text{ MB}$. Local database storage for 5 years of daily workouts (~1,500 sessions, ~30,000 sets) shall remain $\le 25\text{ MB}$. |
| **NFR-010** | **Local Scalability** | History search, PR recomputation, and analytics chart rendering shall complete in $\le 500\text{ ms}$ with 1,000+ stored workout sessions and 20,000+ logged sets. |
| **NFR-011** | **Compatibility** | Android: API 26 (Android 8.0) and above. Web/PWA: Latest two major versions of Chrome, Edge, Firefox, and Safari (desktop and mobile). |
| **NFR-012** | **Maintainability** | Schema migrations (Room DB and IndexedDB) shall be versioned and non-destructive, with automated unit tests covering 100% of calculation formulas (volume, e1RM, PRs, plate math, unit conversion). |

## 16. User Journeys and Use Cases

### Journey 1: New User Installing GymLedger
* **Preconditions:** User installs Android app from Google Play or opens Web/PWA URL.
* **Main Flow:** App launches -> Onboarding Step 1 (Optional Name + Experience Level) -> Step 2 (Goal + Weekly Target + Unit `kg`/`lb`) -> Step 3 (Optional Starter Split) -> Lands on Dashboard showing Today's Workout or empty-state CTAs.
* **Alternative Flow:** User taps "Skip" on Step 1 -> Defaults applied (`Beginner`, `General Fitness`, `kg`, `3 days/week`) -> Lands on Dashboard immediately.
* **Error Scenarios:** User closes app mid-onboarding -> Reopening resumes onboarding cleanly without partial corrupt state.
* **Expected Outcome:** User reaches functional Dashboard in $< 45\text{ seconds}$ with no account registration.

### Journey 2: Beginner Creating Their First Workout Plan
* **Preconditions:** User is on Dashboard or Planner tab.
* **Main Flow:** Taps "Create Routine" -> Names routine "Full Body A" -> Searches Exercise Library ("Squat", "Bench Press", "Lat Pulldown") -> Adds 3 exercises -> Sets `3 sets × 8–12 reps` -> Assigns to Mon/Wed/Fri -> Saves routine.
* **Alternative Flow:** User selects pre-built "Full Body Starter" template and removes 1 exercise they don't have equipment for.
* **Error Scenarios:** User tries to save a routine with an empty name or 0 exercises -> Inline validation highlights required fields; save remains blocked until resolved.
* **Expected Outcome:** Routine is persisted locally and appears on Dashboard for the next scheduled day.

### Journey 3: Regular Gym User Logging a Workout
* **Preconditions:** User has a saved "Push Day" routine and is at the gym (offline).
* **Main Flow:** Opens app -> Taps "Start Push Day" on Dashboard -> Sees Exercise 1 with previous performance (`60 kg × 10`) -> Adjusts weight to `62.5 kg` via `+2.5` button -> Taps checkmark to complete Set 1 -> Repeats for all exercises -> Taps "Finish Workout" -> Reviews Workout Summary.
* **Alternative Flow:** Gym bench is occupied -> User adds "Dumbbell Chest Press" mid-workout or swaps via Exercise Alternatives (Phase 2).
* **Error Scenarios:** Phone battery dies or app is killed mid-workout -> On relaunch, "Resume Active Workout?" banner restores all completed sets and elapsed time.
* **Expected Outcome:** Completed workout saves atomically to History with accurate volume and duration.

### Journey 4: Completing Multiple Sets with Rest Timer
* **Preconditions:** Active workout in progress; auto-start rest timer enabled (`90s` default; `180s` for Squat).
* **Main Flow:** User marks Squat Set 1 complete -> `180s` timer starts in persistent bottom bar -> User switches to Exercise Library or locks phone -> At `0:00`, local notification/chime/vibration alerts user -> User taps Set 2.
* **Alternative Flow:** User feels ready early and taps `Skip`, or needs extra recovery and taps `+15s`.
* **Error Scenarios:** User denies OS notification permission -> Timer still runs accurately in-app via wall-clock timestamp and displays subtle banner explaining how to enable notifications if desired.
* **Expected Outcome:** Consistent rest management without blocking app navigation.

### Journey 5: Comparing Current and Previous Performance
* **Preconditions:** User has at least 1 prior completed session for "Incline Dumbbell Press".
* **Main Flow:** During active workout, user views inline `Prev: 22.5 kg × 10` per set -> Taps exercise history icon to view last 3 sessions' sets, weights, reps, and notes -> Logs current sets aiming to beat prior reps -> Post-workout Summary displays volume delta vs. previous session (Phase 2).
* **Alternative Flow:** User opens History -> Selects two past "Upper Body" sessions -> Views side-by-side set and volume comparison (Phase 2).
* **Error Scenarios:** Exercise has never been logged before -> Displays `Prev: —` cleanly without errors.
* **Expected Outcome:** User makes informed load/rep decisions based on real history.

### Journey 6: Reviewing Personal Records (Phase 2)
* **Preconditions:** User has completed multiple workouts with valid working sets.
* **Main Flow:** User finishes a session containing a new heaviest Barbell Squat -> Summary displays "New PR: Max Weight" badge -> User navigates to Analytics/PRs tab -> Filters by "Barbell Squat" -> Views Max Weight, Best Rep-Maxes, Highest e1RM, and Max Session Volume with dates.
* **Alternative Flow:** User edits an old typo (`500 kg` -> `50 kg`) -> PR engine automatically recalculates and restores the true historical PR.
* **Error Scenarios:** User logs a heavy warm-up set -> System excludes warm-up sets from PR triggers.
* **Expected Outcome:** Accurate, trustworthy record tracking without manual bookkeeping.

### Journey 7: Receiving a Progressive Overload Suggestion (Phase 2)
* **Preconditions:** User completed `3×12` at `40 kg` on Cable Row (target `8–12` reps) in the last session; suggestions enabled.
* **Main Flow:** User opens active workout -> Inline suggestion chip displays: *"Hit 3×12 at 40 kg last session. Consider 42.5 kg × 8–12 today."* -> User taps `Accept` -> Working set target updates to `42.5 kg`.
* **Alternative Flow:** User feels fatigued and taps `Ignore` (or disables suggestions in Settings).
* **Error Scenarios:** Insufficient history (< 1 prior working session) -> No suggestion displayed.
* **Expected Outcome:** Transparent, user-controlled progression guidance with zero forced prescriptions.

### Journey 8: Exporting Workout Data (Phase 2)
* **Preconditions:** User has logged workout history and wants a backup or device transfer.
* **Main Flow:** Navigates to Settings -> Data Management -> Taps "Export Full Backup (JSON)" -> OS share sheet / browser download saves `gymledger_backup_YYYYMMDD.json` -> On a new device, user selects "Import Backup (JSON)" -> App validates schema, shows preview (`42 workouts, 4 routines`), user selects `Merge` -> Data imported.
* **Alternative Flow:** User selects "Export Workout Logs (CSV)" to open in Excel/Google Sheets.
* **Error Scenarios:** User selects a corrupted or non-GymLedger JSON file -> Validation fails cleanly with a descriptive error message; existing local data remains untouched.
* **Expected Outcome:** Complete user data portability without cloud accounts.

### Journey 9: Completely Offline Operation
* **Preconditions:** Device is in Airplane Mode (zero Wi-Fi/cellular).
* **Main Flow:** User launches Android app or installed PWA -> Creates routine -> Starts workout -> Logs 15 sets across 5 exercises with rest timer -> Uses Barbell Plate Calculator -> Finishes workout -> Views updated History and Analytics.
* **Alternative Flow:** User attempts to tap "Upgrade to Premium" while offline -> App displays clear offline notice (*"Connect to the internet to complete purchase"*) without disrupting workout features.
* **Error Scenarios:** None for core features; zero network timeout errors or blank screens.
* **Expected Outcome:** Seamless, full-featured gym experience regardless of connectivity.

## 17. Business Model and Monetization

### Freemium Feature Boundaries

| Feature Area | Free Tier | Premium Tier |
| :--- | :--- | :--- |
| **Workout Logging & Active Timer** | Unlimited sessions, sets, rest timers, crash recovery | Included |
| **Exercise Library** | Full 100+ local library + up to 10 custom exercises | Full library + unlimited custom exercises |
| **Custom Workout Routines** | Up to 3 active custom routines + starter templates | Unlimited custom routines & routine duplication |
| **Workout History & Summary** | Full workout history & post-workout summary | Full history + side-by-side session comparisons |
| **Personal Records & Basic Charts** | Basic PR tracking (Max Weight) + weekly frequency chart | All 4 PR types, e1RM trends, volume trends, muscle-group balance |
| **Progressive Overload Assistant** | Basic previous-session display | Full rule-based overload suggestions & plateau detection |
| **Gym Calculators** | Weight converter + training volume calculator | All calculators including custom Barbell Plate inventory |
| **Data Portability** | Full JSON backup export & import (never paywall user data ownership) | JSON backup + formatted CSV/summary report exports |
| **Advertisements** | Zero ads | Zero ads |

*Design Principle:* Core workout logging, history access, and basic JSON backup export remain **permanently free** to build trust and retention.

### Tentative India-First Pricing Hypotheses *(Unvalidated — Requires Market Testing)*

| Plan | Tentative Price Range (INR) | Strategic Role |
| :--- | :--- | :--- |
| **Monthly** | ₹79 – ₹129 / month | Low-friction trial for intermediate lifters |
| **Annual** | ₹499 – ₹799 / year | Primary revenue driver (~45–60% discount vs. monthly) |
| **Lifetime** | ₹999 – ₹1,499 one-time | Appeals strongly to subscription-averse offline-first users |

### Monetization Requirements & Constraints

| ID | Requirement |
| :--- | :--- |
| **MON-001** | Monetization shall not rely on third-party ad networks, user data sales, or mandatory cloud subscriptions. |
| **MON-002** | **Android Billing & Offline Entitlements:** Android shall use Google Play Billing Library (v6+). Upon purchase, the app caches entitlement state locally and re-verifies via `queryPurchasesAsync()` when Play Services is reachable, permitting offline premium access during cached grace periods. *(Acknowledged Trade-off: Without a backend receipt-validation server, client-side billing is marginally more susceptible to rooted-device tampering; this is an accepted cost trade-off for zero-backend architecture.)* |
| **MON-003** | **Store Commissions & Payment Costs:** Financial modeling must account for Google Play service fees (15% on first $1M USD annual revenue via Play's reduced fee tier; 15% on auto-renewing subscriptions) plus applicable Indian GST. |
| **MON-004** | **Web/PWA Monetization (Backendless Constraint):** Because recurring Web subscriptions require webhook backends, Web/PWA monetization is deferred from MVP. For Phase 2+, Web Premium shall either (a) offer a one-time Lifetime offline license key verified locally via an embedded asymmetric public key (issued by a Merchant of Record checkout page, optional external service), or (b) keep Android as the primary paid channel while Web remains free/companion. |

### Willingness-to-Pay Assumptions & Monetization Risks
* **Assumptions (Unvalidated):** Indian urban gym-goers paying ₹800–₹2,500/month for gym memberships will pay ₹499–₹799/year or ₹999–₹1,499 lifetime for a fast, ad-free, offline tracker once they have logged 10+ workouts and want deeper analytics and unlimited routines.
* **Risks:** Strong price sensitivity in India; free tier may be "too good" to convert casual lifters; lack of cross-device cloud sync may limit willingness to pay for users who expect automatic multi-device sync.

## 18. MVP Scope and Release Roadmap

### Phased Scope Summary

| Phase | Target Scope | Primary Exit Criteria |
| :--- | :--- | :--- |
| **Phase 1: MVP (Must Have)** | Onboarding & local profile, Dashboard (core + empty state), 100+ local Exercise Library + custom exercises, Custom Workout Planner & Scheduler, High-speed Active Workout Logger (pre-fill, auto-save, crash recovery), Rest Timer, Workout Summary, Workout History (view/edit/delete), Settings & Reset Data, Room (Android) + IndexedDB/SW (Web PWA). | 100% offline pass across all MVP ACs; $< 100\text{ ms}$ set-logging latency; Android Play Store closed beta + static Web PWA live. |
| **Phase 2: Important Enhancements** | Full Personal Records engine (4 types + recalculation), Rule-based Progressive Overload Assistant, Progress Analytics & Muscle-Group Dashboard, Gym Calculators (Plates, e1RM, Converter, Volume), Exercise Alternatives, Side-by-side History Comparison, JSON/CSV Export & Import, Freemium Paywall & Play Billing. | Verified calculation test suite (100% pass); zero data loss on JSON round-trip; Play Billing purchase/restore verified. |
| **Phase 3: Optional Intelligence** | Opt-in Offline Voice Workout Logging (STT + rule parser), Natural-Language History Search, Optional On-Device SLM Routine Drafts / Summaries (strictly for capable devices, zero cloud APIs). | Zero regression on MVP/Phase 2 size & startup time; graceful fallback verified on low-RAM devices. |

### Dependencies & High-Level Milestones
1. **Milestone 1 (Weeks 1–2):** Finalize canonical Data Schema v1.0, seed 100+ Exercise Library JSON dataset, and complete UI/UX wireframes for Active Logger & Planner.
2. **Milestone 2 (Weeks 3–6):** Parallel Android (Room + Compose) and Web/PWA (IndexedDB + React + SW) development of Planner, Exercise Library, and Active Logger + Rest Timer.
3. **Milestone 3 (Weeks 7–8):** Dashboard, Workout Summary, History, crash-recovery QA, offline Airplane Mode testing, and OEM battery timer testing -> **MVP Launch**.
4. **Milestone 4 (Weeks 9–12):** Analytics engine, PRs, Progressive Overload rules, Calculators, Exercise Alternatives, JSON/CSV Portability, and Android Play Billing -> **Phase 2 Launch**.
5. **Milestone 5 (Post-PMF / Phase 3):** Evaluate user demand and device specs before investing in optional on-device voice/NLP modules.

## 19. Acceptance Criteria

| ID | Module | Measurable Acceptance Criterion | Release |
| :--- | :--- | :--- | :--- |
| **AC-001** | Onboarding | A new user completes or skips onboarding in $\le 4$ screens without entering an email or password, and chosen unit (`kg`/`lb`) immediately applies across all screens. | MVP |
| **AC-002** | Exercise Library | Searching "Bench" returns matching exercises in $\le 200\text{ ms}$ offline; combining `Chest` + `Dumbbell` + `Compound` filters returns only exercises matching all three criteria. | MVP |
| **AC-003** | Workout Planner | User creates, reorders, edits, duplicates, and saves a routine offline; routine persists after full app restart / browser refresh. | MVP |
| **AC-004** | Active Logger | User starts a planned or empty workout, logs $\ge 3$ exercises with multiple warm-up and working sets, edits a set, and finishes; all entries persist immediately on each action. | MVP |
| **AC-005** | Crash Recovery | Force-killing the Android app or closing the browser tab mid-workout with 4 completed sets restores all 4 sets and active session state upon relaunch. | MVP |
| **AC-006** | Rest Timer | Completing a set starts the configured timer; `Pause`, `Resume`, `Skip`, `Reset`, and `+15s` work accurately; locking the screen for 60s and unlocking displays the exact wall-clock remaining time ($\pm 1\text{ s}$). | MVP |
| **AC-007** | Workout Summary | Total volume equals $\sum (\text{Weight} \times \text{Reps})$ for `Completed` `Working` sets only; `Warm-up` and `Skipped` sets contribute `0` to volume. | MVP |
| **AC-008** | Workout History | Completed workout immediately appears at the top of History; editing a set updates the session's total volume; deleting a workout removes it permanently after confirmation. | MVP |
| **AC-009** | Offline Parity | Enabling Airplane Mode before launch allows 100% completion of AC-001 through AC-008 on both Android and installed PWA with zero network errors. | MVP |
| **AC-010** | Personal Records | Logging a heavier working set triggers a Max Weight PR badge on Summary; logging a heavier warm-up set does NOT trigger a PR; deleting the PR session restores the prior record. | Phase 2 |
| **AC-011** | Overload Assistant | After completing all working sets at the top of the target rep range in the prior session, the active logger surfaces a transparent increment suggestion that can be accepted, ignored, or globally disabled. | Phase 2 |
| **AC-012** | Calculators | e1RM for `100 kg × 5` outputs `116.67 kg` (Epley); Plate Calculator for `100 kg` on a `20 kg` bar outputs `[25, 15]` kg (or `[20, 20]` kg per inventory) per side; negative inputs are rejected. | Phase 2 |
| **AC-013** | Data Portability | Exporting JSON, resetting app data, and re-importing the JSON file restores 100% of routines, custom exercises, sessions, sets, and notes with identical calculated totals. | Phase 2 |
| **AC-014** | Monetization | Free-tier user is gracefully prompted upon attempting to create a 4th active routine (Phase 2); purchasing Android Premium unlocks unlimited routines offline via cached entitlement. | Phase 2 |

## 20. Risk Register

| Risk ID | Risk Description | Prob. | Impact | Severity | Mitigation | Contingency Plan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **RSK-001** | **Poor/Slow Active Logging UX:** Too many taps between sets causes users to abandon the app mid-workout. | Medium | High | **High** | Enforce $\le 3$ interactions/set, inline previous-session pre-fill, large touch targets, and gym-floor usability testing before MVP release. | Conduct rapid UX simplification sprint prioritizing 1-tap set completion over secondary fields. |
| **RSK-002** | **Local Data Loss (Uninstall / Browser Eviction):** Users lose months of history when switching phones or clearing browser cache. | High | High | **Critical** | Request `navigator.storage.persist()` on Web; prompt users monthly to export JSON backups; display clear warnings before uninstall/reset. | Provide clear documentation on storing JSON backups in user's personal Google Drive/local folder manually. |
| **RSK-003** | **Android OEM Background Timer Throttling:** Aggressive battery savers (MIUI, One UI, Vivo) kill background rest timers. | High | Medium | **High** | Use Foreground Service with persistent notification during active workouts + wall-clock timestamp recovery; link to OEM battery exemption guide. | Fall back to accurate in-app visual countdown on screen wake with subtle notice about battery settings. |
| **RSK-004** | **Browser PWA Limitations (Especially iOS Safari):** Suspended service workers block background timer alerts; storage eviction policies vary. | High | Medium | **High** | Use `targetEndTimestamp` math; detect Safari/mobile constraints and show honest UI notice; encourage Android native app for Android users. | Position Web/PWA explicitly as browser-bounded for background notifications; never promise native-grade background alarms on Web. |
| **RSK-005** | **Incorrect Training Calculations:** Bugs in volume, unit conversion, or PR recomputation destroy user trust. | Low | High | **Medium** | Centralize shared formula specifications; mandate 100% unit test coverage across edge cases (warm-ups, skipped sets, kg/lb switches, deletions). | Hotfix release with automated local PR/summary recalculation migration on next app launch. |
| **RSK-006** | **Android vs. Web Platform Inconsistencies:** Divergent JSON schemas or calculation outputs break backup portability. | Medium | Medium | **Medium** | Maintain a single canonical JSON Schema v1.0 and shared golden test vectors validated by both Android and Web CI suites. | Include schema version converters in the JSON import parser to normalize minor version drift. |
| **RSK-007** | **Inappropriate Progressive Overload Suggestions:** Recommending unsafe jumps or confusing users after a layoff. | Medium | High | **High** | Cap increments strictly (`+1.25–2.5 kg`), suppress suggestions if last session was $> 21\text{ days}$ ago, show transparent rule basis, and allow 1-tap disable. | Add a "Deload / Returning from Break" toggle that pauses overload suggestions. |
| **RSK-008** | **Low User Retention:** Gym-goers stop logging after Week 2 due to habit drop-off. | High | High | **Critical** | Fast onboarding, starter split templates, weekly consistency streak, and zero-friction Quick Start on Dashboard. | Add optional local workout reminder notifications (user-scheduled days/times). |
| **RSK-009** | **Competition from Established Trackers:** Crowded market with mature cloud-synced apps. | High | Medium | **High** | Differentiate sharply on 100% offline speed, zero login, zero ads, full JSON data ownership, and affordable India-first pricing. | Double down on niche strength-training ergonomics and offline reliability rather than competing on social features. |
| **RSK-010** | **Low Premium Conversion:** Free tier satisfies most users; India price sensitivity limits upgrades. | Medium | High | **High** | Test pricing hypotheses (₹79–₹129/mo vs. ₹999–₹1,499 lifetime) via Play Store price experiments; emphasize Lifetime option for subscription-averse buyers. | Adjust routine limits or bundle high-value Phase 2 analytics/plate tools after validating user willingness to pay. |
| **RSK-011** | **Web Billing Without Backend:** Cannot run recurring Web subscriptions without a server. | High | Low | **Medium** | Keep MVP 100% free; launch Android Play Billing first in Phase 2; evaluate signed offline license keys via Merchant of Record for Web Lifetime tier. | Keep Web/PWA permanently free as a companion/acquisition funnel if Web payment volume does not justify license-key overhead. |
| **RSK-012** | **On-Device AI Model Bloat & Licensing (Phase 3):** Large models bloat app size, drain battery, or carry restrictive licenses. | Medium | Medium | **Medium** | Keep AI strictly optional, downloaded on-demand over Wi-Fi, and restricted to permissive open-source licenses (Apache 2.0 / MIT). | Rely exclusively on deterministic rule engines and OS-native STT if local SLMs fail performance benchmarks. |

## 21. Assumptions and Dependencies

### Key Assumptions
1. Target users have an Android 8.0+ smartphone or a modern desktop/mobile browser with IndexedDB and Service Worker support.
2. Users accept manual JSON export/import for device transfers in exchange for zero-account privacy and offline-first speed.
3. Static hosting (e.g., Cloudflare Pages, Netlify, GitHub Pages, or Firebase Hosting) is used solely to serve static Web/PWA bundles and is not treated as an application backend.
4. Initial pricing ranges (₹79–₹129/mo, ₹499–₹799/yr, ₹999–₹1,499 lifetime) are unvalidated hypotheses requiring post-MVP market testing.

### Dependencies
1. **Exercise Seed Content:** Curated, reviewed, copyright-clean dataset of 100+ exercises (instructions, mistakes, muscle mappings) prior to MVP feature freeze.
2. **Google Play Developer Account & Play Billing Setup:** Required before Phase 2 monetization rollout; must comply with Play Foreground Service and Data Safety declarations.
3. **Optional External Services (Not Required for MVP):**
   * *Static Web Host:* Required only to distribute the Web/PWA files; app runs offline once cached.
   * *Google Play Billing / Merchant of Record:* Required only in Phase 2 for paid upgrades, never for core workout logging.

## 22. KPIs and Success Metrics

*Constraint Alignment Note:* Because GymLedger transmits zero workout records to any backend server, behavioral KPIs cannot be tracked via invasive server-side event pipelines. Measurement relies on **Google Play Console aggregated vitals**, **Store billing reports**, **structured usability testing**, and **opt-in beta feedback surveys**. All initial targets below are **unvalidated hypotheses** requiring validation after MVP launch.

| KPI | Business Objective | Measurement Method (Zero-Backend Compatible) | Initial Target (Hypothesis) |
| :--- | :--- | :--- | :--- |
| **Active Set Logging Time** | Fast workout logging (BR-004) | Moderated usability testing / stopwatch benchmark during beta | $\le 8\text{ seconds}$ per set (experienced user) |
| **Onboarding Completion Rate** | Frictionless entry (BR-002) | Beta usability sessions & optional local-only funnel check during closed beta | $\ge 85\%$ complete or skip to Dashboard in $< 45\text{ s}$ |
| **30-Day Device Retention** | Consistent gym attendance (BR-001) | Google Play Console active-device retention cohorts | $\ge 25\%$ at Day 30 |
| **Crash-Free Session Rate** | Reliability (NFR-005) | Google Play Console Android Vitals | $\ge 99.5\%$ |
| **Play Store Rating** | User satisfaction & UX quality | Google Play Console ratings & reviews | $\ge 4.4 / 5.0$ (after first 100 ratings) |
| **Free-to-Premium Conversion** | Sustainable freemium model (BR-008) | Google Play Console subscription/IAP conversion reports (Phase 2) | $2.5\% – 5.0\%$ of active 30-day users |
| **Annual / Lifetime Mix** | Predictable cash flow (BR-008) | Play Console SKU breakdown (Phase 2) | $\ge 60\%$ of paid revenue from Annual + Lifetime plans |

## 23. Requirements Traceability Matrix

| Business Req | Linked Functional / Technical Reqs | Linked Acceptance Criteria | Release |
| :--- | :--- | :--- | :--- |
| **BR-001** (100% Offline Core) | FR-010, FR-019, FR-024, FR-030, NFR-003, SEC-001 | AC-002, AC-003, AC-004, AC-009 | MVP |
| **BR-002** (No Mandatory Account) | FR-001, FR-004, DATA-001, SEC-003 | AC-001 | MVP |
| **BR-003** (Zero Backend / Paid API) | SEC-001, SEC-002, MON-002, MON-004, AI-001–AI-005 | AC-009, AC-014 | MVP / P2 / P3 |
| **BR-004** (Fast Active Logging) | FR-019–FR-029, NFR-001, NFR-002, NFR-006, NFR-007 | AC-004, AC-005, AC-006 | MVP |
| **BR-005** (Android + Web PWA Parity) | FR-031, FR-032, DATA-001–DATA-013, NFR-011, NFR-012 | AC-007, AC-008, AC-009 | MVP |
| **BR-006** (Local Data Portability) | FR-053, FR-054, FR-055, SEC-005, SEC-006, SEC-007 | AC-013 | MVP (Reset) / P2 (Export/Import) |
| **BR-007** (Transparent Rule Insights) | FR-038–FR-051, DATA-012 | AC-010, AC-011, AC-012 | Phase 2 |
| **BR-008** (Ad-Free Freemium) | FR-014, MON-001–MON-004 | AC-014 | Phase 2 |
| **BR-009** (Extensible Architecture) | AI-001–AI-005, SEC-008, NFR-012 | Phase 3 Validation Suite | Phase 3 |

## 24. Glossary

| Term | Definition |
| :--- | :--- |
| **1RM / e1RM** | One-Repetition Maximum / Estimated One-Repetition Maximum: mathematical estimate of the maximum weight a user could lift for a single repetition based on submaximal weight and reps. |
| **IndexedDB** | Client-side transactional browser database used for structured offline persistence in the Web/PWA version. |
| **Offline-First** | Software design paradigm where all core features read/write locally and operate fully without network connectivity. |
| **Progressive Overload** | Strength-training principle of gradually increasing training stress (weight, repetitions, or sets) over time. |
| **PWA (Progressive Web App)** | Web application using Service Workers and a Web App Manifest to provide offline caching and home-screen installation. |
| **RIR (Reps in Reserve)** | Subjective estimate of how many additional repetitions could have been completed with good form at the end of a set ($0–5$). |
| **Room** | Official Android Jetpack persistence library providing an abstraction layer over SQLite. |
| **RPE (Rate of Perceived Exertion)** | Subjective intensity scale ($6.0–10.0$) measuring perceived effort during a set. |
| **Training Volume** | Total mechanical load lifted in working sets, calculated as $\sum (\text{Weight} \times \text{Reps})$. |
| **Working Set vs. Warm-Up Set** | Working sets are primary effort sets counted toward volume and PRs; warm-up sets prepare joints/muscles and are excluded from volume and PR totals. |

## 25. Open Questions and Future Considerations

### Open Decisions Requiring Stakeholder Sign-Off (Flagged During Consistency Review)
1. **Web/PWA Premium Monetization Mechanism:** Should Web/PWA remain permanently free (acting as a companion/funnel to paid Android), or should Phase 2 introduce a one-time Lifetime offline license key verified via an embedded public key?
2. **Bodyweight Exercise Volume Convention:** Should bodyweight exercises (e.g., Pull-ups, Dips) track `Reps Only` by default, or allow an optional "Include User Bodyweight" setting for volume calculations (which would require storing an optional body-weight field)?
3. **Android Foreground Service Declaration:** Confirm exact Google Play foreground service type (`specialUse` vs. `health` / `shortService` + `AlarmManager`) during Android technical design to avoid Play Store review rejection for the rest timer.
4. **Free-Tier Routine Cap Enforcement Timing:** Confirm whether the 3-routine Free Tier limit is disabled during MVP (for maximum adoption) and introduced only when Phase 2 billing launches, with existing MVP users' routines grandfathered in.
5. **Opt-In Local Telemetry vs. Zero Telemetry:** Confirm whether the team wants strictly zero telemetry (relying solely on Play Console vitals and beta interviews) or an optional, anonymized, opt-in crash/feature-count ping (which would still require a minimal endpoint and is currently excluded under BR-003).

### Future Product Considerations
* Native iOS application sharing the exact JSON v1.0 backup schema.
* Optional user-owned cloud backup (e.g., direct client-side backup to the user's own Google Drive AppData folder—still zero custom backend).
* Companion apps in the same offline-first fitness family (e.g., Body Measurements Ledger, Interval/HIIT Timer).
* Superset and drop-set grouping inside the Active Workout Logger.