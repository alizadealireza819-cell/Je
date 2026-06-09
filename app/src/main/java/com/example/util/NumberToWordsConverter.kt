package com.example.util

import kotlin.math.absoluteValue

object NumberToWordsConverter {

    private val YEKAN = arrayOf("", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه")
    private val DAHAN_TEEN = arrayOf("ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده")
    private val DAHGAN = arrayOf("", "ده", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود")
    private val SADGAN = arrayOf("", "صد", "دویست", "سیصد", "چهارصد", "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد")
    private val GROUPS = arrayOf("", "هزار", "میلیون", "میلیارد", "تریلیون")

    fun convert(number: Double): String {
        if (number == 0.0) return "صفر"
        
        // Split into integer and decimal parts
        val isNegative = number < 0
        val absNum = number.absoluteValue
        val intPart = absNum.toLong()
        val decimalPart = ((absNum - intPart) * 100).toInt() // up to 2 decimal places

        val intWords = convertLong(intPart)
        val decimalWords = if (decimalPart > 0) {
            val decText = convertLong(decimalPart.toLong())
            "و $decText صدم"
        } else {
            ""
        }

        val prefix = if (isNegative) "منفی " else ""
        return "$prefix$intWords $decimalWords".trim()
    }

    private fun convertLong(number: Long): String {
        if (number == 0L) return ""
        
        var tempNum = number
        val parts = mutableListOf<String>()
        var groupIndex = 0

        while (tempNum > 0) {
            val chunk = (tempNum % 1000).toInt()
            if (chunk > 0) {
                val chunkText = convertThreeDigits(chunk)
                val groupText = GROUPS[groupIndex]
                val item = if (groupText.isEmpty()) chunkText else "$chunkText $groupText"
                parts.add(0, item)
            }
            tempNum /= 1000
            groupIndex++
        }

        return parts.joinToString(" و ")
    }

    private fun convertThreeDigits(num: Int): String {
        val s = num / 100
        val d = (num % 100) / 10
        val y = num % 10

        val parts = mutableListOf<String>()

        if (s > 0) {
            parts.add(SADGAN[s])
        }

        if (d == 1) {
            parts.add(DAHAN_TEEN[y])
        } else {
            if (d > 1) {
                parts.add(DAHGAN[d])
            }
            if (y > 0) {
                parts.add(YEKAN[y])
            }
        }

        return parts.joinToString(" و ")
    }
}
