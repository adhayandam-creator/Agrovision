package com.agrovision.agro.ui.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agrovision.agro.R
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroHeroCard
import com.agrovision.agro.ui.components.AgroProvenanceTag
import com.agrovision.agro.ui.components.LanguageSwitcherChips
import com.agrovision.agro.ui.components.SectionHeader
import com.agrovision.agro.ui.components.rememberGpsFetcher

@Composable
fun ProfileScreen(
    onSignedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = AgroThemeTokens.colors

    var showAddFarmDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.signedOut) {
        if (state.signedOut) onSignedOut()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(title = stringResource(R.string.profile_title))
        }

        item {
            AgroHeroCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.agrovision_logo),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                    )
                    Column {
                        Text(
                            text = state.session.farmerName.ifBlank { "Adhayan Dam" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        val contactText = state.session.email?.takeIf { it.isNotBlank() }
                            ?: "+91 ${state.session.phone.ifBlank { "9382657200" }}"
                        Text(
                            text = contactText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Active Parcel: ${state.session.farmName ?: "None"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                )
            }
        }

        item {
            AgroCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.lang_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LanguageSwitcherChips(
                    selectedCode = state.session.preferredLanguage,
                    onSelectLanguage = viewModel::selectLanguage,
                )
            }
        }

        item {
            SectionHeader(
                title = "Farm Parcels (${state.farms.size})",
                trailing = {
                    OutlinedButton(onClick = { showAddFarmDialog = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.profile_add_farm))
                    }
                },
            )
        }

        state.errorMessage?.let { err ->
            item { AgroErrorBanner(message = err, onRetry = viewModel::refresh) }
        }

        items(state.farms, key = { it.id }) { farm ->
            val isActive = farm.id == state.session.farmId
            AgroCard(
                modifier = Modifier.fillMaxWidth(),
                warmBackground = isActive,
                onClick = { viewModel.selectActiveFarm(farm) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = farm.farmName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            if (isActive) {
                                AgroProvenanceTag(text = "ACTIVE")
                            }
                        }
                        Text(
                            text = "${farm.currentCrop} (${farm.cropStage}) • ${farm.acreage ?: 2.0} ac",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        Text(
                            text = farm.region ?: "${farm.district.orEmpty()}, ${farm.state.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                    if (state.farms.size > 1) {
                        IconButton(onClick = { viewModel.deleteFarm(farm.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Parcel")
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { viewModel.signOut(context) },
                    enabled = !state.isDeletingAccount,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.profile_logout))
                }
                TextButton(
                    onClick = { showDeleteConfirmDialog = true },
                    enabled = !state.isDeletingAccount,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.profile_delete_account),
                        color = colors.statusDangerText,
                    )
                }
            }
        }
    }

    if (showAddFarmDialog) {
        AddFarmDialog(
            onDismiss = { showAddFarmDialog = false },
            onConfirm = { name, crop, stage, st, dist, ac, lat, lon ->
                viewModel.addFarm(name, crop, stage, st, dist, ac, lat, lon)
                showAddFarmDialog = false
            },
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(stringResource(R.string.profile_delete_account)) },
            text = { Text("This permanently removes your profile, farm parcels, scan reports, Firebase login, and SMS/WhatsApp logs.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deleteAccount(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.statusDangerText),
                ) {
                    Text(stringResource(R.string.profile_delete_account))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }

    if (state.requiresGoogleReauthForDelete) {
        AlertDialog(
            onDismissRequest = { viewModel.skipReauthAndReturnToAuth(context) },
            title = { Text(stringResource(R.string.profile_reauth_title)) },
            text = { Text(stringResource(R.string.profile_reauth_body)) },
            confirmButton = {
                Button(
                    onClick = { viewModel.reauthenticateGoogleAndFinishDeletion(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.statusDangerText),
                ) {
                    Text(stringResource(R.string.profile_reauth_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.skipReauthAndReturnToAuth(context) }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun AddFarmDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, Double, Double?, Double?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var crop by remember { mutableStateOf("Wheat") }
    var stage by remember { mutableStateOf("Vegetative") }
    var stateName by remember { mutableStateOf("West Bengal") }
    var district by remember { mutableStateOf("Bardhaman") }
    var acreage by remember { mutableStateOf("2.5") }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lon by remember { mutableStateOf<Double?>(null) }

    val fetchGps = rememberGpsFetcher(
        onLocation = { la, lo ->
            lat = la
            lon = lo
        },
        onError = {},
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.profile_add_farm)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Farm Name") })
                OutlinedTextField(value = crop, onValueChange = { crop = it }, label = { Text("Crop") })
                OutlinedTextField(value = stage, onValueChange = { stage = it }, label = { Text("Stage") })
                OutlinedTextField(value = stateName, onValueChange = { stateName = it }, label = { Text("State") })
                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") })
                OutlinedTextField(value = acreage, onValueChange = { acreage = it }, label = { Text("Acreage") })
                OutlinedButton(onClick = fetchGps, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (lat != null) "${"%.4f".format(lat)}, ${"%.4f".format(lon)}" else "Attach GPS")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(name, crop, stage, stateName, district, acreage.toDoubleOrNull() ?: 2.0, lat, lon)
            }) {
                Text(stringResource(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}
