package com.rajawalimotor.app

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialExcelTest {
    @Test
    fun buildsValidXlsxWithFormulasFreezeAndFilter() {
        val bytes = FinancialExcel.build(
            headers = listOf("Jenis", "Tanggal", "Nominal"),
            rows = listOf(
                listOf<Any?>("Pemasukan", "2026-12-15", 150000),
                listOf<Any?>("Pengeluaran", "2026-12-15", 40000),
                listOf<Any?>("Pemasukan", "2026-12-16", 50000)
            ),
            amountColumnIndex = 2,
            periodLabel = "2026-12-01 s/d 2026-12-31",
            createdLabel = "2026-12-15"
        )
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                entry = zip.nextEntry
            }
        }
        assertEquals(
            setOf(
                "[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels", "xl/styles.xml", "xl/worksheets/sheet1.xml"
            ),
            entries.keys
        )
        val sheet = entries.getValue("xl/worksheets/sheet1.xml")
        // Well-formed XML for every part
        val factory = DocumentBuilderFactory.newInstance()
        entries.forEach { (_, xml) ->
            factory.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }
        assertTrue(sheet.contains("NEW RAJAWALI MOTOR"))
        assertTrue(sheet.contains("SUMIF"))
        assertTrue(sheet.contains("150000"))
        assertTrue(sheet.contains("state=\"frozen\""))
        assertTrue(sheet.contains("<autoFilter"))
        assertTrue(sheet.contains("mergeCell"))
    }
}
