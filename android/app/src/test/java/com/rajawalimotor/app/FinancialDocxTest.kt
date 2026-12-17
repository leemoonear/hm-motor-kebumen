package com.rajawalimotor.app

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialDocxTest {
    private fun entriesOf(bytes: ByteArray): Map<String, String> {
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                entry = zip.nextEntry
            }
        }
        return entries
    }

    private fun assertWellFormed(entries: Map<String, String>) {
        val factory = DocumentBuilderFactory.newInstance()
        entries.forEach { (_, xml) ->
            factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }
    }

    @Test
    fun buildsValidDocxWithEscapedCellsAndTotals() {
        val bytes = FinancialDocx.build(
            headers = listOf("Jenis", "Tanggal", "Nominal", "Catatan"),
            rows = listOf(
                listOf<Any?>("Pemasukan", "2026-12-15 10:00:00", 150000, "Bayar <tunai> & \"lunas\""),
                listOf<Any?>("Pengeluaran", "2026-12-15 11:00:00", 40000, "Oli")
            ),
            amountColumnIndex = 2,
            periodLabel = "2026-12-01 s/d 2026-12-31"
        )
        val entries = entriesOf(bytes)
        assertEquals(setOf("[Content_Types].xml", "_rels/.rels", "word/document.xml"), entries.keys)
        assertWellFormed(entries)
        val document = entries.getValue("word/document.xml")
        assertTrue(document.contains("NEW RAJAWALI MOTOR"))
        assertTrue(document.contains("Bayar &lt;tunai&gt; &amp;"))
        assertTrue(document.contains("Rp 150.000"))
        assertTrue(document.contains("Total Pemasukan: Rp 150.000"))
        assertTrue(document.contains("Total Pengeluaran: Rp 40.000"))
        assertTrue(document.contains("Arus Kas Bersih: Rp 110.000"))
        assertTrue(document.contains("w:orient=\"landscape\""))
        assertTrue(document.contains("Dibuat oleh"))
    }

    @Test
    fun buildsValidDocxWithoutRows() {
        val entries = entriesOf(
            FinancialDocx.build(
                headers = listOf("Jenis", "Nominal"),
                rows = emptyList(),
                amountColumnIndex = 1,
                periodLabel = "2026-12-15 s/d 2026-12-15"
            )
        )
        assertWellFormed(entries)
        val document = entries.getValue("word/document.xml")
        assertTrue(document.contains("Total Pemasukan: Rp 0"))
        assertTrue(document.contains("Arus Kas Bersih: Rp 0"))
    }
}
