package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.*
import com.example.viewmodel.DebloaterViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafeModeModal(viewModel: DebloaterViewModel, onDismiss: () -> Unit) {
    val packages by viewModel.packages.collectAsStateWithLifecycle()
    val safePackages = packages.filter { it.riskCategory == "SAFE" && !it.isCurrentlyDisabled }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceVariantDark,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = BorderDark) }
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Safe", tint = StatusSafe, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Safe Clean", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black)
            }
            
            Text("Automatically stops common junk apps and background services. 100% safe to do.", color = TextSecondary, fontSize = 14.sp)
            
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = PrimaryPurple.copy(alpha = 0.1f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Build, contentDescription = "Recovery", tint = PrimaryPurple, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Auto Backup Enabled", color = PrimaryPurple, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("A backup will be created before any changes. You can easily undo these steps later.", color = TextPrimary.copy(alpha=0.9f), fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            Text("APPS TO CLEAN (${safePackages.size})", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(8.dp))
            
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight(0.4f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceDark)
                    .border(1.dp, BorderDark, RoundedCornerShape(12.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (safePackages.isEmpty()) {
                    item {
                        Text("No junk apps found to stop. Your phone is clean.", color = TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
                    }
                } else {
                    items(safePackages) { pkg ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = "Package", tint = Color.Gray, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(pkg.appName, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(pkg.packageName, color = TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Button(
                onClick = {
                    viewModel.createBackupSnapshot("SafeMode_${System.currentTimeMillis() % 10000}")
                    viewModel.executeSafeModeDebloat()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StatusSafeBg, contentColor = StatusSafe),
                shape = RoundedCornerShape(16.dp),
                enabled = safePackages.isNotEmpty()
            ) {
                Text("RUN SAFE CLEAN", fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
            
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
