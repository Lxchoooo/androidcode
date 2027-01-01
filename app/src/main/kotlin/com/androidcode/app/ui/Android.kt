package com.androidcode.app.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.androidcode.app.Brain
import com.androidcode.app.data.Profile
import com.androidcode.app.engine.Installer
import com.androidcode.app.net.Infinite
import com.androidcode.app.shell.Termux
import kotlinx.coroutines.launch

@Composable
fun VpnAsk(brain: Brain) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        brain.vpnAnswered(it.resultCode == Activity.RESULT_OK)
    }
    val req = brain.vpnRequest
    LaunchedEffect(req) { if (req != null) runCatching { launcher.launch(req) }.onFailure { brain.vpnAnswered(false) } }
}

@Composable
private fun Chip(text: String, on: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    Surface(
        color = if (on) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) Icon(icon, null, Modifier.size(16.dp).padding(end = 2.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
fun NetworkBar(brain: Brain) {
    val inf = brain.infinite
    var modes by remember { mutableStateOf(false) }
    val showIp = brain.showIp
    val ip = inf.ip
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box2 {
                Chip(Infinite.label(inf.mode), true, Icons.Outlined.Public) { modes = true }
                DropdownMenu(modes, { modes = false }) {
                    for (m in Infinite.modes) DropdownMenuItem(
                        text = {
                            Column {
                                Text(Infinite.label(m), fontWeight = if (m == inf.mode) FontWeight.Bold else FontWeight.Normal)
                                Text(Infinite.describe(m), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        },
                        onClick = { modes = false; brain.setMode(m) },
                    )
                }
            }
            if (inf.working) Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { brain.stopNetwork() },
            ) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onErrorContainer)
                    Text("Trabajando… Detener", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(start = 6.dp))
                }
            } else Chip("Cambiar IP", false, Icons.Outlined.Sync) { brain.changeIp() }
            Chip("Rotación automática", brain.prefs.autoRotate, Icons.Outlined.Autorenew) {
                brain.setAutoRotate(!brain.prefs.autoRotate)
            }
            val v = brain.profilesVersion
            Chip("Auto JB", remember(v) { brain.autoJb.on }, Icons.Outlined.Description) { brain.setAutoJb(!brain.autoJb.on) }
            Chip("Estado", false) { brain.screens.add("network") }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, top = 2.dp)) {
            if (inf.working) CircularProgressIndicator(Modifier.size(10.dp), strokeWidth = 1.5.dp)
            val raw = inf.status + (ip?.takeIf { !inf.status.contains(it) }?.let { " · $it" } ?: "")
            Text(com.androidcode.app.data.Privacy.mask(raw, showIp),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp).weight(1f, fill = false))
            if (com.androidcode.app.data.Privacy.has(raw)) Text(if (showIp) "Ocultar" else "Mostrar",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp).clip(RoundedCornerShape(6.dp)).clickable { brain.showIp = !showIp }
                    .padding(horizontal = 4.dp, vertical = 1.dp))
        }
    }
}


@Composable
private fun Box2(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box { content() }
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
}

@Composable
private fun SwitchRow(title: String, sub: String?, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!value) }.padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(value, onChange)
    }
}

@Composable
private fun ListEditor(title: String, hint: String, values: List<String>, onSave: (List<String>) -> Unit) {
    var text by remember(values) { mutableStateOf(values.joinToString("\n")) }
    Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp))
    OutlinedTextField(text, { text = it }, minLines = 2, maxLines = 8, placeholder = { Text(hint) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
    TextButton({ onSave(text.lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()) }, Modifier.padding(start = 12.dp)) {
        Text("Guardar")
    }
}

@Composable
fun NetworkScreen(brain: Brain, back: () -> Unit) {
    val inf = brain.infinite
    val clipboard = LocalClipboardManager.current
    Page("Red y cambiador de IP", back) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()) {
            Section("Ahora")
            Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Modo: ${Infinite.label(inf.mode)} · ruta: ${Infinite.label(inf.active)}", fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("IP de salida: ${inf.ip?.let { com.androidcode.app.data.Privacy.mask(it, brain.showIp) } ?: "desconocida"}")
                    if (inf.ip != null) Text(if (brain.showIp) "Ocultar" else "Mostrar", color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(6.dp)).clickable { brain.showIp = !brain.showIp }
                            .padding(horizontal = 4.dp, vertical = 2.dp))
                }
                Text(com.androidcode.app.data.Privacy.mask(inf.status, brain.showIp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ brain.changeIp() }, enabled = !inf.working) { Text("Cambiar IP") }
                    OutlinedButton({ brain.setMode(inf.mode) }, enabled = !inf.working) { Text("Reconectar") }
                    if (inf.working) androidx.compose.material3.FilledTonalButton({ brain.stopNetwork() },
                        colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    ) { Text("Detener") }
                }
            }

            Section("Modo")
            for (m in Infinite.modes) Row(Modifier.fillMaxWidth().clickable { brain.setMode(m) }.padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically) {
                RadioButton(inf.mode == m, { brain.setMode(m) })
                Column {
                    Text(Infinite.label(m))
                    Text(Infinite.describe(m), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Section("Límite gratuito")
            SwitchRow("Rotación automática", "Tras alcanzar el límite de un modelo gratuito, prueba nuevas IP en un chat de prueba oculto hasta que una responda y luego reanuda el chat",
                brain.prefs.autoRotate) { v -> brain.update { it.copy(autoRotate = v) } }
            SwitchRow("Compactar si el límite vuelve al instante", "Si reanudar el chat en una IP nueva agota el límite de inmediato, compacta el historial del chat y lo vuelve a intentar. Como máximo una vez cada 5 minutos por chat",
                brain.prefs.autoCompact) { v -> brain.update { it.copy(autoCompact = v) } }
            if (brain.prefs.autoCompact) {
                val minTokens = brain.prefs.compactMinTokens
                Text(if (minTokens <= 1) "Compactar desde: cualquier contexto" else "Compactar desde: ${minTokens / 1000} k tokens",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (n in listOf(1, 25_000, 50_000, 100_000, 200_000)) FilterChip(minTokens == n,
                        { brain.update { it.copy(compactMinTokens = n) } },
                        label = { Text(if (n <= 1) "Cualquiera" else "${n / 1000} k") })
                }
            }
            Text("Intentos: ${brain.prefs.attempts}", modifier = Modifier.padding(horizontal = 24.dp))
            Slider(brain.prefs.attempts.toFloat(), { v -> brain.update { it.copy(attempts = v.toInt()) } }, valueRange = 15f..50f,
                modifier = Modifier.padding(horizontal = 20.dp))

            Section("Rutas")
            ListEditor("Tus proxies HTTP", "host:puerto o usuario:clave@host:puerto, uno por línea", brain.prefs.proxies) { l ->
                brain.update { it.copy(proxies = l) }
            }
            ListEditor("Servidores SOCKS5", "socks5://usuario:clave@host:puerto, uno por línea", brain.prefs.socks) { l ->
                brain.update { it.copy(socks = l) }
            }
            var listUrl by remember { mutableStateOf(brain.prefs.proxyListUrl) }
            OutlinedTextField(listUrl, { listUrl = it.trim() }, singleLine = true, label = { Text("URL de la lista de proxies gratuitos") },
                placeholder = { Text(Infinite.DEFAULT_LIST, maxLines = 1) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp))
            var torHost by remember { mutableStateOf(brain.prefs.torHost) }
            var torPort by remember { mutableStateOf(brain.prefs.torPort.toString()) }
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(torHost, { torHost = it.trim() }, singleLine = true, label = { Text("Host de Tor") }, modifier = Modifier.weight(2f))
                OutlinedTextField(torPort, { torPort = it.filter(Char::isDigit) }, singleLine = true, label = { Text("Puerto") }, modifier = Modifier.weight(1f))
            }
            TextButton({
                brain.update { it.copy(proxyListUrl = if (listUrl.startsWith("http")) listUrl else "", torHost = torHost.ifBlank { "127.0.0.1" },
                    torPort = torPort.toIntOrNull() ?: 9050) }
            }, Modifier.padding(start = 12.dp)) { Text("Guardar") }
            Note("Tor funciona con Orbot (SOCKS 9050) o con Termux, donde AndroidCode instala e inicia tor por su cuenta. WARP pide una vez el permiso de VPN de Android y solo canaliza AndroidCode.")

            Section("IP usadas")
            val used = remember(inf.ip) { inf.usedIps().take(30) }
            if (used.isEmpty()) Note("Ninguna aún")
            for (u in used) Text(com.androidcode.app.data.Privacy.mask(u, brain.showIp), fontFamily = FontFamily.Monospace, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 24.dp))
            TextButton({ inf.clearHistory() }, Modifier.padding(start = 12.dp)) { Text("Olvidar IP usadas") }

            Section("Estado reciente")
            SelectionContainer {
                Column(Modifier.padding(horizontal = 24.dp)) {
                    for (n in inf.notes) Text(com.androidcode.app.data.Privacy.mask(n, brain.showIp), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
            }
            TextButton({ clipboard.setText(AnnotatedString(com.androidcode.app.data.Privacy.mask(inf.notes.joinToString("\n"), brain.showIp))) }, Modifier.padding(start = 12.dp)) {
                Text("Copiar diagnóstico")
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AndroidScreen(brain: Brain, back: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var output by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var command by remember { mutableStateOf("uname -a; id") }
    var pairCode by remember { mutableStateOf("") }
    var pairHost by remember { mutableStateOf("") }
    var pairPort by remember { mutableStateOf("") }
    var adbHost by remember { mutableStateOf(brain.prefs.adbHost) }
    var adbPort by remember { mutableStateOf(brain.prefs.adbPort.toString()) }
    var pairing by remember { mutableStateOf(false) }
    val adbPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
    val adbPermissions = buildList {
        if (android.os.Build.VERSION.SDK_INT >= 33) add(android.Manifest.permission.NEARBY_WIFI_DEVICES)
        if (android.os.Build.VERSION.SDK_INT >= 37) add("android.permission.ACCESS_LOCAL_NETWORK")
    }
    val missingAdbPermissions = adbPermissions.filter { context.checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED }
    Page("Termux, root y ADB", back) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()) {
            Section("Termux")
            val t = brain.termux
            Note(when {
                !t.installed -> "Termux no está instalado. Instálalo desde F-Droid o GitHub (no desde Google Play)."
                !t.permitted -> "Termux está instalado. Concede a AndroidCode el permiso \"Ejecutar comandos en el entorno de Termux\"."
                else -> "Conectado. El modelo puede ejecutar comandos en Termux con la herramienta termux_run."
            })
            var permitted by remember { mutableStateOf(t.permitted) }
            val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                permitted = granted
                if (!granted) runCatching {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName)))
                }
            }
            if (t.installed && !permitted) TextButton({ ask.launch(Termux.PERMISSION) }, Modifier.padding(start = 12.dp)) {
                Text("Permitir que AndroidCode ejecute comandos en Termux")
            }
            if (t.installed) {
                Note("Una vez, en Termux, permite que otras apps ejecuten comandos. Copia esta línea, pégala en Termux y pulsa enter:")
                SelectionContainer {
                    Text(Termux.SETUP, fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
                }
                Row(Modifier.padding(horizontal = 12.dp)) {
                    TextButton({ clipboard.setText(AnnotatedString(Termux.SETUP)) }) { Text("Copiar") }
                    TextButton({ t.open() }) { Text("Abrir Termux") }
                }
            }
            SwitchRow("Herramientas de Termux para el modelo", "termux_run and termux_open", brain.prefs.termuxTools) { v ->
                brain.update { it.copy(termuxTools = v) }
            }

            Section("Root")
            Note(when (brain.rootGranted) {
                true -> "Root concedido. El modelo puede usar root_run, y los modos de IP Avión y Datos móviles funcionan."
                false -> "Sin acceso root. En un teléfono rooteado, permite AndroidCode en Magisk, KernelSU o APatch."
                null -> "Comprobando…"
            })
            TextButton({ brain.recheckRoot() }, Modifier.padding(start = 12.dp)) { Text("Pedir root de nuevo") }
            SwitchRow("Herramientas de root para el modelo", "root_run", brain.prefs.rootTools) { v -> brain.update { it.copy(rootTools = v) } }
            SwitchRow("Ejecutar todos los comandos del agente como root",
                "El terminal de opencode se convierte en su. Potente y peligroso. Surte efecto al reiniciar opencode", brain.prefs.rootShell) { v ->
                brain.update { it.copy(rootShell = v) }
            }
            if (brain.prefs.rootShell) TextButton({ brain.restart() }, Modifier.padding(start = 12.dp)) { Text("Reiniciar opencode ahora") }

            Section("ADB")
            Note("Elige cómo obtiene AndroidCode el permiso de ADB.")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                val sources = listOf("shizuku" to "Shizuku", "manual" to "Manual")
                sources.forEachIndexed { i, (v, label) ->
                    SegmentedButton(selected = brain.prefs.adbSource == v, onClick = {
                        brain.update { it.copy(adbSource = v, adbSourceChosen = true) }
                        if (v == "shizuku") com.androidcode.app.shell.ShizukuShell.refresh(context)
                    }, shape = SegmentedButtonDefaults.itemShape(i, sources.size)) { Text(label) }
                }
            }
            SwitchRow("Herramientas de ADB para el modelo", "adb_run. Se prefiere root cuando está disponible", brain.prefs.adbTools) { v ->
                brain.update { it.copy(adbTools = v) }
            }
            if (brain.prefs.adbSource == "shizuku") ShizukuPanel()
            else {
                val adb = brain.adb
                Note(when {
                    adb.connecting -> adb.status
                    adb.connected -> "Conectado mediante ${if (adb.mode == "wireless") "depuración inalámbrica" else "USB o TCP"} en ${adb.host}:${adb.port}."
                    else -> adb.status
                })
                Row(Modifier.padding(horizontal = 12.dp)) {
                    OutlinedButton({ brain.adbConnect() }, enabled = !adb.connecting) {
                        Text(if (adb.connected) "Reconectar" else "Conectar")
                    }
                    if (adb.connected) TextButton({ brain.adbDisconnect() }) { Text("Desconectar") }
                    TextButton({ brain.startAdbAutoPair() }, enabled = !pairing && !adb.connecting) { Text("Emparejar automáticamente") }
                }
                SwitchRow("Conectar ADB automáticamente", "Al iniciar la app y al volver, conéctate mediante depuración inalámbrica o 127.0.0.1:5555",
                    brain.prefs.adbAutoConnect) { v -> brain.update { it.copy(adbAutoConnect = v) } }
                if (missingAdbPermissions.isNotEmpty()) TextButton({
                    adbPermissionLauncher.launch(missingAdbPermissions.toTypedArray())
                }, Modifier.padding(start = 12.dp)) { Text("Permitir red local y dispositivos cercanos para detectar ADB") }
                Note("Depuración inalámbrica: activa Opciones de desarrollador > Depuración inalámbrica, toca Emparejar dispositivo con código de emparejamiento, escribe el código de 6 dígitos de abajo y toca Emparejar. Mantén el teléfono en Wi-Fi. AndroidCode encuentra los puertos con mDNS y se conecta automáticamente.")
                Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pairCode, { pairCode = it.filter(Char::isDigit).take(6) }, singleLine = true,
                        label = { Text("Código de emparejamiento de 6 dígitos") }, modifier = Modifier.weight(1f))
                    OutlinedButton({
                        pairing = true
                        scope.launch {
                            val host = pairHost.trim().ifBlank { null }
                            val p = pairPort.filter(Char::isDigit).toIntOrNull()
                            val ok = brain.adb.pairWithCode(pairCode, host, p)
                            pairing = false
                            if (ok) pairCode = ""
                        }
                    }, enabled = !pairing && pairCode.length == 6) { Text(if (pairing) "Emparejando…" else "Emparejar") }
                }
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pairHost, { pairHost = it.trim() }, singleLine = true,
                        label = { Text("Host de emparejamiento (opcional)") }, modifier = Modifier.weight(2f))
                    OutlinedTextField(pairPort, { pairPort = it.filter(Char::isDigit) }, singleLine = true,
                        label = { Text("Puerto") }, modifier = Modifier.weight(1f))
                }
                Note("Emparejar automáticamente abre Opciones de desarrollador, toca Depuración inalámbrica y Emparejar dispositivo con código de emparejamiento, lee el código y se conecta. Usa el servicio de accesibilidad de emparejamiento ADB de AndroidCode, que solo lee Ajustes durante el emparejamiento. Si está desactivado, actívalo en los ajustes de Accesibilidad y toca Emparejar automáticamente de nuevo.")
                Note("Depuración USB: conecta el teléfono por USB con la depuración USB activada y luego ejecuta este comando una vez en la computadora:")
                SelectionContainer {
                    Text("adb tcpip 5555", fontFamily = FontFamily.Monospace, fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
                }
                Row(Modifier.padding(horizontal = 12.dp)) {
                    TextButton({ clipboard.setText(AnnotatedString("adb tcpip 5555")) }) { Text("Copiar comando") }
                    TextButton({ com.androidcode.app.adb.AdbPairingService.openDeveloperSettings(context) }) { Text("Opciones de desarrollador") }
                }
                Note("Luego toca Conectar. 127.0.0.1:5555 permanece abierto hasta reiniciar. Si el teléfono muestra Permitir depuración USB, acéptalo.")
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(adbHost, { adbHost = it.trim() }, singleLine = true,
                        label = { Text("Host") }, modifier = Modifier.weight(2f))
                    OutlinedTextField(adbPort, { adbPort = it.filter(Char::isDigit) }, singleLine = true,
                        label = { Text("Puerto") }, modifier = Modifier.weight(1f))
                }
                TextButton({
                    val h = adbHost.ifBlank { "127.0.0.1" }
                    val p = adbPort.toIntOrNull()?.takeIf { it in 1..65535 } ?: 5555
                    brain.update { it.copy(adbHost = h, adbPort = p) }
                    brain.adbConnect(h, p)
                }, Modifier.padding(start = 12.dp)) { Text("Conectar a esta dirección") }
            }

            Section("Consola")
            OutlinedTextField(command, { command = it }, minLines = 1, maxLines = 4, textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            Row(Modifier.padding(horizontal = 12.dp)) {
                TextButton({
                    running = true
                    scope.launch { output = t.run(command, brain.folder().absolutePath).text(); running = false }
                }, enabled = !running && t.installed) { Text("Ejecutar en Termux") }
                TextButton({
                    running = true
                    scope.launch { output = com.androidcode.app.shell.Root.run(command, brain.folder().absolutePath).text(); running = false }
                }, enabled = !running && brain.rootGranted == true) { Text("Ejecutar como root") }
                TextButton({
                    running = true
                    scope.launch { output = brain.adbRun(command, brain.folder().absolutePath).text(); running = false }
                }, enabled = !running) { Text("Ejecutar con ADB") }
            }
            if (running) CircularProgressIndicator(Modifier.padding(horizontal = 24.dp).size(20.dp), strokeWidth = 2.dp)
            output?.let {
                SelectionContainer {
                    Text(it, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun ProfilesScreen(brain: Brain, back: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    Page("Auto JB y preajustes", back) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()) {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(tab == 0, { tab = 0 }, label = { Text("Auto JB") })
                FilterChip(tab == 1, { tab = 1 }, label = { Text("Preajustes de prompt") })
            }
            val v = brain.profilesVersion
            if (tab == 0) {
                Note("Auto JB añade un conjunto extra de instrucciones de proyecto (un perfil personalizado de AGENTS.md) a cada chat, aparte de tu propio AGENTS.md. Desactivarlo no envía nada. Coloca archivos .md en ${brain.autoJb.customDir.absolutePath} para agregar los tuyos.")
                ProfileEditor(
                    on = remember(v) { brain.autoJb.on }, onToggle = brain::setAutoJb,
                    list = remember(v) { brain.autoJb.all() }, active = remember(v) { brain.autoJb.active },
                    pick = brain::pickAutoJb, save = brain::saveAutoJb, remove = brain::removeAutoJb,
                    removable = brain.autoJb::removable,
                )
            } else {
                Note("El preajuste activo se envía antes de cada mensaje como instrucción de sistema y no aparece en el chat, con cualquier proveedor.")
                ProfileEditor(
                    on = remember(v) { brain.presets.on }, onToggle = brain::setPreset,
                    list = remember(v) { brain.presets.all() }, active = remember(v) { brain.presets.active },
                    pick = brain::pickPreset, save = brain::savePreset, remove = brain::removePreset,
                    removable = brain.presets::removable,
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ProfileEditor(
    on: Boolean,
    onToggle: (Boolean) -> Unit,
    list: List<Profile>,
    active: String,
    pick: (String) -> Unit,
    save: (String, String) -> Unit,
    remove: (String) -> Unit,
    removable: (Profile) -> Boolean,
) {
    SwitchRow("Activado", null, on, onToggle)
    for (p in list) Row(Modifier.fillMaxWidth().clickable { pick(p.name) }.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        RadioButton(p.name == active, { pick(p.name) })
        Column(Modifier.weight(1f)) {
            Text(if (p.name == "Predeterminado") "Predeterminado" else p.name)
            Text(when (p.source) { "default" -> "Predeterminado"; "bundled" -> "Incluido"; "file" -> "Tu archivo"; else -> "Guardado" } +
                " · " + p.content.lines().firstOrNull { it.isNotBlank() }.orEmpty().take(60),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        if (removable(p)) TextButton({ remove(p.name) }) { Text("Quitar") }
    }
    val current = list.firstOrNull { it.name == active }
    var name by remember(active) { mutableStateOf(if (current?.source == "saved") active else "") }
    var text by remember(active) { mutableStateOf(current?.content.orEmpty()) }
    Section("Editar")
    OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Nombre del preajuste") },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
    OutlinedTextField(text, { text = it }, minLines = 5, maxLines = 16, label = { Text("Instrucciones") },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp))
    TextButton({ save(name.ifBlank { "Mi preajuste" }, text) }, Modifier.padding(start = 12.dp)) { Text("Guardar preajuste") }
}

@Composable
fun EngineScreen(brain: Brain, back: () -> Unit) {
    val scope = rememberCoroutineScope()
    var versions by remember { mutableStateOf<List<String>>(emptyList()) }
    var version by remember { mutableStateOf(brain.prefs.engineVersion.ifBlank { Installer.DEFAULT_VERSION }) }
    var url by remember { mutableStateOf(brain.prefs.externalUrl) }
    var pass by remember { mutableStateOf(brain.prefs.externalPassword) }
    LaunchedEffect(Unit) { versions = runCatching { Installer.available() }.getOrDefault(emptyList()) }
    Page("Motor de opencode", back) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding().imePadding()) {
            Section("Integrado")
            Note("AndroidCode ejecuta la versión oficial de opencode para linux-arm64-musl desde npm mediante un cargador musl incluido. Instalada: ${brain.engineVersion ?: "ninguna"}.")
            OutlinedTextField(version, { version = it.trim() }, singleLine = true, label = { Text("Versión") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            if (versions.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (v in versions.take(10)) FilterChip(v == version, { version = v }, label = { Text(v) })
            }
            Note("AndroidCode se comunica con la API HTTP 2.x de opencode. ${Installer.DEFAULT_VERSION} es la versión probada.")
            TextButton({ brain.reinstallEngine(version) }, enabled = !brain.installing, modifier = Modifier.padding(start = 12.dp)) {
                Text("Descargar y usar esta versión")
            }

            Section("Servidor externo")
            Note("Conéctate a un servidor opencode que se ejecute en otro lugar, por ejemplo dentro de Termux (opencode serve --port 4096) o en una computadora. Déjalo vacío para usar el motor integrado.")
            OutlinedTextField(url, { url = it.trim() }, singleLine = true, label = { Text("URL") },
                placeholder = { Text("http://127.0.0.1:4096") }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            OutlinedTextField(pass, { pass = it }, singleLine = true, label = { Text("Contraseña (OPENCODE_PASSWORD)") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp))
            Row(Modifier.padding(horizontal = 12.dp)) {
                TextButton({ brain.update { it.copy(externalUrl = url, externalPassword = pass) }; brain.restart() }) { Text("Guardar y conectar") }
                if (brain.termux.installed) TextButton({
                    val port = url.substringAfterLast(':', "4096").filter(Char::isDigit).ifEmpty { "4096" }
                    brain.termux.openInTerminal("OPENCODE_PASSWORD='${pass.replace("'", "")}' opencode serve --hostname 127.0.0.1 --port $port")
                }) { Text("Iniciar en Termux") }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun ShizukuPanel() {
    val context = LocalContext.current
    val S = com.androidcode.app.shell.ShizukuShell
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) S.refresh(context) }
        owner.lifecycle.addObserver(o)
        S.refresh(context)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    val state = S.state
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = androidx.compose.foundation.shape.CircleShape, modifier = Modifier.size(10.dp),
                    color = when (state) { "granted" -> MaterialTheme.colorScheme.primary; "missing", "old", "denied" -> MaterialTheme.colorScheme.error; else -> MaterialTheme.colorScheme.outline }) {}
                Text(when (state) {
                    "granted" -> "Shizuku está listo"
                    "ask" -> "Shizuku está en ejecución"
                    "denied" -> "Se denegó el permiso de Shizuku"
                    "stopped" -> "Shizuku no está en ejecución"
                    "missing" -> "Shizuku no está instalado"
                    "old" -> "Este Shizuku es demasiado antiguo"
                    else -> "Comprobando Shizuku…"
                }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 10.dp))
            }
            Text(when (state) {
                "granted" -> "adb_run del modelo y la consola de abajo se ejecutan con permiso de ADB mediante Shizuku. No hay nada más que configurar."
                "ask" -> "Toca Permitir y acepta el aviso de Shizuku para que AndroidCode pueda usarlo."
                "denied" -> "Toca Permitir de nuevo, o abre Shizuku > Aplicaciones autorizadas y activa AndroidCode."
                "stopped" -> "Abre Shizuku e inícialo (con depuración inalámbrica o con root). Luego vuelve aquí."
                "missing" -> "Shizuku da permiso de ADB a las apps sin una computadora. Instálalo, inícialo y luego vuelve aquí."
                "old" -> "Actualiza Shizuku a la versión 11 o posterior."
                else -> ""
            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state == "ask" || state == "denied") androidx.compose.material3.FilledTonalButton({ S.request() }) { Text("Permitir") }
                if (state != "granted") OutlinedButton({ S.open(context) }) { Text(if (state == "missing") "Obtener Shizuku" else "Abrir Shizuku") }
                if (state == "granted") TextButton({ S.refresh(context) }) { Text("Comprobar de nuevo") }
            }
        }
    }
}
