package com.agrovision.agro.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agrovision.agro.R
import com.agrovision.agro.core.i18n.AppLanguage
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroSage
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.data.model.CropSummaryOut
import com.agrovision.agro.data.model.GeocodeItem
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroDraftStatusRow
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroHeroCard
import com.agrovision.agro.ui.components.AgroReveal
import com.agrovision.agro.ui.components.AgroSplitWordText
import com.agrovision.agro.ui.components.LanguageSwitcherChips
import com.agrovision.agro.ui.components.agroTr
import com.agrovision.agro.ui.components.rememberGpsFetcher
import java.time.Instant
import java.time.ZoneOffset

@Composable
fun OnboardingScreen(
    onOnboardingDone: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val fetchGps = rememberGpsFetcher(
        onLocation = viewModel::setGpsCoordinates,
        onError = viewModel::setError,
    )

    LaunchedEffect(state.completed) {
        if (state.completed) onOnboardingDone()
    }

    OnboardingScreenContent(
        state = state,
        onNameChange = viewModel::updateName,
        onPhoneChange = viewModel::updatePhone,
        onLanguageSelected = viewModel::selectLanguage,
        onFarmNameChange = viewModel::updateFarmName,
        onStateChange = viewModel::updateState,
        onDistrictChange = viewModel::updateDistrict,
        onAcreageChange = viewModel::updateAcreage,
        onGeocodeQueryChange = viewModel::updateGeocodeQuery,
        onSearchGeocode = viewModel::searchLocation,
        onSelectGeocode = viewModel::selectGeocodeResult,
        onDetectGps = fetchGps,
        onCropQueryChange = viewModel::updateCropQuery,
        onSelectCrop = viewModel::selectCrop,
        onStageSelected = viewModel::updateStage,
        onSoilSelected = viewModel::updateSoilType,
        onSowingDateChange = viewModel::updateSowingDate,
        onNextStep = viewModel::nextStep,
        onPreviousStep = viewModel::previousStep,
        onSaveOnboarding = viewModel::saveOnboarding,
        onRetryDraft = viewModel::persistDraftNow,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreenContent(
    state: OnboardingUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    onFarmNameChange: (String) -> Unit,
    onStateChange: (String) -> Unit,
    onDistrictChange: (String) -> Unit,
    onAcreageChange: (String) -> Unit,
    onGeocodeQueryChange: (String) -> Unit,
    onSearchGeocode: () -> Unit,
    onSelectGeocode: (GeocodeItem) -> Unit,
    onDetectGps: () -> Unit,
    onCropQueryChange: (String) -> Unit,
    onSelectCrop: (CropSummaryOut) -> Unit,
    onStageSelected: (String) -> Unit,
    onSoilSelected: (String) -> Unit,
    onSowingDateChange: (String) -> Unit,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onSaveOnboarding: () -> Unit,
    onRetryDraft: () -> Unit = {},
) {
    val colors = AgroThemeTokens.colors
    var cropMenuExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showLeaveWarning by remember { mutableStateOf(false) }
    val lang = LocalAppLanguage.current.code

    BackHandler(enabled = !state.completed && !state.isLoading) {
        if (state.currentStep > 1) onPreviousStep() else showLeaveWarning = true
    }

    if (showLeaveWarning) {
        AlertDialog(
            onDismissRequest = { showLeaveWarning = false },
            title = { Text(agroTr(lang, "Unsaved Onboarding Draft", "अधूरा फ़ार्म सेटअप ड्राफ़्ट", "ਅਧੂਰਾ ਫਾਰਮ ਸੈੱਟਅੱਪ ਡਰਾਫਟ")) },
            text = { Text(agroTr(lang, "Your farm setup draft is saved locally. Stay to finish tailoring AGROVISION?", "आपका फ़ार्म सेटअप ड्राफ़्ट सहेजा गया है। क्या आप इसे पूरा करना चाहेंगे?", "ਤੁਹਾਡਾ ਫਾਰਮ ਸੈੱਟਅੱਪ ਡਰਾਫਟ ਸੁਰੱਖਿਅਤ ਹੈ। ਕੀ ਤੁਸੀਂ ਇਸ ਨੂੰ ਪੂਰਾ ਕਰਨਾ ਚਾਹੋਗੇ?")) },
            confirmButton = {
                Button(onClick = { showLeaveWarning = false }) { Text(agroTr(lang, "Continue Setup", "सेटअप जारी रखें", "ਸੈੱਟਅੱਪ ਜਾਰੀ ਰੱਖੋ")) }
            },
        )
    }

    val stages = listOf("Seedling", "Vegetative", "Flowering", "Grain Filling", "Maturity")
    val soils = listOf("Alluvial Loam", "Black Cotton", "Red Laterite", "Sandy Loam", "Clay Loam")

    val stepTitle = when (state.currentStep) {
        1 -> stringResource(R.string.onboarding_step_1)
        2 -> stringResource(R.string.onboarding_step_2)
        else -> stringResource(R.string.onboarding_step_3)
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AgroReveal(index = 0) {
                AgroHeroCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.agrovision_logo),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Column {
                            Text(
                                text = "${agroTr(lang, "Step", "चरण", "ਕਦਮ")} ${state.currentStep} ${agroTr(lang, "of", "का", "ਵਿੱਚੋਂ")} 3 • $stepTitle",
                                style = MaterialTheme.typography.labelLarge,
                                color = AgroSage,
                            )
                            AgroSplitWordText(
                                text = stringResource(R.string.onboarding_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.onboarding_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    val animatedStepProgress by animateFloatAsState(
                        targetValue = state.currentStep / 3f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                        label = "onboarding_step_progress",
                    )
                    LinearProgressIndicator(
                        progress = { animatedStepProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = AgroSage,
                        trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f),
                    )
                    if (state.draftStatus.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        AgroDraftStatusRow(
                            statusLabel = state.draftStatus,
                            isError = state.draftError,
                            onRetry = onRetryDraft,
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = state.currentStep,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (slideInHorizontally(animationSpec = tween(260, easing = FastOutSlowInEasing)) {
                        if (forward) it / 4 else -it / 4
                    } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(200)) {
                            if (forward) -it / 5 else it / 5
                        } + fadeOut(tween(180)))
                },
                label = "onboarding_step_transition",
            ) { step ->
                when (step) {
                1 -> {
                    AgroCard(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = state.name,
                            onValueChange = onNameChange,
                            label = { Text(stringResource(R.string.auth_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = state.phone,
                            onValueChange = onPhoneChange,
                            label = { Text(stringResource(R.string.auth_phone_label)) },
                            placeholder = { Text(stringResource(R.string.auth_phone_hint)) },
                            prefix = { Text("+91 ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.lang_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LanguageSwitcherChips(
                            selectedCode = state.preferredLanguage,
                            onSelectLanguage = onLanguageSelected,
                        )
                    }
                }

                2 -> {
                    AgroCard(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = state.farmName,
                            onValueChange = onFarmNameChange,
                            label = { Text(stringResource(R.string.auth_farm_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = state.geocodeQuery,
                                onValueChange = onGeocodeQueryChange,
                                label = { Text(agroTr(lang, "Search Village / District", "गाँव / ज़िला खोजें", "ਪਿੰਡ / ਜ਼ਿਲ੍ਹਾ ਖੋਜੋ")) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = onSearchGeocode, enabled = !state.isSearchingGeocode) {
                                if (state.isSearchingGeocode) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Outlined.Search, contentDescription = "Search")
                                }
                            }
                        }
                        state.geocodeResults.forEach { item ->
                            Text(
                                text = "${item.name}, ${item.district} (${item.state})",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.oliveDeep,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectGeocode(item) }
                                    .padding(vertical = 6.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = state.state,
                                onValueChange = onStateChange,
                                label = { Text(stringResource(R.string.auth_state_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = state.district,
                                onValueChange = onDistrictChange,
                                label = { Text(stringResource(R.string.auth_district_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = state.acreage,
                            onValueChange = onAcreageChange,
                            label = { Text(stringResource(R.string.onboarding_acreage_label)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onDetectGps,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.MyLocation, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.onboarding_detect_gps))
                        }
                        if (state.latitude != null && state.longitude != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "GPS: ${"%.4f".format(state.latitude)}, ${"%.4f".format(state.longitude)}",
                                style = AgroMonoMetricStyle,
                                color = colors.oliveDeep,
                            )
                        }
                    }
                }

                else -> {
                    AgroCard(modifier = Modifier.fillMaxWidth()) {
                        val filteredCrops = remember(state.crops, state.cropSearchQuery) {
                            val q = state.cropSearchQuery.trim().lowercase()
                            if (q.isEmpty()) state.crops
                            else state.crops.filter {
                                it.displayName.lowercase().contains(q) || it.cropName.lowercase().contains(q)
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = cropMenuExpanded,
                            onExpandedChange = { cropMenuExpanded = it },
                        ) {
                            OutlinedTextField(
                                value = state.cropSearchQuery,
                                onValueChange = {
                                    onCropQueryChange(it)
                                    cropMenuExpanded = true
                                },
                                label = { Text("${stringResource(R.string.onboarding_crop_label)} (${state.crops.size})") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cropMenuExpanded) },
                                singleLine = true,
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                                    .fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = cropMenuExpanded && filteredCrops.isNotEmpty(),
                                onDismissRequest = { cropMenuExpanded = false },
                                modifier = Modifier.heightIn(max = 260.dp),
                            ) {
                                filteredCrops.forEach { crop ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${crop.displayName} (pH ${crop.optimalPh})")
                                        },
                                        onClick = {
                                            onSelectCrop(crop)
                                            cropMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.onboarding_stage_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            stages.forEach { stage ->
                                FilterChip(
                                    selected = state.cropStage == stage,
                                    onClick = { onStageSelected(stage) },
                                    label = { Text(stage) },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.onboarding_soil_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            soils.forEach { soil ->
                                FilterChip(
                                    selected = state.soilType == soil,
                                    onClick = { onSoilSelected(soil) },
                                    label = { Text(soil) },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = state.sowingDate,
                            onValueChange = onSowingDateChange,
                            label = { Text(stringResource(R.string.onboarding_sowing_label)) },
                            trailingIcon = {
                                IconButton(onClick = { showDatePicker = true }) {
                                    Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pick sowing date")
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                AgroErrorBanner(message = state.errorMessage)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.currentStep > 1) {
                    OutlinedButton(
                        onClick = onPreviousStep,
                        enabled = !state.isLoading,
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.onboarding_back))
                    }
                }

                if (state.currentStep < 3) {
                    Button(
                        onClick = onNextStep,
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Text(stringResource(R.string.onboarding_next))
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(
                        onClick = onSaveOnboarding,
                        enabled = !state.isLoading,
                        modifier = Modifier.weight(1.4f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Outlined.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.onboarding_save_btn))
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val dateStr = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .toString()
                            onSowingDateChange(dateStr)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.common_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Preview(name = "Onboarding Step 1", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun OnboardingStep1Preview() {
    AgroTheme {
        OnboardingScreenContent(
            state = OnboardingUiState(currentStep = 1, name = "Adhayan Dam", phone = "9382657200"),
            onNameChange = {},
            onPhoneChange = {},
            onLanguageSelected = {},
            onFarmNameChange = {},
            onStateChange = {},
            onDistrictChange = {},
            onAcreageChange = {},
            onGeocodeQueryChange = {},
            onSearchGeocode = {},
            onSelectGeocode = {},
            onDetectGps = {},
            onCropQueryChange = {},
            onSelectCrop = {},
            onStageSelected = {},
            onSoilSelected = {},
            onSowingDateChange = {},
            onNextStep = {},
            onPreviousStep = {},
            onSaveOnboarding = {},
        )
    }
}

@Preview(name = "Onboarding Step 2", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun OnboardingStep2Preview() {
    AgroTheme {
        OnboardingScreenContent(
            state = OnboardingUiState(currentStep = 2, farmName = "Bardhaman North Plot"),
            onNameChange = {},
            onPhoneChange = {},
            onLanguageSelected = {},
            onFarmNameChange = {},
            onStateChange = {},
            onDistrictChange = {},
            onAcreageChange = {},
            onGeocodeQueryChange = {},
            onSearchGeocode = {},
            onSelectGeocode = {},
            onDetectGps = {},
            onCropQueryChange = {},
            onSelectCrop = {},
            onStageSelected = {},
            onSoilSelected = {},
            onSowingDateChange = {},
            onNextStep = {},
            onPreviousStep = {},
            onSaveOnboarding = {},
        )
    }
}

@Preview(name = "Onboarding Step 3", showBackground = true, backgroundColor = 0xFFF8F7F5)
@Composable
private fun OnboardingStep3Preview() {
    AgroTheme {
        OnboardingScreenContent(
            state = OnboardingUiState(
                currentStep = 3,
                crops = listOf(
                    CropSummaryOut(cropName = "Wheat", displayName = "Wheat (Gehun)"),
                    CropSummaryOut(cropName = "Rice (Paddy)", displayName = "Rice (Paddy)"),
                ),
            ),
            onNameChange = {},
            onPhoneChange = {},
            onLanguageSelected = {},
            onFarmNameChange = {},
            onStateChange = {},
            onDistrictChange = {},
            onAcreageChange = {},
            onGeocodeQueryChange = {},
            onSearchGeocode = {},
            onSelectGeocode = {},
            onDetectGps = {},
            onCropQueryChange = {},
            onSelectCrop = {},
            onStageSelected = {},
            onSoilSelected = {},
            onSowingDateChange = {},
            onNextStep = {},
            onPreviousStep = {},
            onSaveOnboarding = {},
        )
    }
}
