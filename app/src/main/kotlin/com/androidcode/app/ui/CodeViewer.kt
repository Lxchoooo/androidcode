package com.androidcode.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private const val MIN_FONT = 8f
private const val MAX_FONT = 28f
private const val DEFAULT_FONT = 12f

@Composable
internal fun CodeViewerDialog(
    title: String,
    diffLines: List<DiffLine>,
    filePath: String?,
    onClose: () -> Unit,
) {
    var tab by remember { mutableStateOf(0) }
    var fontSize by remember { mutableStateOf(DEFAULT_FONT.sp) }
    var wrap by remember { mutableStateOf(true) }
    var fileText by remember(filePath) { mutableStateOf<String?>(null) }
    var fileError by remember(filePath) { mutableStateOf<String?>(null) }
    var loadingFile by remember(filePath) { mutableStateOf(filePath != null) }
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(filePath) {
        if (filePath == null) {
            loadingFile = false
            return@LaunchedEffect
        }
        loadingFile = true
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val f = File(filePath)
                if (!f.isFile) error("El archivo ya no está disponible")
                if (f.length() > 4_000_000L) error("El archivo es demasiado grande para el visor")
                f.readText()
            }
        }
        result.onSuccess {
            fileText = it
            fileError = null
        }.onFailure {
            fileText = null
            fileError = it.message ?: "No se pudo leer el archivo"
        }
        loadingFile = false
    }

    val fileLines = remember(fileText) { fileText?.lines()?.map { DiffLine(' ', it) } ?: emptyList() }
    val activeLines = if (tab == 1) fileLines else diffLines
    val added = remember(diffLines) { diffLines.count { it.kind == '+' } }
    val removed = remember(diffLines) { diffLines.count { it.kind == '-' } }
    val subtitle = when {
        tab == 1 && fileError != null -> "Solo lectura"
        tab == 1 && loadingFile -> "Cargando archivo…"
        tab == 1 -> "Solo lectura · ${fileLines.size} líneas"
        else -> "Solo lectura · +$added −$removed · ${diffLines.size} líneas"
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
                .statusBarsPadding().navigationBarsPadding().padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClose) { Icon(Icons.Outlined.Close, "Cerrar") }
                        Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(subtitle, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(
                            onClick = {
                                val text = activeLines.joinToString("\n") { line ->
                                    prefixOf(line, tab == 0) + line.text
                                }
                                clipboard.setText(AnnotatedString(text))
                            },
                            enabled = activeLines.isNotEmpty(),
                        ) { Icon(Icons.Outlined.ContentCopy, "Copiar todo") }
                    }
                    if (filePath != null) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(tab == 0, { tab = 0 }, label = { Text("Cambios") })
                            FilterChip(tab == 1, { tab = 1 }, label = { Text("Archivo") })
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { fontSize = (fontSize.value - 1f).coerceAtLeast(MIN_FONT).sp },
                            enabled = fontSize.value > MIN_FONT,
                        ) { Icon(Icons.Outlined.Remove, "Alejar") }
                        Spacer(Modifier.size(2.dp))
                        Text("${fontSize.value.roundToInt()} pt", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                            modifier = Modifier.width(38.dp))
                        IconButton(
                            onClick = { fontSize = (fontSize.value + 1f).coerceAtMost(MAX_FONT).sp },
                            enabled = fontSize.value < MAX_FONT,
                        ) { Icon(Icons.Outlined.Add, "Acercar") }
                        Spacer(Modifier.weight(1f))
                        FilterChip(wrap, { wrap = !wrap }, label = { Text("Ajustar líneas") })
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                        when {
                            tab == 1 && loadingFile -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                            }
                            tab == 1 && fileError != null -> Box(
                                Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(fileError.orEmpty(), style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                            }
                            activeLines.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(if (tab == 0) "Sin cambios" else "El archivo está vacío",
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            else -> CodeContent(activeLines, diff = tab == 0, wrap = wrap, fontSize = fontSize)
                        }
                    }
                }
            }
        }
    }
}

private fun prefixOf(line: DiffLine, diff: Boolean): String = if (!diff) "" else when (line.kind) {
    '+' -> "+ "
    '-' -> "− "
    '@' -> ""
    else -> "  "
}

@Composable
private fun CodeContent(lines: List<DiffLine>, diff: Boolean, wrap: Boolean, fontSize: TextUnit) {
    val density = LocalDensity.current
    val digits = remember(lines.size) { lines.size.toString().length.coerceAtLeast(2) }
    val charWidth = (fontSize.value * density.fontScale * 0.62f).dp
    val numWidth = charWidth * digits.toFloat() + 18.dp
    if (wrap) {
        SelectionContainer(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(lines) { i, line ->
                    CodeRow(i + 1, line, diff, true, fontSize, numWidth, Modifier.fillMaxWidth())
                }
            }
        }
    } else {
        val hScroll = rememberScrollState()
        val maxLen = remember(lines) { lines.maxOfOrNull { it.text.length + 2 } ?: 0 }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val contentWidth = maxOf(maxWidth, numWidth + charWidth * maxLen.toFloat() + 24.dp)
            Box(Modifier.fillMaxSize().horizontalScroll(hScroll)) {
                SelectionContainer {
                    LazyColumn(Modifier.width(contentWidth).fillMaxHeight()) {
                        itemsIndexed(lines) { i, line ->
                            CodeRow(i + 1, line, diff, false, fontSize, numWidth, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeRow(
    number: Int,
    line: DiffLine,
    diff: Boolean,
    wrap: Boolean,
    fontSize: TextUnit,
    numWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val addBg = Color(0xFF2E7D32).copy(alpha = 0.16f)
    val delBg = Color(0xFFC62828).copy(alpha = 0.16f)
    val bg = if (!diff) Color.Transparent else when (line.kind) {
        '+' -> addBg
        '-' -> delBg
        else -> Color.Transparent
    }
    val color = if (!diff) MaterialTheme.colorScheme.onSurface else when (line.kind) {
        '+' -> Color(0xFF43A047)
        '-' -> Color(0xFFE53935)
        '@' -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val prefix = prefixOf(line, diff)
    val lineHeight = (fontSize.value * 1.4f).sp
    Row(modifier.background(bg).padding(vertical = if (wrap) 1.dp else 0.dp)) {
        Text(
            number.toString(),
            fontFamily = FontFamily.Monospace,
            fontSize = fontSize,
            lineHeight = lineHeight,
            color = MaterialTheme.colorScheme.outline,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(numWidth).padding(end = 8.dp),
        )
        Text(
            (prefix + line.text).ifEmpty { " " },
            fontFamily = FontFamily.Monospace,
            fontSize = fontSize,
            lineHeight = lineHeight,
            color = color,
            softWrap = wrap,
            maxLines = if (wrap) Int.MAX_VALUE else 1,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
        )
    }
}
