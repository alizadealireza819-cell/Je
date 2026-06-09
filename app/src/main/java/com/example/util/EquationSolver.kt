package com.example.util

import kotlin.math.sqrt

object EquationSolver {

    sealed class Solution {
        data class LinearSolution(val x: Double) : Solution()
        data class QuadraticTwoRoots(val x1: Double, val x2: Double) : Solution()
        data class QuadraticOneRoot(val x: Double) : Solution()
        data class QuadraticComplexRoots(val realPart: Double, val imagPart: Double) : Solution()
        object InfiniteSolutions : Solution()
        object NoSolution : Solution()
    }

    // Solves Ax + B = 0
    fun solveLinear(a: Double, b: Double): Solution {
        if (a == 0.0) {
            return if (b == 0.0) Solution.InfiniteSolutions else Solution.NoSolution
        }
        return Solution.LinearSolution(-b / a)
    }

    // Solves Ax^2 + Bx + C = 0
    fun solveQuadratic(a: Double, b: Double, c: Double): Solution {
        if (a == 0.0) {
            return solveLinear(b, c)
        }
        val delta = b * b - 4 * a * c
        return when {
            delta > 0 -> {
                val r1 = (-b + sqrt(delta)) / (2 * a)
                val r2 = (-b - sqrt(delta)) / (2 * a)
                Solution.QuadraticTwoRoots(r1, r2)
            }
            delta == 0.0 -> {
                Solution.QuadraticOneRoot(-b / (2 * a))
            }
            else -> {
                // Complex roots
                val real = -b / (2 * a)
                val imag = sqrt(-delta) / (2 * a)
                Solution.QuadraticComplexRoots(real, imag)
            }
        }
    }
}
