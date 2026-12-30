package com.agrovision.agro.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.agrovision.agro.data.model.FarmOut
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
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.theme.AgroThemeTokens
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.FilterChip
import com.agrovision.agro.core.session.LayoutDensity
import com.agrovision.agro.core.session.ThemeMode
import com.agrovision.agro.ui.components.agroTourTarget
import com.agrovision.agro.ui.components.agroTr
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroHeroCard
import com.agrovision.agro.ui.components.AgroNotificationMatrixSection
import com.agrovision.agro.ui.components.AgroProvenanceTag
import com.agrovision.agro.ui.components.AgroTimeFormatter
import com.agrovision.agro.ui.components.LanguageSwitcherChips
import com.agrovision.agro.ui.components.SectionHeader
import com.agrovision.agro.ui.components.rememberGpsFetcher
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

@Composable
fun ProfileScreen(
    onSignedOut: () -> Unit,
    onStartTour: () -> Unit = {},
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code

    var showAddFarmDialog by remember { mutableStateOf(false) }
    var editingFarm by remember { mutableStateOf<FarmOut?>(null) }
    var manageParcels by remember { mutableStateOf(false) }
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
                    text = "${agroTr(lang, "Active Parcel", "सक्रिय खेत", "ਸਰਗਰਮ ਖੇਤ")}: ${state.session.farmName ?: agroTr(lang, "None", "कोई नहीं", "ਕੋਈ ਨਹੀਂ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                )
            }
        }

        item {
            AgroCard(modifier = Modifier.fillMaxWidth().agroTourTarget("tour_parcel_switcher")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.lang_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    val prefLang = state.session.preferredLanguage
                    TextButton(onClick = {
                        viewModel.replayFeatureTour()
                        onStartTour()
                    }) {
                        Text(agroTr(prefLang, "Replay Tour", "गाइडेड टूर देखें", "ਗਾਈਡਡ ਟੂਰ ਵੇਖੋ"))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LanguageSwitcherChips(
                    selectedCode = state.session.preferredLanguage,
                    onSelectLanguage = viewModel::selectLanguage,
                )
                Spacer(modifier = Modifier.height(14.dp))
                val prefLang = state.session.preferredLanguage
                Text(
                    text = agroTr(prefLang, "Color Theme", "रंग थीम", "ਰੰਗ ਥੀਮ"),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val modeLabel = when (mode) {
                            ThemeMode.LIGHT -> agroTr(prefLang, "Light", "लाइट", "ਲਾਈਟ")
                            ThemeMode.DARK -> agroTr(prefLang, "Dark", "डार्क", "ਡਾਰਕ")
                            ThemeMode.SYSTEM -> agroTr(prefLang, "System", "सिस्टम", "ਸਿਸਟਮ")
                        }
                        FilterChip(
                            selected = state.session.themeMode == mode,
                            onClick = { viewModel.selectThemeMode(mode) },
                            label = { Text(modeLabel) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = agroTr(prefLang, "Layout Density", "डैशबोर्ड लेआउट", "ਡੈਸ਼ਬੋਰਡ ਦਿੱਖ"),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LayoutDensity.entries.forEach { density ->
                        val densLabel = when (density) {
                            LayoutDensity.COMFORTABLE -> agroTr(prefLang, "Comfortable", "आरामदायक", "ਆਰਾਮਦਾਇਕ")
                            LayoutDensity.COMPACT -> agroTr(prefLang, "Compact", "संकुचित", "ਸੰਖੇਪ")
                        }
                        FilterChip(
                            selected = state.session.layoutDensity == density,
                            onClick = { viewModel.selectLayoutDensity(density) },
                            label = { Text(densLabel) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                AgroNotificationMatrixSection(
                    langCode = prefLang,
                    matrix = state.notificationMatrix,
                    isSaving = state.isSavingNotifs,
                    onToggle = viewModel::updateNotificationChannel,
                )
            }
        }

        if (state.deletedFarms.isNotEmpty()) {
            item {
                val prefLang = state.session.preferredLanguage
                AgroCard(modifier = Modifier.fillMaxWidth().agroTourTarget("tour_parcel_switcher")) {
                    Text(
                        text = agroTr(prefLang, "Recently Removed Parcels (30-Day Recovery)", "हाल ही में हटाए गए खेत (30-दिन रिकवरी)", "ਹਾਲ ਹੀ ਵਿੱਚ ਹਟਾਏ ਖੇਤ (30-ਦਿਨ ਰਿਕਵਰੀ)"),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    state.deletedFarms.forEach { df ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(df.farmName, style = MaterialTheme.typography.bodyMedium)
                                val ts = AgroTimeFormatter.formatUtcToLocal(df.deletedAt)
                                Text(
                                    text = "${df.currentCrop} • ${agroTr(prefLang, "Removed", "हटाया गया", "ਹਟਾਇਆ ਗਿਆ")} $ts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                )
                            }
                            OutlinedButton(
                                enabled = !state.isSavingParcel,
                                onClick = { viewModel.restoreFarm(df.id) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text(agroTr(prefLang, "Restore", "वापस लाएं", "ਬਹਾਲ ਕਰੋ"))
                            }
                        }
                    }
                }
            }
        }

        state.errorMessage?.let { err ->
            item { AgroErrorBanner(message = err, onRetry = viewModel::refresh) }
        }

        item {
            NetflixParcelSwitcherCard(
                farms = state.farms,
                activeFarmId = state.session.farmId,
                manageMode = manageParcels,
                onToggleManage = { manageParcels = !manageParcels },
                onSelectFarm = { farm ->
                    if (manageParcels) editingFarm = farm else viewModel.selectActiveFarm(farm)
                },
                onDeleteFarm = { farm -> viewModel.deleteFarm(farm.id) },
                onAddFarm = { showAddFarmDialog = true },
            )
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

    if (showAddFarmDialog || editingFarm != null) {
        val targetFarm = editingFarm
        ParcelEditorDialog(
            initialFarm = targetFarm,
            isSaving = state.isSavingParcel,
            onDismiss = {
                showAddFarmDialog = false
                editingFarm = null
            },
            onConfirm = { name, crop, stage, st, dist, ac, lat, lon ->
                if (targetFarm != null) {
                    viewModel.updateFarm(targetFarm.id, name, crop, stage, st, dist, ac, lat, lon, version = targetFarm.version)
                } else {
                    viewModel.addFarm(name, crop, stage, st, dist, ac, lat, lon)
                }
                showAddFarmDialog = false
                editingFarm = null
            },
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text(stringResource(R.string.profile_delete_account)) },
            text = {
                Text(
                    agroTr(
                        lang,
                        "This permanently removes your profile, farm parcels, scan reports, Firebase login, and SMS/WhatsApp logs.",
                        "यह आपकी प्रोफ़ाइल, सभी खेत, जांच रिपोर्ट, लॉगिन और SMS/WhatsApp रिकॉर्ड स्थायी रूप से हटा देगा।",
                        "ਇਹ ਤੁਹਾਡੀ ਪ੍ਰੋਫਾਈਲ, ਖੇਤ, ਜਾਂਚ ਰਿਪੋਰਟਾਂ, ਲੌਗਇਨ ਅਤੇ SMS/WhatsApp ਲੌਗ ਪੱਕੇ ਤੌਰ 'ਤੇ ਮਿਟਾ ਦੇਵੇਗਾ।",
                    )
                )
            },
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NetflixParcelSwitcherCard(
    farms: List<FarmOut>,
    activeFarmId: String?,
    manageMode: Boolean,
    onToggleManage: () -> Unit,
    onSelectFarm: (FarmOut) -> Unit,
    onDeleteFarm: (FarmOut) -> Unit,
    onAddFarm: () -> Unit,
) {
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code
    val tileGradients = remember {
        listOf(
            Color(0xFF5E7F47) to Color(0xFF3E5830),
            Color(0xFFC98842) to Color(0xFF986228),
            Color(0xFF3E6B7A) to Color(0xFF274954),
            Color(0xFF7E639B) to Color(0xFF56406E),
            Color(0xFF8F6547) to Color(0xFF63422B),
        )
    }

    AgroCard(modifier = Modifier.fillMaxWidth().agroTourTarget("tour_parcel_switcher")) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "${agroTr(lang, "My Registered Farm Parcels", "मेरे पंजीकृत खेत", "ਮੇਰੇ ਦਰਜ ਕੀਤੇ ਖੇਤ")} (${farms.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (manageMode) {
                    agroTr(lang, "Tap a parcel tile to edit details or tap × to remove.", "विवरण बदलने के लिए खेत टाइल टैप करें या हटाने के लिए × दबाएं।", "ਵੇਰਵੇ ਬਦਲਣ ਲਈ ਟਾਈਲ 'ਤੇ ਟੈਪ ਕਰੋ ਜਾਂ ਹਟਾਉਣ ਲਈ × ਦਬਾਓ।")
                } else {
                    agroTr(lang, "Choose which farm parcel to monitor across your dashboard.", "डैशबोर्ड पर देखने के लिए अपना सक्रिय खेत चुनें।", "ਡੈਸ਼ਬੋਰਡ 'ਤੇ ਵੇਖਣ ਲਈ ਆਪਣਾ ਸਰਗਰਮ ਖੇਤ ਚੁਣੋ।")
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                farms.forEachIndexed { idx, farm ->
                    val isActive = farm.id == activeFarmId
                    val (topCol, botCol) = tileGradients[idx % tileGradients.size]
                    Column(
                        modifier = Modifier.width(104.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Brush.linearGradient(listOf(topCol, botCol)))
                                    .then(
                                        if (isActive && !manageMode) {
                                            Modifier.border(
                                                width = 3.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(16.dp),
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { onSelectFarm(farm) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.size(60.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.95f),
                                        radius = 3.2.dp.toPx(),
                                        center = Offset(w * 0.34f, h * 0.38f),
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.95f),
                                        radius = 3.2.dp.toPx(),
                                        center = Offset(w * 0.66f, h * 0.38f),
                                    )
                                    val smile = Path().apply {
                                        moveTo(w * 0.28f, h * 0.60f)
                                        cubicTo(
                                            w * 0.40f, h * 0.72f,
                                            w * 0.60f, h * 0.72f,
                                            w * 0.74f, h * 0.56f,
                                        )
                                    }
                                    drawPath(
                                        path = smile,
                                        color = Color.White.copy(alpha = 0.95f),
                                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.Black.copy(alpha = 0.28f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp),
                                ) {
                                    Text(
                                        text = farm.currentCrop,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }

                                if (manageMode) {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(Color.Black.copy(alpha = 0.42f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.92f),
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = "Edit Parcel",
                                                    tint = Color(0xFF252525),
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (isActive && !manageMode) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF14281F),
                                    border = BorderStroke(1.dp, Color(0xFFB8CFA6)),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 6.dp, y = (-6).dp),
                                ) {
                                    Text(
                                        text = agroTr(lang, "ACTIVE", "सक्रिय", "ਸਰਗਰਮ"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFFEBF2E4),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }

                            if (manageMode) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.statusDangerText,
                                    border = BorderStroke(1.5.dp, Color.White),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 6.dp, y = (-6).dp)
                                        .size(26.dp)
                                        .clickable { onDeleteFarm(farm) },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Delete Parcel",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = farm.farmName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "${farm.acreage ?: 2.0} ac • ${farm.district ?: farm.state ?: "India"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Column(
                    modifier = Modifier.width(104.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.subtleSurface,
                        border = BorderStroke(1.5.dp, colors.borderStrong),
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onAddFarm),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, colors.borderDefault),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = stringResource(R.string.profile_add_farm),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.profile_add_farm),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (manageMode) {
                Button(onClick = onToggleManage) {
                    Text(agroTr(lang, "DONE MANAGING", "प्रबंधन पूर्ण", "ਪ੍ਰਬੰਧਨ ਮੁਕੰਮਲ"))
                }
            } else {
                OutlinedButton(onClick = onToggleManage) {
                    Text(agroTr(lang, "MANAGE PARCELS", "खेत प्रबंधित करें", "ਖੇਤਾਂ ਦਾ ਪ੍ਰਬੰਧਨ"))
                }
            }
        }
    }
}

@Composable
private fun ParcelEditorDialog(
    initialFarm: FarmOut?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String, Double, Double?, Double?) -> Unit,
) {
    val isEdit = initialFarm != null
    val lang = LocalAppLanguage.current.code
    var name by remember(initialFarm?.id) { mutableStateOf(initialFarm?.farmName ?: "") }
    var crop by remember(initialFarm?.id) { mutableStateOf(initialFarm?.currentCrop ?: "Wheat") }
    var stage by remember(initialFarm?.id) { mutableStateOf(initialFarm?.cropStage ?: "Vegetative") }
    var stateName by remember(initialFarm?.id) { mutableStateOf(initialFarm?.state ?: "West Bengal") }
    var district by remember(initialFarm?.id) { mutableStateOf(initialFarm?.district ?: "Bardhaman") }
    var acreage by remember(initialFarm?.id) { mutableStateOf((initialFarm?.acreage ?: 2.5).toString()) }
    var lat by remember(initialFarm?.id) { mutableStateOf(initialFarm?.latitude) }
    var lon by remember(initialFarm?.id) { mutableStateOf(initialFarm?.longitude) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var districtError by remember { mutableStateOf<String?>(null) }
    var acreageError by remember { mutableStateOf<String?>(null) }
    val nameFocus = remember { FocusRequester() }
    val districtFocus = remember { FocusRequester() }
    val acreageFocus = remember { FocusRequester() }

    val fetchGps = rememberGpsFetcher(
        onLocation = { la, lo ->
            lat = la
            lon = lo
        },
        onError = {},
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) agroTr(lang, "Edit Farm Parcel", "खेत संपादित करें", "ਖੇਤ ਸੋਧੋ") else stringResource(R.string.profile_add_farm)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameError = null },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    label = { Text(agroTr(lang, "Farm Name", "खेत का नाम", "ਖੇਤ ਦਾ ਨਾਮ")) },
                    modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
                )
                OutlinedTextField(value = crop, onValueChange = { crop = it }, label = { Text(agroTr(lang, "Crop", "फसल", "ਫ਼ਸਲ")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = stage, onValueChange = { stage = it }, label = { Text(agroTr(lang, "Stage", "अवस्था", "ਅਵਸਥਾ")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = stateName, onValueChange = { stateName = it }, label = { Text(agroTr(lang, "State", "राज्य", "ਰਾਜ")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it; districtError = null },
                    isError = districtError != null,
                    supportingText = districtError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    label = { Text(agroTr(lang, "District", "ज़िला", "ਜ਼ਿਲ੍ਹਾ")) },
                    modifier = Modifier.fillMaxWidth().focusRequester(districtFocus),
                )
                OutlinedTextField(
                    value = acreage,
                    onValueChange = { acreage = it; acreageError = null },
                    isError = acreageError != null,
                    supportingText = acreageError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    label = { Text(agroTr(lang, "Acreage", "क्षेत्रफल (एकड़)", "ਰਕਬਾ (ਏਕੜ)")) },
                    modifier = Modifier.fillMaxWidth().focusRequester(acreageFocus),
                )
                OutlinedButton(onClick = fetchGps, modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (lat != null) "${"%.4f".format(lat)}, ${"%.4f".format(lon)}" else agroTr(lang, "Attach GPS", "GPS जोड़ें", "GPS ਜੋੜੋ"))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val parsedAc = acreage.toDoubleOrNull()
                    nameError = if (name.trim().isEmpty()) "Farm name is required." else null
                    districtError = if (district.trim().isEmpty()) "District is required." else null
                    acreageError = if (parsedAc == null || parsedAc <= 0.0 || parsedAc > 100000.0) "Enter acres > 0." else null
                    when {
                        nameError != null -> nameFocus.requestFocus()
                        districtError != null -> districtFocus.requestFocus()
                        acreageError != null -> acreageFocus.requestFocus()
                        else -> onConfirm(name.trim(), crop.trim(), stage.trim(), stateName.trim(), district.trim(), parsedAc!!, lat, lon)
                    }
                },
            ) {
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
