package com.androidcode.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.androidcode.app.Brain
import com.androidcode.app.control.Control
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun Toggle(title: String, sub: String?, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled) { onChange(!value) }.padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(value, onChange, enabled = enabled)
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LookSettings(brain: Brain) {
    val p = brain.prefs
    var customColor by remember { mutableStateOf(false) }
    ActivityModeSettings(brain)
    Text("Tema", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        val modes = listOf("system" to "Sistema", "light" to "Claro", "dark" to "Oscuro")
        modes.forEachIndexed { i, (v, label) ->
            SegmentedButton(
                selected = p.theme == v,
                onClick = { brain.update { it.copy(theme = v) } },
                shape = SegmentedButtonDefaults.itemShape(i, modes.size),
            ) { Text(label) }
        }
    }
    Toggle("Material You del fondo de pantalla", if (Build.VERSION.SDK_INT >= 31) "Los colores siguen el fondo de pantalla y el tema del sistema"
        else "Requiere Android 12", p.dynamic && Build.VERSION.SDK_INT >= 31, Build.VERSION.SDK_INT >= 31) { v -> brain.update { it.copy(dynamic = v) } }
    if (!p.dynamic || Build.VERSION.SDK_INT < 31) {
        Text("Color", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((seed, name) in seeds) {
                val on = p.seed == seed
                val scheme = remember(seed, p.style, p.highContrast) {
                    runCatching { schemeOf(seed, p.style, false, if (p.highContrast) 1f else 0f) }.getOrNull()
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = if (on) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.size(56.dp).clip(CircleShape).clickable { brain.update { it.copy(seed = seed, dynamic = false) } }) {
                    Box(contentAlignment = Alignment.Center) {
                        if (scheme != null) Column(Modifier.size(42.dp).clip(CircleShape)) {
                            Surface(color = scheme.primary, modifier = Modifier.fillMaxWidth().weight(1f)) {}
                            Row(Modifier.fillMaxWidth().weight(1f)) {
                                Surface(color = scheme.secondaryContainer, modifier = Modifier.fillMaxSize().weight(1f)) {}
                                Surface(color = scheme.tertiaryContainer, modifier = Modifier.fillMaxSize().weight(1f)) {}
                            }
                        }
                        if (on) Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Outlined.Check, name, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(3.dp))
                        }
                    }
                }
            }
        }
        Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
            FilterChip(p.seed !in seeds.map { it.first }, { customColor = true }, label = { Text("Color personalizado…") })
        }
        Spacer(Modifier.height(8.dp))
        Text("Estilo", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((v, label) in styles) FilterChip(p.style == v, { brain.update { it.copy(style = v, dynamic = false) } }, label = { Text(label) })
        }
        Toggle("Alto contraste", "Colores más marcados para leer mejor con luz intensa", p.highContrast) { v ->
            brain.update { it.copy(highContrast = v) }
        }
    }
    Toggle("Negro puro", "Fondo negro en modo oscuro, para pantallas OLED", p.amoled) { v -> brain.update { it.copy(amoled = v) } }
    Text("Texto", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
    Text("Tamaño de texto: ${(p.fontScale * 100).toInt()}%", modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
    Slider(p.fontScale, { v -> brain.update { it.copy(fontScale = v) } }, valueRange = 0.85f..1.3f, modifier = Modifier.padding(horizontal = 20.dp))
    if (p.fontScale != 1f) {
        TextButton({ brain.update { it.copy(fontScale = 1f) } }, modifier = Modifier.padding(horizontal = 12.dp)) { Text("Restablecer tamaño") }
    }
    Text("Fuente", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((v, label) in appFonts) {
            FilterChip(p.fontFamily == v, { brain.update { it.copy(fontFamily = v, fontChosen = true) } }, label = { Text(label) })
        }
    }
    if (customColor) {
        ColorPickDialog(p.seed, onDismiss = { customColor = false }) { color ->
            brain.update { it.copy(seed = color, dynamic = false) }
            customColor = false
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ActivityModeSettings(brain: Brain) {
    val p = brain.prefs
    val modes = listOf(
        Triple("full", "Completo", "Muestra el razonamiento, los archivos editados y los comandos tal como ocurren."),
        Triple("summary", "Resumen", "Una sola línea con lo que hizo; tócala para expandir el razonamiento, los archivos y los comandos."),
        Triple("answers", "Solo respuestas", "Oculta por completo el razonamiento, los archivos editados y los comandos."),
    )
    Text("Actividad del chat", style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
    Text("Cuánto detalle se ve del razonamiento, los archivos editados y los comandos que corre el modelo.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((value, label, _) in modes) FilterChip(
            selected = p.activityMode == value,
            onClick = { brain.update { it.copy(activityMode = value) } },
            label = { Text(label) },
        )
    }
    val current = modes.firstOrNull { it.first == p.activityMode } ?: modes[1]
    Text(current.third, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp))
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ColorPickDialog(initial: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val hsv = remember(initial) { FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) } }
    var hue by remember { mutableStateOf(hsv[0]) }
    var sat by remember { mutableStateOf(hsv[1]) }
    var value by remember { mutableStateOf(hsv[2].coerceAtLeast(0.15f)) }
    val picked = remember(hue, sat, value) {
        android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Color personalizado") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = Color(picked), modifier = Modifier.size(44.dp)) {}
                    Text("#%06X".format(picked and 0xFFFFFF), fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(start = 12.dp))
                }
                Text("Tono: ${hue.toInt()}°", modifier = Modifier.padding(top = 12.dp))
                Slider(hue, { hue = it }, valueRange = 0f..360f)
                Text("Saturación: ${(sat * 100).toInt()}%")
                Slider(sat, { sat = it }, valueRange = 0f..1f)
                Text("Brillo: ${(value * 100).toInt()}%")
                Slider(value, { value = it }, valueRange = 0.15f..1f)
            }
        },
        confirmButton = { TextButton({ onPick(picked) }) { Text("Aplicar") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun WallpaperSettings(brain: Brain) {
    val scope = rememberCoroutineScope()
    val p = brain.prefs
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { runCatching { brain.setWallpaper(uri) }.onFailure { brain.notice = it.message } }
    }
    val has = p.wallpaper && brain.wallpaperFile.exists()

    Text("Imagen de fondo", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
    Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
            Text(if (has) "Cambiar imagen" else "Elegir una imagen")
        }
        if (has) TextButton({ brain.removeWallpaper() }) { Text("Quitar") }
    }
    if (has) {
        Text("Ajuste", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp)) {
            val fits = listOf("crop" to "Recortar", "fit" to "Encajar")
            fits.forEachIndexed { i, (v, label) ->
                SegmentedButton(
                    selected = p.wallFit == v,
                    onClick = { brain.update { it.copy(wallFit = v) } },
                    shape = SegmentedButtonDefaults.itemShape(i, fits.size),
                ) { Text(label) }
            }
        }
        Text("Zoom: ${(p.wallZoom * 100).toInt()}%", modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
        Slider(p.wallZoom, { v -> brain.update { it.copy(wallZoom = v) } }, valueRange = 1f..2.5f, modifier = Modifier.padding(horizontal = 20.dp))
        Text("Desenfoque: ${p.wallBlur.toInt()}", modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
        Slider(p.wallBlur, { v -> brain.update { it.copy(wallBlur = v) } }, valueRange = 0f..40f, modifier = Modifier.padding(horizontal = 20.dp))
        if (Build.VERSION.SDK_INT < 31) Text("El desenfoque requiere Android 12", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 24.dp))
        val pct = (p.wallLight * 100).toInt()
        Text("Brillo: ${if (pct > 0) "+$pct" else "$pct"}%", modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
        Slider(p.wallLight, { v -> brain.update { it.copy(wallLight = v) } }, valueRange = -0.85f..0.6f, modifier = Modifier.padding(horizontal = 20.dp))
        Text("Saturación: ${(p.wallSaturation * 100).toInt()}%", modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
        Slider(p.wallSaturation, { v -> brain.update { it.copy(wallSaturation = v) } }, valueRange = 0f..1.6f, modifier = Modifier.padding(horizontal = 20.dp))
    }

    if (has || p.wallPreset > 0) {
        Text("Tinte de color", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((tint, name) in wallTints) {
                FilterChip(p.wallTint == tint, {
                    brain.update { it.copy(wallTint = tint, wallTintAlpha = if (tint != 0 && it.wallTintAlpha < 0.08f) 0.25f else it.wallTintAlpha) }
                }, label = { Text(name) })
            }
        }
        if (p.wallTint != 0) {
            Text("Intensidad del tinte: ${(p.wallTintAlpha * 100).toInt()}%", modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
            Slider(p.wallTintAlpha, { v -> brain.update { it.copy(wallTintAlpha = v) } }, valueRange = 0.05f..0.85f, modifier = Modifier.padding(horizontal = 20.dp))
        }
    }

    Text("Degradado", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
    Text("Se usa cuando no hay imagen de fondo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(p.wallPreset == 0, { brain.update { it.copy(wallPreset = 0) } }, label = { Text("Ninguno") })
        for ((i, preset) in wallpaperPresets.withIndex()) {
            FilterChip(p.wallPreset == i + 1, { brain.update { it.copy(wallPreset = i + 1) } }, label = { Text(preset.name) })
        }
    }
    if (has) Text("Hay una imagen activa; quítala para ver el degradado.", style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp))
    if (has || p.wallPreset > 0) {
        Toggle("Degradado de legibilidad", "Fundido arriba y abajo para que se lean mejor los controles.", p.wallVignette) { v ->
            brain.update { it.copy(wallVignette = v) }
        }
        Toggle("Paneles translúcidos", "Burbujas, tarjetas y barra de entrada dejan ver el fondo.", p.wallGlass) { v ->
            brain.update { it.copy(wallGlass = v) }
        }
    }
}

@Composable
fun ControlSettings(brain: Brain) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(Control.running) }
    val owner = LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) running = Control.running }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    LaunchedEffect(Unit) { while (true) { delay(1500); running = Control.running } }
    val on = brain.prefs.deviceControl
    Toggle("Controlar mi dispositivo",
        "Permite que la IA vea la pantalla, haga capturas, toque, deslice, escriba y abra apps mediante la accesibilidad de Android. Puedes desactivarlo en cualquier momento.",
        on && running) { v ->
        if (v) {
            brain.setDeviceControl(true)
            if (!Control.running) scope.launch {
                val viaRoot = brain.rootGranted == true && Control.enableWithRoot(context)
                if (!viaRoot) Control.openSettings(context)
            }
        } else {
            brain.setDeviceControl(false)
            scope.launch { Control.disable(context) }
        }
    }
    Text(when {
        on && running -> "Activado. El modelo dispone de screen_read, screen_shot, screen_tap, screen_swipe, screen_type, screen_press, open_app y list_apps."
        on -> "Esperando a Android: en Accesibilidad, abre Apps instaladas, elige \"AndroidCode: Controlar mi dispositivo\" y actívalo. Si aparece en gris, abre Información de la app de AndroidCode, toca el menú ⋮ y elige primero \"Permitir ajustes restringidos\"."
        else -> "Desactivado. La IA no puede ver ni tocar la pantalla."
    }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
    if (on && !running) Row(Modifier.padding(horizontal = 12.dp)) {
        TextButton({ Control.openSettings(context) }) { Text("Abrir Accesibilidad") }
        TextButton({
            runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }
        }) { Text("Información de la app") }
    }
}

private val promptFiles = listOf(
    "androidcode.md" to "Acerca de la app y del teléfono",
    "privileged.md" to "Permisos de root y ADB",
    "tools.md" to "Herramientas de AndroidCode",
    "device-control.md" to "Controlar mi dispositivo",
    "android.md" to "Terminal sin root",
    "root-shell.md" to "Terminal como root",
)

@Composable
fun PromptsScreen(brain: Brain, back: () -> Unit) {
    var name by remember { mutableStateOf(promptFiles.first().first) }
    var text by remember(name) { mutableStateOf(brain.promptText(name)) }
    var edited by remember(name) { mutableStateOf(brain.promptEdited(name)) }
    var saved by remember { mutableStateOf(false) }
    Page("Instrucciones de IA", back) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()) {
            Text("Estos archivos Markdown se unen a las instrucciones de sistema que recibe el modelo en cada chat. Los cambios se aplican al siguiente mensaje.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((f, label) in promptFiles) FilterChip(f == name, { name = f; saved = false }, label = { Text(label) })
            }
            Text(name + if (edited) " · editado" else " · predeterminado", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 24.dp))
            OutlinedTextField(text, { text = it; saved = false }, minLines = 12,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp))
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ brain.savePromptText(name, text); edited = true; saved = true }) { Text("Guardar") }
                TextButton({ brain.resetPromptText(name); text = brain.defaultPrompt(name); edited = false; saved = true }, enabled = edited) {
                    Text("Restablecer")
                }
                if (saved) Text("Guardado", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}
