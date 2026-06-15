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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DebloatProfile
import com.example.data.StaticPackageData
import com.example.ui.theme.*
import com.example.viewmodel.DebloaterViewModel

@Composable
fun ProfilesContent(viewModel: DebloaterViewModel, modifier: Modifier = Modifier) {
    val profiles by viewModel.debloatProfiles.collectAsStateWithLifecycle()
    
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<DebloatProfile?>(null) }
    var showApplyConfirmDialog by remember { mutableStateOf<DebloatProfile?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf<DebloatProfile?>(null) }
    
    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            kotlinx.coroutines.delay(2000)
            snackbarMessage = null
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        // Welcome Header Widget
        Card(
            colors = CardDefaults.cardColors(containerColor = PrimaryPurple.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            shape = RoundedCornerShape(20.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.25f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📋", fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("APP LIST PROFILES", color = PrimaryPurple, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Profiles save your lists of apps to turn off. Create your own list, use a setup template, or load an existing profile.",
                    color = TextPrimary.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SAVED LISTS",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text("CREATE NEW", fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }

        if (profiles.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = PrimaryPurple)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Loading profiles...", color = TextSecondary, fontSize = 12.sp)
                }
            }
        } else {
            Box(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(profiles) { profile ->
                        ProfileListItem(
                            profile = profile,
                            onLoad = {
                                viewModel.loadProfileToQueue(profile)
                                snackbarMessage = "Loaded '${profile.name}' into Bulk Queue."
                            },
                            onApply = { showApplyConfirmDialog = profile },
                            onEdit = { editingProfile = profile },
                            onDelete = { showDeleteConfirmDialog = profile }
                        )
                    }
                }
                
                // Absolute snackbar notification
                if (snackbarMessage != null) {
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StatusSafe),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = snackbarMessage!!,
                            color = StatusSafe,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    // Modal Sheet: Create profile
    if (showCreateDialog) {
        CreateOrEditProfileDialog(viewModel = viewModel, onDismiss = { showCreateDialog = false })
    }

    // Modal Sheet: Edit profile
    if (editingProfile != null) {
        CreateOrEditProfileDialog(profile = editingProfile, viewModel = viewModel, onDismiss = { editingProfile = null })
    }

    // Confirmation dialog: Apply profile instantly
    if (showApplyConfirmDialog != null) {
        val profile = showApplyConfirmDialog!!
        val packageNamesSet = profile.packageNamesJson.split(",").filter { it.isNotBlank() }.toSet()
        
        MassRemovalWarningDialog(
            packageNames = packageNamesSet,
            onDismiss = { showApplyConfirmDialog = null },
            onConfirm = {
                viewModel.applyProfileInstantly(profile, "DISABLE")
                showApplyConfirmDialog = null
                snackbarMessage = "Successfully applied '${profile.name}' profile."
            },
            actionLabel = "DISABLE"
        )
    }

    // Confirmation dialog: Delete custom profile
    if (showDeleteConfirmDialog != null) {
        val profile = showDeleteConfirmDialog!!
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = null },
            containerColor = SurfaceDark,
            titleContentColor = StatusHigh,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.border(1.dp, BorderDark, RoundedCornerShape(20.dp)),
            title = {
                Text("Delete Custom Profile?", fontWeight = FontWeight.Black, fontSize = 18.sp)
            },
            text = {
                Text("Are you sure you want to delete '${profile.name}'? This operation is permanent.", color = TextPrimary, fontSize = 14.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteProfile(profile)
                        showDeleteConfirmDialog = null
                        snackbarMessage = "Deleted custom profile."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusHigh, contentColor = Color.White)
                ) {
                    Text("DELETE", fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = null }) {
                    Text("CANCEL", color = TextSecondary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun ProfileListItem(
    profile: DebloatProfile,
    onLoad: () -> Unit,
    onApply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val packagesCount = profile.packageNamesJson.split(",").filter { it.isNotBlank() }.size
    
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (profile.isPreset) PrimaryVariant.copy(alpha=0.2f) else SurfaceVariantDark)
                            .border(1.dp, if (profile.isPreset) PrimaryPurple.copy(alpha=0.3f) else BorderDark, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (profile.isPreset) "🛡️" else "📁", fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = profile.name,
                            color = TextPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "$packagesCount packages listed",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                
                if (profile.isPreset) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(PrimaryPurple.copy(alpha = 0.15f))
                            .border(1.dp, PrimaryPurple.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("PRESET", color = PrimaryPurple, fontSize = 8.sp, fontWeight = FontWeight.Black)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Text("✏️", fontSize = 14.sp)
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Text("🗑️", fontSize = 14.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = profile.description,
                color = TextPrimary.copy(alpha = 0.75f),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onLoad,
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark, contentColor = PrimaryPurple),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.5f).height(38.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderDark)
                ) {
                    Text("LOAD TO QUEUE", fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                }

                Button(
                    onClick = onApply,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(38.dp)
                ) {
                    Text("APPLY", fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun CreateOrEditProfileDialog(
    profile: DebloatProfile? = null,
    viewModel: DebloaterViewModel,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(profile?.name ?: "") }
    var description by remember { mutableStateOf(profile?.description ?: "") }
    
    val allPackages = StaticPackageData.presetPackages
    
    val initialSelected = remember {
        if (profile != null) {
            profile.packageNamesJson.split(",").filter { it.isNotBlank() }.toSet()
        } else {
            // Seed from bulk selection automatically as convenience
            viewModel.bulkSelectedPackages.value
        }
    }
    
    var selectedPackages by remember { mutableStateOf(initialSelected) }
    var searchQuery by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = PrimaryPurple,
        textContentColor = TextPrimary,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .border(1.dp, BorderDark, RoundedCornerShape(24.dp)),
        title = {
            Text(
                text = if (profile != null) "Edit Custom Profile" else "Create Custom Profile",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name", color = TextSecondary, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceVariantDark,
                        unfocusedContainerColor = SurfaceVariantDark,
                        focusedBorderColor = PrimaryPurple,
                        unfocusedBorderColor = BorderDark,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short Description", color = TextSecondary, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceVariantDark,
                        unfocusedContainerColor = SurfaceVariantDark,
                        focusedBorderColor = PrimaryPurple,
                        unfocusedBorderColor = BorderDark,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PACKAGES: ${selectedPackages.size} SELECTED",
                        color = TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    
                    TextButton(
                        onClick = {
                            selectedPackages = viewModel.bulkSelectedPackages.value
                        },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Use Bulk Queue", color = PrimaryPurple, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Search inside modal
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search system packages...", color = TextSecondary, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceVariantDark,
                        unfocusedContainerColor = SurfaceVariantDark,
                        focusedBorderColor = PrimaryPurple,
                        unfocusedBorderColor = BorderDark,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    singleLine = true
                )

                val filtered = allPackages.filter {
                    it.appName.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(SurfaceVariantDark, RoundedCornerShape(10.dp))
                        .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filtered) { pkg ->
                        val isChecked = selectedPackages.contains(pkg.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    selectedPackages = if (isChecked) {
                                        selectedPackages - pkg.packageName
                                    } else {
                                        selectedPackages + pkg.packageName
                                    }
                                }
                                .padding(vertical = 4.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selectedPackages = if (checked == true) {
                                        selectedPackages + pkg.packageName
                                    } else {
                                        selectedPackages - pkg.packageName
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = PrimaryPurple,
                                    uncheckedColor = TextSecondary,
                                    checkmarkColor = Color.White
                                ),
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pkg.appName, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(pkg.packageName, color = TextSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        if (profile != null) {
                            viewModel.updateProfile(
                                id = profile.id,
                                name = name,
                                description = description,
                                packageNames = selectedPackages.toList()
                            )
                        } else {
                            viewModel.createProfile(
                                name = name,
                                description = description,
                                packageNames = selectedPackages.toList()
                            )
                        }
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("SAVE", fontWeight = FontWeight.Black, fontSize = 11.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = TextSecondary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
    )
}
