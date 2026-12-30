package com.agrovision.agro.ui.geospatial

import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agrovision.agro.BuildConfig
import com.agrovision.agro.R
import com.agrovision.agro.core.i18n.LocalAppLanguage
import com.agrovision.agro.core.theme.AgroMonoMetricStyle
import com.agrovision.agro.core.theme.AgroTheme
import com.agrovision.agro.core.theme.AgroThemeTokens
import com.agrovision.agro.data.model.GeoFarmPoint
import com.agrovision.agro.ui.components.AgroCard
import com.agrovision.agro.ui.components.AgroErrorBanner
import com.agrovision.agro.ui.components.AgroLoadingState
import com.agrovision.agro.ui.components.AgroProvenanceTag
import com.agrovision.agro.ui.components.AgroStatusBadge
import com.agrovision.agro.ui.components.SectionHeader
import com.agrovision.agro.ui.components.agroTourTarget
import com.agrovision.agro.ui.components.agroTr
import com.agrovision.agro.ui.components.rememberGpsFetcher
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.io.File

private enum class GisBaseLayer {
    STREET,
    SATELLITE,
    TOPO,
}

private fun gisLayerLabel(lang: String, layer: GisBaseLayer): String = when (layer) {
    GisBaseLayer.STREET -> agroTr(lang, "Street", "सड़क", "ਸੜਕ")
    GisBaseLayer.SATELLITE -> agroTr(lang, "Satellite", "सैटेलाइट", "ਸੈਟੇਲਾਈਟ")
    GisBaseLayer.TOPO -> agroTr(lang, "Topo", "टोपोग्राफी", "ਟੋਪੋ")
}

private val EsriSatelliteTileSource: OnlineTileSourceBase = object : XYTileSource(
    "EsriWorldImagery",
    0,
    18,
    256,
    ".jpg",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"),
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeospatialScreen(
    viewModel: GeospatialViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code
    var activeBaseLayer by remember { mutableStateOf(GisBaseLayer.SATELLITE) }

    val fetchNearestGps = rememberGpsFetcher(
        onLocation = viewModel::findNearest,
        onError = viewModel::setError,
    )

    val stateChoices = remember(state.summary) {
        val discovered = state.summary?.states.orEmpty().ifEmpty { listOf("West Bengal", "Punjab") }
        listOf<String?>(null) + discovered.distinct()
    }
    val cropChoices = remember(state.summary) {
        val discovered = state.summary?.crops.orEmpty().ifEmpty {
            listOf("Wheat", "Rice (Paddy)", "Potato", "Mustard", "Maize")
        }
        listOf<String?>(null) + discovered.distinct().take(12)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.geo_title),
                subtitle = buildString {
                    append(
                        if (state.ownParcelCount == 0) {
                            agroTr(lang, "0 Personal Parcels • ", "0 व्यक्तिगत खेत • ", "0 ਨਿੱਜੀ ਖੇਤ • ")
                        } else {
                            agroTr(
                                lang,
                                "${state.ownParcelCount} My Parcels • ",
                                "${state.ownParcelCount} मेरे खेत • ",
                                "${state.ownParcelCount} ਮੇਰੇ ਖੇਤ • ",
                            )
                        }
                    )
                    state.summary?.let {
                        append(
                            agroTr(
                                lang,
                                "${it.totalFarms} Regional IoT Nodes • ${it.surveyedParcelsCount} Polygons",
                                "${it.totalFarms} क्षेत्रीय IoT नोड • ${it.surveyedParcelsCount} सीमाएँ",
                                "${it.totalFarms} ਖੇਤਰੀ IoT ਨੋਡ • ${it.surveyedParcelsCount} ਹੱਦਾਂ",
                            )
                        )
                    }
                },
            )
        }

        item {
            OutlinedButton(
                onClick = fetchNearestGps,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.geo_nearest_btn))
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Risk filters
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        null to stringResource(R.string.geo_filter_all),
                        "High" to stringResource(R.string.geo_filter_high),
                        "Moderate" to stringResource(R.string.geo_filter_mod),
                        "Optimal" to stringResource(R.string.geo_filter_opt),
                    ).forEach { (riskKey, label) ->
                        FilterChip(
                            selected = state.riskFilter == riskKey,
                            onClick = { viewModel.selectRiskFilter(riskKey) },
                            label = { Text(label) },
                        )
                    }
                }

                // State filters + base layers + boundary toggle
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GisBaseLayer.entries.forEach { layer ->
                        FilterChip(
                            selected = activeBaseLayer == layer,
                            onClick = { activeBaseLayer = layer },
                            label = { Text(gisLayerLabel(lang, layer)) },
                            modifier = if (layer == GisBaseLayer.SATELLITE) {
                                Modifier.agroTourTarget("tour_gis_satellite")
                            } else {
                                Modifier
                            },
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    stateChoices.forEach { st ->
                        FilterChip(
                            selected = state.stateFilter == st,
                            onClick = { viewModel.selectStateFilter(st) },
                            label = { Text(st ?: agroTr(lang, "All States", "सभी राज्य", "ਸਭ ਰਾਜ")) },
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.geo_cadastral_only),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Switch(
                        checked = state.boundaryOnly,
                        onCheckedChange = viewModel::toggleBoundaryOnly,
                    )
                }

                // Crop filters
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    cropChoices.forEach { crop ->
                        FilterChip(
                            selected = state.cropFilter == crop,
                            onClick = { viewModel.selectCropFilter(crop) },
                            label = { Text(crop ?: agroTr(lang, "All Crops", "सभी फसलें", "ਸਭ ਫ਼ਸਲਾਂ")) },
                        )
                    }
                }
            }
        }

        state.errorMessage?.let { err ->
            item { AgroErrorBanner(message = err, onRetry = viewModel::loadAll) }
        }

        if (state.isLoading && state.farms.isEmpty()) {
            item { AgroLoadingState() }
        } else {
            item {
                OsmDroidFarmMap(
                    farms = state.farms,
                    selectedFarm = state.selectedFarm,
                    baseLayer = activeBaseLayer,
                    onSelectFarm = { viewModel.selectFarm(it, openSheet = true) },
                )
            }
        }

        state.selectedFarm?.let { farm ->
            item {
                SelectedFarmPreviewCard(
                    farm = farm,
                    onOpenSheet = { viewModel.selectFarm(farm, openSheet = true) },
                )
            }
        }

        state.layers?.let { layers ->
            item {
                AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
                    Text(
                        text = agroTr(lang, "GIS Layers & Provenance", "GIS परतें और स्रोत", "GIS ਪਰਤਾਂ ਅਤੇ ਸਰੋਤ"),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    layers.overlays.forEach { overlay ->
                        Text(
                            text = "• ${overlay.name}: ${overlay.status}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                    layers.fallbacks["satellite_optical_ndvi"]?.let { notice ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${agroTr(lang, "Note", "नोट", "ਨੋਟ")}: $notice",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.statusWarnText,
                        )
                    }
                }
            }
        }
    }

    val sheetFarm = state.selectedFarm
    if (state.showInspectorSheet && sheetFarm != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::dismissInspectorSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            SelectedFarmInspectorSheetContent(
                farm = sheetFarm,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun OsmDroidFarmMap(
    farms: List<GeoFarmPoint>,
    selectedFarm: GeoFarmPoint?,
    baseLayer: GisBaseLayer,
    onSelectFarm: (GeoFarmPoint) -> Unit,
) {
    val context = LocalContext.current
    val colors = AgroThemeTokens.colors

    val mapView = remember(context) {
        Configuration.getInstance().apply {
            userAgentValue = BuildConfig.APPLICATION_ID
            osmdroidBasePath = File(context.filesDir, "osmdroid").apply { mkdirs() }
            osmdroidTileCache = File(context.cacheDir, "osmdroid_tiles").apply { mkdirs() }
        }
        MapView(context).apply {
            setMultiTouchControls(true)
            controller.setZoom(9.0)
            controller.setCenter(GeoPoint(23.2324, 87.8615))
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, colors.borderDefault, RoundedCornerShape(16.dp)),
    ) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { map ->
                val tileSource = when (baseLayer) {
                    GisBaseLayer.STREET -> TileSourceFactory.MAPNIK
                    GisBaseLayer.SATELLITE -> EsriSatelliteTileSource
                    GisBaseLayer.TOPO -> TileSourceFactory.OpenTopo
                }
                if (map.tileProvider.tileSource.name() != tileSource.name()) {
                    map.setTileSource(tileSource)
                }

                map.overlays.clear()

                // Surveyed cadastral polygons
                farms.forEach { farm ->
                    val polyCoords = farm.boundaryCoordinates
                    if (farm.boundaryAvailable && !polyCoords.isNullOrEmpty()) {
                        val polygon = Polygon(map).apply {
                            points = polyCoords.mapNotNull { pt ->
                                if (pt.size >= 2) GeoPoint(pt[0], pt[1]) else null
                            }
                            fillPaint.color = AndroidColor.argb(72, 192, 199, 140)
                            outlinePaint.color = AndroidColor.rgb(166, 179, 125)
                            outlinePaint.strokeWidth = 4f
                            title = "${farm.farmId} (${farm.crop})"
                            setOnClickListener { _, _, _ ->
                                onSelectFarm(farm)
                                true
                            }
                        }
                        map.overlays.add(polygon)
                    }
                }

                // Farm IoT telemetry pins
                farms.forEach { farm ->
                    val isSelected = selectedFarm?.farmId == farm.farmId
                    val pinColor = when (farm.riskLevel.lowercase()) {
                        "high" -> AndroidColor.rgb(150, 71, 58)
                        "moderate" -> AndroidColor.rgb(185, 148, 112)
                        else -> AndroidColor.rgb(166, 179, 125)
                    }
                    val dotSize = if (isSelected) 34 else 22
                    val drawable = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(pinColor)
                        setStroke(if (isSelected) 5 else 3, AndroidColor.WHITE)
                        setSize(dotSize, dotSize)
                    }
                    val marker = Marker(map).apply {
                        position = GeoPoint(farm.latitude, farm.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = drawable
                        title = "${farm.farmId} • ${farm.crop}"
                        snippet = "Risk ${farm.riskScore}/100 (${farm.riskLevel})"
                        setOnMarkerClickListener { _, _ ->
                            onSelectFarm(farm)
                            true
                        }
                    }
                    map.overlays.add(marker)
                }

                selectedFarm?.let { target ->
                    map.controller.animateTo(GeoPoint(target.latitude, target.longitude))
                }
                map.invalidate()
            },
        )

        val lang = LocalAppLanguage.current.code
        AgroProvenanceTag(
            text = "${farms.size} ${agroTr(lang, "nodes", "नोड", "ਨੋਡ")} • OSMDroid (${gisLayerLabel(lang, baseLayer)})",
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
        )
    }
}

@Composable
private fun SelectedFarmPreviewCard(
    farm: GeoFarmPoint,
    onOpenSheet: () -> Unit,
) {
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code
    val isOwn = farm.surveyStatus == "My Registered Farm Parcel"
    AgroCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpenSheet,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isOwn) {
                        "${agroTr(lang, "MY FARM PARCEL", "मेरा खेत पार्सल", "ਮੇਰਾ ਖੇਤ ਪਾਰਸਲ")} • ${farm.crop}"
                    } else {
                        "${agroTr(lang, "REGIONAL SURVEILLANCE NODE", "क्षेत्रीय निगरानी नोड", "ਖੇਤਰੀ ਨਿਗਰਾਨੀ ਨੋਡ")} • ${farm.crop}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOwn) colors.oliveDeep else colors.earthDark,
                )
                Text(
                    text = "${farm.farmId} • ${farm.crop}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${farm.block}, ${farm.district}, ${farm.state}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
                Text(
                    text = if (isOwn) {
                        agroTr(lang, "Tap to inspect your parcel telemetry", "अपने खेत की जानकारी देखने के लिए टैप करें", "ਆਪਣੇ ਖੇਤ ਦਾ ਡਾਟਾ ਵੇਖਣ ਲਈ ਟੈਪ ਕਰੋ")
                    } else {
                        agroTr(lang, "Regional IoT node (not your farm) — tap to inspect", "क्षेत्रीय IoT नोड (आपका खेत नहीं) — देखने के लिए टैप करें", "ਖੇਤਰੀ IoT ਨੋਡ (ਤੁਹਾਡਾ ਖੇਤ ਨਹੀਂ) — ਵੇਖਣ ਲਈ ਟੈਪ ਕਰੋ")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.oliveDeep,
                )
            }
            AgroStatusBadge(
                text = "${farm.riskScore}/100 ${farm.riskLevel}",
                level = farm.riskLevel,
            )
        }
    }
}

@Composable
private fun SelectedFarmInspectorSheetContent(
    farm: GeoFarmPoint,
    modifier: Modifier = Modifier,
) {
    val colors = AgroThemeTokens.colors
    val lang = LocalAppLanguage.current.code
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${farm.farmId} • ${farm.crop}",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${farm.block}, ${farm.district}, ${farm.state}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
                farm.distanceKm?.let { dist ->
                    Text(
                        text = "$dist ${agroTr(lang, "km from your GPS", "किमी आपके GPS से", "ਕਿਮੀ ਤੁਹਾਡੇ GPS ਤੋਂ")}",
                        style = AgroMonoMetricStyle,
                        color = colors.oliveDeep,
                    )
                }
            }
            AgroStatusBadge(
                text = "${farm.riskScore}/100 ${farm.riskLevel}",
                level = farm.riskLevel,
            )
        }

        AgroProvenanceTag(text = farm.surveyStatus)

        AgroCard(modifier = Modifier.fillMaxWidth(), warmBackground = true) {
            Text(
                text = "NPK: ${farm.soilN}-${farm.soilP}-${farm.soilK} kg/ha • pH ${farm.soilPh} • ${agroTr(lang, "Moisture", "नमी", "ਨਮੀ")} ${farm.liveMoisturePct}%",
                style = AgroMonoMetricStyle,
                color = colors.textPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${agroTr(lang, "Canopy", "कैनोपी", "ਕੈਨੋਪੀ")}: ${farm.liveTempC}°C • ${farm.liveHumidityPct}% RH • ${farm.visualDiagnosis}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            if (farm.sporulationRisk.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${agroTr(lang, "Sporulation", "बीजाणु जोखिम", "ਉੱਲੀ ਜੋਖ਼ਮ")}: ${farm.sporulationRisk}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.earthDark,
                )
            }
        }

        Text(
            text = farm.recommendedAction,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
        )

        if (farm.missingMetrics.isNotEmpty()) {
            farm.missingMetrics.forEach { m ->
                Text(
                    text = "Missing: $m",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Preview(name = "Parcel Bottom Sheet Light")
@Composable
private fun ParcelSheetPreview() {
    AgroTheme(darkTheme = false) {
        SelectedFarmInspectorSheetContent(
            farm = GeoFarmPoint(
                farmId = "FRM-104",
                state = "West Bengal",
                district = "Bardhaman",
                block = "Memari I",
                crop = "Wheat",
                soilN = 112.0,
                soilP = 54.0,
                soilK = 42.0,
                soilPh = 6.7,
                liveMoisturePct = 58.0,
                liveTempC = 24.5,
                liveHumidityPct = 79.0,
                visualDiagnosis = "Leaf Rust Watch",
                riskScore = 54,
                riskLevel = "Moderate",
                surveyStatus = "Surveyed Cadastral Boundary",
                sporulationRisk = "SGI 6.4/10 (Moderate dew window)",
                recommendedAction = "Inspect windward plot perimeter at dawn; defer Urea until RH < 70%.",
            ),
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
    }
}
