package com.example.locthongbao.util

import java.text.Normalizer

object NotificationMatcher {

    private val MARKS = Regex("\\p{Mn}+")
    private val EMOJI = Regex("[\\x{1F300}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2B50}\\x{2B55}]")
    private val DIGITS = Regex("\\d+([.,]\\d+)*")

    /**
     * Chuẩn hóa văn bản & Mặt nạ hóa các con số thành '#'
     * Ví dụ: "Giảm 50k cho đơn từ 200k 🔥" -> "giam #k cho don tu #k"
     */
    fun normalizeAndMask(text: String): String {
        if (text.isBlank()) return ""
        val noEmoji = text.replace(EMOJI, " ")
        val normalized = Normalizer.normalize(noEmoji.lowercase(), Normalizer.Form.NFD)
            .replace(MARKS, "")
            .replace('đ', 'd')
        val maskedDigits = normalized.replace(DIGITS, "#")
        return maskedDigits.replace(Regex("\\s+"), " ").trim()
    }

    /**
     * Tính độ tương đồng giữa 2 câu đã chuẩn hóa (Từ 0.0f đến 1.0f - tương ứng 0% đến 100%)
     */
    fun calculateSimilarity(str1: String, str2: String): Float {
        val norm1 = normalizeAndMask(str1)
        val norm2 = normalizeAndMask(str2)

        if (norm1.isBlank() || norm2.isBlank()) return 0f
        if (norm1 == norm2) return 1.0f

        val tokens1 = norm1.split(" ").filter { it.isNotBlank() }.toSet()
        val tokens2 = norm2.split(" ").filter { it.isNotBlank() }.toSet()

        if (tokens1.isEmpty() || tokens2.isEmpty()) return 0f

        val intersection = tokens1.intersect(tokens2).size
        val union = tokens1.union(tokens2).size

        if (union == 0) return 0f
        return intersection.toFloat() / union.toFloat()
    }
}