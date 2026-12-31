package com.androidcode.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.androidcode.app.Brain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

private data class DrawStroke(val points: List<Offset>, val color: Color, val width: Float)

private fun renderStrokes(src: Bitmap, list: List<DrawStroke>): Bitmap {
    if (list.isEmpty()) return src
    val out = src.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = AndroidCanvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    for (s in list) {
        paint.color = s.color.toArgb()
        val w = (s.width * out.width).coerceAtLeast(1f)
        paint.strokeWidth = w
        val pts = s.points
        if (pts.size == 1) {
            paint.style = Paint.Style.FILL
            canvas.drawCircle(pts[0].x * out.width, pts[0].y * out.height, w / 2f, paint)
            paint.style = Paint.Style.STROKE
        } else {
            val path = AndroidPath()
            pts.forEachIndexed { i, p ->
                val x = p.x * out.width
                val y = p.y * out.height
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, paint)
        }
    }
    return out
}

@Composable
fun ImageEditor(brain: Brain, path: String, onSaved: (String) -> Unit, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var strokes by remember { mutableStateOf(listOf<DrawStroke>()) }
    var current by remember { mutableStateOf<DrawStroke?>(null) }
    var color by remember { mutableStateOf(Color.Red) }
    var thick by remember { mutableFloatStateOf(0.006f) }
    var cropMode by remember { mutableStateOf(false) }
    var cropStart by remember { mutableStateOf<Offset?>(null) }
    var cropEnd by remember { mutableStateOf<Offset?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(path) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2400) sample *= 2
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                })?.copy(Bitmap.Config.ARGB_8888, true)
            }.getOrNull()
        }
        if (bitmap == null) error = "No se pudo abrir la imagen"
    }

    fun rotateImage() {
        val src = bitmap ?: return
        val list = strokes.toList()
        saving = true
        error = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val baked = renderStrokes(src, list)
                    val matrix = Matrix().apply { postRotate(90f) }
                    Bitmap.createBitmap(baked, 0, 0, baked.width, baked.height, matrix, true)
                }
            }
            saving = false
            result.onSuccess {
                bitmap = it
                strokes = emptyList()
                cropMode = false
                cropStart = null
                cropEnd = null
            }.onFailure { error = "No se pudo girar: " + (it.message ?: it.javaClass.simpleName) }
        }
    }

    fun applyCrop() {
        val src = bitmap ?: return
        val a = cropStart ?: return
        val b = cropEnd ?: return
        val left = (minOf(a.x, b.x) * src.width).toInt().coerceIn(0, src.width - 1)
        val top = (minOf(a.y, b.y) * src.height).toInt().coerceIn(0, src.height - 1)
        val right = (maxOf(a.x, b.x) * src.width).toInt().coerceIn(left + 1, src.width)
        val bottom = (maxOf(a.y, b.y) * src.height).toInt().coerceIn(top + 1, src.height)
        if (right - left < 8 || bottom - top < 8) {
            error = "Selecciona un área más grande"
            return
        }
        val list = strokes.toList()
        saving = true
        error = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val baked = renderStrokes(src, list)
                    Bitmap.createBitmap(baked, left, top, right - left, bottom - top)
                }
            }
            saving = false
            result.onSuccess {
                bitmap = it
                strokes = emptyList()
                cropMode = false
                cropStart = null
                cropEnd = null
            }.onFailure { error = "No se pudo recortar: " + (it.message ?: it.javaClass.simpleName) }
        }
    }

    fun saveImage() {
        val src = bitmap ?: return
        val list = strokes.toList()
        saving = true
        error = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val baked = renderStrokes(src, list)
                    val out = File(File(path).parentFile, File(path).nameWithoutExtension + "_editado.png")
                    out.outputStream().use { os ->
                        if (!baked.compress(Bitmap.CompressFormat.PNG, 100, os)) error("No se pudo guardar la imagen")
                    }
                    out.absolutePath
                }
            }
            saving = false
            result.onSuccess {
                brain.notice = "Guardado en $it"
                onSaved(it)
            }.onFailure { error = "No se pudo guardar: " + (it.message ?: it.javaClass.simpleName) }
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF101010))) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(close) { Icon(Icons.Outlined.Close, "Cerrar", tint = Color.White) }
            Text("Editar imagen", color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (saving) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
            val bmp = bitmap
            if (bmp == null) {
                if (error == null) CircularProgressIndicator(color = Color.White)
            } else {
                BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val ratio = bmp.width.toFloat() / bmp.height
                    val maxW = maxWidth
                    val maxH = maxHeight
                    val dw: androidx.compose.ui.unit.Dp
                    val dh: androidx.compose.ui.unit.Dp
                    if (maxW / ratio <= maxH) {
                        dw = maxW
                        dh = maxW / ratio
                    } else {
                        dh = maxH
                        dw = maxH * ratio
                    }
                    Box(Modifier.size(dw, dh)) {
                        Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                        Canvas(
                            Modifier.fillMaxSize().pointerInput(cropMode) {
                                fun norm(p: Offset): Offset {
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    return Offset((p.x / w).coerceIn(0f, 1f), (p.y / h).coerceIn(0f, 1f))
                                }
                                if (cropMode) {
                                    detectDragGestures(
                                        onDragStart = { pos ->
                                            val n = norm(pos)
                                            cropStart = n
                                            cropEnd = n
                                        },
                                        onDrag = { change, _ -> cropEnd = norm(change.position) },
                                    )
                                } else {
                                    detectDragGestures(
                                        onDragStart = { pos ->
                                            error = null
                                            current = DrawStroke(listOf(norm(pos)), color, thick)
                                        },
                                        onDrag = { change, _ ->
                                            val c = current
                                            if (c != null) current = c.copy(points = c.points + norm(change.position))
                                        },
                                        onDragEnd = {
                                            val c = current
                                            if (c != null && c.points.size > 1) strokes = strokes + c
                                            current = null
                                        },
                                        onDragCancel = { current = null },
                                    )
                                }
                            },
                        ) {
                            val all = current?.let { strokes + it } ?: strokes
                            for (s in all) {
                                val path = Path()
                                s.points.forEachIndexed { i, p ->
                                    val x = p.x * size.width
                                    val y = p.y * size.height
                                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                if (s.points.size == 1) {
                                    val p = s.points[0]
                                    drawCircle(s.color, radius = (s.width * size.width).coerceAtLeast(1f) / 2f,
                                        center = Offset(p.x * size.width, p.y * size.height))
                                } else {
                                    drawPath(path, s.color, style = Stroke(
                                        width = (s.width * size.width).coerceAtLeast(1f),
                                        cap = StrokeCap.Round, join = StrokeJoin.Round))
                                }
                            }
                            if (cropMode) {
                                val a = cropStart
                                val b = cropEnd
                                if (a != null && b != null) {
                                    val l = minOf(a.x, b.x) * size.width
                                    val t = minOf(a.y, b.y) * size.height
                                    val r = maxOf(a.x, b.x) * size.width
                                    val bt = maxOf(a.y, b.y) * size.height
                                    val w = r - l
                                    val h = bt - t
                                    drawRect(Color.White.copy(alpha = 0.15f), topLeft = Offset(l, t), size = Size(w, h))
                                    drawRect(Color.White, topLeft = Offset(l, t), size = Size(w, h), style = Stroke(2f))
                                }
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
            error?.let {
                Text(it, color = Color(0xFFFF6B6B), style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 6.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (c in listOf(Color.White, Color.Black, Color.Red, Color.Yellow, Color.Green, Color(0xFF2196F3))) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(c)
                        .border(if (color == c) 3.dp else 1.dp, if (color == c) Color(0xFF90CAF9) else Color.White.copy(alpha = 0.4f), CircleShape)
                        .clickable { color = c })
                }
            }
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Grosor", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelMedium)
                for ((label, w) in listOf("Fino" to 0.004f, "Medio" to 0.008f, "Grueso" to 0.016f)) {
                    val selected = thick == w
                    TextButton({ thick = w }) {
                        Text(label, color = if (selected) Color(0xFF90CAF9) else Color.White)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    { if (strokes.isNotEmpty()) strokes = strokes.dropLast(1) },
                    enabled = strokes.isNotEmpty() && !saving && !cropMode,
                ) { Text("Deshacer") }
                OutlinedButton(
                    { rotateImage() },
                    enabled = bitmap != null && !saving && !cropMode,
                ) { Text("Girar") }
                OutlinedButton(
                    {
                        if (!cropMode) {
                            cropMode = true
                            cropStart = null
                            cropEnd = null
                            error = null
                        } else if (cropStart != null && cropEnd != null) {
                            applyCrop()
                        } else {
                            cropMode = false
                        }
                    },
                    enabled = bitmap != null && !saving,
                ) { Text(if (!cropMode) "Recortar" else if (cropStart != null && cropEnd != null) "Aplicar" else "Cancelar") }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (cropMode && cropStart != null && cropEnd != null) {
                    TextButton({ cropMode = false; cropStart = null; cropEnd = null }) { Text("Cancelar recorte") }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    { saveImage() },
                    enabled = bitmap != null && !saving,
                ) { Text(if (saving) "Guardando…" else "Guardar") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoEditor(brain: Brain, path: String, onSaved: (String) -> Unit, close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var duration by remember { mutableLongStateOf(0L) }
    var range by remember { mutableStateOf(0f..1f) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(path) {
        val ms = withContext(Dispatchers.IO) {
            runCatching {
                val r = MediaMetadataRetriever()
                try {
                    r.setDataSource(path)
                    r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                } finally {
                    runCatching { r.release() }
                }
            }.getOrDefault(0L)
        }
        duration = ms
        if (ms > 0) range = 0f..(ms / 1000f) else error = "No se pudo leer la duración del video"
        loading = false
    }

    val durationSec = (duration / 1000f).coerceAtLeast(0.1f)

    fun saveVideo() {
        val startMs = (range.start * 1000f).toLong().coerceAtLeast(0L)
        val endMs = (range.endInclusive * 1000f).toLong().coerceAtMost(duration)
        if (endMs - startMs < 500) {
            error = "El recorte es demasiado corto"
            return
        }
        saving = true
        error = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val src = File(path)
                    val out = File(src.parentFile, src.nameWithoutExtension + "_recortado.mp4")
                    trimVideo(path, out, startMs, endMs)
                    out.absolutePath
                }
            }
            saving = false
            result.onSuccess {
                brain.notice = "Guardado en $it"
                onSaved(it)
            }.onFailure { error = "No se pudo recortar el video: " + (it.message ?: it.javaClass.simpleName) }
        }
    }

    Dialog(onDismissRequest = { if (!saving) close() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton({ if (!saving) close() }) { Icon(Icons.Outlined.Close, "Cerrar", tint = Color.White) }
                    Text("Recortar video", color = Color.White, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (saving) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AndroidView(
                        factory = { c ->
                            VideoView(c).apply {
                                setVideoPath(path)
                                val mc = MediaController(c)
                                mc.setAnchorView(this)
                                setMediaController(mc)
                                setOnPreparedListener { it.isLooping = false }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (loading) CircularProgressIndicator(color = Color.White)
                }
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        if (duration > 0) "${clock(range.start * 1000f)} – ${clock(range.endInclusive * 1000f)} de ${clock(duration.toFloat())}"
                        else "Cargando…",
                        color = Color.White, style = MaterialTheme.typography.bodyMedium,
                    )
                    RangeSlider(
                        value = range,
                        onValueChange = { range = it },
                        valueRange = 0f..durationSec,
                        enabled = !loading && !saving && duration > 0,
                    )
                    error?.let {
                        Text(it, color = Color(0xFFFF6B6B), style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 4.dp))
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({ if (!saving) close() }, enabled = !saving) { Text("Cancelar") }
                        Spacer(Modifier.weight(1f))
                        Button({ saveVideo() }, enabled = !loading && !saving && duration > 0) {
                            Text(if (saving) "Guardando…" else "Guardar recorte")
                        }
                    }
                }
            }
        }
    }
}

private fun clock(ms: Float): String {
    val sec = (ms / 1000f).toInt().coerceAtLeast(0)
    return "%d:%02d".format(sec / 60, sec % 60)
}

private fun trimVideo(inputPath: String, output: File, startMs: Long, endMs: Long) {
    val extractor = MediaExtractor()
    var muxer: MediaMuxer? = null
    var started = false
    try {
        extractor.setDataSource(inputPath)
        val rotation = runCatching {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(inputPath)
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            } finally {
                runCatching { r.release() }
            }
        }.getOrDefault(0)
        val m = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        muxer = m
        val trackMap = mutableMapOf<Int, Int>()
        var hasVideo = false
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (!mime.startsWith("video/") && !mime.startsWith("audio/")) continue
            if (mime.startsWith("video/")) hasVideo = true
            extractor.selectTrack(i)
            trackMap[i] = m.addTrack(format)
        }
        if (!hasVideo || trackMap.isEmpty()) error("El archivo no tiene pista de video")
        if (rotation != 0) m.setOrientationHint(rotation)
        m.start()
        started = true
        extractor.seekTo((startMs * 1000L).coerceAtLeast(0L), MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val buffer = ByteBuffer.allocate(1 shl 20)
        val info = MediaCodec.BufferInfo()
        val endUs = endMs * 1000L
        var wrote = false
        while (true) {
            buffer.clear()
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            val time = extractor.sampleTime
            if (time < 0 || time > endUs) break
            val dst = trackMap[extractor.sampleTrackIndex]
            if (dst != null) {
                val flags = if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                info.set(0, size, time, flags)
                m.writeSampleData(dst, buffer, info)
                wrote = true
            }
            if (!extractor.advance()) break
        }
        if (!wrote) error("No se pudieron leer fotogramas del video")
        m.stop()
        started = false
    } catch (e: Exception) {
        if (started) runCatching { muxer?.stop() }
        output.delete()
        throw e
    } finally {
        runCatching { muxer?.release() }
        runCatching { extractor.release() }
    }
}
