package com.androidcode.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.androidcode.app.data.objects
import com.androidcode.app.data.str
import com.androidcode.app.data.strings
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime

private val DATE_ONLY = Regex("^\\d{4}-\\d{2}-\\d{2}$")
private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

private fun optionValue(o: JSONObject): String? = o.str("value") ?: o.str("label")

private fun JSONObject.intValue(key: String): Int? =
    if (has(key) && !isNull(key)) optInt(key) else null

private fun JSONObject.numberValue(key: String): Number? =
    if (has(key) && !isNull(key)) opt(key) as? Number else null

private fun formatNumber(n: Number): String {
    val d = n.toDouble()
    return if (d.isFinite() && d == d.toLong().toDouble()) d.toLong().toString() else n.toString()
}

private fun numberDefault(v: Any?, integer: Boolean): String? {
    val number = when (v) {
        is Number -> v.toDouble()
        is String -> v.trim().toDoubleOrNull()
        else -> null
    } ?: return null
    if (!number.isFinite()) return null
    if (integer && number != number.toLong().toDouble()) return null
    return if (number == number.toLong().toDouble()) number.toLong().toString() else number.toString()
}

private fun defaultAnswer(f: JSONObject): Any? {
    if (!f.has("default") || f.isNull("default")) return null
    val type = f.str("type") ?: "string"
    return when (type) {
        "multiselect" -> f.optJSONArray("default").strings()
        "boolean" -> f.optBoolean("default")
        "number" -> f.opt("default") as? Number
        "integer" -> {
            val n = f.opt("default") as? Number ?: return null
            val d = n.toDouble()
            if (d.isFinite() && d == d.toLong().toDouble()) n.toLong() else n
        }
        "string" -> f.opt("default") as? String
        else -> null
    }
}

private fun whenMatches(field: JSONObject, answers: Map<String, Any?>): Boolean {
    val conds = field.optJSONArray("when").objects()
    if (conds.isEmpty()) return true
    return conds.all { cond ->
        val key = cond.str("key") ?: return@all false
        val actual = answers[key] ?: return@all false
        val target = cond.opt("value")
        if (target == null || target == JSONObject.NULL) return@all false
        val eq = when {
            actual is List<*> -> actual.any { item -> item?.toString() == target.toString() }
            actual is Number && target is Number -> actual.toDouble() == target.toDouble()
            actual is Boolean && target is Boolean -> actual == target
            else -> actual.toString() == target.toString()
        }
        if (cond.str("op") == "neq") !eq else eq
    }
}

private fun validUri(value: String): Boolean =
    runCatching { URI(value).isAbsolute }.getOrDefault(false)

private fun validDate(value: String): Boolean {
    if (!DATE_ONLY.matches(value)) return false
    return runCatching { LocalDate.parse(value).toString() == value }.getOrDefault(false)
}

private fun validDateTime(value: String): Boolean {
    if (validDate(value)) return true
    return runCatching { LocalDateTime.parse(value) }.isSuccess ||
        runCatching { OffsetDateTime.parse(value) }.isSuccess ||
        runCatching { Instant.parse(value) }.isSuccess
}

private fun validateValue(f: JSONObject, answer: Any?): String? {
    val type = f.str("type") ?: "string"
    if (type == "external") {
        return if (answer == true) null else "Abre el enlace y confirma el paso."
    }
    val required = f.optBoolean("required")
    if (answer == null) return if (required) "Responde esta pregunta para continuar." else null
    return when (type) {
        "string" -> {
            if (answer !is String) return "Escribe una respuesta válida."
            if (required && answer.isEmpty()) return "Responde esta pregunta para continuar."
            f.intValue("minLength")?.let { if (answer.length < it) return "Escribe al menos $it caracteres." }
            f.intValue("maxLength")?.let { if (answer.length > it) return "Escribe como máximo $it caracteres." }
            f.str("pattern")?.let { pattern ->
                val ok = try {
                    Regex(pattern).containsMatchIn(answer)
                } catch (_: Exception) {
                    return "El formato pedido no es válido."
                }
                if (!ok) return "La respuesta no cumple el formato pedido."
            }
            when (f.str("format")) {
                "email" -> if (!EMAIL.matches(answer)) return "Escribe un correo válido."
                "uri" -> if (!validUri(answer)) return "Escribe un enlace válido."
                "date" -> if (!validDate(answer)) return "Escribe una fecha válida (AAAA-MM-DD)."
                "date-time" -> if (!validDateTime(answer)) return "Escribe una fecha y hora válida."
            }
            val options = f.optJSONArray("options").objects()
            if (options.isNotEmpty() && !f.optBoolean("custom")) {
                val allowed = options.mapNotNull { optionValue(it) }.toSet()
                if (answer !in allowed) return "Elige una opción disponible."
            }
            null
        }
        "number", "integer" -> {
            if (answer !is Number || !answer.toDouble().isFinite()) return "Escribe un número válido."
            val d = answer.toDouble()
            if (type == "integer" && (d != d.toLong().toDouble() || d < Long.MIN_VALUE.toDouble() || d > Long.MAX_VALUE.toDouble())) {
                return "Escribe un número entero válido."
            }
            f.numberValue("minimum")?.let {
                if (d < it.toDouble()) return "El valor mínimo es ${formatNumber(it)}."
            }
            f.numberValue("maximum")?.let {
                if (d > it.toDouble()) return "El valor máximo es ${formatNumber(it)}."
            }
            null
        }
        "boolean" -> if (answer is Boolean) null else "Elige Sí o No."
        "multiselect" -> {
            val list = answer as? List<*> ?: return "Elige opciones válidas."
            val values = list.filterIsInstance<String>()
            if (values.size != list.size) return "Elige opciones válidas."
            if (required && values.isEmpty()) return "Elige al menos una opción."
            f.intValue("minItems")?.let {
                if (values.size < it) return "Elige al menos $it ${if (it == 1) "opción" else "opciones"}."
            }
            f.intValue("maxItems")?.let { max ->
                if (values.size > max) return if (max == 0) "No elijas opciones." else "Elige como máximo $max ${if (max == 1) "opción" else "opciones"}."
            }
            if (!f.optBoolean("custom")) {
                val allowed = f.optJSONArray("options").objects().mapNotNull { optionValue(it) }.toSet()
                if (values.any { it !in allowed }) return "Elige solo opciones disponibles."
            }
            null
        }
        else -> null
    }
}

@Composable
fun FormPanel(
    form: JSONObject,
    sending: Boolean,
    onAnswer: (JSONObject) -> Unit,
    onCancel: () -> Unit,
) {
    val formId = form.str("id") ?: "form"
    val fields = remember(formId) { form.optJSONArray("fields").objects() }
    val values = remember(formId) { mutableStateMapOf<String, Any>() }
    val customText = remember(formId) { mutableStateMapOf<String, String>() }
    var step by remember(formId) { mutableStateOf(0) }
    var showProblem by remember(formId) { mutableStateOf(false) }
    var submitError by remember(formId) { mutableStateOf<String?>(null) }
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(formId) {
        values.clear()
        customText.clear()
        step = 0
        showProblem = false
        submitError = null
        for (f in fields) {
            val k = f.str("key") ?: continue
            if (!f.has("default") || f.isNull("default")) continue
            val type = f.str("type") ?: "string"
            val options = f.optJSONArray("options").objects()
            when (type) {
                "multiselect" -> {
                    val defaults = f.optJSONArray("default").strings()
                    if (defaults.isNotEmpty()) values[k] = defaults
                }
                "boolean" -> values[k] = f.optBoolean("default")
                "number" -> numberDefault(f.opt("default"), integer = false)?.let { values[k] = it }
                "integer" -> numberDefault(f.opt("default"), integer = true)?.let { values[k] = it }
                "string" -> {
                    val def = f.opt("default") as? String
                    if (def != null) {
                        if (options.isNotEmpty()) {
                            val match = options.any { optionValue(it) == def }
                            when {
                                match -> values[k] = def
                                f.optBoolean("custom") -> customText[k] = def
                            }
                        } else values[k] = def
                    }
                }
            }
        }
    }

    fun answerFor(f: JSONObject): Any? {
        val k = f.str("key") ?: return null
        val type = f.str("type") ?: "string"
        val options = f.optJSONArray("options").objects()
        return when (type) {
            "multiselect" -> {
                val picked = (values[k] as? List<*>)?.filterIsInstance<String>().orEmpty().toMutableList()
                if (f.optBoolean("custom")) {
                    val typed = customText[k]?.trim().orEmpty()
                    if (typed.isNotEmpty() && typed !in picked) picked += typed
                }
                if (picked.isEmpty()) null else picked.toList()
            }
            "boolean" -> values[k] as? Boolean
            "number" -> (values[k] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                ?.toDoubleOrNull()?.takeIf { it.isFinite() }
            "integer" -> (values[k] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                ?.toDoubleOrNull()?.takeIf { it.isFinite() && it == it.toLong().toDouble() }?.toLong()
            "external" -> if (values[k] == true) true else null
            "string" -> {
                val typed = if (f.optBoolean("custom")) customText[k]?.trim()?.takeIf { it.isNotEmpty() } else null
                if (options.isNotEmpty()) typed ?: (values[k] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                else (values[k] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: typed
            }
            else -> (values[k] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        }
    }

    fun effectiveAnswer(f: JSONObject): Any? {
        val direct = answerFor(f)
        if (direct != null) return direct
        if (f.optBoolean("hidden")) return defaultAnswer(f)
        return null
    }

    fun activeFields(): List<JSONObject> {
        val active = ArrayList<JSONObject>(fields.size)
        val seen = HashMap<String, Any?>()
        for (f in fields) {
            val k = f.str("key") ?: continue
            val type = f.str("type") ?: "string"
            val external = type == "external"
            if (!external && !whenMatches(f, seen)) continue
            active += f
            if (!external) seen[k] = effectiveAnswer(f)
        }
        return active
    }

    fun fieldProblem(f: JSONObject): String? {
        val k = f.str("key") ?: return null
        val type = f.str("type") ?: "string"
        val raw = (values[k] as? String)?.trim().orEmpty()
        if (type == "number" && raw.isNotEmpty() && raw.toDoubleOrNull()?.isFinite() != true) {
            return "Escribe un número válido."
        }
        if (type == "integer" && raw.isNotEmpty()) {
            val d = raw.toDoubleOrNull()
            if (d == null || !d.isFinite() || d != d.toLong().toDouble()) return "Escribe un número entero válido."
        }
        return validateValue(f, answerFor(f))
    }

    val activeAll = activeFields()
    val visibleFields = activeAll.filter { !it.optBoolean("hidden") }
    val currentStep = step.coerceIn(0, (visibleFields.size - 1).coerceAtLeast(0))
    val field = visibleFields.getOrNull(currentStep)
    val problem = field?.let { fieldProblem(it) }
    val fieldOptions = field?.optJSONArray("options").objects().orEmpty()
    val fieldType = field?.str("type") ?: "string"
    val fieldCustom = field?.optBoolean("custom") == true
    val hint = when {
        field == null -> if (activeAll.isNotEmpty()) "Toca Responder para continuar" else "No hay preguntas"
        fieldType == "external" -> "Abre el enlace y confirma"
        fieldType == "boolean" -> "Elige Sí o No"
        fieldType == "multiselect" -> if (fieldCustom) "Elige opciones o escribe otra" else "Elige una o varias opciones"
        fieldType == "number" || fieldType == "integer" -> "Escribe un número"
        fieldOptions.isNotEmpty() -> if (fieldCustom) "Elige una opción o escribe otra" else "Elige una opción"
        else -> "Escribe tu respuesta"
    }
    val formTitle = form.str("title") ?: "El modelo te pregunta"
    val shownProblem = submitError ?: (if (showProblem) problem else null)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
    ) {
        Column(Modifier.padding(6.dp).animateContentSize(tween(220))) {
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 2.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.QuestionAnswer, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(
                        formTitle,
                        style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (visibleFields.size > 1) "Pregunta ${currentStep + 1} de ${visibleFields.size} · $hint" else hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onCancel, enabled = !sending, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Close, "Cancelar encuesta", Modifier.size(18.dp))
                }
            }
            if (visibleFields.size > 1) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (i in visibleFields.indices) Box(
                        Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(
                            if (i <= currentStep) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    )
                }
            }
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState > initialState
                    val enter = slideInHorizontally(tween(220)) { if (forward) it / 4 else -it / 4 } +
                        fadeIn(tween(180))
                    val exit = slideOutHorizontally(tween(160)) { if (forward) -it / 5 else it / 5 } +
                        fadeOut(tween(120))
                    enter togetherWith exit
                },
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 260.dp),
                label = "formQuestion",
            ) { idx ->
                val f = visibleFields.getOrNull(idx)
                if (f == null) {
                    Text(
                        if (visibleFields.isEmpty() && activeAll.isNotEmpty())
                            "Solo faltan datos automáticos. Toca Responder para continuar."
                        else "No hay preguntas para responder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                } else {
                    val key = f.str("key").orEmpty()
                    val type = f.str("type") ?: "string"
                    val options = f.optJSONArray("options").objects()
                    val many = type == "multiselect"
                    val required = f.optBoolean("required")
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        f.str("title")?.let { title ->
                            Text(title + if (required) " *" else "",
                                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        val desc = f.str("description")
                        if (!desc.isNullOrBlank()) Text(desc, style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface)
                        when (type) {
                            "boolean" -> {
                                val chosen = values[key] as? Boolean
                                OptionCard("Sí", null, chosen == true, false) {
                                    if (chosen == true && !required) values.remove(key) else values[key] = true
                                }
                                OptionCard("No", null, chosen == false, false) {
                                    if (chosen == false && !required) values.remove(key) else values[key] = false
                                }
                            }
                            "number", "integer" -> {
                                val raw = values[key] as? String ?: ""
                                val bad = raw.isNotBlank() && (if (type == "integer") {
                                    val d = raw.trim().toDoubleOrNull()
                                    d == null || !d.isFinite() || d != d.toLong().toDouble()
                                } else raw.trim().toDoubleOrNull()?.isFinite() != true)
                                OutlinedTextField(
                                    value = raw,
                                    onValueChange = { values[key] = it },
                                    label = { Text("Respuesta") },
                                    placeholder = { Text(if (type == "integer") "Número entero" else "Número") },
                                    isError = bad,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = if (type == "integer") KeyboardType.Number else KeyboardType.Decimal
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            "external" -> {
                                val url = f.str("url")
                                if (!url.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = { runCatching { uriHandler.openUri(url) } },
                                        enabled = !sending,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { Text("Abrir enlace") }
                                    SelectionContainer {
                                        Text(url, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                val acknowledged = values[key] == true
                                OptionCard("Ya completé este paso", null, acknowledged, true) {
                                    if (acknowledged) values.remove(key) else values[key] = true
                                }
                            }
                            else -> {
                                if (options.isNotEmpty()) {
                                    val picked = (values[key] as? List<*>)?.filterIsInstance<String>().orEmpty()
                                    val toggleMulti: (String) -> Unit = { v ->
                                        val now = (values[key] as? List<*>)?.filterIsInstance<String>().orEmpty()
                                        val max = f.intValue("maxItems")
                                        val count = (answerFor(f) as? List<*>)?.size ?: 0
                                        val next = when {
                                            v in now -> now - v
                                            max != null && count >= max -> now
                                            else -> now + v
                                        }
                                        if (next.isEmpty()) values.remove(key) else values[key] = next
                                    }
                                    for (o in options) {
                                        val v = optionValue(o) ?: continue
                                        if (many) {
                                            OptionCard(o.str("label") ?: v, o.str("description"), v in picked, true) {
                                                toggleMulti(v)
                                            }
                                        } else {
                                            val selected = values[key] == v && customText[key].isNullOrBlank()
                                            OptionCard(o.str("label") ?: v, o.str("description"), selected, false) {
                                                if (selected && !required) values.remove(key) else values[key] = v
                                                customText.remove(key)
                                            }
                                        }
                                    }
                                    if (many) {
                                        val configured = options.mapNotNull { optionValue(it) }.toSet()
                                        for (v in picked.filter { it !in configured }) {
                                            OptionCard(v, null, true, true) { toggleMulti(v) }
                                        }
                                    }
                                }
                                if (options.isEmpty() || f.optBoolean("custom")) {
                                    val storeInCustom = options.isNotEmpty() || many
                                    val text = if (storeInCustom) customText[key].orEmpty() else values[key] as? String ?: ""
                                    OutlinedTextField(
                                        value = text,
                                        onValueChange = { nv ->
                                            if (storeInCustom) {
                                                customText[key] = nv
                                                if (options.isNotEmpty() && !many && nv.isNotBlank()) values.remove(key)
                                            } else values[key] = nv
                                        },
                                        label = {
                                            Text(when {
                                                many -> "Otra opción"
                                                options.isNotEmpty() -> "Otra respuesta"
                                                else -> "Tu respuesta"
                                            })
                                        },
                                        placeholder = {
                                            Text(f.str("placeholder") ?: when {
                                                many -> "Escribe otra opción…"
                                                options.isNotEmpty() -> "Escribe tu propia respuesta…"
                                                else -> "Escribe lo que quieras…"
                                            })
                                        },
                                        minLines = 1,
                                        maxLines = 4,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = when (f.str("format")) {
                                                "email" -> KeyboardType.Email
                                                "uri" -> KeyboardType.Uri
                                                else -> KeyboardType.Text
                                            }
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (shownProblem != null) Text(
                shownProblem, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onCancel, enabled = !sending) { Text("Cancelar") }
                if (currentStep > 0) TextButton(
                    onClick = {
                        step = (currentStep - 1).coerceAtLeast(0)
                        showProblem = false
                        submitError = null
                    },
                    enabled = !sending,
                ) { Text("Atrás") }
                Spacer(Modifier.weight(1f))
                Button(
                    enabled = !sending,
                    onClick = submit@{
                        if (currentStep < visibleFields.lastIndex) {
                            if (problem != null) {
                                submitError = null
                                showProblem = true
                            } else {
                                showProblem = false
                                submitError = null
                                step = currentStep + 1
                            }
                            return@submit
                        }
                        val activeNow = activeFields()
                        val visibleNow = activeNow.filter { !it.optBoolean("hidden") }
                        val bad = visibleNow.withIndex().firstOrNull { (_, f) -> fieldProblem(f) != null }
                        if (bad != null) {
                            submitError = null
                            showProblem = true
                            if (bad.index != currentStep) step = bad.index
                            return@submit
                        }
                        val hiddenBad = activeNow.firstOrNull {
                            it.optBoolean("hidden") && validateValue(it, effectiveAnswer(it)) != null
                        }
                        if (hiddenBad != null) {
                            showProblem = false
                            submitError = "Falta un dato obligatorio del formulario."
                            return@submit
                        }
                        val answer = JSONObject()
                        for (f in activeNow) {
                            val k = f.str("key") ?: continue
                            val v = if (f.optBoolean("hidden")) effectiveAnswer(f) else answerFor(f)
                            if (v == null) continue
                            if (v is List<*>) answer.put(k, JSONArray(v)) else answer.put(k, v)
                        }
                        showProblem = false
                        submitError = null
                        onAnswer(answer)
                    },
                ) {
                    Text(
                        when {
                            sending -> "Enviando…"
                            currentStep < visibleFields.lastIndex -> "Siguiente"
                            else -> "Responder"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionCard(label: String, description: String?, selected: Boolean, multi: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        ),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (multi) Checkbox(checked = selected, onCheckedChange = { onClick() })
            else RadioButton(selected = selected, onClick = onClick)
            Column(Modifier.padding(start = 4.dp, end = 8.dp).weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                )
                if (!description.isNullOrBlank()) Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
