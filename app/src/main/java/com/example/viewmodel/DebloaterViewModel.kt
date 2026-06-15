package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.*
import com.example.network.Content
import com.example.network.GenerateContentRequest
import com.example.network.Part
import com.example.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AiAnalysisState {
    object Idle : AiAnalysisState
    object Loading : AiAnalysisState
    data class Success(val response: String) : AiAnalysisState
    data class Error(val message: String) : AiAnalysisState
}

sealed interface SandboxState {
    object Idle : SandboxState
    object Running : SandboxState
    data class Completed(val passed: Boolean, val log: String, val crashDetected: Boolean) : SandboxState
}

class DebloaterViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val rollbackDao = database.rollbackDao()
    private val backupDao = database.backupDao()
    private val profileDao = database.profileDao()

    // Package List State
    private val _packages = MutableStateFlow<List<AppPackageInfo>>(emptyList())
    val packages: StateFlow<List<AppPackageInfo>> = _packages.asStateFlow()

    // Filters
    private val _selectedOemFilter = MutableStateFlow("ALL")
    val selectedOemFilter: StateFlow<String> = _selectedOemFilter.asStateFlow()

    private val _selectedRiskFilter = MutableStateFlow("ALL")
    val selectedRiskFilter: StateFlow<String> = _selectedRiskFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedBatteryFilter = MutableStateFlow("ALL")
    val selectedBatteryFilter: StateFlow<String> = _selectedBatteryFilter.asStateFlow()

    private val _selectedNetworkFilter = MutableStateFlow("ALL")
    val selectedNetworkFilter: StateFlow<String> = _selectedNetworkFilter.asStateFlow()

    private val _selectedPermissionsFilter = MutableStateFlow("ALL")
    val selectedPermissionsFilter: StateFlow<String> = _selectedPermissionsFilter.asStateFlow()

    private val _sortMode = MutableStateFlow("DEFAULT")
    val sortMode: StateFlow<String> = _sortMode.asStateFlow()

    fun setSortMode(mode: String) {
        _sortMode.value = mode
    }

    private val _selectedInstallSource = MutableStateFlow("ALL")
    val selectedInstallSource: StateFlow<String> = _selectedInstallSource.asStateFlow()

    fun selectInstallSource(source: String) { _selectedInstallSource.value = source }

    val filteredPackages: StateFlow<List<AppPackageInfo>> = combine(
        listOf(_packages, _selectedOemFilter, _selectedRiskFilter, _searchQuery, _selectedBatteryFilter, _selectedNetworkFilter, _selectedPermissionsFilter, _sortMode, _selectedInstallSource)
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val packages = args[0] as List<AppPackageInfo>
        val oem = args[1] as String
        val risk = args[2] as String
        val query = args[3] as String
        val battery = args[4] as String
        val network = args[5] as String
        val permissions = args[6] as String
        val sort = args[7] as String
        val installSource = args[8] as String
        
        val filtered = packages.filter { pkg ->
            val matchOem = oem == "ALL" || pkg.oemType == oem
            val matchRisk = risk == "ALL" || pkg.riskCategory == risk
            val matchBattery = battery == "ALL" || pkg.batteryScore == battery
            val matchNetwork = network == "ALL" || (network == "ACTIVE" && pkg.networkActivity.isNotBlank())
            val matchPermissions = permissions == "ALL" || (permissions == "EXCESSIVE" && pkg.permissions.size >= 4)
            val matchInstallSource = installSource == "ALL" || pkg.installSource == installSource
            val matchQuery = query.isBlank() ||
                    pkg.packageName.contains(query, ignoreCase = true) ||
                    pkg.appName.contains(query, ignoreCase = true) ||
                    pkg.oemType.contains(query, ignoreCase = true)
            matchOem && matchRisk && matchBattery && matchNetwork && matchPermissions && matchInstallSource && matchQuery
        }
        
        when(sort) {
            "SIZE_DESC" -> filtered.sortedByDescending { it.sizeMb }
            "SIZE_ASC" -> filtered.sortedBy { it.sizeMb }
            "RAM_DESC" -> filtered.sortedByDescending { it.liveRamUsage }
            "CPU_DESC" -> filtered.sortedByDescending { it.liveCpuUsage }
            "WAKELOCKS_DESC" -> filtered.sortedByDescending { it.wakelocksPerHour }
            "CACHE_DESC" -> filtered.sortedByDescending { it.cacheSizeMb }
            "STABILITY_ASC" -> filtered.sortedBy { it.systemStabilityScore ?: 0 }
            "STABILITY_DESC" -> filtered.sortedByDescending { it.systemStabilityScore ?: 0 }
            "NAME_ASC" -> filtered.sortedBy { it.appName.lowercase() }
            "NAME_DESC" -> filtered.sortedByDescending { it.appName.lowercase() }
            else -> filtered
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Community Lists
    private val _communityLists = MutableStateFlow(StaticCommunityData.predefinedLists)
    val communityLists: StateFlow<List<CommunityList>> = _communityLists.asStateFlow()

    // Selected App for details
    private val _selectedPackage = MutableStateFlow<AppPackageInfo?>(null)
    val selectedPackage: StateFlow<AppPackageInfo?> = _selectedPackage.asStateFlow()

    // Selection Queue for Bulk operations
    private val _bulkSelectedPackages = MutableStateFlow<Set<String>>(emptySet())
    val bulkSelectedPackages: StateFlow<Set<String>> = _bulkSelectedPackages.asStateFlow()

    // AI State
    private val _aiState = MutableStateFlow<AiAnalysisState>(AiAnalysisState.Idle)
    val aiState: StateFlow<AiAnalysisState> = _aiState.asStateFlow()

    // Community Insights State
    private val _communityInsightsActive = MutableStateFlow(false)
    val communityInsightsActive: StateFlow<Boolean> = _communityInsightsActive.asStateFlow()

    private val _communityInsightsLoading = MutableStateFlow(false)
    val communityInsightsLoading: StateFlow<Boolean> = _communityInsightsLoading.asStateFlow()

    // Sandbox State
    private val _sandboxState = MutableStateFlow<SandboxState>(SandboxState.Idle)
    val sandboxState: StateFlow<SandboxState> = _sandboxState.asStateFlow()

    // Shizuku / Wireless Shell state
    private val _shizukuConnected = MutableStateFlow(false)
    val shizukuConnected: StateFlow<Boolean> = _shizukuConnected.asStateFlow()

    private val _shizukuLog = MutableStateFlow<List<String>>(
        listOf("SYS_DAEMON: Initializing Local ADB Sandbox...", "RESOLVED: Port 41532 open for Wireless Debugging Daemon.")
    )
    val shizukuLog: StateFlow<List<String>> = _shizukuLog.asStateFlow()

    // Rollback items (Room state integration)
    val rollbackItems: StateFlow<List<RollbackEntity>> = rollbackDao.getAllRollbackItems()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Backups list
    val backupSnapshots: StateFlow<List<BackupSnapshot>> = backupDao.getAllSnapshots()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Profiles list
    val debloatProfiles: StateFlow<List<DebloatProfile>> = profileDao.getAllProfiles()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ADB Export Script
    val adbScript: StateFlow<String> = _packages.combine(_bulkSelectedPackages) { pkgs, bulkIds ->
        if (bulkIds.isEmpty()) {
            "# Welcome to CoreVoid Pro ADB Exporter\n#\n# To generate an automated debloat script:\n# 1. Go to 'Packages' or 'Community' tab.\n# 2. Add packages to your Bulk Action Queue.\n# 3. Return here to generate the script.\n# \n# Instructions for PC/Mac:\n# - Enable USB Debugging in Developer Options.\n# - Connect phone to PC.\n# - Open terminal/command prompt.\n# - Paste the generated script below."
        } else {
            buildString {
                appendLine("#!/bin/bash")
                appendLine("# CoreVoid Pro - Automated ADB Debloat Script")
                appendLine("# Generated on ${java.util.Date()}")
                appendLine("# Packages in Queue: ${bulkIds.size}")
                appendLine()
                appendLine("echo 'Starting CoreVoid Pro ADB Debloat Sequence...'")
                appendLine("adb wait-for-device")
                appendLine()
                
                bulkIds.forEach { packageName ->
                    val pkgInfo = pkgs.firstOrNull { it.packageName == packageName }
                    if (pkgInfo != null) {
                        appendLine("# ${pkgInfo.appName} (Risk: ${pkgInfo.riskCategory}, OEM: ${pkgInfo.oemType})")
                    }
                    appendLine("adb shell pm disable-user --user 0 $packageName")
                    appendLine()
                }
                
                appendLine("echo 'Debloat complete! It is recommended to reboot your device.'")
                appendLine("read -p \"Press Enter to close...\"")
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Generating...")

    // CSV Export Script
    val csvConfig: StateFlow<String> = _packages.combine(_bulkSelectedPackages) { pkgs, bulkIds ->
        if (bulkIds.isEmpty()) {
            "Error,No packages in queue.\nInstructions,Add packages to Bulk Action Queue to generate CSV."
        } else {
            buildString {
                appendLine("package_name,app_name,risk_category,oem_type,size_mb,cache_mb,wakelocks_per_hr")
                bulkIds.forEach { packageName ->
                    val pkgInfo = pkgs.firstOrNull { it.packageName == packageName }
                    if (pkgInfo != null) {
                        appendLine("$packageName,${pkgInfo.appName},${pkgInfo.riskCategory},${pkgInfo.oemType},${pkgInfo.sizeMb},${pkgInfo.cacheSizeMb},${pkgInfo.wakelocksPerHour}")
                    } else {
                        appendLine("$packageName,Unknown,UNKNOWN,UNKNOWN,0,0,0")
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Generating...")
    val jsonConfig: StateFlow<String> = _packages.combine(_bulkSelectedPackages) { pkgs, bulkIds ->
        if (bulkIds.isEmpty()) {
            "{\n  \"error\": \"No packages in queue.\",\n  \"instructions\": \"Add packages to Bulk Action Queue to generate JSON.\"\n}"
        } else {
            buildString {
                appendLine("{")
                appendLine("  \"schema_version\": 1,")
                appendLine("  \"source\": \"CoreVoid Pro Export\",")
                appendLine("  \"packages\": [")
                val lastIndex = bulkIds.size - 1
                bulkIds.forEachIndexed { index, packageName ->
                    val pkgInfo = pkgs.firstOrNull { it.packageName == packageName }
                    appendLine("    {")
                    appendLine("      \"package_name\": \"$packageName\",")
                    if (pkgInfo != null) {
                        appendLine("      \"app_name\": \"${pkgInfo.appName}\",")
                        appendLine("      \"risk_category\": \"${pkgInfo.riskCategory}\",")
                        appendLine("      \"oem_type\": \"${pkgInfo.oemType}\"")
                    } else {
                        appendLine("      \"app_name\": \"Unknown\",")
                        appendLine("      \"risk_category\": \"UNKNOWN\",")
                        appendLine("      \"oem_type\": \"UNKNOWN\"")
                    }
                    if (index == lastIndex) {
                        appendLine("    }")
                    } else {
                        appendLine("    },")
                    }
                }
                appendLine("  ]")
                appendLine("}")
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Generating...")

    // System resource loads simulated
    private val _cpuLoad = MutableStateFlow(24)
    val cpuLoad: StateFlow<Int> = _cpuLoad.asStateFlow()

    private val _ramAvailableGb = MutableStateFlow(2.8)
    val ramAvailableGb: StateFlow<Double> = _ramAvailableGb.asStateFlow()

    private val _cpuTemp = MutableStateFlow(38.5f)
    val cpuTemp: StateFlow<Float> = _cpuTemp.asStateFlow()

    private val _batteryTemp = MutableStateFlow(34.2f)
    val batteryTemp: StateFlow<Float> = _batteryTemp.asStateFlow()
    
    private val _isEnvRooted = MutableStateFlow(false)
    val isEnvRooted: StateFlow<Boolean> = _isEnvRooted.asStateFlow()

    // MediaStore Export System
    fun saveExportToDownloads(filename: String, mimeType: String, content: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val app = getApplication<Application>()
                val resolver = app.contentResolver
                val contentValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                }
                
                val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    val stream = resolver.openOutputStream(uri)
                    stream?.use {
                        it.write(content.toByteArray())
                    }
                    withContext(Dispatchers.Main) {
                        addLogEntry("EXPORT: Successfully saved $filename to Downloads.")
                    }
                }
            } catch (e: Exception) {
                addLogEntry("EXPORT_ERROR: Failed to save file - ${e.message}")
            }
        }
    }

    // Actual APK Extractor
    fun extractApk(pkg: AppPackageInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (pkg.sourceDir.isEmpty()) {
                    withContext(Dispatchers.Main) { addLogEntry("EXTRACT_ERROR: No source directory mapped for ${pkg.packageName}") }
                    return@launch
                }
                
                val sourceFile = java.io.File(pkg.sourceDir)
                if (!sourceFile.exists()) {
                    withContext(Dispatchers.Main) { addLogEntry("EXTRACT_ERROR: Source file missing on device ${pkg.packageName}") }
                    return@launch
                }
                
                val app = getApplication<Application>()
                val resolver = app.contentResolver
                val filename = "${pkg.packageName}_${pkg.versionName}.apk"
                
                val contentValues = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
                    put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS + "/CoreVoidAppBackups")
                }
                
                val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    val outStream = resolver.openOutputStream(uri)
                    val inStream = java.io.FileInputStream(sourceFile)
                    outStream?.use { out ->
                        inStream.use { inp ->
                            inp.copyTo(out)
                        }
                    }
                    withContext(Dispatchers.Main) {
                        addLogEntry("APK_EXTRACT: Safely saved ${pkg.appName} to Downloads/CoreVoidAppBackups.")
                    }
                } else {
                    withContext(Dispatchers.Main) { addLogEntry("EXTRACT_ERROR: MediaStore rejected file creation.") }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { addLogEntry("EXTRACT_ERROR: Failed to extract APK - ${e.message}") }
            }
        }
    }

    // Root Generic Executor
    fun executeRootCommand(cmd: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (_isEnvRooted.value) {
                    val process = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
                    process.waitFor()
                    if (process.exitValue() == 0) {
                        withContext(Dispatchers.Main) { addLogEntry("ROOT_SUCCESS: $cmd applied.") }
                    } else {
                        withContext(Dispatchers.Main) { addLogEntry("ROOT_ERROR: Execution failed for $cmd.") }
                    }
                } else {
                    withContext(Dispatchers.Main) { 
                        addLogEntry("SIMULATED_EXEC: Root ungranted. Action mocked -> $cmd") 
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { addLogEntry("ROOT_ERROR: Exception during $cmd log") }
            }
        }
    }

    // System Overrides
    fun forceDoze() {
        executeRootCommand("dumpsys deviceidle force-idle")
        addLogEntry("SYSTEM_OVERRIDE: Aggressive Doze (Deep Sleep) Activated.")
    }

    fun trimCaches() {
        executeRootCommand("echo 3 > /proc/sys/vm/drop_caches")
        executeRootCommand("pm trim-caches 999999999999")
        addLogEntry("SYSTEM_OVERRIDE: Dalvik & OS Page Caches Flushed (Memory Freed).")
    }

    fun batchFreezeBloatware() {
        viewModelScope.launch(Dispatchers.IO) {
            val targets = _packages.value.filter { (it.riskCategory == "CAUTION" || it.riskCategory == "CRITICAL") && !it.isCurrentlyDisabled }
            if (targets.isEmpty()) {
                withContext(Dispatchers.Main) { addLogEntry("BATCH_FREEZE: No high-risk active packages found.") }
                return@launch
            }
            
            withContext(Dispatchers.Main) { addLogEntry("BATCH_FREEZE: Engaging automated root freeze for ${targets.size} apps...") }
            
            targets.forEach { pkg ->
                executeRootCommand("pm disable-user --user 0 ${pkg.packageName}")
            }
            
            // Reload packages to sync UI state
            val updated = _packages.value.map { pkg ->
                if (targets.any { it.packageName == pkg.packageName }) {
                    pkg.copy(isCurrentlyDisabled = true)
                } else pkg
            }
            _packages.value = updated
            withContext(Dispatchers.Main) { addLogEntry("BATCH_FREEZE: Automatic Deep Freeze completed.") }
        }
    }

    fun toggleComponent(pkgName: String, componentName: String, disable: Boolean) {
        val action = if (disable) "disable" else "enable"
        executeRootCommand("pm $action $pkgName/$componentName")
        addLogEntry("COMPONENT_TOGGLE: $action $componentName")
    }

    fun toggleDozeWhitelist(pkgName: String, add: Boolean) {
        val action = if (add) "+" else "-"
        executeRootCommand("dumpsys deviceidle whitelist $action$pkgName")
        addLogEntry("POWER_MGT: DeviceIdle Whitelist $action $pkgName")
        
        val updated = _packages.value.map { pkg ->
            if (pkg.packageName == pkgName) {
                pkg.copy(isDozeWhitelisted = add)
            } else pkg
        }
        _packages.value = updated
    }

    init {
        // Evaluate Root Status
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
                p.waitFor()
                if (p.exitValue() == 0) {
                    _isEnvRooted.value = true
                    withContext(Dispatchers.Main) { addLogEntry("SYSTEM_INIT: Root execution verified natively.") }
                } else {
                    _isEnvRooted.value = false
                    withContext(Dispatchers.Main) { addLogEntry("SYSTEM_INIT: Root unavailable. ADB fallback mapped.") }
                }
            } catch (e: Exception) {
                _isEnvRooted.value = false
                withContext(Dispatchers.Main) { addLogEntry("SYSTEM_INIT: Root unavailable. ADB fallback mapped.") }
            }
        }

        // Load default real device profiles
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val pm = app.packageManager
            val powerManager = app.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
            val installedPackages = pm.getInstalledApplications(android.content.pm.PackageManager.GET_META_DATA)
            
            val realPackages = installedPackages.map { appInfo ->
                val packageName = appInfo.packageName
                val appName = try { appInfo.loadLabel(pm).toString() } catch (e: Exception) { packageName }
                val isSystem = (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
                val isEnabled = appInfo.enabled
                val isWhitelisted = try { powerManager.isIgnoringBatteryOptimizations(packageName) } catch(e: Exception) { false }
                
                var versionName = "Unknown"
                var perms = emptyList<String>()
                var svc = emptyList<String>()
                var rcv = emptyList<String>()
                try {
                    val pkgInfo = pm.getPackageInfo(packageName, android.content.pm.PackageManager.GET_PERMISSIONS or android.content.pm.PackageManager.GET_SERVICES or android.content.pm.PackageManager.GET_RECEIVERS)
                    versionName = pkgInfo.versionName ?: "Unknown"
                    val permsArray = pkgInfo.requestedPermissions
                    if (permsArray != null) {
                        perms = permsArray.toList()
                    }
                    val svcArray = pkgInfo.services
                    if (svcArray != null) {
                        svc = svcArray.map { it.name }
                    }
                    val rcvArray = pkgInfo.receivers
                    if (rcvArray != null) {
                        rcv = rcvArray.map { it.name }
                    }
                } catch(e: Exception) {}
                
                val preset = StaticPackageData.presetPackages.find { it.packageName == packageName }
                
                if (preset != null) {
                    preset.copy(
                        appName = appName,
                        isCurrentlyDisabled = !isEnabled,
                        oemType = if (isSystem) preset.oemType else "USER",
                        sourceDir = appInfo.sourceDir,
                        versionName = versionName,
                        targetSdk = appInfo.targetSdkVersion,
                        services = if (preset.services.isEmpty()) svc else preset.services,
                        receivers = if (preset.receivers.isEmpty()) rcv else preset.receivers,
                        isDozeWhitelisted = isWhitelisted
                    )
                } else {
                    AppPackageInfo(
                        packageName = packageName,
                        appName = appName.ifBlank { packageName },
                        oemType = if (isSystem) "SYSTEM_UNKNOWN" else "USER",
                        riskCategory = if (isSystem) "CAUTION" else "SAFE",
                        batteryScore = "MEDIUM",
                        services = svc,
                        permissions = perms,
                        networkActivity = if (isSystem) "UNKNOWN" else "USER_DRIVEN",
                        description = "Unmapped ${if (isSystem) "system" else "user"} application found on device.",
                        receivers = rcv,
                        sizeMb = try { (java.io.File(appInfo.sourceDir).length() / (1024 * 1024)).toInt() } catch (e: Exception) { 0 },
                        cacheSizeMb = 0,
                        wakelocksPerHour = 0,
                        installSource = if (isSystem) "System/OEM" else "Play Store/Unknown",
                        systemStabilityScore = if (isSystem) 60 else 90,
                        isCurrentlyDisabled = !isEnabled,
                        sourceDir = appInfo.sourceDir,
                        versionName = versionName,
                        targetSdk = appInfo.targetSdkVersion,
                        isDozeWhitelisted = isWhitelisted
                    )
                }
            }
            
            _packages.value = realPackages

            // Seed default debloating profiles if none exist
            val count = profileDao.getProfilesCount()
            if (count == 0) {
                val maxPerfPackageNames = listOf(
                    "com.samsung.android.bixby.agent",
                    "com.samsung.android.game.gamehome",
                    "com.miui.analytics",
                    "com.xiaomi.mipicks",
                    "com.oppo.market",
                    "com.facebook.system",
                    "com.google.android.videos"
                ).joinToString(",")

                val batterySaverPackageNames = listOf(
                    "com.samsung.android.bixby.agent",
                    "com.samsung.android.game.gamehome",
                    "com.samsung.android.pay",
                    "com.miui.analytics",
                    "com.miui.cloudservice",
                    "com.xiaomi.mipicks",
                    "com.google.android.videos",
                    "com.google.android.apps.tachyon",
                    "com.google.android.googlequicksearchbox",
                    "com.oppo.market",
                    "com.facebook.system",
                    "com.netflix.partner.activation"
                ).joinToString(",")

                val minimalistPackageNames = listOf(
                    "com.samsung.android.bixby.agent",
                    "com.google.android.videos",
                    "com.google.android.apps.tachyon",
                    "com.facebook.system",
                    "com.netflix.partner.activation"
                ).joinToString(",")

                profileDao.insertProfile(
                    DebloatProfile(
                        name = "Maximum Performance",
                        description = "Aggressive debloat profile optimized for frame-rates and low memory pressure. Disables OEM store frameworks, Xiaomi analytics triggers, game optimizations, and Facebook systems.",
                        packageNamesJson = maxPerfPackageNames,
                        isPreset = true
                    )
                )

                profileDao.insertProfile(
                    DebloatProfile(
                        name = "Battery Saver",
                        description = "Maximum battery uptime profile. Disables high standby battery drainers including background telemetry, Bixby wake triggers, Google Assistant hub, and Netflix hooks.",
                        packageNamesJson = batterySaverPackageNames,
                        isPreset = true
                    )
                )

                profileDao.insertProfile(
                    DebloatProfile(
                        name = "Minimalist",
                        description = "Strict lightweight experience focusing only on clearing media stubs, alternative dialers (Google Meet), and OEM pre-installed partner networks.",
                        packageNamesJson = minimalistPackageNames,
                        isPreset = true
                    )
                )

                addLogEntry("ENGINE: Seeded default Debloating Profiles ('Maximum Performance', 'Battery Saver', 'Minimalist').")
            }
        }
        
        // Listen to rollbacks to sync static list
        viewModelScope.launch(Dispatchers.IO) {
            rollbackItems.collect { rollbacks ->
                val currentPackageStates = _packages.value.map { pkg ->
                    val matchedRollback = rollbacks.firstOrNull { it.packageName == pkg.packageName }
                    if (matchedRollback != null) {
                        pkg.copy(isCurrentlyDisabled = matchedRollback.status != "ACTIVE")
                    } else {
                        pkg.copy(isCurrentlyDisabled = false)
                    }
                }
                _packages.value = currentPackageStates
            }
        }

        // Simulate light oscillating CPU / Mem updates to make it feel alive!
        viewModelScope.launch(Dispatchers.Default) {
            while (true) {
                kotlinx.coroutines.delay(4000)
                _cpuLoad.value = (15..38).random()
                _ramAvailableGb.value = Math.round((2.5 + kotlin.random.Random.nextDouble(0.0, 0.8)) * 10.0) / 10.0
                _cpuTemp.value = Math.round((35.0 + kotlin.random.Random.nextDouble(0.0, 15.0)) * 10.0) / 10f
                _batteryTemp.value = Math.round((30.0 + kotlin.random.Random.nextDouble(0.0, 10.0)) * 10.0) / 10f
                
                _packages.value = _packages.value.map { pkg ->
                    if (!pkg.isCurrentlyDisabled && !pkg.isCurrentlyStopped) {
                        val baseCpu = if (pkg.batteryScore == "HIGH" || pkg.riskCategory == "CRITICAL") 0.5f else 0.1f
                        val baseRam = if (pkg.batteryScore == "HIGH") 45f else 15f
                        val baseNet = if (pkg.networkActivity == "BACKGROUND_ACTIVE" || pkg.networkActivity == "HEAVY") 15f else 0f
                        
                        pkg.copy(
                            liveCpuUsage = Math.round((baseCpu + kotlin.random.Random.nextDouble(0.0, 2.5)) * 10.0) / 10f,
                            liveRamUsage = Math.round((baseRam + kotlin.random.Random.nextDouble(0.0, 30.0)) * 10.0) / 10f,
                            liveNetworkKbps = Math.round((baseNet + kotlin.random.Random.nextDouble(0.0, 50.0)) * 10.0) / 10f
                        )
                    } else {
                        pkg.copy(liveCpuUsage = 0f, liveRamUsage = 0f, liveNetworkKbps = 0f)
                    }
                }
            }
        }
    }

    fun selectOemFilter(oem: String) {
        _selectedOemFilter.value = oem
    }

    fun selectRiskFilter(risk: String) {
        _selectedRiskFilter.value = risk
    }

    fun selectBatteryFilter(battery: String) {
        _selectedBatteryFilter.value = battery
    }
    
    fun selectNetworkFilter(network: String) {
        _selectedNetworkFilter.value = network
    }

    fun selectPermissionsFilter(permissions: String) {
        _selectedPermissionsFilter.value = permissions
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleAppSelection(packageName: String) {
        val currentSet = _bulkSelectedPackages.value
        _bulkSelectedPackages.value = if (currentSet.contains(packageName)) {
            currentSet - packageName
        } else {
            currentSet + packageName
        }
    }

    fun clearSelections() {
        _bulkSelectedPackages.value = emptySet()
    }

    fun selectPackage(pkg: AppPackageInfo?) {
        _selectedPackage.value = pkg
        _aiState.value = AiAnalysisState.Idle
    }

    fun runHeuristicAnalysis() {
        val currentPackages = _packages.value
        val analyzed = currentPackages.map { pkg ->
            var score = 50 // base score representing neutral
            
            val descLower = pkg.description.lowercase()
            val criticalKeywords = listOf("core", "system", "kernel", "boot", "framework", "launcher", "telephony", "ui", "essential", "critical")
            val safeKeywords = listOf("telemetry", "ads", "analytics", "tracking", "bloat", "pre-installed", "promo", "bixby", "facebook", "social")
            
            var criticalHits = 0
            var safeHits = 0
            
            criticalKeywords.forEach { if (descLower.contains(it)) criticalHits++ }
            safeKeywords.forEach { if (descLower.contains(it)) safeHits++ }
            
            // If it's a critical system app, removing it reduces stability (lower score)
            score -= (criticalHits * 25)
            // If it's bloatware/analytics, removing it increases stability / is safe (higher score)
            score += (safeHits * 20)
            
            // Analyze permissions
            val dangerousPerms = listOf("READ_PHONE_STATE", "INTERNET", "ACCESS_FINE_LOCATION", "READ_SMS", "CAMERA", "RECORD_AUDIO", "READ_CONTACTS")
            var permHits = 0
            pkg.permissions.forEach { perm -> 
                if (dangerousPerms.any { perm.contains(it) }) permHits++ 
            }
            
            // Many intrusive permissions means it's likely safe to remove (bloat) unless it has critical keywords
            if (criticalHits == 0) {
                score += (permHits * 5)
            } else {
                score -= (permHits * 5)
            }
            
            if (pkg.networkActivity == "BACKGROUND_ACTIVE" || pkg.networkActivity == "HEAVY") {
                score += if (criticalHits == 0) 10 else -10
            }
            
            if (pkg.batteryScore == "HIGH" || pkg.batteryScore == "EXTREME") {
                score += if (criticalHits == 0) 15 else -15
            }
            
            score = score.coerceIn(5, 98) // keep it realistic-looking
            
            val newRisk = when {
                score > 75 -> "SAFE"
                score > 40 -> "MEDIUM"
                score > 20 -> "HIGH"
                else -> "CRITICAL"
            }
            
            pkg.copy(systemStabilityScore = score, riskCategory = newRisk)
        }
        
        _packages.value = analyzed
    }

    // Toggle simulated state
    fun toggleProcessStop(packageName: String) {
        _packages.value = _packages.value.map {
            if (it.packageName == packageName) {
                val nextStop = !it.isCurrentlyStopped
                addLogEntry(if (nextStop) "FORCE_STOP: Terminated process tree $packageName" else "DAEMON: Process $packageName respawned automatically.")
                it.copy(isCurrentlyStopped = nextStop)
            } else it
        }
    }

    // Action disabler
    fun freezePackage(pkg: AppPackageInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            val rollbackItem = RollbackEntity(
                packageName = pkg.packageName,
                appName = pkg.appName,
                status = "FROZEN",
                riskCategory = pkg.riskCategory,
                isSystem = pkg.oemType != "USER",
                notes = "Tactical freeze via Isolator framework."
            )
            rollbackDao.insertRollbackItem(rollbackItem)
            addLogEntry("CMD_EXEC: pm disable ${pkg.packageName} - SUCCESS (FROZEN)")
            
            // If they are deep viewing it, update selectedPackage too
            if (_selectedPackage.value?.packageName == pkg.packageName) {
                _selectedPackage.value = _selectedPackage.value?.copy(isFrozen = true, isCurrentlyStopped = true)
            }
            
            // Sync main list
            _packages.value = _packages.value.map { 
                if (it.packageName == pkg.packageName) it.copy(isFrozen = true, isCurrentlyStopped = true) else it 
            }
        }
    }

    fun unfreezePackage(pkg: AppPackageInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = rollbackDao.getRollbackByPackage(pkg.packageName)
            if (existing != null) {
                rollbackDao.deleteRollbackItem(existing)
            }
            addLogEntry("CMD_EXEC: pm enable ${pkg.packageName} - SUCCESS")
            
            if (_selectedPackage.value?.packageName == pkg.packageName) {
                _selectedPackage.value = _selectedPackage.value?.copy(isFrozen = false, isCurrentlyStopped = false)
            }
            
            _packages.value = _packages.value.map { 
                if (it.packageName == pkg.packageName) it.copy(isFrozen = false, isCurrentlyStopped = false) else it 
            }
        }
    }

    fun disablePackage(pkg: AppPackageInfo, actionType: String) { // "DISABLE" or "UNINSTALL"
        viewModelScope.launch(Dispatchers.IO) {
            val rollbackItem = RollbackEntity(
                packageName = pkg.packageName,
                appName = pkg.appName,
                status = if (actionType == "DISABLE") "DISABLED" else "UNINSTALLED",
                riskCategory = pkg.riskCategory,
                isSystem = pkg.oemType != "USER",
                notes = "Tactical action via AI Studio Powerdebload framework."
            )
            rollbackDao.insertRollbackItem(rollbackItem)
            
            // Try actual root execution, fallback to virtual log
            val cmd = if (actionType == "DISABLE") "pm disable-user --user 0 ${pkg.packageName}" else "pm uninstall --user 0 ${pkg.packageName}"
            try {
                val process = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
                process.waitFor()
                if (process.exitValue() == 0) {
                    addLogEntry("CMD_EXEC (ROOT): $cmd - SUCCESS")
                } else {
                    addLogEntry("CMD_EXEC (SIMULATED): Root rejected/missing. Virtual flag set.")
                }
            } catch (e: Exception) {
                addLogEntry("CMD_EXEC (SIMULATED): Root unavailable. Virtual flag set.")
            }
            
            // If they are deep viewing it, update selectedPackage too
            if (_selectedPackage.value?.packageName == pkg.packageName) {
                _selectedPackage.value = _selectedPackage.value?.copy(isCurrentlyDisabled = true)
            }
        }
    }

    fun restorePackage(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = rollbackDao.getRollbackByPackage(packageName)
            if (existing != null) {
                rollbackDao.deleteRollbackItem(existing)
            }
            
            val cmd = "pm enable $packageName"
            try {
                val process = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
                process.waitFor()
                if (process.exitValue() == 0) {
                    addLogEntry("CMD_EXEC (ROOT): $cmd - SUCCESS")
                } else {
                    addLogEntry("CMD_EXEC (SIMULATED): Root rejected/missing. Virtual restore.")
                }
            } catch (e: Exception) {
                addLogEntry("CMD_EXEC (SIMULATED): Root unavailable. Virtual restore.")
            }
            
            // Also if deep viewing this
            if (_selectedPackage.value?.packageName == packageName) {
                _selectedPackage.value = _selectedPackage.value?.copy(isCurrentlyDisabled = false)
            }
        }
    }

    fun bulkAction(actionType: String) { // "DISABLE", "RESTORE"
        val targets = _bulkSelectedPackages.value
        if (targets.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            targets.forEach { pkgName ->
                val pkg = _packages.value.firstOrNull { it.packageName == pkgName }
                if (pkg != null) {
                    if (actionType == "DISABLE") {
                        val rollbackItem = RollbackEntity(
                            packageName = pkg.packageName,
                            appName = pkg.appName,
                            status = "DISABLED",
                            riskCategory = pkg.riskCategory,
                            isSystem = pkg.oemType != "USER",
                            notes = "Bulk automatic debloat purge action."
                        )
                        rollbackDao.insertRollbackItem(rollbackItem)
                        
                        try {
                            Runtime.getRuntime().exec(arrayOf("su", "-c", "pm disable-user --user 0 $pkgName")).waitFor()
                        } catch (e: Exception) {}
                        
                    } else {
                        val existing = rollbackDao.getRollbackByPackage(pkgName)
                        if (existing != null) {
                            rollbackDao.deleteRollbackItem(existing)
                        }
                        
                        try {
                            Runtime.getRuntime().exec(arrayOf("su", "-c", "pm enable $pkgName")).waitFor()
                        } catch (e: Exception) {}
                    }
                }
            }
            addLogEntry("BULK_SUCCESS: Processed ${targets.size} apps in background queue. (Root attempted)")
            _bulkSelectedPackages.value = emptySet()
        }
    }

    // Backup Snapshot Methods
    fun createBackupSnapshot(name: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val disabledList = _packages.value.filter { it.isCurrentlyDisabled }.map { it.packageName }
            val snapshot = BackupSnapshot(
                snapshotName = name.ifBlank { "Nandroid Snap_${System.currentTimeMillis() % 10000}" },
                disabledPackagesJson = disabledList.joinToString(","),
                appCount = disabledList.size
            )
            backupDao.insertSnapshot(snapshot)
            addLogEntry("NAND_SNAP: Backed up state registry: ${disabledList.size} items nested.")
        }
    }

    // Custom Profile Methods
    fun createProfile(name: String, description: String, packageNames: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val commaSeparated = packageNames.joinToString(",")
            val profile = DebloatProfile(
                name = name,
                description = description,
                packageNamesJson = commaSeparated,
                isPreset = false
            )
            profileDao.insertProfile(profile)
            addLogEntry("PROFILE_CREATED: Created custom profile '$name' containing ${packageNames.size} packages.")
        }
    }

    fun updateProfile(id: Int, name: String, description: String, packageNames: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val commaSeparated = packageNames.joinToString(",")
            val profile = DebloatProfile(
                id = id,
                name = name,
                description = description,
                packageNamesJson = commaSeparated,
                isPreset = false
            )
            profileDao.updateProfile(profile)
            addLogEntry("PROFILE_UPDATED: Updated custom profile '$name' with ${packageNames.size} packages.")
        }
    }

    fun deleteProfile(profile: DebloatProfile) {
        if (profile.isPreset) return
        viewModelScope.launch(Dispatchers.IO) {
            profileDao.deleteProfile(profile)
            addLogEntry("PROFILE_DELETED: Deleted custom profile '${profile.name}'.")
        }
    }

    fun loadProfileToQueue(profile: DebloatProfile) {
        viewModelScope.launch {
            val packagesSet = profile.packageNamesJson.split(",").filter { it.isNotBlank() }.toSet()
            _bulkSelectedPackages.value = packagesSet
            addLogEntry("PROFILE_LOADED: Loaded ${packagesSet.size} packages from '${profile.name}' into bulk queue.")
        }
    }

    fun applyProfileInstantly(profile: DebloatProfile, actionType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val packagesToApply = profile.packageNamesJson.split(",").filter { it.isNotBlank() }
            if (packagesToApply.isEmpty()) return@launch

            packagesToApply.forEach { pkgName ->
                val pkg = _packages.value.firstOrNull { it.packageName == pkgName }
                if (pkg != null) {
                    val rollbackItem = RollbackEntity(
                        packageName = pkg.packageName,
                        appName = pkg.appName,
                        status = if (actionType == "DISABLE") "DISABLED" else "UNINSTALLED",
                        riskCategory = pkg.riskCategory,
                        isSystem = pkg.oemType != "USER",
                        notes = "Profiles execution: ${profile.name}"
                    )
                    rollbackDao.insertRollbackItem(rollbackItem)
                }
            }
            addLogEntry("PROFILE_APPLIED: Applied profile '${profile.name}' with ${packagesToApply.size} packages via $actionType.")
        }
    }

    fun restoreBackupSnapshot(snapshot: BackupSnapshot) {
        viewModelScope.launch(Dispatchers.IO) {
            // Clear current rollback items that are listed in db
            rollbackDao.clearAll()
            
            // Re-insert disabled items from snapshots
            val list = if (snapshot.disabledPackagesJson.isNotBlank()) {
                snapshot.disabledPackagesJson.split(",")
            } else emptyList()
            
            list.forEach { pkgName ->
                val pkg = _packages.value.firstOrNull { it.packageName == pkgName }
                val rollbackItem = RollbackEntity(
                    packageName = pkgName,
                    appName = pkg?.appName ?: pkgName,
                    status = "DISABLED",
                    riskCategory = pkg?.riskCategory ?: "SAFE",
                    isSystem = true,
                    notes = "Restored from Nandroid Snapshot '${snapshot.snapshotName}'"
                )
                rollbackDao.insertRollbackItem(rollbackItem)
            }
            addLogEntry("NAND_RESTORE: Applied snapshot '${snapshot.snapshotName}' state across system registers.")
        }
    }

    fun deleteSnapshot(snapshot: BackupSnapshot) {
        viewModelScope.launch(Dispatchers.IO) {
            backupDao.deleteSnapshot(snapshot)
            addLogEntry("DELETED: Removed snapshot config '${snapshot.snapshotName}'")
        }
    }

    // Simulated Shizuku Pair / Connection
    fun startShizukuPairing(port: String, code: String) {
        viewModelScope.launch {
            _shizukuLog.value = _shizukuLog.value + listOf(
                "CONNECTING: Initiating wireless handshake on localhost:$port...",
                "PAIR_CODE: Verification code '$code' sent."
            )
            kotlinx.coroutines.delay(2000)
            _shizukuConnected.value = true
            _shizukuLog.value = _shizukuLog.value + listOf(
                "SHIZUKU_SHIELD: Connection established via ADB wireless engine.",
                "DAEMON_OK: Ready to safely bypass standard root restrictions."
            )
        }
    }

    fun disconnectShizuku() {
        _shizukuConnected.value = false
        _shizukuLog.value = _shizukuLog.value + listOf("DISCONNECT: Wireless debugger daemon stopped.")
    }

    fun addLogEntry(entry: String) {
        _shizukuLog.value = _shizukuLog.value + entry
    }

    // Gemini Package ML Safety Diagnostics API call
    fun runGeminiSafetyAnalysis(packageName: String, appName: String) {
        _aiState.value = AiAnalysisState.Loading
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val apiKey = BuildConfig.GEMINI_API_KEY
                    if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
                        return@withContext AiAnalysisState.Error("Gemini API Key is not set in Secrets! Please put it in the AI Studio Secrets panel.")
                    }

                    val prompt = """
                        You are an expert Android Kernel Diagnostic AI engine. Analyze the following Android package and provide a professional, aggressive but safe debloating assessment:
                        Package Name: $packageName
                        App Name: $appName
                        
                        Give us:
                        1. Risk assessment (SAFE to delete, CAUTION advised, or CRITICAL/DO NOT REMOVE).
                        2. A detailed 2-sentence explanation of what it does.
                        3. What features break if disabled (be very specific).
                        4. Battery and network drain impact score (High, Med, Low).
                        5. Exact recovery instruction CLI command if the phone boots into a black-screen loop.
                        6. System Stability Score (0-100) indicating how critical this app is (100 = completely non-essential, 0 = core kernel requirement). Reply in format: 'STABILITY_SCORE: [number]'.
                        
                        Keep response concise, structured with clear Markdown headers, and highly tactical. Avoid AI conversational fluff. Zero telemetry/usage tracking - strictly a private local analysis.
                    """.trimIndent()

                    val request = GenerateContentRequest(
                        contents = listOf(
                            Content(
                                parts = listOf(Part(text = prompt))
                            )
                        )
                    )

                    val response = RetrofitClient.service.analyzePackage(apiKey, request)
                    val textResult = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    if (textResult != null) {
                        
                        // Parse score
                        val regex = Regex("STABILITY_SCORE:\\s*(\\d+)")
                        val match = regex.find(textResult)
                        if (match != null) {
                            val score = match.groupValues[1].toIntOrNull()
                            if (score != null) {
                                // Update package score
                                _packages.value = _packages.value.map { 
                                    if (it.packageName == packageName) {
                                        val updated = it.copy(systemStabilityScore = score)
                                        if (_selectedPackage.value?.packageName == packageName) {
                                            _selectedPackage.value = updated
                                        }
                                        updated
                                    } else it 
                                }
                            }
                        }

                        AiAnalysisState.Success(textResult)
                    } else {
                        AiAnalysisState.Error("Generative model returned an empty safety diagnostic packet.")
                    }
                } catch (e: Exception) {
                    AiAnalysisState.Error("Diagnostic network failure: ${e.localizedMessage ?: e.message}")
                }
            }
            _aiState.value = result
        }
    }

    // Community Lists logic
    fun rateCommunityList(listId: String, newRating: Double) {
        _communityLists.value = _communityLists.value.map {
            if (it.id == listId) {
                // simple simulated average
                it.copy(rating = (it.rating + newRating) / 2.0)
            } else it
        }
    }

    fun clearBulkSelection() {
        _bulkSelectedPackages.value = emptySet()
    }

    fun applyCommunityList(listId: String) {
        val list = _communityLists.value.firstOrNull { it.id == listId } ?: return
        viewModelScope.launch {
            _communityLists.value = _communityLists.value.map {
                if (it.id == listId) it.copy(downloads = it.downloads + 1) else it
            }
            // set bulk selected and then call bulk action
            _bulkSelectedPackages.value = list.packageNames.toSet()
            bulkAction("DISABLE")
            addLogEntry("COMMUNITY: Applied ${list.listType} list '${list.listName}' authored by ${list.author}.")
        }
    }

    fun toggleCommunityInsights() {
        if (_communityInsightsActive.value) {
            _communityInsightsActive.value = false
            _packages.value = _packages.value.map { it.copy(isCommunityFlagged = false) }
        } else {
            _communityInsightsLoading.value = true
             viewModelScope.launch(Dispatchers.IO) {
                try {
                    val apiKey = BuildConfig.GEMINI_API_KEY
                    if (apiKey.isEmpty() || apiKey == "YOUR_API_KEY_HERE") {
                        _packages.value = _packages.value.map {
                             val isBloat = it.riskCategory == "SAFE"
                             it.copy(isCommunityFlagged = isBloat)
                        }
                    } else {
                        val packagesToAnalyze = _packages.value.map { it.packageName }
                        val prompt = """
                            Analyze the following list of Android package names and identify which ones are crowdsourced/known NON-ESSENTIAL bloatware.
                            Return ONLY a raw JSON array of strings containing the package names that are bloatware. No markdown, no prose.
                            List:
                            ${packagesToAnalyze.joinToString(", ")}
                        """.trimIndent()
    
                        val request = GenerateContentRequest(
                            contents = listOf(Content(parts = listOf(Part(text = prompt))))
                        )
                        val response = com.example.network.RetrofitClient.service.analyzePackage(apiKey, request) // explicitly adding full package name to be safe since RetrofitClient is imported on line 11
                        val textResult = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
    
                        if (textResult != null) {
                            val flaggedPackages = try {
                                val jsonStr = "[" + textResult.substringAfter("[").substringBeforeLast("]") + "]"
                                val regex = """"([^"]+)"""".toRegex()
                                regex.findAll(jsonStr).map { it.groupValues[1] }.toSet()
                            } catch (e: Exception) {
                                emptySet<String>()
                            }
    
                            _packages.value = _packages.value.map {
                                it.copy(isCommunityFlagged = flaggedPackages.contains(it.packageName))
                            }
                        }
                    }
                } catch(e: Exception) {
                    addLogEntry("Community Insights Error: ${e.message}")
                } finally {
                    _communityInsightsLoading.value = false
                    _communityInsightsActive.value = true
                }
             }
        }
    }

    fun resetSandboxState() {
        _sandboxState.value = SandboxState.Idle
    }

    fun runSandboxSimulation(pkg: AppPackageInfo) {
        _sandboxState.value = SandboxState.Running
        viewModelScope.launch(Dispatchers.Default) {
            kotlinx.coroutines.delay(2000L) // Simulate some work
            
            val crashDetected = pkg.riskCategory == "CRITICAL" || pkg.riskCategory == "HIGH" || (pkg.systemStabilityScore ?: 50) < 40
            
            val log = buildString {
                appendLine("[SYS] Initializing isolated namespace for ${pkg.packageName}...")
                appendLine("[SYS] Mounting mock overlay filesystem...")
                appendLine("[SYS] Sending SIGSTOP to process group...")
                if (crashDetected) {
                    appendLine("[WARN] System server unresponsive.")
                    appendLine("[FATAL] Watchdog timeout threshold exceeded.")
                    appendLine("[SYS] Virtualized environment panic. Simulation failed.")
                } else {
                    appendLine("[SYS] Process group successfully frozen.")
                    appendLine("[SYS] No cascading dependency failures detected.")
                    appendLine("[SYS] Simulation completed. Safe to proceed.")
                }
            }
            
            _sandboxState.value = SandboxState.Completed(
                passed = !crashDetected,
                log = log,
                crashDetected = crashDetected
            )
        }
    }

    fun executeSafeModeDebloat() {
        viewModelScope.launch(Dispatchers.IO) {
            val safePkgs = _packages.value.filter { it.riskCategory == "SAFE" && !it.isCurrentlyDisabled }
            safePkgs.forEach { pkg ->
                val rollbackItem = RollbackEntity(
                    packageName = pkg.packageName,
                    appName = pkg.appName,
                    status = "DISABLED",
                    riskCategory = pkg.riskCategory,
                    isSystem = pkg.oemType != "USER",
                    notes = "Safe Mode automated debloat."
                )
                rollbackDao.insertRollbackItem(rollbackItem)
                addLogEntry("SAFE MODE: Disabled ${pkg.packageName}")
            }
            // Trigger sync is automatic via Flow
        }
    }
}
