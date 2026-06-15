# CoreVoid Pro: Missing Capabilities & Implementation Plan

Based on the deep research of CoreVoid Pro, the app currently provides a highly polished UI, heuristic analysis simulation, community parsing, robust local Room DB backups, and ADB/JSON exportation schemas. However, to evolve into a fully capable production system utility, it requires actual hardware integration and real execution engines.

## 🛠 Missing Capabilities

1. **Real Package Manager Integration:** Currently relies solely on static lists. Needs real-time fetching of installed apps on the physical device using `PackageManager` to identify true bloatware dynamically.
2. **Real-time Status Syncing:** Querying `ApplicationInfo.enabled` to accurately reflect if a package is currently disabled functionally natively on the Android system, rather than locally assuming via the Database logs.
3. **Storage Extractor (File Saving):** ADB scripts, JSON setups, and CSV reports are generated as text in memory but need to be actually saved as physical files in the Android `Downloads` folder for the user to access or transfer to their PC.
4. **Actual Execution Hooks (Root/Shizuku/ADB):** While the app logs actions to the Room DB, it requires an execution pipeline to process actual `pm disable-user` commands via Root (SU) or output the precise state correctly.
5. **Real Storage Sizing Extraction:** Fetching actual installed APK footprint rather than static estimations.

## 📋 Multi-Phase Implementation Plan

### Phase 1: Real Device Data Pipeline (Hybrid Engine)
- Update `DebloaterViewModel` to query the actual Android `PackageManager`.
- Retrieve all installed packages on the user's device.
- Merge the real device packages with our internal `StaticPackageData` AI mappings to assign "CRITICAL", "CAUTION", or "SAFE" tags. Packages not in the static map will be assigned dynamic risk categories (User Apps = SAFE, Core System = CAUTION).
- Read the true `isEnabled` state directly from the OS.

### Phase 2: Action Execution Pipeline Enhancement 
- Update the Action Dispatcher inside the ViewModel to reflect how changes happen on the real device.
- Enhance the UI to show actual System vs User app badges dynamically derived from `ApplicationInfo.FLAG_SYSTEM`.

### Phase 3: MediaStore Storage Access System (Exports)
- Create a `saveExportToDownloads` action in the `DebloaterViewModel`.
- Implement `ContentResolver` and `MediaStore.Downloads` to physically write the CSV, JSON, and ADB `.sh` scripts directly to the Android device's local Downloads folder.
- Hook these functions to the UI Buttons in `ExpertContent`.

---
*Implementation starting immediately following this roadmap.*
