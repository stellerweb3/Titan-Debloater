package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BackupSnapshot
import com.example.data.RollbackEntity
import com.example.ui.theme.*
import com.example.viewmodel.DebloaterViewModel

@Composable
fun ExpertContent(viewModel: DebloaterViewModel, modifier: Modifier = Modifier) {
    var selectedSubTab by remember { mutableStateOf("RECOVERY") }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 12.dp).horizontalScroll(rememberScrollState())) {
            FilterChip("System Ops", selectedSubTab == "OPs") { selectedSubTab = "OPs" }
            FilterChip("Power Mgmt", selectedSubTab == "POWER") { selectedSubTab = "POWER" }
            FilterChip("Undo", selectedSubTab == "RECOVERY") { selectedSubTab = "RECOVERY" }
            FilterChip("Backups", selectedSubTab == "NANDROID") { selectedSubTab = "NANDROID" }
            FilterChip("PC Export", selectedSubTab == "ADB") { selectedSubTab = "ADB" }
            FilterChip("JSON Export", selectedSubTab == "JSON") { selectedSubTab = "JSON" }
            FilterChip("CSV Export", selectedSubTab == "CSV") { selectedSubTab = "CSV" }
        }

        if (selectedSubTab == "OPs") {
            SystemOpsTab(viewModel)
        } else if (selectedSubTab == "POWER") {
            PowerManagementTab(viewModel)
        } else if (selectedSubTab == "RECOVERY") {
            RecoveryTab(viewModel)
        } else if (selectedSubTab == "NANDROID") {
            NandroidTab(viewModel)
        } else if (selectedSubTab == "ADB") {
            AdbExportTab(viewModel)
        } else if (selectedSubTab == "JSON") {
            JsonExportTab(viewModel)
        } else {
            CsvExportTab(viewModel)
        }
    }
}

@Composable
private fun FilterChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) PrimaryPurple.copy(alpha = 0.2f) else SurfaceDark)
            .border(1.dp, if (isSelected) PrimaryPurple else BorderDark, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(label, color = if (isSelected) PrimaryPurple else TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RecoveryTab(viewModel: DebloaterViewModel) {
    val rollbackItems by viewModel.rollbackItems.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = StatusHighBg),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, StatusHigh.copy(alpha=0.3f))
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = "Warning", tint = StatusHigh, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("Apps you recently stopped appear here. You can reactivate them if your phone acts weird.", color = StatusHigh, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(rollbackItems) { item ->
                RollbackListItem(item, onRestore = { viewModel.restorePackage(item.packageName) })
            }
        }
    }
}

@Composable
private fun RollbackListItem(item: RollbackEntity, onRestore: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDark)
            .border(1.dp, BorderDark, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.appName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(item.packageName, color = TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
        }
        
        Button(
            onClick = onRestore,
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text("RESTORE", fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun NandroidTab(viewModel: DebloaterViewModel) {
    val snapshots by viewModel.backupSnapshots.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Full Save Point", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.createBackupSnapshot("Backup Snap_${System.currentTimeMillis() % 10000}") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = PrimaryVariant)
                ) {
                    Text("CREATE NEW BACKUP", fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(snapshots) { snap ->
                SnapshotListItem(
                    snap = snap,
                    onRestore = { viewModel.restoreBackupSnapshot(snap) },
                    onDelete = { viewModel.deleteSnapshot(snap) }
                )
            }
        }
    }
}

@Composable
private fun SnapshotListItem(snap: BackupSnapshot, onRestore: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDark)
            .border(1.dp, BorderDark, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(snap.snapshotName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("${snap.appCount} disabled items registered", color = TextSecondary, fontSize = 12.sp)
        }
        
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onRestore,
                colors = ButtonDefaults.buttonColors(containerColor = StatusSafeBg, contentColor = StatusSafe),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Text("APPLY", fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            Button(
                onClick = onDelete,
                colors = ButtonDefaults.buttonColors(containerColor = StatusHighBg, contentColor = StatusHigh),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Text("DEL", fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun AdbExportTab(viewModel: DebloaterViewModel) {
    val adbScript by viewModel.adbScript.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = PrimaryPurple.copy(alpha = 0.15f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPurple.copy(alpha=0.3f))
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = "Info", tint = PrimaryPurple, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("Execute this script via ADB to apply your pending queue automatically. Requires a PC/Mac with ADB installed.", color = PrimaryPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        OutlinedTextField(
            value = adbScript,
            onValueChange = { },
            readOnly = true,
            modifier = Modifier.fillMaxWidth().weight(1f),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceDark,
                unfocusedContainerColor = SurfaceDark,
                focusedBorderColor = PrimaryPurple,
                unfocusedBorderColor = BorderDark,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            textStyle = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
        )

        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    clipboardManager.setText(AnnotatedString(adbScript))
                    copied = true
                },
                modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (copied) "COPIED" else "COPY SCRIPT", fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            Button(
                onClick = {
                    viewModel.saveExportToDownloads("corevoid_script_${System.currentTimeMillis()}.sh", "application/x-sh", adbScript)
                },
                modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = BackgroundDark),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("SAVE TO DEVICE", fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun CsvExportTab(viewModel: DebloaterViewModel) {
    val csvConfig by viewModel.csvConfig.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = PrimaryPurple.copy(alpha = 0.15f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPurple.copy(alpha=0.3f))
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = "Info", tint = PrimaryPurple, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("Export your current app list as a simple spreadsheet. Easy to view in Excel or Google Sheets.", color = PrimaryPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        OutlinedTextField(
            value = csvConfig,
            onValueChange = { },
            readOnly = true,
            modifier = Modifier.fillMaxWidth().weight(1f),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceDark,
                unfocusedContainerColor = SurfaceDark,
                focusedBorderColor = PrimaryPurple,
                unfocusedBorderColor = BorderDark,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            textStyle = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
        )

        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    clipboardManager.setText(AnnotatedString(csvConfig))
                    copied = true
                },
                modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (copied) "COPIED" else "COPY REPORT", fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            Button(
                onClick = {
                    viewModel.saveExportToDownloads("corevoid_report_${System.currentTimeMillis()}.csv", "text/csv", csvConfig)
                },
                modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = BackgroundDark),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("SAVE TO DEVICE", fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun JsonExportTab(viewModel: DebloaterViewModel) {
    val jsonConfig by viewModel.jsonConfig.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = PrimaryPurple.copy(alpha = 0.15f)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPurple.copy(alpha=0.3f))
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = "Info", tint = PrimaryPurple, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("Export your current debloat setup as a Universal JSON configuration. Share online or save to easily replicate.", color = PrimaryPurple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        OutlinedTextField(
            value = jsonConfig,
            onValueChange = { },
            readOnly = true,
            modifier = Modifier.fillMaxWidth().weight(1f),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SurfaceDark,
                unfocusedContainerColor = SurfaceDark,
                focusedBorderColor = PrimaryPurple,
                unfocusedBorderColor = BorderDark,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(12.dp),
            textStyle = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
        )

        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    clipboardManager.setText(AnnotatedString(jsonConfig))
                    copied = true
                },
                modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (copied) "COPIED" else "COPY JSON", fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
            Button(
                onClick = {
                    viewModel.saveExportToDownloads("corevoid_setup_${System.currentTimeMillis()}.json", "application/json", jsonConfig)
                },
                modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = BackgroundDark),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("SAVE TO DEVICE", fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun SystemOpsTab(viewModel: DebloaterViewModel) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Card(
            colors = CardDefaults.cardColors(containerColor = StatusHighBg),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, StatusHigh)
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = "Warning", tint = StatusHigh, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("System Operations directly modify Android kernel and root limits. Use with extreme caution.", color = StatusHigh, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Dalvik & Page Cache Wipe", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Force drops OS page caches and trims application memory buffers instantly.", color = TextSecondary, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.trimCaches() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White)
                ) {
                    Text("DROP CACHES NOW", fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Batch Freeze Bloatware", color = StatusHigh, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Automatically root-disable all accessible packages flagged as CAUTION or CRITICAL.", color = TextSecondary, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.batchFreezeBloatware() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusHigh, contentColor = BackgroundDark)
                ) {
                    Text("EXECUTE FULL PURGE", fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("ADB Wireless Protocol & Shizuku", color = PrimaryPurple, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("For un-rooted users: Enable Wireless Debugging in developer options, establish a TCP/IP port listener, and grant CoreVoid proxy privileges securely.", color = TextSecondary, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { /* Setup pairing gateway flow */ viewModel.addLogEntry("WIRELESS_ADB: Waiting for pairing on localhost:5555...") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryVariant, contentColor = Color.White)
                ) {
                    Text("START WIRELESS PAIRING", fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun PowerManagementTab(viewModel: DebloaterViewModel) {
    val packages by viewModel.packages.collectAsStateWithLifecycle()
    
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Aggressive Doze Trigger", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Force dumpsys deviceidle step logic to slam the device into deep sleep mode.", color = TextSecondary, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.forceDoze() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = BackgroundDark)
                ) {
                    Text("DEPLOY DOZE ENGINE", fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        Text("POWER-SAVING WHITELIST", color = PrimaryPurple, fontSize = 12.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(bottom = 8.dp))
        Text("Toggle which packages are exempt from Doze/App Standby.", color = TextSecondary, fontSize = 10.sp, modifier = Modifier.padding(bottom = 16.dp))

        packages.filter { !it.isCurrentlyDisabled }.sortedByDescending { it.isDozeWhitelisted }.forEach { pkg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .border(1.dp, BorderDark, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(pkg.appName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(pkg.packageName, color = TextSecondary, fontSize = 10.sp, maxLines = 1)
                }
                androidx.compose.material3.Switch(
                    checked = pkg.isDozeWhitelisted,
                    onCheckedChange = { viewModel.toggleDozeWhitelist(pkg.packageName, it) },
                    colors = androidx.compose.material3.SwitchDefaults.colors(checkedThumbColor = PrimaryVariant, checkedTrackColor = PrimaryVariant.copy(alpha=0.5f))
                )
            }
        }
        
        Spacer(modifier = Modifier.height(64.dp))
    }
}
