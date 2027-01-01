package com.androidcode.app.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.androidcode.app.Brain
import com.androidcode.app.data.jsonOf
import com.androidcode.app.data.str
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private fun nameOf(context: android.content.Context, uri: Uri): String =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    } ?: uri.lastPathSegment ?: "skill"

private fun statusOf(server: JSONObject): String {
    val st = server.opt("status")
    val tag = when (st) {
        is JSONObject -> st.str("status") ?: st.str("type") ?: st.str("_tag")
        is String -> st
        else -> null
    }?.lowercase().orEmpty()
    return when {
        "conectado" in tag -> "conectado"
        "pending" in tag -> "conectando"
        "desactivado" in tag -> "desactivado"
        "auth" in tag -> "falta iniciar sesión"
        "fail" in tag -> "error" + ((st as? JSONObject)?.str("error")?.let { ": $it" } ?: "")
        else -> tag
    }
}

@Composable
fun ToolsScreen(brain: Brain, back: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var round by remember { mutableIntStateOf(0) }
    var skills by remember { mutableStateOf<List<JSONObject>?>(null) }
    var servers by remember { mutableStateOf<List<JSONObject>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var addingSkill by remember { mutableStateOf(false) }

    fun work(block: suspend () -> Unit) {
        busy = true
        scope.launch {
            runCatching { block() }.onFailure { brain.notice = it.message ?: it.toString() }
            busy = false
            round++
        }
    }

    LaunchedEffect(round) {
        skills = runCatching { brain.skills() }.getOrDefault(emptyList())
        servers = runCatching { brain.mcpServers() }.getOrDefault(emptyList())
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) work { brain.installSkill(uri, nameOf(context, uri)) }
    }

    Page("Habilidades y MCP", back, actions = {
        if (busy) CircularProgressIndicator(Modifier.padding(12.dp).size(22.dp), strokeWidth = 2.dp)
        else IconButton({ round++ }) { Icon(Icons.Outlined.Refresh, "Actualizar") }
    }) { mod ->
        Column(mod.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Section("Habilidades")
            Text("Instrucciones que el modelo carga por su cuenta cuando le sirven: un SKILL.md o un .zip que contenga un SKILL.md, igual que en Claude Code y opencode. Puedes agregarlas desde un archivo o desde una URL.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp))
            val list = skills
            if (list == null) CircularProgressIndicator(Modifier.padding(24.dp).size(22.dp), strokeWidth = 2.dp)
            else if (list.isEmpty()) Text("Aún no hay habilidades", color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp))
            for (s in list.orEmpty()) Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.str("name") ?: s.str("id") ?: "?", style = MaterialTheme.typography.bodyLarge)
                    s.str("description")?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                val path = s.str("path").orEmpty()
                if (brain.removable(path)) IconButton({ work { brain.removeSkill(path) } }) {
                    Icon(Icons.Outlined.Delete, "Eliminar")
                }
            }
            Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ pick.launch(arrayOf("*/*")) }, enabled = !busy) {
                    Icon(Icons.Outlined.FileUpload, null, Modifier.size(18.dp))
                    Text("Desde archivo", Modifier.padding(start = 6.dp))
                }
                OutlinedButton({ addingSkill = true }, enabled = !busy) {
                    Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                    Text("Desde URL", Modifier.padding(start = 6.dp))
                }
            }

            Section("MCP")
            Text("Servidores con herramientas extra para el modelo. Los remotos funcionan por dirección; los locales necesitan un programa en el teléfono.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp))
            val mcp = servers
            if (mcp != null && mcp.isEmpty()) Text("Aún no hay servidores MCP", color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp))
            for (m in mcp.orEmpty()) Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                val name = m.str("name") ?: "?"
                Column(Modifier.weight(1f)) {
                    Text(m.str("title") ?: name, style = MaterialTheme.typography.bodyLarge)
                    Text(statusOf(m), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                m.str("integrationID")?.let { id ->
                    if (statusOf(m) == "falta iniciar sesión") TextButton({ brain.screens.add("provider:$id") }) {
                        Text("Iniciar sesión")
                    }
                }
                IconButton({ work { brain.removeMcp(name) } }) { Icon(Icons.Outlined.Delete, "Eliminar") }
            }
            OutlinedButton({ adding = true }, enabled = !busy, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                Text("Agregar servidor MCP", Modifier.padding(start = 8.dp))
            }
            TextButton({ brain.screens.add("config") }, Modifier.padding(horizontal = 12.dp)) {
                Text("Todo lo demás está en opencode.json")
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (adding) McpDialog(onDone = { name, server -> adding = false; work { brain.addMcp(name, server) } }, onCancel = { adding = false })
    if (addingSkill) SkillUrlDialog(onDone = { url -> addingSkill = false; work { brain.installSkillUrl(url) } }, onCancel = { addingSkill = false })
}

@Composable
private fun SkillUrlDialog(onDone: (String) -> Unit, onCancel: () -> Unit) {
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Habilidad desde URL") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enlace directo a un SKILL.md o a un archivo .zip que lo contenga.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(url, { url = it.trim() }, singleLine = true, label = { Text("URL") },
                    placeholder = { Text("https://ejemplo.com/SKILL.md") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton({ onDone(url) }, enabled = url.startsWith("http://", true) || url.startsWith("https://", true)) { Text("Agregar") }
        },
        dismissButton = { TextButton(onCancel) { Text("Cancelar") } },
    )
}

@Composable
private fun McpDialog(onDone: (String, JSONObject) -> Unit, onCancel: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var remote by remember { mutableStateOf(true) }
    var url by remember { mutableStateOf("") }
    var headers by remember { mutableStateOf("") }
    var command by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Servidor MCP") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).imePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it.trim() }, singleLine = true, label = { Text("Nombre") },
                    modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(remote, { remote = true }, label = { Text("Remoto") })
                    FilterChip(!remote, { remote = false }, label = { Text("Local") })
                }
                if (remote) {
                    OutlinedTextField(url, { url = it.trim() }, singleLine = true, label = { Text("URL") },
                        placeholder = { Text("https://mcp.example.com/mcp") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(headers, { headers = it }, label = { Text("Cabeceras, una por línea: Nombre: valor") },
                        minLines = 2, textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth())
                } else {
                    OutlinedTextField(command, { command = it }, label = { Text("Comando") },
                        placeholder = { Text("python3 server.py") }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton({
                val server = if (remote) jsonOf("type" to "remote", "url" to url, "headers" to JSONObject(
                    headers.lines().mapNotNull { l -> l.indexOf(':').takeIf { it > 0 }?.let { l.substring(0, it).trim() to l.substring(it + 1).trim() } }.toMap()
                ).takeIf { it.length() > 0 })
                else jsonOf("type" to "local", "command" to JSONArray(command.trim().split(Regex("\\s+"))))
                onDone(name, server)
            }, enabled = name.isNotEmpty() && (if (remote) url.startsWith("http") else command.isNotBlank())) { Text("Agregar") }
        },
        dismissButton = { TextButton(onCancel) { Text("Cancelar") } },
    )
}
