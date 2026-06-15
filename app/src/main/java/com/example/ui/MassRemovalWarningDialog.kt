package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPackageInfo
import com.example.data.StaticPackageData
import com.example.ui.theme.*

@Composable
fun MassRemovalWarningDialog(
    packageNames: Set<String>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    actionLabel: String = "DISABLE"
) {
    var acknowledged by remember { mutableStateOf(false) }
    
    val allPresets = StaticPackageData.presetPackages
    val selectedInfos = packageNames.map { pkgName ->
        allPresets.firstOrNull { it.packageName == pkgName } ?: AppPackageInfo(
            packageName = pkgName,
            appName = pkgName.substringAfterLast(".").replaceFirstChar { it.uppercase() },
            oemType = "OS_COMPONENT",
            riskCategory = "CAUTION",
            batteryScore = "MEDIUM",
            services = emptyList(),
            permissions = emptyList(),
            networkActivity = "System sub-process",
            description = "Unmapped system resource component.",
            sizeMb = 12
        )
    }

    val criticalCount = selectedInfos.count { it.riskCategory == "CRITICAL" }
    val cautionCount = selectedInfos.count { it.riskCategory == "CAUTION" }
    val safeCount = selectedInfos.count { it.riskCategory == "SAFE" }
    val totalSize = selectedInfos.sumOf { it.sizeMb }

    // Risk assessment danger level
    val (dangerTitle, dangerColor, dangerBgColor, dangerDesc) = when {
        criticalCount > 0 -> Quadruple(
            "HIGH RISK", 
            StatusHigh, 
            StatusHighBg, 
            "You selected $criticalCount HIGH RISK app(s). Stopping these may cause your phone to stop working properly, restart unexpectedly, or lose important features."
        )
        cautionCount > 0 -> Quadruple(
            "MEDIUM RISK", 
            StatusMedium, 
            StatusMediumBg, 
            "You selected $cautionCount MEDIUM RISK app(s). Stopping these might turn off some extra features like voice assistants, widgets, or special manufacturer apps."
        )
        else -> Quadruple(
            "SAFE TO STOP", 
            StatusSafe, 
            StatusSafeBg, 
            "All selected apps are safe to stop. This will free up memory and battery without causing phone issues."
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .border(2.dp, dangerColor, RoundedCornerShape(24.dp))
            .testTag("mass_removal_warning_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(dangerBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (criticalCount > 0) "⚠️" else "🛡️", fontSize = 18.sp)
                }
                Column {
                    Text("SYSTEM CHECK", color = dangerColor, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("Multiple App Warning", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Black)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Threat Meter Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(dangerBgColor)
                        .border(1.dp, dangerColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = dangerTitle,
                            color = dangerColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = dangerDesc,
                            color = TextPrimary.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Metric Badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetricBadge(
                        label = "CRITICAL", 
                        count = criticalCount, 
                        color = StatusHigh, 
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadge(
                        label = "CAUTION", 
                        count = cautionCount, 
                        color = StatusMedium, 
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadge(
                        label = "SAFE", 
                        count = safeCount, 
                        color = StatusSafe, 
                        modifier = Modifier.weight(1f)
                    )
                }

                // Storage and Size Impact Info
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceVariantDark)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("EXPECTED SPACE SAVED", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text("$totalSize MB", color = PrimaryPurple, fontSize = 13.sp, fontWeight = FontWeight.Black)
                    }
                }

                Text(
                    text = "APPS SELECTED (${selectedInfos.size}):",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )

                // Selected Package List Breakdown
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(SurfaceVariantDark, RoundedCornerShape(10.dp))
                        .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(selectedInfos) { info ->
                        val badgeColor = when(info.riskCategory) {
                            "CRITICAL" -> StatusHigh
                            "CAUTION" -> StatusMedium
                            else -> StatusSafe
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = info.appName, 
                                    color = TextPrimary, 
                                    fontSize = 12.sp, 
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = info.packageName, 
                                    color = TextSecondary, 
                                    fontSize = 9.sp, 
                                    maxLines = 1, 
                                    overflow = TextOverflow.Ellipsis,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(badgeColor.copy(alpha = 0.15f))
                                    .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = info.riskCategory, 
                                    color = badgeColor, 
                                    fontSize = 8.sp, 
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                // Interactive Compliance Verification Checkbox
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PrimaryPurple.copy(alpha = 0.05f))
                        .border(1.dp, PrimaryPurple.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                        .clickable { acknowledged = !acknowledged }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = acknowledged,
                        onCheckedChange = { acknowledged = it ?: false },
                        colors = CheckboxDefaults.colors(
                            checkedColor = dangerColor,
                            uncheckedColor = TextSecondary,
                            checkmarkColor = Color.White
                        ),
                        modifier = Modifier
                            .size(24.dp)
                            .testTag("security_agreement_checkbox")
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "I understand the risks and want to $actionLabel these apps.",
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 14.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (acknowledged) {
                        onConfirm()
                    }
                },
                enabled = acknowledged,
                colors = ButtonDefaults.buttonColors(
                    containerColor = dangerColor,
                    contentColor = BackgroundDark,
                    disabledContainerColor = SurfaceVariantDark,
                    disabledContentColor = TextSecondary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .testTag("proceed_anyway_button")
            ) {
                Text("CONTINUE ANYWAY", fontWeight = FontWeight.Black, fontSize = 11.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = TextSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
    )
}

@Composable
fun MetricBadge(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$count", 
                color = color, 
                fontSize = 14.sp, 
                fontWeight = FontWeight.Black
            )
            Text(
                text = label, 
                color = TextSecondary, 
                fontSize = 8.sp, 
                fontWeight = FontWeight.Bold
            )
        }
    }
}

data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
