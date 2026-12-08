package com.example.calculator.model

enum class AngleUnit {
  DEG,
  RAD,
}

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

data class HistoryEntry(
  val id: Long,
  val expression: String,
  val formattedResult: String,
  val rawResult: String,
)

sealed interface EvaluationResult {
  data object Empty : EvaluationResult

  data class Success(val formatted: String, val raw: String) : EvaluationResult

  data class Error(val message: String) : EvaluationResult
}

data class CalculatorUiState(
  val expression: String = "",
  val liveResult: String = "",
  val errorMessage: String? = null,
  val isScientificExpanded: Boolean = false,
  val isInverseMode: Boolean = false,
  val angleUnit: AngleUnit = AngleUnit.DEG,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val justEvaluated: Boolean = false,
  val history: List<HistoryEntry> = emptyList(),
  val memoryValue: String? = null,
)
