# CoreVoid Pro: Advanced Android Debloater & System Optimizer

CoreVoid Pro is a high-performance, contract-oriented system utility designed to analyze, filter, manage, and safely disable target software packages on Android. Powered by local-first persistence, heuristic analysis, and secure large language model evaluations, CoreVoid Pro offers granular, non-destructive control over system processes, helping users reclaim background memory, lower device temperatures, and extend battery longevity.

---

## 🎨 Design Philosophy & Aesthetic System

CoreVoid Pro adopts a refined, technical visual syntax crafted in **Jetpack Compose (Material Design 3)**. It is meticulously designed and structured around the following design values:

*   **Premium Zinc Dark Theme**: Structured around an elegant dark palette using solid deep blacks (`#09090B`) and zinc overlays (`#18181B`) with indigo neon accents (`#6366F1`), reducing retinal fatigue and emphasizing structural negative space.
*   **Aesthetic Typography Pairing**: Integrates strong display headings featuring custom scale adjustments and tracking paired alongside clean system mono fonts for terminal logs and package identifiers.
*   **Contrast Preservation & Accessibility**: Native high-contrast toggle support shifts standard visual elements into a pristine monochromatic configuration, complete with 48dp minimum click targets and semantic descriptions.
*   **Fully Adaptive Canonical Layout**: Responsive design seamlessly transitioning from compact phone setups to expansive tablets, incorporating smooth container-based scrolling mechanisms instead of static height allocations.

---

## 🚀 Architectural Modules & Features

The CoreVoid Pro codebase is split into cohesive, domain-driven sections accessible via an custom immersive bottom navigation dock:

### 1. 📊 System Diagnostics & Thermal Monitor (Monitor Tab)
The main entry hub delivers a comprehensive real-time dashboard of device telemetry:
*   **Hardware Diagnostics**: Continuously polls CPU and battery thermal readouts to compute precise state vectors.
*   **Automated ML Heuristics Scanner**: Scans current active package maps to calculate security indexes and aggregate safe-to-debloat recommendations.
*   **Auto-Clean Automation**: Triggers micro-debloat actions based on heuristic intelligence without demanding deep technical configurations.

### 2. 📦 Granular Software Package Explorer (Packages Tab)
An advanced package management directory supporting granular queries and operations:
*   **Search and Filter Engines**: Filter targets dynamically by system presence, user apps, disable/enable status, and risk categorizations.
*   **Tactical Package Freeze (Isolator Framework)**: Integrates freeze and unfreeze mechanics via underlying Android process signals (`pm disable` / `pm enable`), effectively locking applications from resuming activity or draining wake locks without fully uninstalling their static binary files.
*   **Detailed Diagnostic Cards**: Displays internal metrics including application database sizing, background wakelocks, and specialized security ratings computed by the system.
*   **Bulk Selection Queuing**: Empowers power users to check multiple targets synchronously, and queue a batch disable execution with comprehensive critical safety checks.

### 3. 📋 Room-Persisted Debloating Profiles (Profiles Tab)
A professional, template-driven automation module allowing users to persist customized disabling setups:
*   **Built-in Action Templates (Presets)**:
    1.  **Maximum Performance**: Aggressively isolates frames-per-second limiting tasks, gaming performance regulators, Facebook system wrappers, and OEM analytics hooks.
    2.  **Battery Saver**: Targets massive background battery suckers, stand-by location telemetry, custom assistants, and partner networks.
    3.  **Minimalist**: Highly conservative, clean-cut list addressing media stubs, alternative dialers, and default carrier packages.
*   **Dynamic Custom Profiles**: Easily model custom lists by naming, appending clear descriptions, and checking specific packages.
*   **Queue-Based Loaders**: Load custom configurations into the bulk selection queue to review and run, or choose to instantly apply profiles safely via high-speed database transactions.

### 4. 👥 Open-Source Community Repositories (Community Tab)
*   **Public Debloat Recipes**: Built-in community lists curated by expert maintainers targeting different OEM structures (Samsung, Xiaomi, Xiaomi/Miui, Oppo, Realme, etc.).
*   **Sync & Run Lifecycle**: View, download, and apply crowd-sourced debloating recipes immediately into local systems.

### 5. 🛠️ Expert Backup & Rollback Engineering (Expert Tab)
The robust safe-recovery core of CoreVoid Pro prevents bricking through deep transactional backups:
*   **Nandroid Backup Snapshots Manager**: Captures structural snapshots of all current disabled package names. Easily save names, timestamps, and revert the entire OS state seamlessly.
*   **Historical Rollback Ledger**: Inserts a tracking row in the local database for every change made, keeping records of application metadata, risks, and a rollback trigger to bring back any app immediately.
*   **Universal Export Pipeline**:
    *   **ADB Shell Script Extractor**: Copy automated `.sh` structures directly to a computer terminal to manage the device manually over USB Debugging.
    *   **Universal JSON Document Writer**: Structured object configurations ideal for secondary backup storage.
    *   **Pristine CSV Report Generator**: Properly formatted row-column fields (Comma-Separated Values) compatible with Excel and Google Sheets to model, inspect, and share setups.

---

## 🗄️ Database & Schema Specifications

CoreVoid Pro relies on a high-integrity **Room SQLite Database** structured on **Schema Version 2**:

### Entity Relationships

```
┌──────────────────────────────────────┐          ┌──────────────────────────────────────┐
│          rollback_items              │          │           backup_snapshots           │
├──────────────────────────────────────┤          ├──────────────────────────────────────┤
│ id [PK: AutoIncrement]               │          │ id [PK: AutoIncrement]               │
│ packageName (String)                 │          │ snapshotName (String)                │
│ appName (String)                     │          │ createdAt (Long)                     │
│ disabledAt (Long)                    │          │ disabledPackagesJson (String)        │
│ status ("DISABLED"|"FROZEN"|...)     │          │ appCount (Int)                       │
│ riskCategory (String)                │          └──────────────────────────────────────┘
│ isSystem (Boolean)                   │
│ notes (String)                       │          ┌──────────────────────────────────────┐
└──────────────────────────────────────┘          │           debloat_profiles           │
                                                  ├──────────────────────────────────────┤
                                                  │ id [PK: AutoIncrement]               │
                                                  │ name (String)                        │
                                                  │ description (String)                 │
                                                  │ packageNamesJson (String)            │
                                                  │ isPreset (Boolean)                   │
                                                  │ createdAt (Long)                     │
                                                  └──────────────────────────────────────┘
```

---

## 🛡️ Integrity & Contract Safety Code

To prevent critical Android OS failures, CoreVoid Pro implements strict **Contract-Based Core Guardrails**:
1.  **Critical System Lockouts**: Essential Android services, storage access frameworks, runtime package installers, and device telephone radios are hard-shielded from disabling operations inside the UI to protect user data from soft loops.
2.  **Self-Correction System**: During migrations or modifications, db transactions enforce non-null schemas, providing complete recovery triggers in `RollbackDao` even on un-rooted Android packages.
3.  **Encapsulated ViewModels**: State mutations are kept inside pure Kotlin Flows securely bounded under `viewModelScope` architectures, protecting interactive screen layers from threading failures or race conditions.

---

## ⚙️ Development & Testing Rules

### Build Checklist
*   **Language**: Kotlin 2.0+
*   **Build Tool**: Gradle (with Kotlin DSL configuration - `*.gradle.kts`)
*   **UI Toolkit**: Jetpack Compose 1.7+ with Material 3 styling
*   **Database**: Room Persistence Components (KSP compilation processor)
*   **Networking**: Retrofit 2 + Moshi (Moshi-Kotlin) for communication with the Gemini AI engine.

### Verification Flow
Verify build configuration validity:
```bash
gradle compileDebugKotlin
```
Test execution framework for Unit and JVM-driven Mock tests:
```bash
gradle :app:testDebugUnitTest
```
