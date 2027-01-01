package com.androidcode.app.data

internal class ThinkingText(val thoughts: List<String>, val answer: String, val open: Boolean)

private val THINK_OPEN = 60.toChar().toString() + "think" + 62.toChar().toString()
private val THINK_CLOSE = 60.toChar().toString() + "/think" + 62.toChar().toString()
private val THINKING_OPEN = 60.toChar().toString() + "thinking" + 62.toChar().toString()
private val THINKING_CLOSE = 60.toChar().toString() + "/thinking" + 62.toChar().toString()

internal fun splitThinking(raw: String): ThinkingText {
    val thoughts = mutableListOf<String>()
    val answer = StringBuilder()
    var rest = raw
    var open = false
    while (rest.isNotEmpty()) {
        val found = listOf(
            Triple(rest.indexOf(THINK_OPEN), THINK_OPEN.length, THINK_CLOSE),
            Triple(rest.indexOf(THINKING_OPEN), THINKING_OPEN.length, THINKING_CLOSE),
        ).filter { it.first >= 0 }.minByOrNull { it.first }
        if (found == null) {
            answer.append(rest)
            break
        }
        val at = found.first
        if (at > 0) answer.append(rest.substring(0, at))
        val after = rest.substring(at + found.second)
        val end = after.indexOf(found.third)
        if (end < 0) {
            thoughts += after
            open = true
            break
        }
        thoughts += after.substring(0, end)
        rest = after.substring(end + found.third.length)
    }
    var visible = answer.toString()
    visible = visible.replace(THINK_CLOSE, "").replace(THINKING_CLOSE, "")
    return ThinkingText(
        thoughts = thoughts.map { it.trim() }.filter { it.isNotEmpty() },
        answer = visible.trim(),
        open = open,
    )
}

internal fun visibleAnswerText(raw: String): String = splitThinking(raw).answer
