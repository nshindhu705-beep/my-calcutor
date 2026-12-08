package com.example.calculator.domain

import com.example.calculator.model.AngleUnit
import com.example.calculator.model.EvaluationResult
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

class CalculatorEngine {

  private val internalContext = MathContext(34, RoundingMode.HALF_UP)
  private val displayPrecision = 12

  fun evaluate(rawExpression: String, angleUnit: AngleUnit = AngleUnit.DEG): EvaluationResult {
    val trimmed = rawExpression.trim()
    if (trimmed.isEmpty()) return EvaluationResult.Empty

    return try {
      val normalized = normalizeExpression(trimmed)
      val tokens = tokenize(normalized)
      if (tokens.isEmpty()) return EvaluationResult.Empty

      val parser = Parser(tokens)
      val ast = parser.parseExpression()
      if (parser.hasRemaining()) {
        return EvaluationResult.Error("Syntax error")
      }

      val result = evalAst(ast, angleUnit)
      formatResult(result)
    } catch (e: CalcException) {
      EvaluationResult.Error(e.message ?: "Error")
    } catch (_: ArithmeticException) {
      EvaluationResult.Error("Math error")
    } catch (_: Exception) {
      EvaluationResult.Error("Invalid expression")
    }
  }

  private fun normalizeExpression(input: String): String {
    // Auto-close unmatched open parentheses if expression has trailing open groups
    var openCount = 0
    for (ch in input) {
      if (ch == '(') openCount++ else if (ch == ')' && openCount > 0) openCount--
    }
    return if (openCount > 0) input + ")".repeat(openCount) else input
  }

  private enum class TokenType {
    NUMBER,
    IDENT,
    PLUS,
    MINUS,
    MUL,
    DIV,
    POW,
    PERCENT,
    FACTORIAL,
    LPAREN,
    RPAREN,
  }

  private data class Token(val type: TokenType, val text: String)

  private fun tokenize(input: String): List<Token> {
    val raw = mutableListOf<Token>()
    var i = 0
    while (i < input.length) {
      val ch = input[i]
      when {
        ch.isWhitespace() || ch == ',' -> i++
        ch.isDigit() || ch == '.' -> {
          val start = i
          var hasDot = ch == '.'
          i++
          while (i < input.length) {
            val c = input[i]
            if (c.isDigit()) {
              i++
            } else if (c == '.' && !hasDot) {
              hasDot = true
              i++
            } else if ((c == 'E' || c == 'e') && i + 1 < input.length &&
              (input[i + 1].isDigit() || input[i + 1] == '+' || input[i + 1] == '-')
            ) {
              // Scientific notation literal like 1.5E-4
              i++
              if (input[i] == '+' || input[i] == '-') i++
              while (i < input.length && input[i].isDigit()) i++
              break
            } else {
              break
            }
          }
          val numText = input.substring(start, i)
          if (numText == ".") throw CalcException("Syntax error")
          raw.add(Token(TokenType.NUMBER, numText))
        }
        ch == 'π' -> {
          raw.add(Token(TokenType.IDENT, "π"))
          i++
        }
        ch == '√' -> {
          raw.add(Token(TokenType.IDENT, "sqrt"))
          i++
        }
        ch.isLetter() -> {
          val start = i
          while (i < input.length && input[i].isLetter()) i++
          val word = input.substring(start, i)
          raw.add(Token(TokenType.IDENT, word))
        }
        ch == '+' -> {
          raw.add(Token(TokenType.PLUS, "+"))
          i++
        }
        ch == '-' || ch == '−' -> {
          raw.add(Token(TokenType.MINUS, "-"))
          i++
        }
        ch == '*' || ch == '×' -> {
          raw.add(Token(TokenType.MUL, "*"))
          i++
        }
        ch == '/' || ch == '÷' -> {
          raw.add(Token(TokenType.DIV, "/"))
          i++
        }
        ch == '^' -> {
          raw.add(Token(TokenType.POW, "^"))
          i++
        }
        ch == '%' -> {
          raw.add(Token(TokenType.PERCENT, "%"))
          i++
        }
        ch == '!' -> {
          raw.add(Token(TokenType.FACTORIAL, "!"))
          i++
        }
        ch == '(' -> {
          raw.add(Token(TokenType.LPAREN, "("))
          i++
        }
        ch == ')' -> {
          raw.add(Token(TokenType.RPAREN, ")"))
          i++
        }
        else -> throw CalcException("Unexpected '$ch'")
      }
    }

    // Insert implicit multiplication tokens
    val result = mutableListOf<Token>()
    for (idx in raw.indices) {
      val current = raw[idx]
      if (idx > 0) {
        val prev = raw[idx - 1]
        val prevProducesValue =
          prev.type == TokenType.NUMBER ||
            prev.type == TokenType.RPAREN ||
            prev.type == TokenType.PERCENT ||
            prev.type == TokenType.FACTORIAL ||
            (prev.type == TokenType.IDENT && isConstant(prev.text))
        val currStartsValue =
          current.type == TokenType.NUMBER ||
            current.type == TokenType.LPAREN ||
            current.type == TokenType.IDENT
        if (prevProducesValue && currStartsValue) {
          result.add(Token(TokenType.MUL, "*"))
        }
      }
      result.add(current)
    }
    return result
  }

  private fun isConstant(ident: String): Boolean = ident == "π" || ident == "e" || ident == "pi"

  private sealed interface Expr {
    data class NumberLit(val value: BigDecimal) : Expr

    data class Constant(val name: String) : Expr

    data class UnaryOp(val op: Char, val operand: Expr) : Expr

    data class BinaryOp(val op: Char, val left: Expr, val right: Expr) : Expr

    data class Percent(val operand: Expr) : Expr

    data class Factorial(val operand: Expr) : Expr

    data class FuncCall(val name: String, val arg: Expr) : Expr
  }

  private inner class Parser(private val tokens: List<Token>) {
    private var pos = 0

    fun hasRemaining(): Boolean = pos < tokens.size

    private fun peek(): Token? = tokens.getOrNull(pos)

    private fun consume(): Token = tokens[pos++]

    fun parseExpression(): Expr {
      var left = parseTerm()
      while (true) {
        val t = peek() ?: break
        if (t.type == TokenType.PLUS || t.type == TokenType.MINUS) {
          consume()
          val right = parseTerm()
          left = Expr.BinaryOp(if (t.type == TokenType.PLUS) '+' else '-', left, right)
        } else {
          break
        }
      }
      return left
    }

    private fun parseTerm(): Expr {
      var left = parseUnary()
      while (true) {
        val t = peek() ?: break
        if (t.type == TokenType.MUL || t.type == TokenType.DIV) {
          consume()
          val right = parseUnary()
          left = Expr.BinaryOp(if (t.type == TokenType.MUL) '*' else '/', left, right)
        } else {
          break
        }
      }
      return left
    }

    private fun parseUnary(): Expr {
      val t = peek()
      if (t != null && (t.type == TokenType.PLUS || t.type == TokenType.MINUS)) {
        consume()
        val operand = parseUnary()
        return Expr.UnaryOp(if (t.type == TokenType.PLUS) '+' else '-', operand)
      }
      return parsePower()
    }

    private fun parsePower(): Expr {
      val base = parsePostfix()
      val t = peek()
      if (t != null && t.type == TokenType.POW) {
        consume()
        val exponent = parseUnary()
        return Expr.BinaryOp('^', base, exponent)
      }
      return base
    }

    private fun parsePostfix(): Expr {
      var expr = parsePrimary()
      while (true) {
        val t = peek() ?: break
        when (t.type) {
          TokenType.PERCENT -> {
            consume()
            expr = Expr.Percent(expr)
          }
          TokenType.FACTORIAL -> {
            consume()
            expr = Expr.Factorial(expr)
          }
          else -> return expr
        }
      }
      return expr
    }

    private fun parsePrimary(): Expr {
      val t = peek() ?: throw CalcException("Incomplete expression")
      return when (t.type) {
        TokenType.NUMBER -> {
          consume()
          val bd =
            t.text.toBigDecimalOrNull() ?: throw CalcException("Invalid number")
          Expr.NumberLit(bd)
        }
        TokenType.IDENT -> {
          consume()
          if (isConstant(t.text)) {
            Expr.Constant(t.text)
          } else {
            val next = peek()
            val arg =
              if (next != null && next.type == TokenType.LPAREN) {
                consume()
                val inner = parseExpression()
                if (peek()?.type != TokenType.RPAREN) {
                  throw CalcException("Missing ')'")
                }
                consume()
                inner
              } else {
                parseUnary()
              }
            Expr.FuncCall(t.text.lowercase(), arg)
          }
        }
        TokenType.LPAREN -> {
          consume()
          val inner = parseExpression()
          if (peek()?.type != TokenType.RPAREN) {
            throw CalcException("Missing ')'")
          }
          consume()
          inner
        }
        else -> throw CalcException("Syntax error")
      }
    }
  }

  private sealed interface CalcNum {
    fun toDouble(): Double

    fun toBigDecimal(): BigDecimal

    data class Exact(val value: BigDecimal) : CalcNum {
      override fun toDouble(): Double = value.toDouble()

      override fun toBigDecimal(): BigDecimal = value
    }

    data class Approx(val value: Double) : CalcNum {
      override fun toDouble(): Double = value

      override fun toBigDecimal(): BigDecimal {
        if (!value.isFinite()) throw CalcException("Overflow")
        return BigDecimal.valueOf(value)
      }
    }
  }

  private fun evalAst(expr: Expr, angleUnit: AngleUnit): CalcNum {
    return when (expr) {
      is Expr.NumberLit -> CalcNum.Exact(expr.value)
      is Expr.Constant ->
        when (expr.name) {
          "π",
          "pi" -> CalcNum.Approx(Math.PI)
          "e" -> CalcNum.Approx(Math.E)
          else -> throw CalcException("Unknown constant")
        }
      is Expr.UnaryOp -> {
        val v = evalAst(expr.operand, angleUnit)
        if (expr.op == '+') v
        else {
          when (v) {
            is CalcNum.Exact -> CalcNum.Exact(v.value.negate())
            is CalcNum.Approx -> CalcNum.Approx(-v.value)
          }
        }
      }
      is Expr.Percent -> {
        val v = evalAst(expr.operand, angleUnit)
        when (v) {
          is CalcNum.Exact ->
            CalcNum.Exact(v.value.divide(BigDecimal(100), internalContext))
          is CalcNum.Approx -> CalcNum.Approx(v.value / 100.0)
        }
      }
      is Expr.Factorial -> {
        val v = evalAst(expr.operand, angleUnit).toDouble()
        if (v < 0 || v != floor(v) || v > 170.0) {
          throw CalcException("Domain error")
        }
        val n = v.toInt()
        if (n <= 20) {
          var acc = BigDecimal.ONE
          for (i in 2..n) {
            acc = acc.multiply(BigDecimal(i))
          }
          CalcNum.Exact(acc)
        } else {
          var acc = 1.0
          for (i in 2..n) {
            acc *= i.toDouble()
          }
          CalcNum.Approx(acc)
        }
      }
      is Expr.BinaryOp -> evalBinary(expr, angleUnit)
      is Expr.FuncCall -> evalFunction(expr.name, evalAst(expr.arg, angleUnit), angleUnit)
    }
  }

  private fun evalBinary(expr: Expr.BinaryOp, angleUnit: AngleUnit): CalcNum {
    val left = evalAst(expr.left, angleUnit)

    // Standard calculator percentage semantics: A + B% = A + (A * B / 100), A - B% = A - (A * B / 100)
    if ((expr.op == '+' || expr.op == '-') && expr.right is Expr.Percent) {
      val percentFrac = evalAst(expr.right, angleUnit)
      return if (left is CalcNum.Exact && percentFrac is CalcNum.Exact) {
        val delta = left.value.multiply(percentFrac.value, internalContext)
        val res =
          if (expr.op == '+') left.value.add(delta, internalContext)
          else left.value.subtract(delta, internalContext)
        CalcNum.Exact(res)
      } else {
        val l = left.toDouble()
        val delta = l * percentFrac.toDouble()
        CalcNum.Approx(if (expr.op == '+') l + delta else l - delta)
      }
    }

    val right = evalAst(expr.right, angleUnit)
    return when (expr.op) {
      '+' ->
        if (left is CalcNum.Exact && right is CalcNum.Exact) {
          CalcNum.Exact(left.value.add(right.value, internalContext))
        } else {
          CalcNum.Approx(left.toDouble() + right.toDouble())
        }
      '-' ->
        if (left is CalcNum.Exact && right is CalcNum.Exact) {
          CalcNum.Exact(left.value.subtract(right.value, internalContext))
        } else {
          CalcNum.Approx(left.toDouble() - right.toDouble())
        }
      '*' ->
        if (left is CalcNum.Exact && right is CalcNum.Exact) {
          CalcNum.Exact(left.value.multiply(right.value, internalContext))
        } else {
          CalcNum.Approx(left.toDouble() * right.toDouble())
        }
      '/' -> {
        val rDouble = right.toDouble()
        if (rDouble == 0.0 || (right is CalcNum.Exact && right.value.compareTo(BigDecimal.ZERO) == 0)) {
          throw CalcException("Cannot divide by 0")
        }
        if (left is CalcNum.Exact && right is CalcNum.Exact) {
          CalcNum.Exact(left.value.divide(right.value, internalContext))
        } else {
          CalcNum.Approx(left.toDouble() / rDouble)
        }
      }
      '^' -> {
        if (left is CalcNum.Exact && right is CalcNum.Exact) {
          val expBd = right.value.stripTrailingZeros()
          if (expBd.scale() <= 0) {
            try {
              val expInt = expBd.intValueExact()
              if (expInt in -1000..1000) {
                return CalcNum.Exact(left.value.pow(expInt, internalContext))
              }
            } catch (_: ArithmeticException) {
              // Fall through to double pow
            }
          }
        }
        val base = left.toDouble()
        val exponent = right.toDouble()
        val res = base.pow(exponent)
        if (res.isNaN()) throw CalcException("Domain error")
        if (!res.isFinite()) throw CalcException("Overflow")
        CalcNum.Approx(res)
      }
      else -> throw CalcException("Unknown operator")
    }
  }

  private fun evalFunction(name: String, arg: CalcNum, angleUnit: AngleUnit): CalcNum {
    val x = arg.toDouble()
    val res =
      when (name) {
        "sin" -> {
          val rad = if (angleUnit == AngleUnit.DEG) Math.toRadians(x) else x
          snapTrig(sin(rad))
        }
        "cos" -> {
          val rad = if (angleUnit == AngleUnit.DEG) Math.toRadians(x) else x
          snapTrig(cos(rad))
        }
        "tan" -> {
          val rad = if (angleUnit == AngleUnit.DEG) Math.toRadians(x) else x
          val c = cos(rad)
          if (abs(c) < 1e-12) throw CalcException("Undefined")
          snapTrig(tan(rad))
        }
        "asin" -> {
          if (x < -1.0 || x > 1.0) throw CalcException("Domain error")
          val rad = asin(x)
          snapTrig(if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad)
        }
        "acos" -> {
          if (x < -1.0 || x > 1.0) throw CalcException("Domain error")
          val rad = acos(x)
          snapTrig(if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad)
        }
        "atan" -> {
          val rad = atan(x)
          snapTrig(if (angleUnit == AngleUnit.DEG) Math.toDegrees(rad) else rad)
        }
        "sqrt" -> {
          if (x < 0.0) throw CalcException("Domain error")
          sqrt(x)
        }
        "ln" -> {
          if (x <= 0.0) throw CalcException("Domain error")
          ln(x)
        }
        "log" -> {
          if (x <= 0.0) throw CalcException("Domain error")
          log10(x)
        }
        "exp" -> exp(x)
        "abs" -> {
          if (arg is CalcNum.Exact) return CalcNum.Exact(arg.value.abs())
          abs(x)
        }
        else -> throw CalcException("Unknown function")
      }
    if (res.isNaN()) throw CalcException("Domain error")
    if (!res.isFinite()) throw CalcException("Overflow")
    return CalcNum.Approx(res)
  }

  private fun snapTrig(value: Double): Double {
    return when {
      abs(value) < 1e-12 -> 0.0
      abs(value - 1.0) < 1e-12 -> 1.0
      abs(value + 1.0) < 1e-12 -> -1.0
      abs(value - 0.5) < 1e-12 -> 0.5
      abs(value + 0.5) < 1e-12 -> -0.5
      else -> value
    }
  }

  private fun formatResult(num: CalcNum): EvaluationResult {
    val bd =
      when (num) {
        is CalcNum.Exact -> num.value.round(MathContext(displayPrecision, RoundingMode.HALF_UP))
        is CalcNum.Approx -> {
          val d = num.value
          if (d.isNaN()) return EvaluationResult.Error("Domain error")
          if (!d.isFinite()) return EvaluationResult.Error("Overflow")
          if (d == 0.0) BigDecimal.ZERO
          else BigDecimal.valueOf(d).round(MathContext(11, RoundingMode.HALF_UP))
        }
      }

    val normalized =
      if (bd.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO
      else bd.stripTrailingZeros()

    val absVal = normalized.abs()
    val raw: String
    val formatted: String

    if (normalized.compareTo(BigDecimal.ZERO) != 0 &&
      (absVal >= BigDecimal("1E12") || absVal < BigDecimal("1E-8"))
    ) {
      val sci = normalized.round(MathContext(8, RoundingMode.HALF_UP)).stripTrailingZeros()
      raw = sci.toString().replace("+", "")
      formatted = raw
    } else {
      val plain = normalized.toPlainString()
      raw = plain
      formatted = addThousandsSeparators(plain)
    }

    return EvaluationResult.Success(formatted = formatted, raw = raw)
  }

  fun formatExpressionForDisplay(expression: String): String {
    if (expression.isEmpty()) return ""
    val sb = StringBuilder(expression.length + 8)
    var i = 0
    while (i < expression.length) {
      val ch = expression[i]
      if (ch.isDigit() || ch == '.') {
        val start = i
        while (i < expression.length && (expression[i].isDigit() || expression[i] == '.')) {
          i++
        }
        val numToken = expression.substring(start, i)
        sb.append(addThousandsSeparators(numToken))
      } else {
        sb.append(ch)
        i++
      }
    }
    return sb.toString()
  }

  private fun addThousandsSeparators(plainNumber: String): String {
    val sign = if (plainNumber.startsWith("-")) "-" else ""
    val unsigned = if (sign.isNotEmpty()) plainNumber.substring(1) else plainNumber
    val dotIndex = unsigned.indexOf('.')
    val intPart = if (dotIndex >= 0) unsigned.substring(0, dotIndex) else unsigned
    val fracPart = if (dotIndex >= 0) unsigned.substring(dotIndex) else ""

    if (intPart.length <= 3) return plainNumber

    val grouped = StringBuilder()
    var count = 0
    for (idx in intPart.length - 1 downTo 0) {
      grouped.append(intPart[idx])
      count++
      if (count % 3 == 0 && idx > 0) {
        grouped.append(',')
      }
    }
    return sign + grouped.reverse().toString() + fracPart
  }

  private class CalcException(message: String) : RuntimeException(message)
}
