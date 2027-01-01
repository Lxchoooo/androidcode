package com.androidcode.app.ui

import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.androidcode.app.Brain
import com.androidcode.app.BuildConfig
import com.androidcode.app.net.Infinite
import com.androidcode.app.control.Control
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class Entry(val screen: String, val title: String, val sub: String, val icon: ImageVector)

@Composable
private fun Group(title: String, entries: List<Entry>, brain: Brain) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 28.dp, top = 18.dp, bottom = 8.dp))
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column {
            entries.forEachIndexed { i, e ->
                Row(Modifier.fillMaxWidth().clickable { brain.screens.add(e.screen) }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(42.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(e.icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer) }
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(e.title, style = MaterialTheme.typography.titleMedium)
                        Text(e.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
                }
                if (i < entries.lastIndex) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 72.dp, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
fun SettingsScreen(brain: Brain, back: () -> Unit) {
    val p = brain.prefs
    Page("Ajustes", back) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Group("Chat", listOf(
                Entry("providers", "Modelos y proveedores", "OpenCode Zen, Go, claves de API, inicio de sesión", Icons.Outlined.Hub),
                Entry("settings:look", "Apariencia", if (p.dynamic) "Material You, texto y actividad del chat" else "Color, texto y actividad del chat", Icons.Outlined.Palette),
                Entry("settings:background", "Fondo del chat", when { p.wallpaper -> "Imagen, desenfoque ${p.wallBlur.toInt()}"; p.wallPreset > 0 -> "Degradado ${wallpaperPresets.getOrNull(p.wallPreset - 1)?.name ?: ""}"; else -> "Ninguno" }, Icons.Outlined.Description),
                Entry("settings:voice", "Dictado por voz", brain.voiceSummary(), Icons.Outlined.Mic),
                Entry("settings:files", "Carpeta de trabajo", brain.folderLabel(brain.folder().absolutePath), Icons.Outlined.Folder),
            ), brain)
            Group("Red", listOf(
                Entry("network", "Cambiador de IP", "${Infinite.label(brain.infinite.mode)} · rotación automática ${if (p.autoRotate) "activada" else "desactivada"}", Icons.Outlined.Public),
                Entry("limits", "Límites de uso", "Plan de Claude y cupo de OpenCode Go", Icons.Outlined.DataUsage),
            ), brain)
            Group("Teléfono", listOf(
                Entry("settings:control", "Controlar mi dispositivo", if (p.deviceControl && Control.running) "Activado" else "Desactivado", Icons.Outlined.AccessibilityNew),
                Entry("android", "Termux, root y ADB",
                    "Termux ${if (brain.termux.installed) "instalado" else "ausente"} · root ${if (brain.rootGranted == true) "concedido" else "desactivado"} · ADB ${if (brain.adb.connected) "conectado" else "desactivado"}", Icons.Outlined.Terminal),
            ), brain)
            Group("AI", listOf(
                Entry("autojb", "Auto JB y preajustes", "Instrucciones extra para cada chat", Icons.Outlined.Psychology),
                Entry("settings:rules", "Reglas (AGENTS.md)", "Lo que el modelo tiene presente siempre", Icons.Outlined.Rule),
                Entry("prompts", "Instrucciones del sistema", "Los archivos .md de la app que lee el modelo", Icons.Outlined.Description),
                Entry("tools", "Habilidades y MCP", "Agregar habilidades y servidores MCP", Icons.Outlined.Extension),
            ), brain)
            Group("App", listOf(
                Entry("engine", "Motor de opencode", "Versión ${brain.engineVersion ?: "ninguna"}, o un servidor externo", Icons.Outlined.Memory),
                Entry("settings:storage", "Almacenamiento y caché", "Mira qué ocupa espacio y líbralo", Icons.Outlined.Storage),
                Entry("settings:data", "Datos", "opencode.json, reiniciar, borrar chats", Icons.Outlined.Storage),
                Entry("settings:about", "Acerca de", "AndroidCode ${BuildConfig.VERSION_NAME} · hecho por Ahmed", Icons.Outlined.Info),
            ), brain)
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun SettingsPage(brain: Brain, page: String, back: () -> Unit) {
    val title = when (page) {
        "look" -> "Apariencia"
        "background" -> "Fondo del chat"
        "files" -> "Carpeta de trabajo"
        "control" -> "Controlar mi dispositivo"
        "rules" -> "Reglas (AGENTS.md)"
        "data" -> "Datos"
        "storage" -> "Almacenamiento y caché"
        "voice" -> "Dictado por voz"
        else -> "Acerca de"
    }
    Page(title, back) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding().padding(top = 8.dp)) {
            when (page) {
                "look" -> LookSettings(brain)
                "background" -> {
                    Hint("Una imagen detrás de tus chats. El desenfoque y el brillo mantienen legible el texto.")
                    WallpaperSettings(brain)
                }
                "files" -> FilesPage(brain)
                "control" -> ControlSettings(brain)
                "rules" -> RulesPage(brain)
                "data" -> DataPage(brain)
                "storage" -> StoragePage(brain)
                "voice" -> VoicePage(brain)
                else -> AboutPage(brain)
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
}

@Composable
private fun FilesPage(brain: Brain) {
    var folders by remember { mutableStateOf(false) }
    Hint("Los chats nuevos trabajan en esta carpeta: el modelo lee, crea y modifica archivos allí y ejecuta comandos en ella.")
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(20.dp)).clickable { folders = true }) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Folder, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(brain.folderLabel(brain.folder().absolutePath), style = MaterialTheme.typography.titleMedium)
                Text(brain.folder().absolutePath, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Cambiar", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
    }
    if (folders) FolderDialog(brain) { folders = false }
}

@Composable
private fun RulesPage(brain: Brain) {
    var rules by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { rules = withContext(Dispatchers.IO) { brain.rulesFile.takeIf { it.exists() }?.readText().orEmpty() } }
    Hint("El AGENTS.md global de opencode: lo que el modelo tiene presente en cada chat, con cualquier modelo.")
    rules?.let { r ->
        OutlinedTextField(r, { rules = it; saved = false }, minLines = 8, maxLines = 24,
            placeholder = { Text("Por ejemplo: responde brevemente") },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton({ scope.launch { runCatching { brain.saveRules(r); saved = true } } }) { Text("Guardar") }
            if (saved) Text("Guardado", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun DataPage(brain: Brain) {
    var wipe by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val power = remember { context.getSystemService(PowerManager::class.java) }
    fun batteryExempt(): Boolean = runCatching { power?.isIgnoringBatteryOptimizations(context.packageName) == true }.getOrDefault(false)
    var exempt by remember { mutableStateOf(batteryExempt()) }
    val batterySettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        exempt = batteryExempt()
    }
    val saveDiagnostics = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) scope.launch {
            runCatching { brain.exportDiagnostics(uri) }
                .onSuccess { brain.notice = "Diagnóstico exportado" }
                .onFailure { brain.notice = it.message ?: "No se pudo exportar el diagnóstico" }
        }
    }
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton({ brain.screens.add("config") }, Modifier.fillMaxWidth()) { Text("Editar opencode.json") }
        OutlinedButton({ brain.restart() }, Modifier.fillMaxWidth()) { Text("Reiniciar opencode") }
        if (!exempt) {
            OutlinedButton({
                val direct = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}"))
                val fallback = Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                runCatching { batterySettings.launch(direct) }.onFailure { runCatching { batterySettings.launch(fallback) } }
            }, Modifier.fillMaxWidth()) { Text("Permitir en segundo plano") }
            Text("Quita la optimización de batería para que Android no corte los chats cuando apagas la pantalla.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton({ saveDiagnostics.launch("diagnostico-androidcode.txt") }, Modifier.fillMaxWidth()) { Text("Exportar diagnóstico") }
        Text("Incluye estado de la app, la red y las últimas líneas del motor, con claves y contraseñas ocultas.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton({ wipe = true }, Modifier.fillMaxWidth(), enabled = brain.sessions.isNotEmpty()) { Text("Borrar todos los chats") }
    }
    if (wipe) AlertDialog(
        onDismissRequest = { wipe = false },
        title = { Text("¿Borrar todos los chats?") },
        text = { Text("No se pueden recuperar.") },
        confirmButton = { TextButton({ brain.sessions.toList().forEach { brain.delete(it) }; wipe = false }) { Text("Eliminar") } },
        dismissButton = { TextButton({ wipe = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun AboutPage(brain: Brain) {
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Logo(88)
        Text("AndroidCode", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp))
        Text("Versión ${BuildConfig.VERSION_NAME}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("El verdadero agente opencode en tu teléfono, gratis y de código abierto.", textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp))
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50), modifier = Modifier.padding(top = 14.dp)) {
            Text("Hecho por Ahmed :3", color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
    }
    AboutGroup("Fork", listOf(
        Link(Icons.Outlined.Code, "Lxchoooo", "Fork de AndroidCode · mejoras, interfaz y ajustes propios", "https://github.com/Lxchoooo/androidcode"),
    )) { uri.openUri(it) }
    AboutGroup("Contacto", listOf(
        Link(null, "TikTok", "@a.0.ae", "https://www.tiktok.com/@a.0.ae", com.androidcode.app.R.drawable.ic_brand_tiktok),
    )) { uri.openUri(it) }
    AboutGroup("Créditos", listOf(
        Link(Icons.Outlined.PhoneAndroid, "MargyCode", "Narezany · el cliente Android del que nació esta app", "https://git.narez.xyz/narezany/MargyCode"),
        Link(Icons.Outlined.Public, "OpenCode Infinite", "Cambiador de IP, rotación automática y Auto JB", "https://gitlab.com/jekooo/opencode-infinite"),
        Link(Icons.Outlined.Terminal, "opencode", "El motor de agente de IA · ${brain.engineVersion ?: ""}", "https://opencode.ai"),
    )) { uri.openUri(it) }
    Text("Licencia MIT. Las claves y los chats se quedan en tu teléfono.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
}

private class Link(val icon: ImageVector?, val title: String, val sub: String, val url: String, val brand: Int = 0)

@Composable
private fun AboutGroup(title: String, links: List<Link>, open: (String) -> Unit) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 28.dp, top = 14.dp, bottom = 8.dp))
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column {
            links.forEachIndexed { i, l ->
                Row(Modifier.fillMaxWidth().clickable { open(l.url) }.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            if (l.brand != 0) Icon(androidx.compose.ui.res.painterResource(l.brand), null, Modifier.size(22.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            else if (l.icon != null) Icon(l.icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(l.title, style = MaterialTheme.typography.titleSmall)
                        Text(l.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
                }
                if (i < links.lastIndex) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 70.dp, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun StoragePage(brain: Brain) {
    val scope = rememberCoroutineScope()
    val v = brain.storageVersion
    var items by remember { mutableStateOf<List<com.androidcode.app.data.StorageItem>?>(null) }
    var total by remember { mutableStateOf(0L) }
    var busy by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<com.androidcode.app.data.StorageItem?>(null) }
    LaunchedEffect(v) {
        items = brain.storage()
        total = brain.storageTotal()
    }
    fun clear(key: String) {
        busy = key
        scope.launch {
            runCatching { brain.clearStorage(key) }.onFailure { brain.notice = it.message }
            busy = null
        }
    }
    val list = items
    val freeable = list?.filter { it.clearable && it.key in setOf("screens", "attachments", "temp") }?.sumOf { it.bytes } ?: 0L
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.padding(20.dp)) {
            Text("AndroidCode usa", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(if (list == null) "…" else com.androidcode.app.data.Storage.label(total), style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("Caché: ${com.androidcode.app.data.Storage.label(freeable)}. Android puede borrarla por su cuenta cuando falte espacio, y las capturas de más de 14 días se eliminan automáticamente.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(top = 4.dp))
            androidx.compose.material3.FilledTonalButton({ clear("cache") }, enabled = busy == null && freeable > 0,
                modifier = Modifier.padding(top = 12.dp)) { Text(if (busy == "cache") "Limpiando…" else "Limpiar caché") }
        }
    }
    if (list == null) {
        androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp))
        return
    }
    val max = (list.maxOfOrNull { it.bytes } ?: 1L).coerceAtLeast(1L)
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(Modifier.padding(vertical = 6.dp)) {
            list.forEachIndexed { i, item ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(item.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(com.androidcode.app.data.Storage.label(item.bytes), style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 8.dp))
                    }
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { (item.bytes.toFloat() / max).coerceIn(0.01f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        drawStopIndicator = {},
                    )
                    if (item.clearable && item.bytes > 0) TextButton(
                        { if (item.warning != null) confirm = item else clear(item.key) }, enabled = busy == null,
                        modifier = Modifier.padding(top = 2.dp),
                    ) { Text(if (busy == item.key) "Eliminando…" else "Eliminar") }
                }
                if (i < list.lastIndex) androidx.compose.material3.HorizontalDivider(Modifier.padding(horizontal = 18.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
    confirm?.let { item ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("¿Eliminar ${item.title.lowercase()}?") },
            text = { Text("Se liberarán ${com.androidcode.app.data.Storage.label(item.bytes)}. ${item.warning}") },
            confirmButton = { TextButton({ confirm = null; clear(item.key) }) { Text("Eliminar") } },
            dismissButton = { TextButton({ confirm = null }) { Text("Cancelar") } },
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun VoicePage(brain: Brain) {
    val p = brain.prefs
    val uri = LocalUriHandler.current
    Text("Modo de voz", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        val modes = listOf("standard" to "Estándar", "rambler" to "Rambler")
        modes.forEachIndexed { i, (v, label) ->
            SegmentedButton(selected = p.voiceMode == v, onClick = { brain.update { it.copy(voiceMode = v) } },
                shape = SegmentedButtonDefaults.itemShape(i, modes.size)) { Text(label) }
        }
    }
    if (p.voiceMode == "standard") {
        Hint("Las palabras aparecen mientras hablas, en un idioma a la vez. Toca el micrófono para empezar y detenerte. Mantenlo pulsado y desliza hasta un idioma para hablar en él.")
        Text("Idiomas (${p.voiceLangs.size} de 5)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Column(Modifier.padding(vertical = 4.dp)) {
                p.voiceLangs.forEachIndexed { i, tag ->
                    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(VoiceLanguages.short(tag), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.size(width = 36.dp, height = 20.dp))
                        Column(Modifier.weight(1f)) {
                            Text(VoiceLanguages.name(tag))
                            if (i == 0) Text("Idioma principal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (i > 0) TextButton({ brain.update { it.copy(voiceLangs = listOf(tag) + (it.voiceLangs - tag)) } }) { Text("Hacer principal") }
                        if (p.voiceLangs.size > 1) androidx.compose.material3.IconButton({
                            brain.update { it.copy(voiceLangs = it.voiceLangs - tag, voiceLanguage = if (it.voiceLanguage == tag) (it.voiceLangs - tag).first() else it.voiceLanguage) }
                        }) { androidx.compose.material3.Icon(Icons.Outlined.Close, "Quitar") }
                    }
                }
            }
        }
        var adding by remember { mutableStateOf(false) }
        Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
            TextButton({ adding = true }, enabled = p.voiceLangs.size < 5) { Text(if (p.voiceLangs.size < 5) "Agregar idioma" else "El límite es de 5 idiomas") }
            androidx.compose.material3.DropdownMenu(adding, { adding = false }, modifier = Modifier.heightIn(max = 420.dp)) {
                for (tag in VoiceLanguages.all.filter { it !in p.voiceLangs }) androidx.compose.material3.DropdownMenuItem(
                    text = { Text(VoiceLanguages.name(tag)) },
                    onClick = { adding = false; brain.update { it.copy(voiceLangs = (it.voiceLangs + tag).take(5)) } },
                )
            }
        }
        Hint("Cada idioma funciona mejor cuando está descargado para usarlo sin conexión en el teléfono. AndroidCode pide a Android que lo descargue la primera vez que lo usas.")
    } else {
        Hint("Rambler graba todo lo que dices. Cuando vuelves a tocar el micrófono, la grabación va a la IA y regresa como texto limpio en cualquier idioma, incluso varios mezclados, con las muletillas eliminadas. El texto aparece al final, no palabra por palabra.")
        Text("Servicio", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            val list = listOf("gemini" to "Google (Gemini)", "groq" to "Groq (Whisper)")
            list.forEachIndexed { i, (v, label) ->
                SegmentedButton(selected = p.ramblerProvider == v, onClick = { brain.update { it.copy(ramblerProvider = v) } },
                    shape = SegmentedButtonDefaults.itemShape(i, list.size)) { Text(label) }
            }
        }
        val google = p.ramblerProvider != "groq"
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Consigue tu clave de API gratuita", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val steps = if (google) listOf(
                    "Toca el botón de abajo. Se abrirá Google AI Studio.",
                    "Inicia sesión con tu cuenta de Google.",
                    "Toca «Crear clave de API». Si te pide un proyecto, elige uno o deja que cree uno.",
                    "Copia la clave. Empieza por AIza.",
                    "Vuelve aquí, pégala en el cuadro de abajo y toca Guardar.",
                ) else listOf(
                    "Toca el botón de abajo. Se abrirá la consola de Groq.",
                    "Inicia sesión o crea una cuenta gratuita.",
                    "Toca «Crear clave de API», ponle cualquier nombre y toca Enviar.",
                    "Copia la clave de inmediato. Empieza por gsk_ y solo se muestra una vez.",
                    "Vuelve aquí, pégala en el cuadro de abajo y toca Guardar.",
                )
                steps.forEachIndexed { i, step ->
                    Row {
                        Text("${i + 1}.", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(width = 22.dp, height = 20.dp))
                        Text(step, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                androidx.compose.material3.FilledTonalButton({
                    uri.openUri(if (google) "https://aistudio.google.com/app/apikey" else "https://console.groq.com/keys")
                }, modifier = Modifier.padding(top = 4.dp)) { Text(if (google) "Abrir Google AI Studio" else "Abrir consola de Groq") }
                Text("La clave es gratuita. Cada servicio tiene un límite diario muy superior a lo que necesita el dictado por voz.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        var key by remember(google) { mutableStateOf(if (google) p.geminiKey else p.groqKey) }
        var show by remember { mutableStateOf(false) }
        var saved by remember(google) { mutableStateOf(false) }
        OutlinedTextField(key, { key = it.trim(); saved = false }, singleLine = true,
            label = { Text(if (google) "Clave de API de Google AI Studio" else "Clave de API de Groq") },
            placeholder = { Text(if (google) "AIza…" else "gsk_…") },
            visualTransformation = if (show) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
            trailingIcon = { TextButton({ show = !show }) { Text(if (show) "Ocultar" else "Mostrar") } },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton({
                brain.update { if (google) it.copy(geminiKey = key) else it.copy(groqKey = key) }
                saved = true
            }, enabled = key.isNotBlank()) { Text("Guardar") }
            TextButton({
                key = ""
                brain.update { if (google) it.copy(geminiKey = "") else it.copy(groqKey = "") }
                saved = true
            }) { Text("Quitar") }
            if (saved) Text("Guardada en este teléfono", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
        }
        Hint("La clave solo se guarda en los archivos privados de AndroidCode en este teléfono y solo se envía a ${if (google) "Google" else "Groq"} junto con tus grabaciones.")
        var model by remember(google) { mutableStateOf(if (google) p.geminiModel else p.groqModel) }
        OutlinedTextField(model, { model = it.trim() }, singleLine = true, label = { Text("Modelo (opcional)") },
            placeholder = { Text(if (google) Voice.DEFAULT_GEMINI else Voice.DEFAULT_GROQ) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
        TextButton({ brain.update { if (google) it.copy(geminiModel = model) else it.copy(groqModel = model) } }, Modifier.padding(start = 12.dp)) { Text("Guardar modelo") }
    }
}
