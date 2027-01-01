package com.androidcode.app.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.graphics.graphicsLayer
import java.io.File
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.androidcode.app.Brain
import com.androidcode.app.data.Message
import com.androidcode.app.data.Part
import com.androidcode.app.data.SlashCommand
import com.androidcode.app.data.splitThinking
import com.androidcode.app.data.str
import com.androidcode.app.data.visibleAnswerText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

fun thinkingLabel(v: String) = when (v) {
    "" -> "Automático"
    "none" -> "Desactivado"
    "minimal" -> "Mínimo"
    "low" -> "Bajo"
    "medium" -> "Medio"
    "high" -> "Alto"
    "xhigh" -> "Muy alto"
    "max" -> "Máximo"
    else -> v
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(brain: Brain, openDrawer: () -> Unit) {
    val id = brain.open
    LaunchedEffect(id) { brain.markRead(id) }
    val model = brain.currentModel()
    val running = id != null && brain.busy[id] == true
    var picker by remember { mutableStateOf(false) }
    var text by remember(id, brain.fresh) { mutableStateOf("") }
    val pictures = remember(id, brain.fresh) { mutableStateListOf<String>() }
    var editing by remember(id, brain.fresh) { mutableStateOf<Message?>(null) }
    var viewing by remember { mutableStateOf<String?>(null) }
    val activeForm = brain.forms.firstOrNull { it.str("sessionID") == brain.open }
    val activeFormId = activeForm?.let { it.str("id") ?: "form" }
    var lastForm by remember { mutableStateOf<JSONObject?>(null) }
    LaunchedEffect(activeFormId) { if (activeForm != null) lastForm = activeForm }
    val dockForm = activeForm ?: lastForm
    val scope = rememberCoroutineScope()

    LaunchedEffect(brain.shared) {
        val s = brain.shared ?: return@LaunchedEffect
        text = s.first
        pictures.addAll(s.second)
        brain.shared = null
    }

    val p = brain.prefs
    val hasImage = p.wallpaper && brain.wallpaperFile.exists()
    val wall = hasImage || p.wallPreset in 1..wallpaperPresets.size
    Box(Modifier.fillMaxSize()) {
        if (wall) ChatWallpaper(brain)
        val scheme = MaterialTheme.colorScheme
        val chatScheme = if (wall && p.wallGlass) scheme.copy(
            surface = scheme.surface.copy(alpha = 0.55f),
            surfaceVariant = scheme.surfaceVariant.copy(alpha = 0.72f),
            surfaceContainerLowest = scheme.surfaceContainerLowest.copy(alpha = 0.62f),
            surfaceContainerLow = scheme.surfaceContainerLow.copy(alpha = 0.68f),
            surfaceContainer = scheme.surfaceContainer.copy(alpha = 0.72f),
            surfaceContainerHigh = scheme.surfaceContainerHigh.copy(alpha = 0.78f),
            surfaceContainerHighest = scheme.surfaceContainerHighest.copy(alpha = 0.82f),
            secondaryContainer = scheme.secondaryContainer.copy(alpha = 0.86f),
            tertiaryContainer = scheme.tertiaryContainer.copy(alpha = 0.86f),
        ) else scheme
        MaterialTheme(colorScheme = chatScheme) {
            Column(Modifier.fillMaxSize()) {
                CenterAlignedTopAppBar(
                    navigationIcon = { IconButton(openDrawer) { Icon(Icons.Outlined.Menu, "Menú") } },
                    title = {
                        Column(
                            Modifier.clip(RoundedCornerShape(14.dp)).clickable(enabled = brain.ready) { picker = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(model?.name ?: if (brain.ready) "Elige un modelo" else "AndroidCode",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 220.dp))
                                if (brain.ready) Icon(Icons.Outlined.KeyboardArrowDown, null, Modifier.size(20.dp))
                            }
                            model?.let { m ->
                                Text(brain.providerName(m.provider), style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    actions = {
                        IconButton({ brain.openSession(null) }) { Icon(Icons.Outlined.EditNote, "Nuevo chat") }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = if (wall) Color.Transparent else MaterialTheme.colorScheme.surface),
                )

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    val shown = brain.shown()
                    when {
                        !brain.ready -> Starting(brain)
                        id == null -> Welcome(brain)
                        shown.isEmpty() && brain.loadingSession -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                        }
                        shown.isEmpty() -> Welcome(brain)
                        else -> {
                            val list = rememberLazyListState()
                            LaunchedEffect(shown.size) { list.animateScrollToItem(0) }
                            val lastAnswer = shown.lastOrNull { it.role == "assistant" }?.id

                            val repeated = shown.indices.filter { i ->
                                shown[i].role == "idle" && shown[i].error != null && shown.getOrNull(i - 1)?.error != null
                            }.map { shown[it].id }.toSet()
                            val userBefore = HashMap<String, Message>()
                            var lastUser: Message? = null
                            for (msg in shown) {
                                if (msg.user) lastUser = msg
                                else lastUser?.let { userBefore[msg.id] = it }
                            }
                            fun rewindTo(u: Message) {
                                editing = null
                                text = u.text
                                pictures.clear()
                                pictures.addAll(u.files.filter { File(it).exists() })
                                brain.rewind(u)
                            }
                            val reversed = shown.filter { it.id !in repeated }.asReversed()
                            LazyColumn(state = list, reverseLayout = true, modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(brain.queued.asReversed(), key = { "queued:" + it.id }) { q -> QueuedBubble(brain, q) }
                                if (running && shown.last().role != "assistant") item(key = "dots") { Dots() }
                                items(reversed, key = { it.id }) { m ->
                                    when (m.role) {
                                        "user" -> UserBubble(brain, m, onEdit = { editing = m; text = m.text },
                                            rewind = { rewindTo(m) }, onOpen = { viewing = it })
                                        "assistant" -> Answer(brain, m, live = running && !m.done,
                                            last = !running && m.id == lastAnswer, again = { brain.again() },
                                            rewind = userBefore[m.id]?.let { u -> { rewindTo(u) } }, onOpen = { viewing = it })
                                        "idle" -> if (m.error != null) ErrorCard(m.error) else if (m.outcome == "interrupted")
                                            Text("Detenido", style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.outline)
                                    }
                                }
                            }
                            val away by remember { androidx.compose.runtime.derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 400 } }
                            androidx.compose.animation.AnimatedVisibility(away, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.8f),
                                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(targetScale = 0.8f)) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    androidx.compose.material3.SmallFloatingActionButton(
                                        { scope.launch { list.scrollToItem(maxOf(0, list.layoutInfo.totalItemsCount - 1)) } },
                                    ) { Icon(Icons.Outlined.KeyboardArrowUp, "Primer mensaje") }
                                    androidx.compose.material3.SmallFloatingActionButton(
                                        { scope.launch { if (list.firstVisibleItemIndex > 30) list.scrollToItem(0) else list.animateScrollToItem(0) } },
                                    ) { Icon(Icons.Outlined.KeyboardArrowDown, "Último mensaje") }
                                }
                            }
                        }
                    }
                }

                if (brain.ready) NetworkBar(brain)
                AnimatedContent(
                    targetState = activeFormId,
                    transitionSpec = {
                        if (targetState != null) {
                            (slideInVertically(tween(280)) { it } + fadeIn(tween(200))) togetherWith
                                fadeOut(tween(160))
                        } else {
                            fadeIn(tween(200)) togetherWith
                                (slideOutVertically(tween(240)) { it } + fadeOut(tween(160)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().animateContentSize(tween(260)),
                    contentAlignment = Alignment.BottomCenter,
                    label = "chatDock",
                ) { formId ->
                    val form = if (formId != null) dockForm?.takeIf { (it.str("id") ?: "form") == formId } else null
                    if (form != null) {
                        FormPanel(
                            form = form,
                            sending = (form.str("id") ?: "form") in brain.sendingForms,
                            onAnswer = { brain.answer(form, it) },
                            onCancel = { brain.dismiss(form) },
                        )
                    } else if (formId == null) {
                        Composer(
                            brain = brain,
                            text = text,
                            onText = { text = it },
                            pictures = pictures,
                            editing = editing,
                            cancelEdit = { editing = null; text = "" },
                            running = running,
                            onPick = { uris -> scope.launch { for (u in uris) brain.importFile(u)?.let { pictures += it } } },
                            send = {
                                val e = editing
                                if (e != null) brain.resend(e, text) else brain.send(text, pictures.toList())
                                text = ""
                                pictures.clear()
                                editing = null
                            },
                            stop = { brain.stop() },
                        )
                    }
                }
            }
        }
    }

    if (picker) ModelSheet(brain) { picker = false }
    viewing?.let { v -> MediaViewer(brain, v) { viewing = null } }
    Asks(brain)
    brain.notice?.let { n ->
        AlertDialog(
            onDismissRequest = { brain.notice = null },
            title = { Text("No funcionó") },
            text = { Text(com.androidcode.app.data.Privacy.mask(n, brain.showIp)) },
            confirmButton = { TextButton({ brain.notice = null }) { Text("Aceptar") } },
        )
    }
}

@Composable
private fun Starting(brain: Brain) {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Logo(72)
        Spacer(Modifier.height(24.dp))
        val err = brain.engineError
        if (brain.installing) {
            androidx.compose.material3.LinearProgressIndicator(progress = { brain.installProgress }, modifier = Modifier.fillMaxWidth(0.7f))
            Text("Descargando el motor de opencode… ${(brain.installProgress * 100).toInt()}%", color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp))
            Text("Unos 130 MB, solo la primera vez", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        } else if (err == null) {
            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
            Text("Iniciando opencode…", color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp))
        } else {
            Text("opencode no se inició", style = MaterialTheme.typography.titleMedium)
            SelectionContainer {
                Text(err, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp))
            }
            Button({ brain.restart() }) { Text("Reintentar") }
            TextButton({ brain.screens.add("engine") }) { Text("Ajustes del motor") }
        }
    }
}

@Composable
private fun Welcome(brain: Brain) {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Logo(72)
        Spacer(Modifier.height(20.dp))
        Text("¿En qué puedo ayudarte?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("AndroidCode es una app gratuita y de código abierto que usa la API de opencode, sin límites de uso.",
            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        OutlinedButton({ brain.screens.add("settings:about") }) { Text("Acerca de") }
    }
}

@Composable
fun Thumb(path: String, size: Int, modifier: Modifier = Modifier) {
    val bitmap by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= size * 3) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier.size(size.dp).clip(RoundedCornerShape(14.dp))) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.fillMaxSize()) {}
        bitmap?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserBubble(brain: Brain, m: Message, onEdit: () -> Unit, rewind: () -> Unit, onOpen: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    var menu by remember { mutableStateOf(false) }
    val pictures = m.files
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        if (pictures.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 6.dp).horizontalScroll(rememberScrollState())) {
            for (p in pictures) Attachment(brain, p, if (pictures.size == 1) 200 else 130, onOpen)
        }
        if (m.text.isNotEmpty()) Box {
            val shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp)
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer, shape = shape,
                modifier = Modifier.widthIn(max = 320.dp).clip(shape).combinedClickable(onClick = {}, onLongClick = { menu = true }),
            ) {
                Text(m.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp))
            }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(text = { Text("Copiar") }, leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                    onClick = { clipboard.setText(AnnotatedString(m.text)); menu = false })
                DropdownMenuItem(text = { Text("Editar") }, leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                    onClick = { menu = false; onEdit() })
                DropdownMenuItem(text = { Text("Rebobinar") }, leadingIcon = { Icon(Icons.Outlined.History, null) },
                    onClick = { menu = false; rewind() })
            }
        }
    }
}

@Composable
private fun Dots() {
    val t = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 10.dp)) {
        for (i in 0 until 3) {
            val a by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(600, delayMillis = i * 150), RepeatMode.Reverse), label = "d$i")
            Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape, modifier = Modifier.size(8.dp).alpha(a)) {}
        }
    }
}

private fun seconds(ms: Long) = ((ms + 500) / 1000).coerceAtLeast(1)

private fun tokens(n: Long) = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1e6)
    n >= 10_000 -> "${n / 1000}k"
    n >= 1000 -> "%.1fk".format(n / 1e3)
    else -> n.toString()
}

private fun durationLabel(ms: Long): String = when {
    ms < 60_000 -> "%.1f s".format(ms / 1000.0)
    else -> "${ms / 60_000} min ${(ms / 1000) % 60} s"
}

private fun speedLabel(tokensOut: Long, ms: Long): String? {
    if (tokensOut <= 0 || ms <= 0) return null
    val v = tokensOut * 1000.0 / ms
    return (if (v >= 100) "%.0f" else "%.1f").format(v) + " tok/s"
}

@Composable
private fun ErrorCard(e: String) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp)) {
            Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
            Text(e, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(start = 10.dp))
        }
    }
}

@Composable
private fun Thoughts(p: Part.Reasoning, live: Boolean, startOpen: Boolean = false) {
    var open by remember { mutableStateOf(startOpen) }
    if (p.text.isBlank()) return
    Column {
        Row(
            Modifier.clip(RoundedCornerShape(12.dp)).clickable { open = !open }.padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Psychology, null, Modifier.size(16.dp), tint = if (live) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            Text(
                if (live) "Pensando…"
                else if (p.ms > 0) "Pensó durante ${seconds(p.ms)} s"
                else "Razonamiento",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp),
            )
            Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AnimatedVisibility(open || live) {
            Row(Modifier.height(IntrinsicSize.Min).padding(start = 12.dp, top = 4.dp, bottom = 4.dp)) {
                Box(Modifier.padding(end = 12.dp).width(2.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
                Text(
                    if (live && !open) p.text.takeLast(600) else p.text.trim(),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
                    maxLines = if (live && !open) 4 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private class ToolView(val kind: String, val title: String, val detail: String?, val command: String?)

private val shellTools = setOf("shell", "bash", "termux_run", "root_run", "adb_run", "termux_open")

private fun mcpCall(code: String): Pair<String, String?>? {
    val m = Regex("""tools\.androidcode\.([a-z_]+)\s*\(""").find(code) ?: return null
    val name = m.groupValues[1]
    val cmd = Regex("""command\s*["']?\s*:\s*("(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'|`(?:[^`\\]|\\.)*`)""").find(code, m.range.last)
        ?.groupValues?.get(1)?.let { q -> q.substring(1, q.length - 1).replace("\\n", "\n").replace("\\\"", "\"").replace("\\'", "'") }
    return name to cmd
}

private fun fileName(path: String?) = path?.trimEnd('/')?.substringAfterLast('/')

private fun toolRawName(name: String) = name.substringAfterLast("androidcode_").substringAfterLast("__")

private fun describe(t: Part.Tool): ToolView {
    val i = t.input
    val raw = toolRawName(t.name)
    val call = if (raw == "execute") i.str("code")?.let { mcpCall(it) } else null
    val name = call?.first ?: raw
    val cmd = call?.second ?: i.str("command")
    val done = t.status == "completed"
    return when {
        name in shellTools -> ToolView("shell", when (name) {
            "termux_run", "termux_open" -> "Termux"
            "root_run" -> "Root"
            "adb_run" -> "ADB"
            else -> "Terminal"
        }, i.str("description"), cmd)
        name == "screen_shot" -> ToolView("screen", if (done) "Miró la pantalla" else "Tomando una captura", null, null)
        name.startsWith("screen_") || name == "open_app" || name == "list_apps" -> ToolView("screen", when (name) {
            "screen_read" -> "Leyó la pantalla"
            "screen_tap" -> "Tocó" + (Regex("""text\s*["']?\s*:\s*["'`]([^"'`]+)""").find(i.str("code") ?: "")?.groupValues?.get(1)?.let { " “$it”" } ?: "")
            "screen_swipe" -> "Deslizó"
            "screen_type" -> "Escribió texto"
            "screen_press" -> "Pulsó un botón"
            "open_app" -> "Abrió una app"
            else -> "Listó apps"
        }, null, null)
        name == "read" -> ToolView("quiet", "Leyó ${fileName(i.str("filePath") ?: i.str("path")) ?: "un archivo"}", null, null)
        name == "glob" || name == "list" || name == "ls" -> ToolView("quiet", "Listó ${i.str("pattern") ?: fileName(i.str("path")) ?: "archivos"}", null, null)
        name == "grep" -> ToolView("quiet", "Buscó «${i.str("pattern") ?: ""}»", null, null)
        name == "webfetch" || name == "websearch" -> ToolView("quiet", if (name == "webfetch") "Abrió ${i.str("url") ?: "una página"}" else "Buscó en la web «${i.str("query") ?: ""}»", null, null)
        name == "write" || name == "edit" || name == "patch" || name == "apply_patch" -> ToolView("file",
            "${if (name == "write") "Escribió" else "Editó"} ${fileName(i.str("filePath") ?: i.str("path")) ?: "un archivo"}", null, null)
        name == "todowrite" || name == "todo" -> ToolView("quiet", "Actualizó el plan", null, null)
        raw == "execute" -> ToolView("code", "Ejecutó código", i.str("description"), null)
        else -> ToolView("other", name.replace('_', ' ').replaceFirstChar { it.uppercase() }, null, null)
    }
}

@Composable
private fun ToolStatus(t: Part.Tool) {
    when (t.status) {
        "completed" -> Icon(Icons.Outlined.TaskAlt, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
        "error" -> Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.error)
        else -> CircularProgressIndicator(Modifier.size(13.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun ToolCard(brain: Brain, t: Part.Tool, onOpen: (String) -> Unit) {
    val v = remember(t.name, t.input.toString(), t.status) { describe(t) }
    var open by remember { mutableStateOf(false) }
    var viewer by remember { mutableStateOf(false) }
    val diff = remember(t.input.toString()) { if (v.kind == "file") diffOf(t) else null }
    val hasDiff = diff != null && diff.isNotEmpty()
    val filePath = t.input.str("filePath") ?: t.input.str("path")
    val icon = when (v.kind) {
        "shell" -> Icons.Outlined.Terminal
        "screen" -> Icons.Outlined.Smartphone
        "file" -> Icons.Outlined.Description
        "code" -> Icons.Outlined.Code
        "quiet" -> Icons.Outlined.Search
        else -> Icons.Outlined.Build
    }
    val output = t.output.trimEnd().ifEmpty { if (t.status != "completed" && t.status != "error") brain.liveOutput[t.callId].orEmpty().trimEnd() else "" }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { if (hasDiff) viewer = true else open = !open }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(8.dp), modifier = Modifier.size(24.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(v.title, style = MaterialTheme.typography.labelLarge,
                color = if (v.kind == "quiet") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 8.dp).weight(1f, fill = false))
            v.detail?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp))
            }
            Spacer(Modifier.weight(0.001f))
            ToolStatus(t)
            if (hasDiff) Icon(Icons.Outlined.Code, "Abrir en visor", Modifier.padding(start = 2.dp).size(16.dp),
                tint = MaterialTheme.colorScheme.outline)
            else Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, Modifier.padding(start = 2.dp).size(16.dp),
                tint = MaterialTheme.colorScheme.outline)
        }
        if (hasDiff && diff != null) DiffBlock(diff) { viewer = true }
        val showTerminal = v.kind == "shell" && (v.command != null || output.isNotEmpty())
        if (showTerminal) Terminal(v.command, output, t.error, t.status != "completed" && t.status != "error", open) { open = !open }
        else if (open && diff == null) {
            val body = listOfNotNull(
                (if (toolRawName(t.name) == "execute") t.input.str("code") else t.input.toString(2)).takeIf { t.input.length() > 0 },
                t.error, output.ifBlank { null },
            ).joinToString("\n\n")
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 4.dp)) {
                SelectionContainer {
                    Text(body.take(8000), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp).horizontalScroll(rememberScrollState()))
                }
            }
        } else if (t.error != null) {
            Text(t.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, maxLines = 3,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 32.dp, top = 2.dp))
        }
        if (t.images.isNotEmpty()) Row(Modifier.padding(start = 32.dp, top = 6.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (img in t.images) Attachment(brain, img, if (t.images.size == 1) 180 else 130, onOpen)
        }
        val made = filePath?.takeIf {
            v.kind == "file" && t.status == "completed" && File(it).isFile
        }
        if (made != null) Box(Modifier.padding(start = 32.dp, top = 6.dp)) { Attachment(brain, made, 150, onOpen) }
    }
    if (viewer && diff != null) CodeViewerDialog(
        title = fileName(filePath) ?: "Cambios",
        diffLines = diff,
        filePath = filePath,
        onClose = { viewer = false },
    )
}

internal class DiffLine(val kind: Char, val text: String)

private fun lineDiff(old: List<String>, new: List<String>): List<DiffLine> {
    if (old.size * new.size > 250_000) return old.map { DiffLine('-', it) } + new.map { DiffLine('+', it) }
    val n = old.size
    val m = new.size
    val dp = Array(n + 1) { IntArray(m + 1) }
    for (i in n - 1 downTo 0) for (j in m - 1 downTo 0)
        dp[i][j] = if (old[i] == new[j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
    val out = mutableListOf<DiffLine>()
    var i = 0
    var j = 0
    while (i < n && j < m) {
        when {
            old[i] == new[j] -> { out += DiffLine(' ', old[i]); i++; j++ }
            dp[i + 1][j] >= dp[i][j + 1] -> { out += DiffLine('-', old[i]); i++ }
            else -> { out += DiffLine('+', new[j]); j++ }
        }
    }
    while (i < n) out += DiffLine('-', old[i++])
    while (j < m) out += DiffLine('+', new[j++])
    return out
}

private fun diffOf(t: Part.Tool): List<DiffLine>? {
    val i = t.input
    val old = i.str("oldString")
    val new = i.str("newString")
    if (old != null || new != null) return lineDiff(old.orEmpty().lines(), new.orEmpty().lines())
    i.str("content")?.let { c -> return c.lines().map { DiffLine('+', it) } }
    i.str("patchText")?.let { p ->
        return p.lines().filter { !it.startsWith("*** Begin") && !it.startsWith("*** End") }.map { l ->
            when {
                l.startsWith("***") || l.startsWith("@@") -> DiffLine('@', l)
                l.startsWith("+") -> DiffLine('+', l.drop(1))
                l.startsWith("-") -> DiffLine('-', l.drop(1))
                else -> DiffLine(' ', l.removePrefix(" "))
            }
        }
    }
    return null
}

@Composable
private fun DiffBlock(lines: List<DiffLine>, onOpen: () -> Unit) {
    val added = lines.count { it.kind == '+' }
    val removed = lines.count { it.kind == '-' }
    val shown = lines.take(14)
    val addBg = Color(0xFF2E7D32).copy(alpha = 0.16f)
    val delBg = Color(0xFFC62828).copy(alpha = 0.16f)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 4.dp)) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 2.dp)) {
                Text("+$added", style = MaterialTheme.typography.labelMedium, color = Color(0xFF43A047), fontWeight = FontWeight.SemiBold)
                Text("  −$removed", style = MaterialTheme.typography.labelMedium, color = Color(0xFFE53935), fontWeight = FontWeight.SemiBold)
            }
            SelectionContainer {
                Column(Modifier.horizontalScroll(rememberScrollState())) {
                    for (l in shown) Text(
                        (when (l.kind) { '+' -> "+ "; '-' -> "− "; '@' -> ""; else -> "  " }) + l.text,
                        fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp,
                        color = when (l.kind) {
                            '+' -> Color(0xFF43A047)
                            '-' -> Color(0xFFE53935)
                            '@' -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        softWrap = false,
                        modifier = Modifier.background(when (l.kind) { '+' -> addBg; '-' -> delBg; else -> Color.Transparent })
                            .padding(horizontal = 12.dp),
                    )
                }
            }
            if (lines.size > 14) Text("… ${lines.size - 14} líneas más", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp))
            Row(
                Modifier.padding(start = 8.dp, end = 8.dp, top = 2.dp).clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpen).padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Code, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                Text("Abrir en visor · ${lines.size} líneas", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun Terminal(command: String?, output: String, error: String?, running: Boolean, open: Boolean, toggle: () -> Unit) {
    val lines = output.lines()
    val preview = if (open) lines.take(400) else if (running) lines.takeLast(8) else lines.take(8)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 32.dp, top = 4.dp)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            SelectionContainer {
                Column(Modifier.horizontalScroll(rememberScrollState())) {
                    if (command != null) Text("$ " + command.trim(), fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.primary, maxLines = if (open) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis)
                    if (output.isNotEmpty()) Text(preview.joinToString("\n"), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = if (command != null) 6.dp else 0.dp))
                    if (error != null) Text(error, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 6.dp))
                }
            }
            if (lines.size > 8) Text(if (open) "Mostrar menos" else "Mostrar las ${lines.size} líneas", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = toggle).padding(vertical = 2.dp))
        }
    }
}

private class ActivitySummary(val text: String, val hasActivity: Boolean)

private fun activitySummary(parts: List<Part>, live: Boolean): ActivitySummary {
    var reasoningMs = 0L
    var hasReasoning = false
    var liveReasoning = false
    var files = 0
    var commands = 0
    var others = 0
    for ((index, p) in parts.withIndex()) {
        when (p) {
            is Part.Reasoning -> if (p.text.isNotBlank()) {
                hasReasoning = true
                reasoningMs += p.ms
                if (live && index == parts.lastIndex) liveReasoning = true
            }
            is Part.Tool -> when (describe(p).kind) {
                "file" -> files++
                "shell" -> commands++
                else -> others++
            }
            is Part.Text -> {
                val parsed = splitThinking(p.text)
                if (parsed.thoughts.isNotEmpty() || parsed.open) {
                    hasReasoning = true
                    if (live && index == parts.lastIndex && parsed.open) liveReasoning = true
                }
            }
        }
    }
    val items = buildList {
        if (hasReasoning) add(
            when {
                liveReasoning -> "Pensando…"
                reasoningMs > 0 -> "Pensó ${seconds(reasoningMs)} s"
                else -> "Razonó"
            }
        )
        if (files > 0) add("$files ${if (files == 1) "archivo" else "archivos"}")
        if (commands > 0) add("$commands ${if (commands == 1) "comando" else "comandos"}")
        if (others > 0) add("$others ${if (others == 1) "acción" else "acciones"}")
    }
    return ActivitySummary(items.joinToString(" · "), hasReasoning || files + commands + others > 0)
}

@Composable
private fun ActivityRow(summary: ActivitySummary, live: Boolean, open: Boolean, toggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = toggle)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (live) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
        else Icon(Icons.Outlined.Psychology, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.outline)
        Text(
            summary.text.ifEmpty { "Actividad" },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 6.dp),
        )
        Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null,
            Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AnswerParts(brain: Brain, m: Message, live: Boolean, onOpen: (String) -> Unit, textOnly: Boolean, startThoughtsOpen: Boolean = false) {
    val items = if (textOnly) m.parts.filter { it is Part.Text && visibleAnswerText(it.text).isNotEmpty() } else m.parts
    Column(Modifier.fillMaxWidth()) {
        items.forEachIndexed { i, p ->
            val prev = items.getOrNull(i - 1)
            if (i > 0) Spacer(Modifier.height(if (p is Part.Tool && prev is Part.Tool) 2.dp else 10.dp))
            when (p) {
                is Part.Reasoning -> if (!textOnly) Thoughts(p, live && p === m.parts.lastOrNull(), startThoughtsOpen)
                is Part.Text -> {
                    val parsed = splitThinking(p.text)
                    if (textOnly) {
                        if (parsed.answer.isNotEmpty()) SelectionContainer { Markdown(parsed.answer) }
                    } else {
                        if (parsed.thoughts.isNotEmpty()) {
                            val thought = parsed.thoughts.joinToString("\n\n")
                            val thoughtLive = live && parsed.open && p === m.parts.lastOrNull()
                            Thoughts(Part.Reasoning(thought, 0), thoughtLive, startThoughtsOpen)
                        }
                        if (parsed.answer.isNotEmpty()) SelectionContainer { Markdown(parsed.answer) }
                    }
                }
                is Part.Tool -> if (!textOnly) ToolCard(brain, p, onOpen)
            }
        }
    }
}

@Composable
private fun Answer(brain: Brain, m: Message, live: Boolean, last: Boolean, again: () -> Unit, rewind: (() -> Unit)?, onOpen: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    val mode = brain.prefs.activityMode
    val summary = activitySummary(m.parts, live)
    var activityOpen by remember(m.id) { mutableStateOf(false) }
    val text = m.parts.filterIsInstance<Part.Text>().joinToString("\n\n") { visibleAnswerText(it.text) }.trim()
    val minimal = mode == "answers"
    val collapsed = mode == "summary" && summary.hasActivity
    if (minimal && text.isEmpty() && m.error == null) {
        if (live) Dots()
        return
    }
    Column(Modifier.fillMaxWidth()) {
        if (collapsed) {
            ActivityRow(summary, live, activityOpen) { activityOpen = !activityOpen }
            AnimatedContent(
                targetState = activityOpen,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                modifier = Modifier.fillMaxWidth().animateContentSize(tween(220)),
                label = "activityBody",
            ) { open ->
                Column(Modifier.padding(top = 2.dp)) {
                    AnswerParts(brain, m, live, onOpen, textOnly = !open, startThoughtsOpen = true)
                }
            }
        } else if (minimal) {
            AnswerParts(brain, m, live, onOpen, textOnly = true)
        } else {
            AnswerParts(brain, m, live, onOpen, textOnly = false)
            if (live && m.parts.isEmpty()) Dots()
        }
        m.error?.let { Spacer(Modifier.height(8.dp)); ErrorCard(it) }
        Spacer(Modifier.height(4.dp))
        if (!live && (text.isNotEmpty() || last || rewind != null)) Row(verticalAlignment = Alignment.CenterVertically) {
            val small = Modifier.size(36.dp)
            val tint = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            if (text.isNotEmpty()) IconButton({ clipboard.setText(AnnotatedString(text)) }, small, colors = tint) {
                Icon(Icons.Outlined.ContentCopy, "Copiar", Modifier.size(18.dp))
            }
            if (last) IconButton(again, small, colors = tint) {
                Icon(Icons.Outlined.Refresh, "Responder de nuevo", Modifier.size(19.dp))
            }
            if (rewind != null) IconButton(rewind, small, colors = tint) {
                Icon(Icons.Outlined.History, "Volver a la pregunta", Modifier.size(19.dp))
            }
            val ms = if (m.created > 0 && m.completed > m.created) m.completed - m.created else 0
            val info = listOfNotNull(
                m.model,
                if (m.tokensOut > 0) "${tokens(m.tokensIn)} → ${tokens(m.tokensOut)}" else null,
                if (ms > 0) durationLabel(ms) else null,
                if (ms > 0) speedLabel(m.tokensOut, ms) else null,
            ).joinToString(" · ")
            if (info.isNotEmpty()) Text(info, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp).weight(1f))
        }
    }
}

@Composable
private fun Composer(
    brain: Brain,
    text: String,
    onText: (String) -> Unit,
    pictures: MutableList<String>,
    editing: Message?,
    cancelEdit: () -> Unit,
    running: Boolean,
    onPick: (List<android.net.Uri>) -> Unit,
    send: () -> Unit,
    stop: () -> Unit,
) {
    val model = brain.currentModel()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { onPick(it) }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { onPick(it) }
    val canSend = brain.ready && model != null && (text.isNotBlank() || pictures.isNotEmpty())
    val current by androidx.compose.runtime.rememberUpdatedState(text)
    val vc = rememberVoice({ brain.prefs }, { lang -> brain.update { it.copy(voiceLanguage = lang) } }) { heard ->
        onText(if (current.isBlank()) heard else current.trimEnd() + " " + heard)
    }
    val voice = vc.voice
    LaunchedEffect(voice.error) { voice.error?.let { brain.notice = it; voice.error = null } }
    val live = voice.partial
    val shown = if (live.isEmpty()) text else (if (text.isBlank()) live else text.trimEnd() + " " + live)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
    ) {
        Column(Modifier.padding(6.dp)) {
            editing?.let {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 14.dp)) {
                    Icon(Icons.Outlined.Edit, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Editando un mensaje", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 6.dp).weight(1f))
                    IconButton(cancelEdit, Modifier.size(32.dp)) { Icon(Icons.Outlined.Close, "Cancelar", Modifier.size(18.dp)) }
                }
            }
            if (pictures.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (p in pictures.toList()) Box {
                    if (kindOf(p) == "image") Thumb(p, 64) else Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(14.dp), modifier = Modifier.size(64.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(File(p).name, style = MaterialTheme.typography.labelSmall, maxLines = 3, overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center, modifier = Modifier.padding(4.dp))
                        }
                    }
                    Surface(color = Color.Black.copy(alpha = 0.55f), shape = CircleShape,
                        modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(20.dp).clip(CircleShape).clickable { pictures.remove(p) }) {
                        Icon(Icons.Outlined.Close, null, tint = Color.White, modifier = Modifier.padding(3.dp))
                    }
                }
            }
            brain.contextUsed()?.let { (used, max) ->
                if (max > 0) {
                    val frac = (used.toFloat() / max).coerceIn(0f, 1f)
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { frac },
                            color = if (frac > 0.85f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            drawStopIndicator = {},
                            modifier = Modifier.weight(1f).height(3.dp),
                        )
                        Text("${tokens(used)} / ${tokens(max)} context", style = MaterialTheme.typography.labelSmall,
                            color = if (frac > 0.85f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
            if (editing == null) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    AgentChip(brain)
                    if (model != null && model.variants.isNotEmpty()) ThinkingChip(brain)
                }
            }
            val slashQuery = text.takeIf { it.startsWith("/") && it.none { c -> c.isWhitespace() } }?.substring(1)
            val slashMatches = if (slashQuery != null) brain.commands.filter {
                it.name.startsWith(slashQuery, ignoreCase = true)
            } else emptyList()
            if (slashMatches.isNotEmpty()) SlashMenu(slashMatches) { onText("/${it.name} ") }
            TextField(
                value = shown, onValueChange = { if (voice.listening) voice.stopStandard(); onText(it) },
                placeholder = { Text(if (voice.listening) "Escuchando en ${VoiceLanguages.name(brain.prefs.voiceLanguage)}…" else if (voice.recording) "Grabando… toca el micrófono al terminar" else if (voice.transcribing) "Escribiendo lo que dijiste…" else if (running) "Agrega un mensaje mientras trabaja" else "Mensaje") },
                maxLines = 8,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (editing == null) IconButton({
                    pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                }) { Icon(Icons.Outlined.AddPhotoAlternate, "Foto o video") }
                if (editing == null) IconButton({ files.launch(arrayOf("*/*")) }) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.AttachFile, "Archivo")
                }
                if (editing == null) Box(Modifier.weight(1f)) { FolderChip(brain) } else Spacer(Modifier.weight(1f))
                if (editing == null) MicButton(brain, vc)
                if (running) {
                    if (canSend && editing == null) androidx.compose.material3.FilledTonalIconButton(send, enabled = canSend) {
                        Icon(Icons.AutoMirrored.Outlined.Send, "Poner en cola", Modifier.size(20.dp))
                    }
                    FilledIconButton(stop) { Icon(Icons.Outlined.Stop, "Detener") }
                } else FilledIconButton(send, enabled = canSend) {
                    Icon(Icons.AutoMirrored.Outlined.Send, "Enviar", Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun ThinkingChip(brain: Brain) {
    val model = brain.currentModel() ?: return
    var menu by remember { mutableStateOf(false) }
    val now = brain.variantOf(model)
    Box {
        Surface(
            color = if (now.isEmpty()) Color.Transparent else MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { menu = true },
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Psychology, null, Modifier.size(18.dp))
                Text(thinkingLabel(now), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 6.dp))
            }
        }
        DropdownMenu(menu, { menu = false }) {
            Text("Razonamiento", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            for (v in listOf("") + model.variants) DropdownMenuItem(
                text = { Text(thinkingLabel(v), fontWeight = if (v == now) FontWeight.Bold else FontWeight.Normal) },
                onClick = { brain.setVariant(model, v); menu = false },
            )
        }
    }
}

private fun agentLabel(a: com.androidcode.app.data.AgentInfo) = when (a.id) {
    "jailbreak" -> "Jailbreak"
    "build" -> "Construir"
    "plan" -> "Planificar"
    else -> a.name
}

private fun agentDescription(a: com.androidcode.app.data.AgentInfo) = when (a.id) {
    "jailbreak" -> "Agente integrado con las instrucciones de la bancada olliE aplicadas automáticamente."
    "build" -> "Ejecuta herramientas según los permisos configurados."
    "plan" -> "Agente de solo lectura para explorar el código y planificar el trabajo antes de implementarlo."
    else -> a.description
}

private fun agentIcon(id: String) = when (id) {
    "plan" -> Icons.Outlined.Map
    "jailbreak" -> Icons.Outlined.Psychology
    else -> Icons.Outlined.Build
}

@Composable
private fun AgentChip(brain: Brain) {
    val choices = brain.agentChoices()
    val currentId = brain.currentAgent()
    val current = choices.firstOrNull { it.id == currentId } ?: choices.firstOrNull() ?: return
    var menu by remember { mutableStateOf(false) }
    val container = when (current.id) {
        "plan" -> MaterialTheme.colorScheme.tertiaryContainer
        "jailbreak" -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    Box {
        Surface(
            color = container,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { menu = true },
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(agentIcon(current.id), null, Modifier.size(18.dp))
                Text(agentLabel(current), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 6.dp))
            }
        }
        DropdownMenu(menu, { menu = false }) {
            Text("Modo", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            for (a in choices) DropdownMenuItem(
                text = {
                    Column {
                        Text(agentLabel(a), fontWeight = if (a.id == current.id) FontWeight.Bold else FontWeight.Normal)
                        if (agentDescription(a).isNotBlank()) Text(agentDescription(a), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                },
                leadingIcon = { Icon(agentIcon(a.id), null) },
                onClick = { brain.setAgent(a.id); menu = false },
            )
        }
    }
}

@Composable
private fun SlashMenu(commands: List<SlashCommand>, onPick: (SlashCommand) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        Column(Modifier.heightIn(max = 230.dp).verticalScroll(rememberScrollState())) {
            for (c in commands) Row(
                Modifier.fillMaxWidth().clickable { onPick(c) }.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("/${c.name}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (c.description.isNotBlank()) Text(c.description, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 10.dp).weight(1f))
            }
        }
    }
}

@Composable
private fun Asks(brain: Brain) {
    val ask = brain.asks.firstOrNull { it.session == brain.open }
    if (ask != null) {
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Outlined.Build, null) },
            title = { Text("¿Permitir ${ask.action}?") },
            text = {
                Column {
                    ask.message?.let { Text(it) }
                    for (r in ask.resources.take(6)) Text(r, fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp))
                }
            },
            confirmButton = {
                Row {
                    TextButton({ brain.reply(ask, "always") }) { Text("Siempre") }
                    TextButton({ brain.reply(ask, "once") }) { Text("Permitir") }
                }
            },
            dismissButton = { TextButton({ brain.reply(ask, "reject") }) { Text("Denegar") } },
        )
    }
}

@Composable
private fun ChatWallpaper(brain: Brain) {
    val v = brain.wallpaperVersion
    val p = brain.prefs
    val hasImage = p.wallpaper && brain.wallpaperFile.exists()
    val bmp by produceState<ImageBitmap?>(null, v, hasImage) {
        value = if (!hasImage) null else withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(brain.wallpaperFile.absolutePath)?.asImageBitmap() }.getOrNull()
        }
    }
    Box(Modifier.fillMaxSize()) {
        val bg = MaterialTheme.colorScheme.background
        if (hasImage) {
            val bitmap = bmp
            if (bitmap != null) {
                val zoom = p.wallZoom.coerceIn(1f, 2.5f)
                val sat = p.wallSaturation.coerceIn(0f, 1.6f)
                val filter = remember(sat) {
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(sat) })
                }
                Image(
                    bitmap, null,
                    contentScale = if (p.wallFit == "fit") ContentScale.Fit else ContentScale.Crop,
                    colorFilter = filter,
                    modifier = Modifier.fillMaxSize()
                        .graphicsLayer(scaleX = zoom, scaleY = zoom)
                        .then(if (p.wallBlur > 0.5f) Modifier.blur(p.wallBlur.coerceIn(0f, 40f).dp) else Modifier),
                )
            } else {
                Box(Modifier.fillMaxSize().background(bg))
            }
        } else {
            val preset = wallpaperPresets.getOrNull(p.wallPreset - 1)
            if (preset != null) {
                val colors = preset.colors.map { lerp(bg, it, 0.55f) }
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(colors)))
            } else {
                Box(Modifier.fillMaxSize().background(bg))
            }
        }
        if (p.wallTint != 0) {
            Box(Modifier.fillMaxSize().background(Color(p.wallTint).copy(alpha = p.wallTintAlpha.coerceIn(0f, 0.85f))))
        }
        val light = p.wallLight.coerceIn(-0.85f, 0.6f)
        if (light < 0) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = -light)))
        else if (light > 0) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = light)))
        if (p.wallVignette) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to bg.copy(alpha = 0.65f),
                0.28f to Color.Transparent,
                0.72f to Color.Transparent,
                1f to bg.copy(alpha = 0.65f),
            )))
        }
    }
}

@Composable
private fun MicButton(brain: Brain, vc: VoiceControl) {
    val voice = vc.voice
    val p = brain.prefs
    val standard = p.voiceMode != "rambler"
    val langs = p.voiceLangs
    var picking by remember { mutableStateOf(false) }
    var hover by remember { mutableStateOf<String?>(null) }
    var micBox by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    val rows = remember { mutableMapOf<String, androidx.compose.ui.geometry.Rect>() }
    val active = voice.listening || voice.recording
    val view = androidx.compose.ui.platform.LocalView.current
    Box(
        Modifier.size(44.dp)
            .onGloballyPositioned { micBox = it }
            .background(when {
                active -> MaterialTheme.colorScheme.errorContainer
                voice.transcribing -> MaterialTheme.colorScheme.secondaryContainer
                else -> Color.Transparent
            }, CircleShape)
            .pointerInput(standard, langs) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var up: androidx.compose.ui.input.pointer.PointerInputChange? = null
                    val quick = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        up = waitForUpOrCancellation()
                        true
                    }
                    if (quick != null) {
                        if (up != null) vc.tap()
                        return@awaitEachGesture
                    }
                    if (!standard || langs.size < 2) {
                        vc.tap()
                        return@awaitEachGesture
                    }
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                    picking = true
                    hover = null
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        val at = micBox?.localToScreen(ch.position)
                        val now = at?.let { pt -> rows.entries.firstOrNull { it.value.contains(pt) }?.key }
                        if (now != hover) {
                            hover = now
                            if (now != null) view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                        }
                        if (!ch.pressed) break
                        ch.consume()
                    }
                    val chosen = hover
                    hover = null
                    if (chosen != null) {
                        picking = false
                        vc.startIn(chosen)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (voice.transcribing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        else Icon(Icons.Outlined.Mic, if (active) "Detener dictado por voz" else "Dictado por voz",
            tint = if (active) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant)
        if (standard && langs.size > 1 && !voice.transcribing) Surface(
            color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(6.dp),
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 0.dp),
        ) {
            Text(VoiceLanguages.short(p.voiceLanguage), fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, softWrap = false,
                maxLines = 1, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
        }
        if (picking) androidx.compose.ui.window.Popup(
            alignment = Alignment.BottomCenter,
            offset = androidx.compose.ui.unit.IntOffset(0, -with(androidx.compose.ui.platform.LocalDensity.current) { 52.dp.roundToPx() }),
            onDismissRequest = { picking = false },
            properties = androidx.compose.ui.window.PopupProperties(focusable = false, dismissOnClickOutside = true),
        ) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(20.dp), shadowElevation = 8.dp) {
                Column(Modifier.padding(6.dp).width(190.dp)) {
                    Text("Idioma", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    for (tag in langs) {
                        val lit = hover == tag
                        Surface(
                            color = if (lit) MaterialTheme.colorScheme.primary else if (tag == p.voiceLanguage) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                                .onGloballyPositioned {
                                    val o = it.localToScreen(androidx.compose.ui.geometry.Offset.Zero)
                                    rows[tag] = androidx.compose.ui.geometry.Rect(o.x, o.y, o.x + it.size.width, o.y + it.size.height)
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { picking = false; vc.startIn(tag) },
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(VoiceLanguages.short(tag), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge,
                                    color = if (lit) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(32.dp))
                                Text(VoiceLanguages.name(tag), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = if (lit) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuedBubble(brain: Brain, q: com.androidcode.app.Brain.Queued) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        val shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = shape,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Text(q.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
            Icon(Icons.Outlined.Schedule, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
            Text(if (q.steer) "Se enviará en el siguiente paso" else "Espera a que la IA termine",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(start = 4.dp))
            if (!q.steer) TextButton({ brain.sendQueuedNow(q) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("Enviar ahora", style = MaterialTheme.typography.labelMedium)
            }
            IconButton({ brain.cancelQueued(q) }, Modifier.size(28.dp)) {
                Icon(Icons.Outlined.Close, "Cancelar", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.outline)
            }
        }
    }
}
