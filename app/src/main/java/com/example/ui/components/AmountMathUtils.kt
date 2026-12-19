package com.example.ui.components

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Evaluates simple everyday math in amount inputs (e.g. "12.50 + 4.25", "45 / 2", "18.99 * 1.13").
 * Supports +, -, *, /, parentheses-free left-to-right with standard * and / precedence.
 * Returns null if the string cannot be parsed into a valid finite number.
 */
fun evaluateAmountExpression(raw: String): Double? {
    val cleaned = raw
        .replace("$", "")
        .replace(",", "")
        .replace("x", "*")
        .replace("X", "*")
        .replace("×", "*")
        .replace("÷", "/")
        .replace(" ", "")
        .trim()

    if (cleaned.isEmpty()) return null

    // Fast path for a plain decimal number
    cleaned.toDoubleOrNull()?.let { plain ->
        return if (plain.isFinite()) roundTwoDecimals(plain) else null
    }

    // Only allow digits, decimal point, and +, -, *, /
    if (cleaned.any { it !in "0123456789.+-*/" }) return null

    val tokens = mutableListOf<String>()
    val current = StringBuilder()
    for (i in cleaned.indices) {
        val c = cleaned[i]
        val isUnaryMinus = c == '-' && (i == 0 || cleaned[i - 1] in "+-*/")
        if (c in "0123456789." || isUnaryMinus) {
            current.append(c)
        } else if (c in "+-*/") {
            if (current.isEmpty()) return null
            tokens.add(current.toString())
            current.clear()
            tokens.add(c.toString())
        }
    }
    if (current.isNotEmpty()) {
        tokens.add(current.toString())
    }
    if (tokens.size < 3 || tokens.size % 2 == 0) return null

    // First pass: * and /
    val collapsed = mutableListOf<String>()
    var idx = 0
    while (idx < tokens.size) {
        val tok = tokens[idx]
        if (tok == "*" || tok == "/") {
            val left = collapsed.removeAt(collapsed.lastIndex).toDoubleOrNull() ?: return null
            val right = tokens.getOrNull(idx + 1)?.toDoubleOrNull() ?: return null
            val res = if (tok == "*") {
                left * right
            } else {
                if (right == 0.0) return null
                left / right
            }
            if (!res.isFinite()) return null
            collapsed.add(res.toString())
            idx += 2
        } else {
            collapsed.add(tok)
            idx += 1
        }
    }

    // Second pass: + and -
    var total = collapsed.firstOrNull()?.toDoubleOrNull() ?: return null
    var i = 1
    while (i < collapsed.size) {
        val op = collapsed[i]
        val rhs = collapsed.getOrNull(i + 1)?.toDoubleOrNull() ?: return null
        total = when (op) {
            "+" -> total + rhs
            "-" -> total - rhs
            else -> return null
        }
        if (!total.isFinite()) return null
        i += 2
    }
    return roundTwoDecimals(total)
}

/**
 * Returns true if the input contains an arithmetic operator (so UI can show "= $X.XX" preview).
 */
fun isMathExpression(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    return trimmed.drop(1).any { it in "+-*/xX×÷" }
}

private fun roundTwoDecimals(value: Double): Double {
    return (value * 100.0).roundToInt() / 100.0
}

fun formatExpressionPreview(value: Double): String {
    return "= $" + String.format(Locale.US, "%.2f", value)
}

/**
 * Converts a Material 3 DatePicker UTC midnight timestamp into local 12:00 PM on that same
 * calendar date so entries never drift to the previous day in negative UTC offsets.
 */
fun utcPickerMillisToLocalNoon(utcMillis: Long): Long {
    val utcCal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    val localCal = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.YEAR, utcCal.get(java.util.Calendar.YEAR))
        set(java.util.Calendar.MONTH, utcCal.get(java.util.Calendar.MONTH))
        set(java.util.Calendar.DAY_OF_MONTH, utcCal.get(java.util.Calendar.DAY_OF_MONTH))
        set(java.util.Calendar.HOUR_OF_DAY, 12)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    return localCal.timeInMillis
}
