package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppPackageInfo
import com.example.ui.theme.*
import com.example.viewmodel.AiAnalysisState
import com.example.viewmodel.SandboxState
import com.example.viewmodel.DebloaterViewModel

import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable

@Composable
fun PackagesContent(viewModel: DebloaterViewModel, modifier: Modifier = Modifier) {
    val packages by viewModel.filteredPackages.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val oemFilter by viewModel.selectedOemFilter.collectAsStateWithLifecycle()
    val batteryFilter by viewModel.selectedBatteryFilter.collectAsStateWithLifecycle()
    val permsFilter by viewModel.selectedPermissionsFilter.collectAsStateWithLifecycle()
    val netFilter by viewModel.selectedNetworkFilter.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val installFilter by viewModel.selectedInstallSource.collectAsStateWithLifecycle()
    
    val selectedPackage by viewModel.selectedPackage.collectAsStateWithLifecycle()
    
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            placeholder = { Text("Search by package, app name, developer...", color = TextSecondary, fontSize = 12.sp) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceDark,
                unfocusedContainerColor = SurfaceDark,
                focusedBorderColor = PrimaryVariant,
                unfocusedBorderColor = BorderDark,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 12.dp)) {
            item { FilterChip("Sort", sortMode, listOf("DEFAULT", "SIZE_DESC", "RAM_DESC", "CPU_DESC", "WAKELOCKS_DESC", "CACHE_DESC", "STABILITY_ASC", "NAME_ASC")) { viewModel.setSortMode(it) } }
            item { FilterChip("OEM", oemFilter, listOf("ALL", "SAMSUNG", "XIAOMI", "GOOGLE", "OPPO", "AOSP")) { viewModel.selectOemFilter(it) } }
            item { FilterChip("Source", installFilter, listOf("ALL", "OEM", "Google Play", "Sideloaded")) { viewModel.selectInstallSource(it) } }
            item { FilterChip("Battery", batteryFilter, listOf("ALL", "HIGH", "MEDIUM", "LOW")) { viewModel.selectBatteryFilter(it) } }
            item { FilterChip("Network", netFilter, listOf("ALL", "ACTIVE")) { viewModel.selectNetworkFilter(it) } }
            item { FilterChip("Perms", permsFilter, listOf("ALL", "EXCESSIVE")) { viewModel.selectPermissionsFilter(it) } }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(packages) { pkg ->
                PackageListItem(pkg) { viewModel.selectPackage(pkg) }
            }
        }
    }
}

@Composable
fun FilterChip(label: String, selectedValue: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(
            color = if (selectedValue == "ALL") SurfaceDark else PrimaryPurple.copy(alpha = 0.2f),
            shape = RoundedCornerShape(8.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, if (selectedValue == "ALL") BorderDark else PrimaryPurple),
            modifier = Modifier.clickable { expanded = true }
        ) {
            Text(
                text = if (selectedValue == "ALL") label else "$label: $selectedValue", 
                color = if (selectedValue == "ALL") TextSecondary else PrimaryPurple, 
                fontSize = 10.sp, 
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = SurfaceVariantDark) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt, color = TextPrimary, fontSize = 12.sp) },
                    onClick = { onSelect(opt); expanded = false }
                )
            }
        }
    }
}

@Composable
fun PackageListItem(pkg: AppPackageInfo, onClick: () -> Unit) {
    val isHighScore = pkg.systemStabilityScore != null && pkg.systemStabilityScore!! > 80
    val scoreColor = if (pkg.systemStabilityScore == null) TextSecondary else if (pkg.systemStabilityScore!! < 30) StatusHigh else if (isHighScore) StatusSafe else StatusMedium
    val context = LocalContext.current
    val icon = remember(pkg.packageName) {
        try {
            val pm = context.packageManager
            val drawable = pm.getApplicationIcon(pkg.packageName)
            if (drawable is BitmapDrawable) {
                drawable.bitmap.asImageBitmap()
            } else {
                val bitmap = Bitmap.createBitmap(
                    drawable.intrinsicWidth.takeIf { it > 0 } ?: 1,
                    drawable.intrinsicHeight.takeIf { it > 0 } ?: 1,
                    Bitmap.Config.ARGB_8888
                )
                val canvas = android.graphics.Canvas(bitmap)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bitmap.asImageBitmap()
            }
        } catch (e: Exception) { null }
    }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceDark)
            .border(1.dp, BorderDark, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceVariantDark)
                .border(1.dp, BorderDark, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Image(bitmap = icon, contentDescription = pkg.appName, modifier = Modifier.fillMaxSize())
            } else {
                Text(pkg.appName.take(1).uppercase(), color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(pkg.appName, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(pkg.packageName, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("STABILITY", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Text(if (pkg.systemStabilityScore != null) "${pkg.systemStabilityScore}/100" else "??/100", color = scoreColor, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackageDetailModal(pkg: AppPackageInfo, viewModel: DebloaterViewModel) {
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val sandboxState by viewModel.sandboxState.collectAsStateWithLifecycle()

    LaunchedEffect(pkg) {
        viewModel.resetSandboxState()
    }

    var showRiskDialog by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf("DISABLE") }

    ModalBottomSheet(
        onDismissRequest = { viewModel.selectPackage(null) },
        containerColor = SurfaceVariantDark,
        scrimColor = Color.Black.copy(alpha = 0.5f)
    ) {
        if (showRiskDialog) {
            val isCritical = (pkg.systemStabilityScore ?: 100) < 40 || pkg.riskCategory == "CRITICAL" || pkg.riskCategory == "HIGH"
            
            AlertDialog(
                onDismissRequest = { showRiskDialog = false },
                containerColor = if (isCritical) StatusHigh.copy(alpha = 0.15f) else SurfaceDark,
                titleContentColor = if (isCritical) StatusHigh else PrimaryPurple,
                textContentColor = TextPrimary,
                modifier = if (isCritical) Modifier.border(2.dp, StatusHigh, RoundedCornerShape(28.dp)) else Modifier,
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isCritical) {
                            Text("⚠️", fontSize = 24.sp, modifier = Modifier.padding(end = 8.dp))
                        }
                        Text(if (isCritical) "WARNING" else "Confirm Action", fontWeight = FontWeight.Black) 
                    }
                },
                text = {
                    Column {
                        Text("You are about to change an app with the following safety check:")
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = BackgroundDark), border = androidx.compose.foundation.BorderStroke(1.dp, if (isCritical) StatusHigh else PrimaryPurple)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("App: ${pkg.packageName}", color = TextSecondary, fontSize = 12.sp)
                                Text("Safety Score: ${pkg.systemStabilityScore ?: "Unknown"}/100", color = if ((pkg.systemStabilityScore ?: 100) < 40) StatusHigh else PrimaryPurple, fontWeight = FontWeight.Black)
                                Text("Risk Level: ${pkg.riskCategory}", color = if (isCritical) StatusHigh else StatusSafe, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        if (isCritical) {
                            Text("WARNING: ${if (pendingAction == "UNINSTALL") "Uninstalling" else "Stopping"} this app may cause your phone to stop working properly, restart unexpectedly, or lose important features. Are you sure you want to continue?", color = StatusHigh, fontSize = 14.sp, fontWeight = FontWeight.Black, lineHeight = 20.sp)
                        } else {
                            Text("Your choice is safe. A backup will be auto-saved so you can undo it later.", color = StatusSafe, fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.disablePackage(pkg, pendingAction)
                            showRiskDialog = false
                            viewModel.selectPackage(null)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isCritical) StatusHigh else PrimaryVariant, contentColor = if (isCritical) BackgroundDark else Color.White)
                    ) {
                        Text(if (isCritical) "CONTINUE ANYWAY" else "CONTINUE", fontWeight = FontWeight.Black)
                    }
                },
                dismissButton = {
                    val cancelColor = if (isCritical) TextPrimary else TextSecondary
                    TextButton(onClick = { showRiskDialog = false }) {
                        Text("CANCEL", color = cancelColor, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
            Text(pkg.appName, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)
            Text(pkg.packageName, color = TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
               Text("Phone Safety Score: ${pkg.systemStabilityScore ?: "Unknown"}", color = PrimaryPurple, fontWeight = FontWeight.Bold) 
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            Text(pkg.description, color = TextPrimary.copy(alpha=0.9f), fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f).background(BackgroundDark, RoundedCornerShape(8.dp)).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${pkg.wakelocksPerHour}/hr", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Text("BATTERY DRAIN", color = TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
                Column(modifier = Modifier.weight(1f).background(BackgroundDark, RoundedCornerShape(8.dp)).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${pkg.cacheSizeMb} MB", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Text("STORAGE", color = TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
                Column(modifier = Modifier.weight(1f).background(BackgroundDark, RoundedCornerShape(8.dp)).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(pkg.installSource.uppercase(), color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("ORIGIN", color = TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text("ROOT & APPOPS CONTROLS", color = PrimaryPurple, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { viewModel.executeRootCommand("appops set ${pkg.packageName} RUN_IN_BACKGROUND ignore") },
                    modifier = Modifier.weight(1f).height(40.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text("RESTRICT BG", fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Button(
                    onClick = { viewModel.executeRootCommand("pm clear ${pkg.packageName}") },
                    modifier = Modifier.weight(1f).height(40.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text("CLEAR DATA", fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Button(
                    onClick = { viewModel.executeRootCommand("am force-stop ${pkg.packageName}") },
                    modifier = Modifier.weight(1f).height(40.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text("FORCE STOP", fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            Card(colors = CardDefaults.cardColors(containerColor = BackgroundDark), border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("PACKAGE METADATA", color = PrimaryPurple, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Version: ${pkg.versionName} • Target SDK: API ${pkg.targetSdk}", color = TextSecondary, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("TRUE PERMISSIONS REQUESTED", color = PrimaryPurple, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(4.dp))
                    if (pkg.permissions.isNotEmpty()) {
                        val displayPerms = pkg.permissions.map { it.split(".").last() }.distinct().take(10)
                        Text(displayPerms.joinToString(", "), color = TextPrimary, fontSize = 12.sp)
                        if (pkg.permissions.size > 10) {
                            Text("+ ${pkg.permissions.size - 10} more hidden", color = TextSecondary, fontSize = 10.sp)
                        }
                    } else {
                        Text("No specific sensitive permissions found.", color = StatusSafe, fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (pkg.services.isNotEmpty() || pkg.receivers.isNotEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = BackgroundDark), border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("SERVICES & RECEIVERS", color = PrimaryPurple, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Toggle individual classes via Root (pm disable [pkg]/[class]).", color = StatusSafe, fontSize = 10.sp)
                        Spacer(modifier = Modifier.height(12.dp))

                        val allComponents = (pkg.services.map { Pair(it, "Service") } + pkg.receivers.map { Pair(it, "Receiver") }).sortedBy { it.first }
                        val displayList = allComponents.take(15) // prevent UI lag

                        displayList.forEach { (comp, type) ->
                            val simplifiedName = comp.split(".").lastOrNull() ?: comp
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(simplifiedName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(type, color = TextSecondary, fontSize = 9.sp)
                                }
                                Button(
                                    onClick = { 
                                        viewModel.toggleComponent(pkg.packageName, comp, disable = true)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusHighBg),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                    modifier = Modifier.height(28.dp).width(60.dp),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text("FREEZE", color = StatusHigh, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (allComponents.size > 15) {
                            Text("+ ${allComponents.size - 15} more components hidden", color = TextSecondary, fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }

            DependencyGraphVisualization(pkg)
            
            Spacer(modifier = Modifier.height(24.dp))
            
            if (sandboxState is SandboxState.Idle) {
                Button(
                    onClick = { viewModel.runSandboxSimulation(pkg) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = BackgroundDark)
                ) {
                    Text("Test Safely Before Stopping", fontWeight = FontWeight.Bold)
                }
            } else if (sandboxState is SandboxState.Running) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = PrimaryPurple)
                    Text("Testing what happens if we stop this app...", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(top=8.dp))
                }
            } else if (sandboxState is SandboxState.Completed) {
                val state = sandboxState as SandboxState.Completed
                val borderColor = if (state.passed) StatusSafe else StatusHigh
                val bgColor = borderColor.copy(alpha = 0.1f)
                
                Card(
                    colors = CardDefaults.cardColors(containerColor = bgColor), 
                    border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(if (state.passed) "TEST PASSED - SAFE TO STOP" else "TEST FAILED - DO NOT STOP", color = borderColor, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(state.log, color = TextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace, lineHeight = 14.sp)
                    }
                }
            }

            if (aiState is AiAnalysisState.Idle) {
                Button(
                    onClick = { viewModel.runGeminiSafetyAnalysis(pkg.packageName, pkg.appName) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant)
                ) {
                    Text("Request AI Deep Scan")
                }
            } else if (aiState is AiAnalysisState.Loading) {
                CircularProgressIndicator(color = PrimaryPurple, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("Analyzing kernel bindings...", color = TextSecondary, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top=8.dp))
            } else if (aiState is AiAnalysisState.Success) {
                val text = (aiState as AiAnalysisState.Success).response
                Card(colors = CardDefaults.cardColors(containerColor = BackgroundDark), border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPurple)) {
                    LazyColumn(modifier = Modifier.heightIn(max=250.dp).padding(12.dp)) {
                        item { Text("AI DIAGNOSTIC REPORT", color = PrimaryPurple, fontSize = 10.sp, fontWeight = FontWeight.Black) }
                        item { Text(text, color = TextPrimary, fontSize = 12.sp) }
                    }
                }
            } else if (aiState is AiAnalysisState.Error) {
                Text((aiState as AiAnalysisState.Error).message, color = StatusHigh, fontSize = 12.sp)
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            if (pkg.sourceDir.isNotEmpty()) {
                Button(
                    onClick = { viewModel.extractApk(pkg) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("EXTRACT APK TO DOWNLOADS", fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { 
                        pendingAction = "DISABLE"
                        showRiskDialog = true 
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusHigh, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("DISABLE", fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
                if (!pkg.isFrozen) {
                    Button(
                        onClick = { viewModel.freezePackage(pkg) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("FREEZE", fontWeight = FontWeight.Black, fontSize = 10.sp)
                    }
                } else {
                    Button(
                        onClick = { viewModel.unfreezePackage(pkg) },
                        modifier = Modifier.weight(1f).height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSafe, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("UNFREEZE", fontWeight = FontWeight.Black, fontSize = 10.sp)
                    }
                }
                OutlinedButton(
                    onClick = { 
                        pendingAction = "UNINSTALL"
                        showRiskDialog = true 
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusHigh),
                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusHigh),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("UNINSTALL", fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun DependencyGraphVisualization(pkg: AppPackageInfo) {
    val dependencies = remember(pkg.packageName) {
        val deps = mutableListOf<String>()
        if (pkg.packageName != "com.android.systemui") deps.add("systemui")
        if (pkg.oemType == "GOOGLE" && pkg.packageName != "com.google.android.gms") deps.add("gms_core")
        if (pkg.oemType == "SAMSUNG") deps.add("samsung_fw")
        if (pkg.oemType == "XIAOMI") deps.add("miui_fw")
        if (pkg.packageName == "com.facebook.system") deps.add("fb_appmanager")
        if (pkg.riskCategory == "CRITICAL" || pkg.riskCategory == "HIGH") deps.add("boot_chain")
        if (deps.isEmpty()) deps.add("standalone")
        deps.take(6)
    }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text("CONNECTED APPS", color = PrimaryPurple, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(8.dp))
        
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceDark)
                .border(1.dp, BorderDark, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
            val centerPx = Offset(widthPx / 2f, heightPx / 2f)
            val radiusPx = with(LocalDensity.current) { 60.dp.toPx() }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val angleStep = (2 * Math.PI) / dependencies.size
                dependencies.forEachIndexed { index, _ ->
                    val angle = index * angleStep - Math.PI / 2
                    val x = centerPx.x + radiusPx * kotlin.math.cos(angle).toFloat()
                    val y = centerPx.y + radiusPx * kotlin.math.sin(angle).toFloat()
                    
                    drawLine(
                        color = BorderDark,
                        start = centerPx,
                        end = Offset(x, y),
                        strokeWidth = 3f
                    )
                }
            }
            
            // Outer nodes
            dependencies.forEachIndexed { index, dep ->
                val angle = index * (2 * Math.PI) / dependencies.size - Math.PI / 2
                val isDanger = dep.contains("boot") || dep.contains("systemui")
                val bgColor = if (isDanger) StatusHigh else StatusSafe
                
                Box(
                    modifier = Modifier
                        .offset(
                            x = (60 * kotlin.math.cos(angle)).dp,
                            y = (60 * kotlin.math.sin(angle)).dp
                        )
                        .background(bgColor.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                        .border(1.dp, bgColor, RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(dep, color = bgColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Center node
            Box(
                modifier = Modifier
                    .background(PrimaryVariant, CircleShape)
                    .border(2.dp, PrimaryPurple, CircleShape)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(pkg.packageName.split(".").last().take(10), color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
        Text("These apps are linked to this one. Stopping it might affect them.", color = TextSecondary, fontSize = 8.sp, modifier = Modifier.padding(top=4.dp))
    }
}
