package com.example.calculator.domain

import com.example.calculator.model.AngleUnit
import com.example.calculator.model.EvaluationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

  private val engine = CalculatorEngine()

  @Test
  fun basicArithmetic_maintainsDecimalPrecision() {
    val result = engine.evaluate("0.1+0.2")
    assertTrue(result is EvaluationResult.Success)
    assertEquals("0.3", (result as EvaluationResult.Success).raw)
  }

  @Test
  fun operatorPrecedence_andParentheses_workCorrectly() {
    val result = engine.evaluate("2+3×(4−1)^2")
    assertTrue(result is EvaluationResult.Success)
    assertEquals("29", (result as EvaluationResult.Success).raw)
  }

  @Test
  fun implicitMultiplication_evaluatesProperly() {
    val result = engine.evaluate("2(3+4)")
    assertTrue(result is EvaluationResult.Success)
    assertEquals("14", (result as EvaluationResult.Success).raw)
  }

  @Test
  fun percentageSemantics_matchStandardCalculator() {
    val addPct = engine.evaluate("200+10%") as EvaluationResult.Success
    assertEquals("220", addPct.raw)

    val subPct = engine.evaluate("200−10%") as EvaluationResult.Success
    assertEquals("180", subPct.raw)

    val mulPct = engine.evaluate("200×10%") as EvaluationResult.Success
    assertEquals("20", mulPct.raw)

    val standalone = engine.evaluate("50%") as EvaluationResult.Success
    assertEquals("0.5", standalone.raw)
  }

  @Test
  fun scientificFunctions_respectDegAndRad() {
    val sin30 = engine.evaluate("sin(30)", AngleUnit.DEG) as EvaluationResult.Success
    assertEquals("0.5", sin30.raw)

    val cos90 = engine.evaluate("cos(90)", AngleUnit.DEG) as EvaluationResult.Success
    assertEquals("0", cos90.raw)

    val sqrt144 = engine.evaluate("√(144)", AngleUnit.DEG) as EvaluationResult.Success
    assertEquals("12", sqrt144.raw)

    val fact5 = engine.evaluate("5!", AngleUnit.DEG) as EvaluationResult.Success
    assertEquals("120", fact5.raw)
  }

  @Test
  fun divisionByZero_returnsError() {
    val result = engine.evaluate("42÷0")
    assertTrue(result is EvaluationResult.Error)
  }

  @Test
  fun formatting_addsThousandsSeparators() {
    val result = engine.evaluate("1234567+1") as EvaluationResult.Success
    assertEquals("1,234,568", result.formatted)
    assertEquals("1234568", result.raw)
  }
}
