package com.example.data

data class AppPackageInfo(
    val packageName: String,
    val appName: String,
    val oemType: String, // "SAMSUNG", "XIAOMI", "GOOGLE", "OPPO", "AOSP"
    val riskCategory: String, // "SAFE", "CAUTION", "CRITICAL"
    val batteryScore: String, // "HIGH", "MEDIUM", "LOW"
    val services: List<String>,
    val permissions: List<String>,
    val networkActivity: String,
    val description: String,
    val receivers: List<String> = emptyList(),
    var disabledComponents: List<String> = emptyList(),
    val sizeMb: Int,
    var isCurrentlyDisabled: Boolean = false,
    var isCurrentlyStopped: Boolean = false,
    var isCommunityFlagged: Boolean = false,
    var isFrozen: Boolean = false, // new phase 3 feature
    var wakelocksPerHour: Int = (0..50).random(), // new phase 3 feature
    var installSource: String = "OEM", // new phase 3 feature
    var cacheSizeMb: Int = (5..100).random(), // new phase 3 feature
    var systemStabilityScore: Int? = null, // To be calculated by ML
    var liveCpuUsage: Float = 0f,
    var liveRamUsage: Float = 0f,
    var liveNetworkKbps: Float = 0f,
    var sourceDir: String = "",
    var versionName: String = "Unknown",
    var targetSdk: Int = 0,
    var isDozeWhitelisted: Boolean = false
)

object StaticPackageData {
    val presetPackages = listOf(
        // Samsung Bloat
        AppPackageInfo(
            packageName = "com.samsung.android.bixby.agent",
            appName = "Bixby Voice Agent",
            oemType = "SAMSUNG",
            riskCategory = "SAFE",
            batteryScore = "HIGH",
            services = listOf("BixbyVoiceService", "VoiceWakeupService", "BixbyHotwordDetector"),
            permissions = listOf("RECORD_AUDIO", "ACCESS_FINE_LOCATION", "READ_CONTACTS", "WRITE_SECURE_SETTINGS"),
            networkActivity = "Background polls to bixby.samsung.com on voice triggers",
            description = "Samsung's virtual assistant. Completely safe to disable if you prefer Google Assistant or clean hands-free usage.",
            sizeMb = 145
        ),
        AppPackageInfo(
            packageName = "com.samsung.android.game.gamehome",
            appName = "Samsung Game Launcher",
            oemType = "SAMSUNG",
            riskCategory = "SAFE",
            batteryScore = "MEDIUM",
            services = listOf("GameHomeService", "GameOptimizationManager"),
            permissions = listOf("READ_PHONE_STATE", "PACKAGE_USAGE_STATS", "INTERNET"),
            networkActivity = "Downloads gaming news feeds and telemetry reporting",
            description = "Aggregates installed games and applies overrides. Frequently drains battery due to active catalog querying.",
            sizeMb = 84
        ),
        AppPackageInfo(
            packageName = "com.samsung.android.pay",
            appName = "Samsung Pay Framework",
            oemType = "SAMSUNG",
            riskCategory = "CAUTION",
            batteryScore = "HIGH",
            services = listOf("PayFrameworkService", "MSTTransmissionService", "NfcPaymentService"),
            permissions = listOf("CAMERA", "NFC", "USE_BIOMETRIC", "READ_PHONE_STATE"),
            networkActivity = "Encrypted transaction token handshakes and card updates",
            description = "Provides secure mobile payment interfaces. Disabling will break Samsung Pay, but increases basic standby battery life drastically.",
            sizeMb = 210
        ),
        
        // Xiaomi Bloat
        AppPackageInfo(
            packageName = "com.miui.analytics",
            appName = "Xiaomi Daemon Analytics",
            oemType = "XIAOMI",
            riskCategory = "SAFE",
            batteryScore = "HIGH",
            services = listOf("AnalyticsCollectService", "MiuiDaemonTracker"),
            permissions = listOf("READ_LOGS", "ACCESS_WIFI_STATE", "READ_PHONE_STATE", "INTERNET"),
            networkActivity = "Continuous upload of telemetry packets to tracking.miui.com",
            description = "Aggressive system tracker. Transmits device behavior metrics. Safe to purge.",
            sizeMb = 32
        ),
        AppPackageInfo(
            packageName = "com.miui.cloudservice",
            appName = "Xiaomi Mi Cloud Sync",
            oemType = "XIAOMI",
            riskCategory = "CAUTION",
            batteryScore = "MEDIUM",
            services = listOf("CloudSyncService", "AccountVerificationService"),
            permissions = listOf("GET_ACCOUNTS", "READ_CONTACTS", "WRITE_EXTERNAL_STORAGE", "ACCESS_FINE_LOCATION"),
            networkActivity = "Syncs files, photos, contacts, and logs to Xiaomi servers",
            description = "Enables Mi Cloud storage sync. Safe to debloat if you rely on Google Drive or on-prem backups.",
            sizeMb = 98
        ),
        AppPackageInfo(
            packageName = "com.xiaomi.mipicks",
            appName = "Xiaomi GetApps (App Store)",
            oemType = "XIAOMI",
            riskCategory = "SAFE",
            batteryScore = "HIGH",
            services = listOf("UpdateNotificationService", "AdPushService", "AppInstallerDaemon"),
            permissions = listOf("INSTALL_PACKAGES", "REQUEST_INSTALL_PACKAGES", "RECEIVE_BOOT_COMPLETED", "INTERNET"),
            networkActivity = "Spamming silent promotional queries to update-getapps.mi.com",
            description = "Xiaomi's alternative app catalogue. Bombards users with update notifications and persistent background advertising queries.",
            sizeMb = 120
        ),

        // Google Bloat / System
        AppPackageInfo(
            packageName = "com.google.android.videos",
            appName = "Google Play Movies & TV",
            oemType = "GOOGLE",
            riskCategory = "SAFE",
            batteryScore = "LOW",
            services = listOf("VideoPlaybackService", "NotificationScheduler"),
            permissions = listOf("INTERNET", "ACCESS_NETWORK_STATE"),
            networkActivity = "Querying catalog indexes occasionally",
            description = "Google Play digital movie library client. safe to remove.",
            sizeMb = 67
        ),
        AppPackageInfo(
            packageName = "com.google.android.apps.tachyon",
            appName = "Google Meet / Duo",
            oemType = "GOOGLE",
            riskCategory = "SAFE",
            batteryScore = "MEDIUM",
            services = listOf("VideoCallListener", "ContactsSyncJobService"),
            permissions = listOf("CAMERA", "RECORD_AUDIO", "READ_CONTACTS", "WAKE_LOCK"),
            networkActivity = "Background signaling listener for incoming calls",
            description = "Preloaded video call application. Safe to disable if unused.",
            sizeMb = 112
        ),
        AppPackageInfo(
            packageName = "com.google.android.googlequicksearchbox",
            appName = "Google App & Assistant Hub",
            oemType = "GOOGLE",
            riskCategory = "CAUTION",
            batteryScore = "HIGH",
            services = listOf("VoiceInteractionService", "HotwordDetectionService", "SearchWidgetProvider"),
            permissions = listOf("RECORD_AUDIO", "ACCESS_FINE_LOCATION", "READ_CONTACTS", "CALL_PHONE", "CAMERA"),
            networkActivity = "Sends search queries, discover feeds, and voice wake-word telemetry",
            description = "Handles home screen Google Feed, voice assistants, and widgets. Disabling breaks system voice commands and native gesture shortcuts.",
            sizeMb = 340
        ),

        // Oppo Bloat
        AppPackageInfo(
            packageName = "com.oppo.market",
            appName = "Oppo App Market",
            oemType = "OPPO",
            riskCategory = "SAFE",
            batteryScore = "HIGH",
            services = listOf("MarketDownloadService", "AppPushMessageService"),
            permissions = listOf("INSTALL_PACKAGES", "WRITE_EXTERNAL_STORAGE", "ACCESS_COARSE_LOCATION"),
            networkActivity = "Constant silent checking of update packages to oppomobile.com",
            description = "OEM App Store that pushes promotional overlays and auto-updates non-market apps.",
            sizeMb = 105
        ),

        // Critical System / AOSP A-Tier (Bootloop potential!)
        AppPackageInfo(
            packageName = "com.android.systemui",
            appName = "Android System UI",
            oemType = "AOSP",
            riskCategory = "CRITICAL",
            batteryScore = "HIGH",
            services = listOf("SystemUIService", "KeyguardService", "NotificationListener"),
            permissions = listOf("SYSTEM_ALERT_WINDOW", "STATUS_BAR", "WRITE_SECURE_SETTINGS", "BIND_ACCESSIBILITY_SERVICE"),
            networkActivity = "None / Only localized interprocess communications",
            description = "Controls notification drawer, navigation icons, status bar, and ambient lockscreens. Purging will cause immediate bootloops or fatal black-screens.",
            sizeMb = 115
        ),
        AppPackageInfo(
            packageName = "com.google.android.gms",
            appName = "Google Play Services",
            oemType = "GOOGLE",
            riskCategory = "CRITICAL",
            batteryScore = "HIGH",
            services = listOf("GmsCoreService", "LocationTriggerService", "FirebaseInstanceIdService"),
            permissions = listOf("ACCESS_FINE_LOCATION", "GET_ACCOUNTS", "READ_SMS", "RECEIVE_BOOT_COMPLETED", "BODY_SENSORS"),
            networkActivity = "Pushes and synchronizes real-time coordinate coordinates and notification pings",
            description = "Main bridge for push logs, maps, and authentications. Pure system dependency. Uninstalling breaks 95% of installed Android applications instantly.",
            sizeMb = 480
        ),
        AppPackageInfo(
            packageName = "com.android.providers.telephony",
            appName = "Telephony Providers Database",
            oemType = "AOSP",
            riskCategory = "CRITICAL",
            batteryScore = "LOW",
            services = listOf("MmsSmsProvider", "TelephonyBackupAgent"),
            permissions = listOf("READ_SMS", "WRITE_SMS", "READ_PHONE_STATE"),
            networkActivity = "Handles cellular radio configurations and network registers",
            description = "Stores and handles cell configurations, emergency broadcast setups, SMS/MMS messages, and APNs. Disabling breaks all cellular connectivity.",
            sizeMb = 15
        ),

        // Bloatware Extras
        AppPackageInfo(
            packageName = "com.facebook.system",
            appName = "Facebook App Installer",
            oemType = "AOSP",
            riskCategory = "SAFE",
            batteryScore = "HIGH",
            services = listOf("FacebookInstallerService", "AssetFetchService"),
            permissions = listOf("INSTALL_PACKAGES", "WRITE_EXTERNAL_STORAGE", "RECEIVE_BOOT_COMPLETED"),
            networkActivity = "Active telemetry queries to facebook.com/graph",
            description = "Hidden system process preloaded on many devices to auto-update and re-install Facebook utilities without user permission. HIGHLY recommended to disable.",
            sizeMb = 24
        ),
        AppPackageInfo(
            packageName = "com.netflix.partner.activation",
            appName = "Netflix Activation Helper",
            oemType = "AOSP",
            riskCategory = "SAFE",
            batteryScore = "LOW",
            services = listOf("NetflixActivationJobService"),
            permissions = listOf("INTERNET"),
            networkActivity = "Transfers partner handshake tokens",
            description = "Preloaded partner stub designed to silent-launch Netflix and auto-apply OEM configurations. Safe to remove.",
            sizeMb = 8
        )
    )
}
