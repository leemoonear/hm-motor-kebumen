package com.rajawalimotor.app

import org.junit.Assert.assertTrue
import org.junit.Test

class FaqBotTest {
    @Test
    fun answersCommonQuestionsAndUnrecognizedMessages() {
        assertTrue(FaqBot.reply("Kendaraan apa saja yang bisa diservis?").contains("mobil pribadi"))
        assertTrue(FaqBot.reply("Apa yang perlu disiapkan sebelum servis?").contains("Siapkan data kendaraan"))
        assertTrue(FaqBot.reply("Jam operasional?").contains("Senin–Sabtu"))
        assertTrue(FaqBot.reply("Pertanyaan lainnya").contains("Saya bisa membantu pertanyaan umum"))
    }
}
