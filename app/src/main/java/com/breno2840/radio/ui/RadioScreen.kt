package com.breno2840.radio.ui

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.breno2840.radio.RadioStation
import com.breno2840.radio.RadioViewModel

@Composable
fun RadioScreen(viewModel: RadioViewModel) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val state by viewModel.uiState.collectAsState()
    var showSettings by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }

    BackHandler(enabled = showSettings || showAbout || showLicenses) {
        when {
            showLicenses -> showLicenses = false
            showAbout -> showAbout = false
            showSettings -> showSettings = false
        }
    }

    if (showLicenses) {
        LicensesScreen(onBack = { showLicenses = false })
    } else if (showAbout) {
        AboutScreen(onBack = { showAbout = false }, onLicenses = { showLicenses = true })
    } else if (showSettings) {
        SettingsScreen(
            selectedTheme = state.theme,
            accessibilityMode = state.accessibilityMode,
            batteryOptimizationIgnored = state.batteryOptimizationIgnored,
            onThemeSelected = viewModel::setTheme,
            onAccessibilityModeSelected = viewModel::setAccessibilityMode,
            onAbout = { showAbout = true },
            onBack = { showSettings = false },
        )
    } else {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Rádios", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text(if (state.stations.isEmpty()) "Sua programação favorita" else "${state.stations.size} estações disponíveis", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = viewModel::refresh) { Icon(Icons.Rounded.Refresh, "Atualizar rádios") }
                IconButton(onClick = { showSettings = true }) { Icon(Icons.Rounded.Settings, "Configurações") }
            }
            if (state.error != null && state.stations.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.error ?: "")
                    TextButton(onClick = viewModel::refresh) { Text("Tentar novamente") }
                }
            } else if (state.isLoading && state.stations.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                if (state.accessibilityMode) {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        items(state.stations, key = { it.id }) { station ->
                            AccessibleStationCard(station, state.currentStationId == station.id && state.isPlaying,
                                if (state.currentStationId == station.id) state.connectionStatus else null) { viewModel.toggle(station) }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = if (isLandscape) GridCells.Adaptive(minSize = 210.dp) else GridCells.Fixed(2),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(state.stations, key = { it.id }) { station ->
                            StationCard(station, state.currentStationId == station.id, state.currentStationId == station.id && state.isPlaying,
                                { viewModel.toggle(station) }, isLandscape,
                                if (state.currentStationId == station.id) state.connectionStatus else null, state.connectionAttempt)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StationCard(
    station: RadioStation,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    isLandscape: Boolean,
    connectionStatus: String?,
    connectionAttempt: Int,
) {
    val accent = MaterialTheme.colorScheme.primary
    val cardShape = RoundedCornerShape(24.dp)
    ElevatedCard(
        shape = cardShape,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
            .clip(cardShape)
            .then(if (isCurrent) Modifier.border(2.dp, accent, cardShape) else Modifier)
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(if (isLandscape) 1.55f else 1f).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
            AsyncImage(
                model = station.coverUrl,
                contentDescription = "Capa de ${station.name}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            if (connectionStatus != null) {
                val statusText = when (connectionStatus) {
                    "online" -> "NO AR"
                    "connecting" -> "CONECTANDO $connectionAttempt/3"
                    "station_unavailable" -> "POSSÍVEL FORA DO AR"
                    "no_internet" -> "SEM INTERNET"
                    else -> ""
                }
                if (statusText.isNotEmpty()) {
                    Text(
                        statusText,
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                            .background(Color(0xE6000000), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (isPlaying) {
                Row(
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                        .background(Color(0xD9000000), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(7.dp).background(Color(0xFFFF5252), CircleShape))
                    Text("AO VIVO", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                PlayingIndicator(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
            }
        }
        Column(Modifier.padding(horizontal = if (isLandscape) 10.dp else 13.dp, vertical = if (isLandscape) 8.dp else 12.dp)) {
            Text(station.name, style = if (isLandscape) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(station.description.ifBlank { station.category }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AccessibleStationCard(station: RadioStation, isPlaying: Boolean, connectionStatus: String?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 104.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            AsyncImage(model = station.coverUrl, contentDescription = "Imagem da ${station.name}",
                modifier = Modifier.size(80.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(station.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(station.description.ifBlank { station.category }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when (connectionStatus) {
                    "online" -> Text("NO AR", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    "station_unavailable" -> Text("POSSÍVEL FORA DO AR", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    "no_internet" -> Text("SEM INTERNET", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
                if (isPlaying) Text("TOCANDO AGORA", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Text(if (isPlaying) "Ⅱ" else "▶", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun PlayingIndicator(modifier: Modifier = Modifier) {
    Row(modifier.height(20.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        val durations = listOf(520, 640, 440, 720)
        repeat(durations.size) { index ->
            val transition = rememberInfiniteTransition(label = "bar$index")
            val scale by transition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(durations[index]), RepeatMode.Reverse), label = "scale$index")
            Box(Modifier.size(5.dp, 20.dp).graphicsLayer(scaleY = scale, transformOrigin = TransformOrigin(0.5f, 1f)).background(Color.White, RoundedCornerShape(3.dp)))
        }
    }
}

@Composable
private fun SettingsScreen(
    selectedTheme: String,
    accessibilityMode: Boolean,
    batteryOptimizationIgnored: Boolean,
    onThemeSelected: (String) -> Unit,
    onAccessibilityModeSelected: (Boolean) -> Unit,
    onAbout: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var themeMenuExpanded by remember { mutableStateOf(false) }
    val themes = listOf(
        Triple("dynamic", "Dinâmico", Color(0xFF78909C)),
        Triple("purple", "Roxo Retrô", Color(0xFF9C6ADE)),
        Triple("graphite", "Grafite", Color(0xFF65717D)),
        Triple("ocean", "Oceano", Color(0xFF168CBA)),
        Triple("amber", "Âmbar", Color(0xFFD69A27)),
    )
    val currentTheme = themes.firstOrNull { it.first == selectedTheme } ?: themes.first()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Voltar") }
            Text("Configurações", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Radio, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(9.dp))
                        Text("Reprodução em segundo plano", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "Permita que o Radio continue tocando com a tela desligada.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (batteryOptimizationIgnored) "Otimização desativada" else "Desativar otimização de bateria")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(8.dp).background(
                                if (batteryOptimizationIgnored) Color(0xFF2E9D63) else MaterialTheme.colorScheme.outline,
                                CircleShape,
                            ),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            if (batteryOptimizationIgnored) "Funcionamento em segundo plano permitido"
                            else "O Android ainda pode limitar a reprodução",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().clickable { onAccessibilityModeSelected(!accessibilityMode) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Modo de acessibilidade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Ativa textos maiores, lista de rádios, áreas de toque ampliadas e contraste reforçado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (accessibilityMode) "Ativado" else "Desativado · Interface padrão", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Switch(checked = accessibilityMode, onCheckedChange = onAccessibilityModeSelected)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(9.dp))
                    Text("Aparência", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Escolha as cores de todo o aplicativo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth().clickable { themeMenuExpanded = true },
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(18.dp).background(currentTheme.third, CircleShape))
                            Text(
                                currentTheme.second,
                                modifier = Modifier.weight(1f).padding(start = 11.dp),
                                fontWeight = FontWeight.Medium,
                            )
                            Icon(Icons.Rounded.ArrowDropDown, "Selecionar tema")
                        }
                    }
                    DropdownMenu(
                        expanded = themeMenuExpanded,
                        onDismissRequest = { themeMenuExpanded = false },
                    ) {
                        themes.forEach { theme ->
                            DropdownMenuItem(
                                text = { Text(theme.second) },
                                leadingIcon = { Box(Modifier.size(18.dp).background(theme.third, CircleShape)) },
                                trailingIcon = {
                                    if (selectedTheme == theme.first) {
                                        Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                },
                                onClick = {
                                    onThemeSelected(theme.first)
                                    themeMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onAbout),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Sobre", fontWeight = FontWeight.SemiBold)
                        Text("Informações do aplicativo e licenças", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                }
            }
        }
    }
}


@Composable
private fun AboutScreen(onBack: () -> Unit, onLicenses: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Voltar") }
            Text("Sobre", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Icon(Icons.Rounded.Radio, null, modifier = Modifier.padding(20.dp).size(42.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text("Rádios", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Versão 0.2.0", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Suas estações favoritas em um só lugar, com reprodução em segundo plano.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Desenvolvido por Breno2840", style = MaterialTheme.typography.bodyMedium)
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth().clickable(onClick = onLicenses)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Description, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Licenças de terceiros", fontWeight = FontWeight.SemiBold)
                        Text("Bibliotecas utilizadas neste aplicativo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ArrowDropDown, null)
                }
            }
        }
    }
}

@Composable
private fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val libraries = listOf(
        "Jetpack Compose e Material 3" to "AndroidX / Google",
        "AndroidX Core e Activity" to "Android Open Source Project",
        "Media3 (ExoPlayer e MediaSession)" to "Android Open Source Project",
        "Coil" to "Coil Contributors",
        "Kotlin" to "JetBrains",
    )
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Voltar") }
            Text("Licenças", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("O aplicativo utiliza componentes de código aberto distribuídos sob a licença Apache License 2.0.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            libraries.forEach { (name, author) ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(name, fontWeight = FontWeight.SemiBold)
                        Text(author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Apache License 2.0", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            OutlinedButton(onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.apache.org/licenses/LICENSE-2.0"))
                runCatching { context.startActivity(intent) }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Consultar texto completo da licença")
            }
        }
    }
}
