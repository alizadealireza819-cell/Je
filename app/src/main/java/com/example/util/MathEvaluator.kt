package com.example.util

import kotlin.math.*

object MathEvaluator {

    fun evaluate(expression: String, isDegree: Boolean = true): Double {
        val normalized = normalizeExpression(expression)
        return Parser(normalized, isDegree).parse()
    }

    private fun normalizeExpression(expr: String): String {
        var str = expr
            .replace(" ", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "3.141592653589793")
            .replace("e", "2.718281828459045")

        // Support Persian/Arabic digits
        val farsiDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val arabicDigits = charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9')
        for (i in 0..9) {
            str = str.replace(farsiDigits[i].toString(), arabicDigits[i].toString())
        }

        // Support square root notation: replace √number or √(expr)
        // We will preprocess √ to a standard function call sqrt
        // If we see √ followed by digit/dot without parenthesis, we wrap it in sqrt(...)
        // But the parser can also handle √ natively as a unary prefix operator! That's even cleaner!
        // We'll replace '√' with 'sqrt' for parser simplicity.
        str = str.replace("√", "sqrt")

        return str
    }

    // Helper for Factorial
    fun factorial(n: Double): Double {
        if (n < 0) return Double.NaN
        if (n == 0.0 || n == 1.0) return 1.0
        // If n is integer, compute exactly
        if (n == floor(n)) {
            var res = 1.0
            for (i in 2..n.toInt()) {
                res *= i
                if (res.isInfinite()) return Double.POSITIVE_INFINITY
            }
            return res
        }
        // Fallback or gamma function approximation (not strictly required for integer-mostly calculators, but nice)
        // Let's do simple integer Stirling approximation or just limit to integer factorial
        return Double.NaN
    }

    private class Parser(val str: String, val isDegree: Boolean) {
        var pos = -1
        var ch = 0

        fun nextChar() {
            ch = if (++pos < str.length) str[pos].toInt() else -1
        }

        fun eat(charToEat: Int): Boolean {
            while (ch == ' '.toInt()) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) throw RuntimeException("کاراکتر غیرمنتظره: " + ch.toChar())
            return x
        }

        // Grammar:
        // expression = term | expression `+` term | expression `-` term
        // term = factor | term `*` factor | term `/` factor
        // factor = `+` factor | `-` factor | power
        // power = primary | primary `^` factor
        // primary = number | parentheses | function_call | constant
        // parsing left-to-right with proper operator precedence

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                if (eat('+'.toInt())) x += parseTerm() // addition
                else if (eat('-'.toInt())) x -= parseTerm() // subtraction
                else return x
            }
        }

        fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                if (eat('*'.toInt())) x *= parseFactor() // multiplication
                else if (eat('/'.toInt())) {
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("تقسیم بر صفر امکانپذیر نیست")
                    x /= divisor // division
                } else return x
            }
        }

        fun parseFactor(): Double {
            if (eat('+'.toInt())) return parseFactor() // unary plus
            if (eat('-'.toInt())) return -parseFactor() // unary minus

            var x = parsePower()

            // Postfix operators like % or !
            while (true) {
                if (eat('%'.toInt())) {
                    x *= 0.01
                } else if (eat('!'.toInt())) {
                    x = factorial(x)
                } else {
                    break
                }
            }

            return x
        }

        fun parsePower(): Double {
            var x = parsePrimary()
            if (eat('^'.toInt())) {
                x = x.pow(parseFactor())
            }
            return x
        }

        fun parsePrimary(): Double {
            val startPos = this.pos
            if (eat('('.toInt())) { // parentheses
                val x = parseExpression()
                eat(')'.toInt())
                return x
            }

            if ((ch >= '0'.toInt() && ch <= '9'.toInt()) || ch == '.'.toInt()) { // numbers
                while ((ch >= '0'.toInt() && ch <= '9'.toInt()) || ch == '.'.toInt()) nextChar()
                return str.substring(startPos, this.pos).toDouble()
            }

            if (ch >= 'a'.toInt() && ch <= 'z'.toInt()) { // functions
                while (ch >= 'a'.toInt() && ch <= 'z'.toInt()) nextChar()
                val func = str.substring(startPos, this.pos)
                val arg = parsePrimary() // Parse argument, which is expected to be nested under parenthesis style or expression
                
                return when (func) {
                    "sqrt" -> sqrt(arg)
                    "sin" -> {
                        val radian = if (isDegree) Math.toRadians(arg) else arg
                        sin(radian)
                    }
                    "cos" -> {
                        val radian = if (isDegree) Math.toRadians(arg) else arg
                        cos(radian)
                    }
                    "tan" -> {
                        val radian = if (isDegree) Math.toRadians(arg) else arg
                        tan(radian)
                    }
                    "log" -> log10(arg)
                    "ln" -> ln(arg)
                    else -> throw RuntimeException("تابع ناشناخته: $func")
                }
            }

            throw RuntimeException("فرمول نامعتبر")
        }
    }
}
