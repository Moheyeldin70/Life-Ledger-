package com.example.data.local

import com.example.data.model.CustomTrackerRow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

/**
 * Pure Kotlin recursive-descent formula & relation evaluator for Custom Tracker calculated columns.
 *
 * Supported syntax:
 * - Arithmetic: +, -, *, /, %, parentheses (), unary -/+
 * - Comparisons: >, <, >=, <=, ==, != (returns 1.0 or 0.0)
 * - Column references: {qty} or qty (resolves numeric values, CHECK -> 1.0/0.0, or other FORMULA columns with cycle protection)
 * - Built-in functions:
 *   - SUM(a, b, ...)
 *   - AVG(a, b, ...)
 *   - MIN(a, b, ...)
 *   - MAX(a, b, ...)
 *   - ABS(x)
 *   - ROUND(x, decimals)
 *   - PCT(part, total) -> returns 0 if total == 0 else (part / total) * 100
 *   - IF(cond, thenVal, elseVal)
 *   - REL_COUNT(relationColKey) -> number of linked IDs/rows in the relation cell
 *   - REL_SUM(relationColKey, targetNumericColKey) -> sum of `targetNumericColKey` across linked rows in allRowsById
 */
sealed interface FormulaResult {
    data class Success(val value: Double) : FormulaResult
    data class Error(val reason: String) : FormulaResult
}

object FormulaEngine {

    private val SUPPORTED_FUNCTIONS = setOf(
        "SUM", "AVG", "MIN", "MAX", "ABS", "ROUND", "PCT", "IF", "REL_COUNT", "REL_SUM"
    )

    fun evaluateRowFormulaDetailed(
        expression: String,
        rowCells: Map<String, String>,
        columns: List<CustomColumnSpec>,
        allRowsById: Map<String, CustomTrackerRow> = emptyMap(),
        visitedCols: Set<String> = emptySet()
    ): FormulaResult {
        val trimmed = expression.trim()
        if (trimmed.isBlank()) return FormulaResult.Error("Formula is empty.")
        return try {
            val tokens = tokenize(trimmed)
            if (tokens.isEmpty()) return FormulaResult.Error("Formula contains no valid tokens.")
            val parser = Parser(
                tokens = tokens,
                rowCells = rowCells,
                columns = columns,
                allRowsById = allRowsById,
                visitedCols = visitedCols,
                strictErrors = true
            )
            val result = parser.parseExpression()
            if (result.isNaN() || result.isInfinite()) {
                FormulaResult.Error("Formula produced a non-finite number.")
            } else {
                FormulaResult.Success(result)
            }
        } catch (e: IllegalArgumentException) {
            FormulaResult.Error(e.message ?: "Invalid formula syntax.")
        } catch (e: ArithmeticException) {
            FormulaResult.Error(e.message ?: "Arithmetic error.")
        } catch (e: IllegalStateException) {
            FormulaResult.Error(e.message ?: "Invalid formula expression.")
        }
    }

    fun evaluateRowFormula(
        expression: String,
        rowCells: Map<String, String>,
        columns: List<CustomColumnSpec>,
        allRowsById: Map<String, CustomTrackerRow> = emptyMap(),
        visitedCols: Set<String> = emptySet()
    ): Double? {
        val trimmed = expression.trim()
        if (trimmed.isBlank()) return null
        return runCatching {
            val tokens = tokenize(trimmed)
            if (tokens.isEmpty()) return null
            val parser = Parser(
                tokens = tokens,
                rowCells = rowCells,
                columns = columns,
                allRowsById = allRowsById,
                visitedCols = visitedCols
            )
            val result = parser.parseExpression()
            if (result.isNaN() || result.isInfinite()) null else result
        }.getOrNull()
    }

    fun formatCalculatedValue(value: Double?): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "—"
        val roundedInt = round(value)
        return if (abs(value - roundedInt) < 1e-6) {
            roundedInt.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun computeRowCalculatedValues(
        rowCells: Map<String, String>,
        columns: List<CustomColumnSpec>,
        allRowsById: Map<String, CustomTrackerRow> = emptyMap()
    ): Map<String, Double?> {
        val out = linkedMapOf<String, Double?>()
        columns.filter { it.type == "FORMULA" }.forEach { col ->
            out[col.key] = evaluateRowFormula(
                expression = col.formula,
                rowCells = rowCells,
                columns = columns,
                allRowsById = allRowsById,
                visitedCols = setOf(col.key)
            )
        }
        return out
    }

    private sealed class Token {
        data class Number(val value: Double) : Token()
        data class Ident(val name: String) : Token()
        data class Op(val symbol: String) : Token()
        data object LParen : Token()
        data object RParen : Token()
        data object Comma : Token()
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = input.length
        while (i < n) {
            val c = input[i]
            when {
                c.isWhitespace() -> i++
                c == '(' -> {
                    tokens.add(Token.LParen)
                    i++
                }
                c == ')' -> {
                    tokens.add(Token.RParen)
                    i++
                }
                c == ',' -> {
                    tokens.add(Token.Comma)
                    i++
                }
                c == '{' -> {
                    val closeIdx = input.indexOf('}', i + 1)
                    if (closeIdx == -1) throw IllegalArgumentException("Unclosed brace")
                    val name = input.substring(i + 1, closeIdx).trim()
                    if (name.isNotEmpty()) tokens.add(Token.Ident(name))
                    i = closeIdx + 1
                }
                c.isDigit() || (c == '.' && i + 1 < n && input[i + 1].isDigit()) -> {
                    val start = i
                    var hasDot = c == '.'
                    i++
                    while (i < n) {
                        val ch = input[i]
                        if (ch.isDigit()) {
                            i++
                        } else if (ch == '.' && !hasDot) {
                            hasDot = true
                            i++
                        } else break
                    }
                    tokens.add(Token.Number(input.substring(start, i).toDouble()))
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    i++
                    while (i < n && (input[i].isLetterOrDigit() || input[i] == '_')) i++
                    tokens.add(Token.Ident(input.substring(start, i)))
                }
                c in listOf('>', '<', '=', '!') -> {
                    if (i + 1 < n && input[i + 1] == '=') {
                        tokens.add(Token.Op(input.substring(i, i + 2)))
                        i += 2
                    } else if (c == '=') {
                        tokens.add(Token.Op("=="))
                        i++
                    } else {
                        tokens.add(Token.Op(c.toString()))
                        i++
                    }
                }
                c in listOf('+', '-', '*', '/', '%') -> {
                    tokens.add(Token.Op(c.toString()))
                    i++
                }
                else -> i++ // ignore unknown char gracefully
            }
        }
        return tokens
    }

    private class Parser(
        private val tokens: List<Token>,
        private val rowCells: Map<String, String>,
        private val columns: List<CustomColumnSpec>,
        private val allRowsById: Map<String, CustomTrackerRow>,
        private val visitedCols: Set<String>,
        private val strictErrors: Boolean = false
    ) {
        private var pos = 0

        private fun peek(): Token? = tokens.getOrNull(pos)
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): Double {
            val v = parseComparison()
            if (strictErrors && peek() != null) {
                throw IllegalArgumentException("Unexpected trailing token in formula.")
            }
            return v
        }

        private fun parseComparison(): Double {
            var left = parseAdditive()
            while (true) {
                val op = (peek() as? Token.Op)?.symbol ?: break
                if (op !in listOf(">", "<", ">=", "<=", "==", "!=")) break
                consume()
                val right = parseAdditive()
                left = when (op) {
                    ">" -> if (left > right) 1.0 else 0.0
                    "<" -> if (left < right) 1.0 else 0.0
                    ">=" -> if (left >= right) 1.0 else 0.0
                    "<=" -> if (left <= right) 1.0 else 0.0
                    "==" -> if (abs(left - right) < 1e-9) 1.0 else 0.0
                    "!=" -> if (abs(left - right) >= 1e-9) 1.0 else 0.0
                    else -> left
                }
            }
            return left
        }

        private fun parseAdditive(): Double {
            var left = parseMultiplicative()
            while (true) {
                val op = (peek() as? Token.Op)?.symbol ?: break
                if (op != "+" && op != "-") break
                consume()
                val right = parseMultiplicative()
                left = if (op == "+") left + right else left - right
            }
            return left
        }

        private fun parseMultiplicative(): Double {
            var left = parseUnary()
            while (true) {
                val op = (peek() as? Token.Op)?.symbol ?: break
                if (op != "*" && op != "/" && op != "%") break
                consume()
                val right = parseUnary()
                left = when (op) {
                    "*" -> left * right
                    "/" -> if (abs(right) < 1e-12) {
                        if (strictErrors) throw ArithmeticException("Division by zero.") else 0.0
                    } else left / right
                    "%" -> if (abs(right) < 1e-12) {
                        if (strictErrors) throw ArithmeticException("Modulo by zero.") else 0.0
                    } else left % right
                    else -> left
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            val op = (peek() as? Token.Op)?.symbol
            if (op == "-") {
                consume()
                return -parseUnary()
            }
            if (op == "+") {
                consume()
                return parseUnary()
            }
            return parsePrimary()
        }

        private fun parsePrimary(): Double {
            val token = peek() ?: throw IllegalStateException("Unexpected end of formula")
            return when (token) {
                is Token.Number -> {
                    consume()
                    token.value
                }
                is Token.LParen -> {
                    consume()
                    val v = parseExpressionInternal()
                    if (peek() is Token.RParen) {
                        consume()
                    } else if (strictErrors) {
                        throw IllegalArgumentException("Missing closing parenthesis ')'.")
                    }
                    v
                }
                is Token.Ident -> {
                    consume()
                    if (peek() is Token.LParen) {
                        parseFunction(token.name.uppercase(Locale.US))
                    } else {
                        resolveColumnValue(token.name)
                    }
                }
                else -> throw IllegalStateException("Unexpected token: $token")
            }
        }

        private fun parseRawIdentifierArg(): String {
            val tok = peek()
            return if (tok is Token.Ident) {
                consume()
                tok.name
            } else {
                ""
            }
        }

        private fun parseFunction(name: String): Double {
            consume() // LParen
            // Special handling for REL_COUNT(relColKey) and REL_SUM(relColKey, targetColKey)
            if (name == "REL_COUNT") {
                val relKey = parseRawIdentifierArg()
                if (peek() is Token.RParen) consume()
                return linkedIdsFor(relKey).size.toDouble()
            }
            if (name == "REL_SUM") {
                val relKey = parseRawIdentifierArg()
                if (peek() is Token.Comma) consume()
                val targetCol = parseRawIdentifierArg()
                if (peek() is Token.RParen) consume()
                val ids = linkedIdsFor(relKey)
                return ids.sumOf { id ->
                    val targetRow = allRowsById[id] ?: return@sumOf 0.0
                    val parsed = SeedDataProvider.parseCellsJson(targetRow.cellsJson)
                    parsed[targetCol]?.toDoubleOrNull() ?: targetRow.numericValue
                }
            }

            val args = mutableListOf<Double>()
            if (peek() !is Token.RParen) {
                args.add(parseExpressionInternal())
                while (peek() is Token.Comma) {
                    consume()
                    args.add(parseExpressionInternal())
                }
            }
            if (peek() is Token.RParen) {
                consume()
            } else if (strictErrors) {
                throw IllegalArgumentException("Missing closing parenthesis ')' in $name().")
            }

            if (strictErrors && name !in SUPPORTED_FUNCTIONS) {
                throw IllegalArgumentException("Unknown function: $name")
            }

            return when (name) {
                "SUM" -> args.sum()
                "AVG" -> if (args.isEmpty()) 0.0 else args.average()
                "MIN" -> args.minOrNull() ?: 0.0
                "MAX" -> args.maxOrNull() ?: 0.0
                "ABS" -> abs(args.firstOrNull() ?: 0.0)
                "ROUND" -> {
                    val v = args.getOrElse(0) { 0.0 }
                    val digits = args.getOrElse(1) { 0.0 }.toInt().coerceIn(0, 6)
                    val factor = 10.0.pow(digits)
                    round(v * factor) / factor
                }
                "PCT" -> {
                    val part = args.getOrElse(0) { 0.0 }
                    val total = args.getOrElse(1) { 0.0 }
                    if (abs(total) < 1e-12) 0.0 else (part / total) * 100.0
                }
                "IF" -> {
                    val cond = args.getOrElse(0) { 0.0 }
                    if (abs(cond) >= 1e-9) args.getOrElse(1) { 0.0 } else args.getOrElse(2) { 0.0 }
                }
                else -> args.firstOrNull() ?: 0.0
            }
        }

        private fun parseExpressionInternal(): Double = parseComparison()

        private fun linkedIdsFor(colKey: String): List<String> {
            val raw = rowCells[colKey].orEmpty().trim()
            if (raw.isBlank()) return emptyList()
            return if (raw.startsWith("[")) {
                SeedDataProvider.parseStringListJson(raw)
            } else {
                raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
            }
        }

        private fun resolveColumnValue(colKey: String): Double {
            val col = columns.firstOrNull { it.key.equals(colKey, ignoreCase = true) }
                ?: columns.firstOrNull { it.label.equals(colKey, ignoreCase = true) }
            val resolvedKey = col?.key ?: colKey
            if (col != null && col.type == "FORMULA" && col.formula.isNotBlank()) {
                if (resolvedKey in visitedCols) {
                    if (strictErrors) {
                        throw IllegalStateException("Circular formula reference detected at '$resolvedKey'.")
                    }
                    return 0.0
                }
                val nested = evaluateRowFormulaDetailed(
                    expression = col.formula,
                    rowCells = rowCells,
                    columns = columns,
                    allRowsById = allRowsById,
                    visitedCols = visitedCols + resolvedKey
                )
                return when (nested) {
                    is FormulaResult.Success -> nested.value
                    is FormulaResult.Error -> if (strictErrors) throw IllegalStateException(nested.reason) else 0.0
                }
            }
            val raw = rowCells[resolvedKey] ?: rowCells[colKey] ?: ""
            return when {
                raw.equals("true", ignoreCase = true) -> 1.0
                raw.equals("false", ignoreCase = true) -> 0.0
                raw.startsWith("[") -> SeedDataProvider.parseStringListJson(raw).size.toDouble()
                else -> raw.trim().toDoubleOrNull() ?: 0.0
            }
        }
    }
}
