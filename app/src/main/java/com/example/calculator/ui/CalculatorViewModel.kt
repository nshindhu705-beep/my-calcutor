package com.example.calculator.ui

import androidx.lifecycle.ViewModel
import com.example.calculator.domain.CalculatorEngine
import com.example.calculator.model.AngleUnit
import com.example.calculator.model.CalculatorUiState
import com.example.calculator.model.EvaluationResult
import com.example.calculator.model.HistoryEntry
import com.example.calculator.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CalculatorViewModel(
  private val engine: CalculatorEngine = CalculatorEngine(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(CalculatorUiState())
  val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

  private var nextHistoryId = 1L

  fun onDigit(digit: String) {
    _uiState.update { state ->
      val baseExpr =
        if (state.justEvaluated) {
          ""
        } else {
          state.expression
        }

      // Replace standalone leading zero in current number token unless entering decimal
      val updated = replaceLeadingZero(baseExpr, digit)
      evaluateState(state.copy(expression = updated, justEvaluated = false))
    }
  }

  private fun replaceLeadingZero(expr: String, digit: String): String {
    if (expr.isEmpty()) return digit
    val lastToken = extractTrailingNumber(expr)
    if (lastToken == "0") {
      return expr.dropLast(1) + digit
    }
    return expr + digit
  }

  fun onDecimalPoint() {
    _uiState.update { state ->
      val baseExpr = if (state.justEvaluated) "" else state.expression
      val trailing = extractTrailingNumber(baseExpr)
      if (trailing.contains('.')) {
        return@update state
      }
      val needsLeadingZero =
        baseExpr.isEmpty() || !baseExpr.last().isDigit()
      val updated = if (needsLeadingZero) "${baseExpr}0." else "$baseExpr."
      evaluateState(state.copy(expression = updated, justEvaluated = false))
    }
  }

  fun onOperator(op: String) {
    _uiState.update { state ->
      val expr = state.expression
      if (expr.isEmpty()) {
        if (op == "−") {
          return@update evaluateState(state.copy(expression = "−", justEvaluated = false))
        }
        return@update state
      }

      val last = expr.last()
      val updated =
        when {
          last == '(' -> if (op == "−") "$expr−" else expr
          isBinaryOperator(last) -> {
            // Allow negative sign after ×, ÷, ^
            if (op == "−" && (last == '×' || last == '÷' || last == '^')) {
              "$expr−"
            } else if (expr.length >= 2 && last == '−' && isBinaryOperator(expr[expr.length - 2])) {
              expr.dropLast(2) + op
            } else if (expr.length == 1 && last == '−') {
              expr
            } else {
              expr.dropLast(1) + op
            }
          }
          last == '.' -> "${expr}0$op"
          else -> "$expr$op"
        }

      evaluateState(state.copy(expression = updated, justEvaluated = false))
    }
  }

  fun onFunction(functionToken: String) {
    _uiState.update { state ->
      val baseExpr = if (state.justEvaluated) "" else state.expression
      val updated = "$baseExpr$functionToken("
      evaluateState(state.copy(expression = updated, justEvaluated = false))
    }
  }

  fun onConstant(constant: String) {
    _uiState.update { state ->
      val baseExpr = if (state.justEvaluated) "" else state.expression
      val updated = "$baseExpr$constant"
      evaluateState(state.copy(expression = updated, justEvaluated = false))
    }
  }

  fun onOpenParen() {
    _uiState.update { state ->
      val baseExpr = if (state.justEvaluated) "" else state.expression
      evaluateState(state.copy(expression = "$baseExpr(", justEvaluated = false))
    }
  }

  fun onCloseParen() {
    _uiState.update { state ->
      val expr = state.expression
      val openCount = expr.count { it == '(' } - expr.count { it == ')' }
      if (openCount <= 0 || expr.isEmpty() || expr.last() == '(' || isBinaryOperator(expr.last())) {
        return@update state
      }
      evaluateState(state.copy(expression = "$expr)", justEvaluated = false))
    }
  }

  fun onSmartParenthesis() {
    _uiState.update { state ->
      if (state.justEvaluated) {
        return@update evaluateState(state.copy(expression = "(", justEvaluated = false))
      }
      val expr = state.expression
      val openCount = expr.count { it == '(' } - expr.count { it == ')' }
      val last = expr.lastOrNull()
      val shouldClose =
        openCount > 0 &&
          last != null &&
          (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '%' || last == '!')
      val updated = if (shouldClose) "$expr)" else "$expr("
      evaluateState(state.copy(expression = updated, justEvaluated = false))
    }
  }

  fun onPercent() {
    _uiState.update { state ->
      val expr = state.expression
      val last = expr.lastOrNull() ?: return@update state
      if (last.isDigit() || last == ')' || last == 'π' || last == 'e') {
        evaluateState(state.copy(expression = "$expr%", justEvaluated = false))
      } else {
        state
      }
    }
  }

  fun onFactorial() {
    _uiState.update { state ->
      val expr = state.expression
      val last = expr.lastOrNull() ?: return@update state
      if (last.isDigit() || last == ')') {
        evaluateState(state.copy(expression = "$expr!", justEvaluated = false))
      } else {
        state
      }
    }
  }

  fun onSquare() {
    _uiState.update { state ->
      val expr = state.expression
      val last = expr.lastOrNull() ?: return@update state
      if (last.isDigit() || last == ')' || last == 'π' || last == 'e') {
        evaluateState(state.copy(expression = "$expr^2", justEvaluated = false))
      } else {
        state
      }
    }
  }

  fun onReciprocal() {
    _uiState.update { state ->
      val expr = state.expression
      if (expr.isEmpty() || state.justEvaluated) {
        val target = if (expr.isEmpty()) "1÷" else "1÷($expr)"
        return@update evaluateState(state.copy(expression = target, justEvaluated = false))
      }
      val last = expr.last()
      val updated =
        if (last.isDigit() || last == ')' || last == 'π' || last == 'e') {
          "$expr^(−1)"
        } else {
          "${expr}1÷"
        }
      evaluateState(state.copy(expression = updated, justEvaluated = false))
    }
  }

  fun onToggleSign() {
    _uiState.update { state ->
      val expr = state.expression
      if (expr.isEmpty()) {
        return@update evaluateState(state.copy(expression = "(−", justEvaluated = false))
      }

      // If expression is a single signed number or ends with (-number, toggle cleanly
      if (expr.startsWith("−") && expr.drop(1).all { it.isDigit() || it == '.' }) {
        return@update evaluateState(state.copy(expression = expr.drop(1), justEvaluated = false))
      }

      val trailingNum = extractTrailingNumber(expr)
      if (trailingNum.isNotEmpty()) {
        val prefix = expr.dropLast(trailingNum.length)
        val updated =
          if (prefix.endsWith("(−")) {
            prefix.dropLast(2) + trailingNum
          } else {
            "$prefix(−$trailingNum"
          }
        return@update evaluateState(state.copy(expression = updated, justEvaluated = false))
      }

      val updated =
        if (expr.endsWith("(−")) expr.dropLast(2)
        else "$expr(−"
      evaluateState(state.copy(expression = updated, justEvaluated = false))
    }
  }

  fun onBackspace() {
    _uiState.update { state ->
      val expr = state.expression
      if (expr.isEmpty()) return@update state

      val functionSuffixes =
        listOf("asin(", "acos(", "atan(", "sqrt(", "sin(", "cos(", "tan(", "log(", "abs(", "ln(", "√(")
      val matchedSuffix = functionSuffixes.firstOrNull { expr.endsWith(it) }
      val updated =
        if (matchedSuffix != null) {
          expr.dropLast(matchedSuffix.length)
        } else {
          expr.dropLast(1)
        }
      evaluateState(state.copy(expression = updated, justEvaluated = false))
    }
  }

  fun onClear() {
    _uiState.update { state ->
      state.copy(
        expression = "",
        liveResult = "",
        errorMessage = null,
        justEvaluated = false,
      )
    }
  }

  fun onEquals() {
    _uiState.update { state ->
      if (state.expression.isEmpty()) return@update state

      when (val result = engine.evaluate(state.expression, state.angleUnit)) {
        is EvaluationResult.Success -> {
          val normalizedExpr = formatExpressionForDisplay(state.expression)
          val entry =
            HistoryEntry(
              id = nextHistoryId++,
              expression = normalizedExpr,
              formattedResult = result.formatted,
              rawResult = result.raw,
            )
          val newHistory =
            if (state.history.firstOrNull()?.expression == entry.expression &&
              state.history.firstOrNull()?.rawResult == entry.rawResult
            ) {
              state.history
            } else {
              (listOf(entry) + state.history).take(50)
            }

          state.copy(
            expression = result.raw.replace('-', '−'),
            liveResult = "",
            errorMessage = null,
            justEvaluated = true,
            history = newHistory,
          )
        }
        is EvaluationResult.Error -> {
          state.copy(
            errorMessage = result.message,
            liveResult = "",
          )
        }
        EvaluationResult.Empty -> state
      }
    }
  }

  fun onToggleScientific() {
    _uiState.update { it.copy(isScientificExpanded = !it.isScientificExpanded) }
  }

  fun onToggleInverseMode() {
    _uiState.update { it.copy(isInverseMode = !it.isInverseMode) }
  }

  fun onToggleAngleUnit() {
    _uiState.update { state ->
      val next = if (state.angleUnit == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG
      evaluateState(state.copy(angleUnit = next))
    }
  }

  fun onCycleThemeMode() {
    _uiState.update { state ->
      val next =
        when (state.themeMode) {
          ThemeMode.SYSTEM -> ThemeMode.DARK
          ThemeMode.DARK -> ThemeMode.LIGHT
          ThemeMode.LIGHT -> ThemeMode.SYSTEM
        }
      state.copy(themeMode = next)
    }
  }

  fun onSelectHistoryEntry(entry: HistoryEntry) {
    _uiState.update { state ->
      val expr = state.expression
      val last = expr.lastOrNull()
      val updated =
        if (expr.isNotEmpty() && !state.justEvaluated && (last == '(' || isBinaryOperator(last))) {
          expr + entry.rawResult.replace('-', '−')
        } else {
          entry.rawResult.replace('-', '−')
        }
      evaluateState(state.copy(expression = updated, justEvaluated = false))
    }
  }

  fun onReuseHistoryExpression(entry: HistoryEntry) {
    _uiState.update { state ->
      val cleanExpr = entry.expression.replace(",", "")
      evaluateState(state.copy(expression = cleanExpr, justEvaluated = false))
    }
  }

  fun onClearHistory() {
    _uiState.update { it.copy(history = emptyList()) }
  }

  fun formatExpressionForDisplay(expression: String): String =
    engine.formatExpressionForDisplay(expression)

  private fun evaluateState(state: CalculatorUiState): CalculatorUiState {
    if (state.expression.isEmpty()) {
      return state.copy(liveResult = "", errorMessage = null)
    }

    // Only show live preview when expression contains an operation/function/constant or differs from a plain number
    val hasOperatorOrFunc =
      state.expression.any {
        it in charArrayOf('+', '−', '×', '÷', '^', '%', '!', '(', 'π', 'e', '√') || it.isLetter()
      }
    if (!hasOperatorOrFunc) {
      return state.copy(liveResult = "", errorMessage = null)
    }

    return when (val eval = engine.evaluate(state.expression, state.angleUnit)) {
      is EvaluationResult.Success -> {
        state.copy(liveResult = eval.formatted, errorMessage = null)
      }
      is EvaluationResult.Error -> {
        // Don't flash errors mid-typing when user just typed an operator like "5+"
        val last = state.expression.lastOrNull()
        val isIncompleteTrailing =
          last != null && (isBinaryOperator(last) || last == '(' || last == '.')
        if (isIncompleteTrailing) {
          state.copy(liveResult = "", errorMessage = null)
        } else {
          state.copy(liveResult = "", errorMessage = eval.message)
        }
      }
      EvaluationResult.Empty -> state.copy(liveResult = "", errorMessage = null)
    }
  }

  private fun isBinaryOperator(ch: Char?): Boolean =
    ch == '+' || ch == '−' || ch == '-' || ch == '×' || ch == '*' || ch == '÷' || ch == '/' || ch == '^'

  private fun extractTrailingNumber(expr: String): String {
    var i = expr.length - 1
    while (i >= 0 && (expr[i].isDigit() || expr[i] == '.')) {
      i--
    }
    return expr.substring(i + 1)
  }
}
