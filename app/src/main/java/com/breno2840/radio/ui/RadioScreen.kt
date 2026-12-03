package com.breno2840.radio.ui

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.breno2840.radio.RadioStation
import com.breno2840.radio.RadioViewModel

@Composable
fun RadioScreen(viewModel: RadioViewModel) {
    val state by viewModel.uiState.collectAsState()
    var showSettings by remember { mutableStateOf(false) }

    if (showSettings) {
        SettingsScreen(
            selectedTheme = state.theme,
            onThemeSelected = viewModel::setTheme,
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
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.stations, key = { it.id }) { station ->
                        StationCard(
                            station = station,
                            isCurrent = state.currentStationId == station.id,
                            isPlaying = state.currentStationId == station.id && state.isPlaying,
                            onClick = { viewModel.toggle(station) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StationCard(station: RadioStation, isCurrent: Boolean, isPlaying: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    ElevatedCard(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().then(
            if (isCurrent) Modifier.border(2.dp, accent, RoundedCornerShape(24.dp)) else Modifier
        ).clickable(onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
            AsyncImage(
                model = station.coverUrl,
                contentDescription = "Capa de ${station.name}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            if (isPlaying) {
                PlayingIndicator(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
            }
        }
        Column(Modifier.padding(horizontal = 13.dp, vertical = 12.dp)) {
            Text(station.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(station.description.ifBlank { station.category }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
private fun SettingsScreen(selectedTheme: String, onThemeSelected: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val powerManager = remember { context.getSystemService(PowerManager::class.java) }
    val exempt = remember { mutableStateOf(powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Voltar") }
            Text("Configurações", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text("Aparência", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
            Text("Escolha um tema para todo o aplicativo.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))
            val themes = listOf(
                "dynamic" to "Dinâmico",
                "purple" to "Roxo Retrô",
                "graphite" to "Grafite",
                "ocean" to "Oceano",
                "amber" to "Âmbar",
            )
            themes.forEach { (key, label) ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selectedTheme == key) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onThemeSelected(key) },
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selectedTheme == key, onClick = { onThemeSelected(key) })
                        Text(label, modifier = Modifier.padding(start = 8.dp), fontWeight = if (selectedTheme == key) FontWeight.SemiBold else FontWeight.Normal)
                        Spacer(Modifier.weight(1f))
                        if (key == "dynamic") Text("Padrão", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("Reprodução em segundo plano", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("O Android pode limitar aplicativos em segundo plano para economizar bateria. Se a reprodução for interrompida, você pode permitir que o Radio funcione sem essa otimização.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
            OutlinedButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    runCatching { context.startActivity(intent) }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (exempt.value) "Otimização já desativada" else "Permitir funcionamento em segundo plano")
            }
            Text("Status: ${if (exempt.value) "sem otimização de bateria" else "otimização do Android ativa"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
        }
    }
}
