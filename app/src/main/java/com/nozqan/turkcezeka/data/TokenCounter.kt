package com.nozqan.turkcezeka.data

object TokenCounter {
    fun estimate(text: String): Int = maxOf(1, (text.length + 3) / 4)
}
