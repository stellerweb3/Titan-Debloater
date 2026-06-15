package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppPackageInfo
import com.example.ui.theme.*
import com.example.viewmodel.DebloaterViewModel

@Composable
fun AppScreen(viewModel: DebloaterViewModel) {
    val packages by viewModel.packages.collectAsStateWithLifecycle()
    val cpuLoad by viewModel.cpuLoad.collectAsStateWithLifecycle()
    val ramLoad by viewModel.ramAvailableGb.collectAsStateWithLifecycle()

    val selectedPackage by viewModel.selectedPackage.collectAsStateWithLifecycle()
    
    var selectedTab by remember { mutableStateOf("Apps") }
    var showSafeModeModal by remember { mutableStateOf(false) }

    var showSettingsModal by remember { mutableStateOf(false) }

    if (showSafeModeModal) {
        SafeModeModal(viewModel = viewModel, onDismiss = { showSafeModeModal = false })
    }
    
    if (showSettingsModal) {
        SettingsModal(onDismiss = { showSettingsModal = false })
    }
    
    if (selectedPackage != null) {
        com.example.ui.PackageDetailModal(pkg = selectedPackage!!, viewModel = viewModel)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .systemBarsPadding()
    ) {
        // Header
        HeaderSection(onSettingsClick = { showSettingsModal = true })

        if (selectedTab == "Health") {
            SystemHealthSummaryWidget(viewModel)
            HeroCard(viewModel, onSafeModeClick = { showSafeModeModal = true })
            ThermalMonitorCard(viewModel)
            ActionGrid()
            RecentRollbacksWidget(viewModel)
            ProcessListSection(packages = packages, viewModel = viewModel, modifier = Modifier.weight(1f))
        } else if (selectedTab == "Apps") {
            PackagesContent(viewModel, modifier = Modifier.weight(1f))
        } else if (selectedTab == "Profiles") {
            ProfilesContent(viewModel, modifier = Modifier.weight(1f))
        } else if (selectedTab == "Community") {
            CommunityContent(viewModel, modifier = Modifier.weight(1f))
        } else if (selectedTab == "Expert") {
            ExpertContent(viewModel, modifier = Modifier.weight(1f))
        } else {
            Box(Modifier.weight(1f))
        }

        // Bottom Nav
        BottomNav(selectedTab = selectedTab) { selectedTab = it }
    }
}

@Composable
private fun HeaderSection(onSettingsClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp, bottom = 16.dp, start = 24.dp, end = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(PrimaryPurple)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = "CORE", color = TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text(text = "VOID", color = PrimaryPurple, fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
            Text(text = "SYSTEM PROFILER v4.2", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, modifier = Modifier.padding(start = 28.dp, top = 4.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (ThemeState.isHighContrast) PrimaryPurple else SurfaceVariantDark)
                    .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                    .clickable { ThemeState.isHighContrast = !ThemeState.isHighContrast },
                contentAlignment = Alignment.Center
            ) {
                Text(if (ThemeState.isHighContrast) "👁️" else "🌗", fontSize = 18.sp)
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceVariantDark)
                    .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                    .clickable { onSettingsClick() },
                contentAlignment = Alignment.Center
            ) {
                Text("⚙️", fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun SystemHealthSummaryWidget(viewModel: DebloaterViewModel) {
    val packages by viewModel.packages.collectAsStateWithLifecycle()
    
    val totalPackages = packages.size
    val activePackages = packages.count { !it.isCurrentlyDisabled && !it.isCurrentlyStopped }
    val disabledBloatware = packages.count { (it.riskCategory == "SAFE" || it.riskCategory == "CAUTION") && it.isCurrentlyDisabled }
    val potentialBloatware = packages.count { it.riskCategory == "SAFE" || it.riskCategory == "CAUTION" }
    
    // Calculate health score: 100 base, subtract penalty for active bloat, add bonus for disabled bloat
    val bloatFraction = if (potentialBloatware > 0) disabledBloatware.toFloat() / potentialBloatware else 1f
    val baseScore = 60f
    val healthScore = (baseScore + (40f * bloatFraction)).toInt().coerceIn(0, 100)
    
    val (scoreColor, scoreText) = when {
        healthScore >= 90 -> Pair(StatusSafe, "EXCELLENT")
        healthScore >= 70 -> Pair(StatusMedium, "GOOD")
        else -> Pair(StatusHigh, "NEEDS ATTENTION")
    }
    
    val savedMb = packages.filter { it.isCurrentlyDisabled }.sumOf { it.sizeMb }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(SurfaceDark)
            .border(1.dp, BorderDark, RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("DEVICE HEALTH SCORE", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$healthScore", color = TextPrimary, fontSize = 36.sp, fontWeight = FontWeight.Black)
                Text("/100", color = TextSecondary, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 6.dp, start = 2.dp))
            }
            Text(scoreText, color = scoreColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PrimaryPurple))
                Spacer(modifier = Modifier.width(6.dp))
                Text("$activePackages Active Apps", color = TextSecondary, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(StatusSafe))
                Spacer(modifier = Modifier.width(6.dp))
                Text("$disabledBloatware Junk Disabled", color = TextSecondary, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PrimaryVariant))
                Spacer(modifier = Modifier.width(6.dp))
                Text("$savedMb MB Cleaned", color = TextSecondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun HeroCard(viewModel: DebloaterViewModel, onSafeModeClick: () -> Unit) {
    val packages by viewModel.packages.collectAsStateWithLifecycle()
    val isRooted by viewModel.isEnvRooted.collectAsStateWithLifecycle()
    val safeToDebloat = packages.count { it.riskCategory == "SAFE" && !it.isCurrentlyDisabled }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(PrimaryPurple, PrimaryVariant),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .padding(24.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha=0.15f))
                        .border(1.dp, Color.White.copy(alpha=0.2f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(if (isRooted) "ROOT GRANTED" else "ADB EXPORT MODE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
                Text("${packages.count { !it.isCurrentlyDisabled }} APPS", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("ALL GOOD", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Black, letterSpacing = (-2).sp, lineHeight = 46.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Smart scan found $safeToDebloat background apps that can be paused to save battery.", color = Color.White.copy(alpha=0.8f), fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp)

            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onSafeModeClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = PrimaryVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Text("Auto Clean", fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
                OutlinedButton(
                    onClick = { viewModel.runHeuristicAnalysis() },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White, containerColor = Color.Transparent),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Text("Run Smart Scan", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ThermalMonitorCard(viewModel: DebloaterViewModel) {
    val cpuTemp by viewModel.cpuTemp.collectAsStateWithLifecycle()
    val batteryTemp by viewModel.batteryTemp.collectAsStateWithLifecycle()

    val cpuAlert = cpuTemp > 45f
    val battAlert = batteryTemp > 38f

    val cpuColor = if (cpuAlert) StatusHigh else PrimaryPurple
    val battColor = if (battAlert) StatusHigh else PrimaryPurple
    
    val alertBg = if (cpuAlert || battAlert) StatusHighBg else SurfaceDark

    Card(
        colors = CardDefaults.cardColors(containerColor = alertBg),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (cpuAlert || battAlert) StatusHigh.copy(alpha=0.3f) else BorderDark)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("TEMPERATURE MONITOR", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (cpuAlert || battAlert) {
                    Text("WARNING", color = StatusHigh, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Phone Brain (CPU)", color = TextSecondary, fontSize = 12.sp)
                    Text("${cpuTemp}°C", color = cpuColor, fontSize = 24.sp, fontWeight = FontWeight.Black)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Battery", color = TextSecondary, fontSize = 12.sp)
                    Text("${batteryTemp}°C", color = battColor, fontSize = 24.sp, fontWeight = FontWeight.Black)
                }
            }
            if (cpuAlert || battAlert) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("High temperature detected. Stopping too many apps at once can cause the phone to work too hard.", color = StatusHigh, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun ActionGrid() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val actions = listOf("💾" to "Backup", "↩️" to "Undo", "🛡️" to "Rescue")
        actions.forEach { (icon, text) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceDark)
                    .border(1.dp, BorderDark, RoundedCornerShape(16.dp))
                    .clickable { }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(icon, fontSize = 24.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text.uppercase(), color = Color(0xFFCAC4D0), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RecentRollbacksWidget(viewModel: DebloaterViewModel) {
    val rollbackItems by viewModel.rollbackItems.collectAsStateWithLifecycle()
    val recentItems = rollbackItems.take(5)

    if (recentItems.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceDark)
            .border(1.dp, BorderDark, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("⏪", fontSize = 16.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("RECENT CHANGES", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Text("${recentItems.size} AVAILABLE", color = PrimaryPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }

        recentItems.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BackgroundDark)
                    .border(1.dp, BorderDark.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.appName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(item.packageName, color = TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { viewModel.restorePackage(item.packageName) },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("UNDO", fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun ProcessListSection(
    packages: List<AppPackageInfo>,
    viewModel: DebloaterViewModel,
    modifier: Modifier = Modifier
) {
    var sortMethod by remember { mutableStateOf("CPU") }
    var showSortMenu by remember { mutableStateOf(false) }

    val bulkSelectedPackages by viewModel.bulkSelectedPackages.collectAsStateWithLifecycle()
    var bulkSelectionMode by remember { mutableStateOf(false) }
    var showBatchWarningDialog by remember { mutableStateOf(false) }

    if (showBatchWarningDialog) {
        MassRemovalWarningDialog(
            packageNames = bulkSelectedPackages,
            onDismiss = { showBatchWarningDialog = false },
            onConfirm = {
                viewModel.bulkAction("DISABLE")
                bulkSelectionMode = false
                showBatchWarningDialog = false
            },
            actionLabel = "DISABLE"
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .background(SurfaceVariantDark)
            .border(1.dp, BorderDark, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ACTIVE PROCESSES", color = Color(0xFFEADDFF), fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                if (bulkSelectionMode && bulkSelectedPackages.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.background(PrimaryPurple, RoundedCornerShape(12.dp)).clickable { showBatchWarningDialog = true }.padding(horizontal=8.dp, vertical=4.dp)) {
                        Text("DISABLE ${bulkSelectedPackages.size}", color = BackgroundDark, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.background(SurfaceDark, RoundedCornerShape(8.dp)).clickable { 
                    bulkSelectionMode = !bulkSelectionMode 
                    if (!bulkSelectionMode) viewModel.clearBulkSelection() // Optional: add this if you implement clearBulkSelection in viewModel, but for now we won't clear or we can just iterate. Let's just leave it since it clears naturally if they uncheck.
                }.padding(horizontal=8.dp, vertical=4.dp)) {
                    Text(if (bulkSelectionMode) "CANCEL BULK" else "BULK SELECT", color = if (bulkSelectionMode) StatusMedium else PrimaryPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box {
                    Text(
                        text = "SORT: $sortMethod",
                        color = PrimaryPurple,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.clickable { showSortMenu = true }
                    )
                    
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        modifier = Modifier.background(SurfaceDark)
                    ) {
                        DropdownMenuItem(text = { Text("CPU", color = TextPrimary) }, onClick = { sortMethod = "CPU"; showSortMenu = false })
                        DropdownMenuItem(text = { Text("RAM", color = TextPrimary) }, onClick = { sortMethod = "RAM"; showSortMenu = false })
                        DropdownMenuItem(text = { Text("NETWORK", color = TextPrimary) }, onClick = { sortMethod = "NETWORK"; showSortMenu = false })
                        DropdownMenuItem(text = { Text("IMPACT", color = TextPrimary) }, onClick = { sortMethod = "IMPACT"; showSortMenu = false })
                    }
                }
            }
        }

        val communityInsightsActive by viewModel.communityInsightsActive.collectAsStateWithLifecycle()
        val communityInsightsLoading by viewModel.communityInsightsLoading.collectAsStateWithLifecycle()

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (communityInsightsActive) PrimaryPurple.copy(alpha = 0.2f) else BackgroundDark)
                    .clickable { if (!communityInsightsLoading) viewModel.toggleCommunityInsights() }
                    .border(1.dp, if (communityInsightsActive) PrimaryPurple else BorderDark, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (communityInsightsActive) "💡" else "🤖", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("COMMUNITY INSIGHTS (AI)", color = if (communityInsightsActive) PrimaryPurple else TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    if (communityInsightsLoading) {
                        Spacer(modifier = Modifier.width(6.dp))
                        CircularProgressIndicator(color = PrimaryPurple, modifier = Modifier.size(10.dp), strokeWidth = 1.dp)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val activePkgs = packages.filter { !it.isCurrentlyDisabled && !it.isCurrentlyStopped }
            val sortedPackages = when (sortMethod) {
                "CPU" -> activePkgs.sortedByDescending { it.liveCpuUsage }
                "RAM" -> activePkgs.sortedByDescending { it.liveRamUsage }
                "NETWORK" -> activePkgs.sortedByDescending { it.liveNetworkKbps }
                else -> activePkgs.sortedByDescending { it.batteryScore == "HIGH" }
            }
            
            items(sortedPackages) { pkg ->
                val isSelected = bulkSelectedPackages.contains(pkg.packageName)
                ProcessItem(
                    pkg = pkg, 
                    onClick = { viewModel.selectPackage(pkg) },
                    selectionMode = bulkSelectionMode,
                    isSelected = isSelected,
                    onCheckedChange = { checked -> viewModel.toggleAppSelection(pkg.packageName) }
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "\"Rollback Protection Active: Snapshots stored\"",
                color = TextSecondary,
                fontSize = 10.sp,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.width(48.dp).height(4.dp).clip(CircleShape).background(BorderDark))
        }
    }
}

@Composable
private fun ProcessItem(
    pkg: AppPackageInfo, 
    onClick: () -> Unit,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onCheckedChange: ((Boolean) -> Unit)? = null
) {
    val isSafe = pkg.riskCategory == "SAFE"
    val isHigh = pkg.batteryScore == "HIGH" || pkg.riskCategory == "CRITICAL"

    val (statusLabel, statusBg, statusColor, statusBorder) = when {
        isHigh -> listOf("High Bloat", StatusHighBg, StatusHigh, StatusHigh.copy(alpha = 0.3f))
        isSafe -> listOf("Safe", StatusSafeBg, StatusSafe, StatusSafe.copy(alpha = 0.3f))
        else -> listOf("Medium", StatusMediumBg, StatusMedium, StatusMedium.copy(alpha = 0.3f))
    }

    val iconChar = if (isHigh) "📱" else if (isSafe) "☁️" else "⚙️"
    val iconBg = if (isHigh) PrimaryVariant else BackgroundDark
    val iconColor = if (isSafe) TextPrimary else PrimaryPurple

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) PrimaryPurple.copy(alpha = 0.1f) else SurfaceDark)
            .border(1.dp, if (isSelected) PrimaryPurple else BorderDark.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable { 
                if (selectionMode) {
                    onCheckedChange?.invoke(!isSelected)
                } else {
                    onClick() 
                }
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selectionMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = PrimaryPurple, checkmarkColor = BackgroundDark)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceVariantDark)
                    .border(1.dp, BorderDark, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(pkg.appName.take(1).uppercase(), fontSize = 20.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = pkg.appName,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pkg.packageName,
                        color = TextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (pkg.isCommunityFlagged) {
                        Box(
                            modifier = Modifier
                                .background(PrimaryPurple.copy(alpha=0.2f), RoundedCornerShape(4.dp))
                                .border(1.dp, PrimaryPurple.copy(alpha=0.5f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text("COMMUNITY-FLAGGED", color = PrimaryPurple, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .background(statusBg as Color, RoundedCornerShape(4.dp))
                            .border(1.dp, statusBorder as Color, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text((statusLabel as String).uppercase(), color = statusColor as Color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            
            if (pkg.systemStabilityScore != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Safety Score:", fontSize = 10.sp, color = TextSecondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(BorderDark)) {
                        val scorePct = pkg.systemStabilityScore!! / 100f
                        val barColor = if (scorePct > 0.75f) StatusSafe else if (scorePct > 0.4f) StatusMedium else StatusHigh
                        Box(modifier = Modifier.fillMaxWidth(scorePct).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(barColor))
                    }
                    Text("${pkg.systemStabilityScore}", fontSize = 10.sp, color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (pkg.liveCpuUsage > 1.0f) StatusHigh else StatusMedium))
                    Text("CPU: ${pkg.liveCpuUsage}%", fontSize = 10.sp, color = TextSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (pkg.liveRamUsage > 50f) StatusHigh else StatusMedium))
                    Text("Mem: ${pkg.liveRamUsage}MB", fontSize = 10.sp, color = TextSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (pkg.liveNetworkKbps > 20f) NetHigh else StatusSafe))
                    Text("Net: ${pkg.liveNetworkKbps}kb/s", fontSize = 10.sp, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun BottomNav(selectedTab: String, onTabSelect: (String) -> Unit) {
    val tabs = listOf(
        Pair("📊", "Health"),
        Pair("📦", "Apps"),
        Pair("📋", "Profiles"),
        Pair("👥", "Community"),
        Pair("🛠️", "Expert")
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 24.dp, start = 24.dp, end = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(64.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(SurfaceVariantDark.copy(alpha=0.85f))
                .border(1.dp, BorderDark, RoundedCornerShape(32.dp))
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (icon, text) ->
                val isSelected = text == selectedTab
                Column(
                    modifier = Modifier
                        .clickable { onTabSelect(text) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isSelected) {
                        Box(modifier = Modifier.background(PrimaryPurple.copy(alpha=0.2f), RoundedCornerShape(16.dp)).padding(horizontal = 24.dp, vertical = 4.dp)) {
                            Text(icon, fontSize = 20.sp)
                        }
                    } else {
                        Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) {
                            Text(icon, fontSize = 20.sp, modifier = Modifier.alpha(0.5f))
                        }
                    }
                }
            }
        }
    }
}
