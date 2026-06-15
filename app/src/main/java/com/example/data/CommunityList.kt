package com.example.data

data class CommunityList(
    val id: String,
    val listName: String,
    val description: String,
    val author: String,
    val listType: String, // "SAFE", "AGGRESSIVE"
    val packageNames: List<String>,
    val effectivenessScore: Int, // 0-100
    val safetyScore: Int, // 0-100
    var rating: Double,
    var downloads: Int
)

object StaticCommunityData {
    val predefinedLists = listOf(
        CommunityList(
            id = "list_safe_01",
            listName = "Standard Safe Debloat",
            description = "Removes only the apps that are 100% safe to remove. No bootloop risk.",
            author = "XDA_Admin",
            listType = "SAFE",
            packageNames = listOf("com.facebook.system", "com.netflix.partner.activation", "com.miui.analytics"),
            effectivenessScore = 65,
            safetyScore = 100,
            rating = 4.8,
            downloads = 12450
        ),
        CommunityList(
            id = "list_aggr_01",
            listName = "Maximum Battery (Aggressive)",
            description = "Disables everything non-essential. You will lose some features like voice assistants and OEM app stores. WARNING: Advanced users only.",
            author = "BatterySaver99",
            listType = "AGGRESSIVE",
            packageNames = listOf(
                "com.facebook.system", "com.netflix.partner.activation", "com.miui.analytics",
                "com.samsung.android.bixby.agent", "com.samsung.android.pay", "com.xiaomi.mipicks",
                "com.oppo.market", "com.google.android.googlequicksearchbox"
            ),
            effectivenessScore = 98,
            safetyScore = 40,
            rating = 4.2,
            downloads = 8300
        )
    )
}
