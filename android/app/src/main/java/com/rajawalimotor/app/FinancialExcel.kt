package com.rajawalimotor.app

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Minimal professional .xlsx writer (OOXML, no external dependency).
 *
 * Layout: workshop title block, period/creation lines, styled header row,
 * bordered data rows, SUMIF total rows (formulas, not hard-coded sums),
 * freeze panes below the header, AutoFilter, and fit-to-page print setup.
 * Cell values are passed through unchanged (numbers stay numeric).
 */
object FinancialExcel {
    private const val SHEET = "Laporan Keuangan"
    private val WIDTHS = listOf(13, 19, 17, 15, 15, 15, 12, 16, 34)

    fun build(
        headers: List<String>,
        rows: List<List<Any?>>,
        amountColumnIndex: Int,
        periodLabel: String,
        createdLabel: String,
        incomeLabel: String = "Pemasukan",
        expenseLabel: String = "Pengeluaran",
        incomeTotalLabel: String = "Total Pemasukan",
        expenseTotalLabel: String = "Total Pengeluaran",
        balanceLabel: String = "Saldo (Pemasukan - Pengeluaran)",
        openingBalance: Double? = null,
        closingBalance: Double? = null
    ): ByteArray {
        val cols = headers.size
        val lastCol = columnLetter(cols - 1)
        val headerRow = 6
        val firstDataRow = headerRow + 1
        // Periode tanpa transaksi: jangan hasilkan rentang SUMIF terbalik (A7:A6).
        val lastDataRow = firstDataRow + maxOf(rows.size - 1, 0)
        val amountCol = columnLetter(amountColumnIndex)
        val incomeTotalRow = lastDataRow + 1
        val expenseTotalRow = lastDataRow + 2
        val balanceRow = lastDataRow + 3
        val hasReconciliation = openingBalance != null && closingBalance != null
        val openingRow = balanceRow + 1
        val closingRow = balanceRow + 2
        val lastRow = if (hasReconciliation) closingRow else balanceRow

        fun esc(s: String): String = s
            .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&apos;")

        fun cell(ref: String, style: Int, value: Any?): String {
            if (value == null) return "<c r=\"$ref\" s=\"$style\"/>"
            return when (value) {
                is Number -> "<c r=\"$ref\" s=\"$style\"><v>${value}</v></c>"
                else -> "<c r=\"$ref\" s=\"$style\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${esc(value.toString())}</t></is></c>"
            }
        }

        // Cache ditulis sama dengan hasil formula agar benar sebelum recalc.
        fun formulaCell(ref: String, style: Int, formula: String, cached: Double): String =
            "<c r=\"$ref\" s=\"$style\"><f>${esc(formula)}</f><v>$cached</v></c>"

        val body = StringBuilder()
        // Title block (merged across all columns)
        body.append(rowXml(1, 24, cell("A1", 1, "NEW RAJAWALI MOTOR")))
        body.append(rowXml(2, 16, cell("A2", 2, "Laporan Keuangan")))
        body.append(rowXml(3, 14, cell("A3", 2, "Periode: $periodLabel")))
        body.append(rowXml(4, 14, cell("A4", 2, "Tanggal dibuat: $createdLabel")))
        body.append("<row r=\"5\" ht=\"6\" customHeight=\"1\"/>")
        // Header row
        val headerCells = headers.mapIndexed { idx, h -> cell("${columnLetter(idx)}$headerRow", 3, h) }
        body.append(rowXml(headerRow, 20, headerCells.joinToString("")))
        // Data rows
        rows.forEachIndexed { rIdx, row ->
            val rn = firstDataRow + rIdx
            val cells = (0 until cols).map { cIdx ->
                val v = row.getOrNull(cIdx)
                cell("${columnLetter(cIdx)}$rn", if (cIdx == amountColumnIndex) 5 else 4, v)
            }
            body.append(rowXml(rn, 0, cells.joinToString("")))
        }
        // Total rows (amount in amount column, label merged over the rest)
        val incomeCached = rows.sumOf { row ->
            val value = row.getOrNull(amountColumnIndex)
            if (row.firstOrNull() == incomeLabel && value is Number) value.toDouble() else 0.0
        }
        val expenseCached = rows.sumOf { row ->
            val value = row.getOrNull(amountColumnIndex)
            if (row.firstOrNull() == expenseLabel && value is Number) value.toDouble() else 0.0
        }
        fun totalRow(rn: Int, label: String, formula: String?, cached: Double) {
            val cells = mutableListOf(cell("A$rn", 6, label))
            for (c in 1 until cols) cells += cell("${columnLetter(c)}$rn", 6, null)
            cells[amountColumnIndex] = if (formula != null) formulaCell("$amountCol$rn", 7, formula, cached)
                else cell("$amountCol$rn", 7, cached)
            body.append(rowXml(rn, 18, cells.joinToString("")))
        }
        totalRow(
            incomeTotalRow, incomeTotalLabel,
            "SUMIF(\$A\$$firstDataRow:\$A\$$lastDataRow,\"$incomeLabel\",\$${amountCol}\$$firstDataRow:\$${amountCol}\$$lastDataRow)",
            incomeCached
        )
        totalRow(
            expenseTotalRow, expenseTotalLabel,
            "SUMIF(\$A\$$firstDataRow:\$A\$$lastDataRow,\"$expenseLabel\",\$${amountCol}\$$firstDataRow:\$${amountCol}\$$lastDataRow)",
            expenseCached
        )
        totalRow(balanceRow, balanceLabel, "${amountCol}$incomeTotalRow-${amountCol}$expenseTotalRow", incomeCached - expenseCached)
        if (hasReconciliation && openingBalance != null && closingBalance != null) {
            // Sama dengan PDF/Word: saldo awal = saldo akhir - pemasukan + pengeluaran.
            totalRow(openingRow, "Saldo Awal Periode", null, openingBalance)
            totalRow(closingRow, "Saldo Akhir Periode", "$amountCol$openingRow+$amountCol$balanceRow", closingBalance)
        }

        val merges = (1..4).joinToString("") { n -> "<mergeCell ref=\"A$n:$lastCol$n\"/>" }
        val colsXml = WIDTHS.ifEmpty { List(cols) { 14 } }.take(cols).mapIndexed { i, w ->
            "<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"$w\" customWidth=\"1\"/>"
        }.joinToString("")

        val sheetXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<dimension ref="A1:$lastCol$lastRow"/>
<sheetViews><sheetView workbookViewId="0"><pane ySplit="$headerRow" topLeftCell="A${headerRow + 1}" activePane="bottomLeft" state="frozen"/><selection pane="bottomLeft" activeCell="A${headerRow + 1}" sqref="A${headerRow + 1}"/></sheetView></sheetViews>
<sheetFormatPr defaultRowHeight="15"/>
<cols>$colsXml</cols>
<sheetData>$body</sheetData>
<autoFilter ref="A$headerRow:$lastCol$lastDataRow"/>
<mergeCells count="4">$merges</mergeCells>
<pageMargins left="0.35" right="0.35" top="0.5" bottom="0.5" header="0.3" footer="0.3"/>
<pageSetup paperSize="9" orientation="landscape" fitToWidth="1" fitToHeight="0"/>
<sheetPr><pageSetUpPr fitToPage="1"/></sheetPr>
</worksheet>"""

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entry("[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>""")
            entry("_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
            entry("xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="${esc(SHEET)}" sheetId="1" r:id="rId1"/></sheets><definedNames><definedName name="Print_Titles" localSheetId="0">'Laporan Keuangan'!${'$'}${headerRow}:${'$'}${headerRow}</definedName><definedName name="Print_Area" localSheetId="0">'Laporan Keuangan'!${'$'}A${'$'}1:${'$'}${lastCol}${'$'}${lastRow}</definedName></definedNames><calcPr fullCalcOnLoad="1"/></workbook>""")
            entry("xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""")
            entry("xl/styles.xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><numFmts count="1"><numFmt numFmtId="164" formatCode="#,##0"/></numFmts><fonts count="5"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font><font><b/><sz val="16"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font><font><sz val="10"/><color rgb="FF595959"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts><fills count="5"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF141414"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFC40023"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFF2F2F2"/></patternFill></fill></fills><borders count="2"><border/><border><left style="thin"><color rgb="FFD9D9D9"/></left><right style="thin"><color rgb="FFD9D9D9"/></right><top style="thin"><color rgb="FFD9D9D9"/></top><bottom style="thin"><color rgb="FFD9D9D9"/></bottom></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="8"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="2" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/><xf numFmtId="0" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="0" fontId="1" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/><xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/><xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/><xf numFmtId="0" fontId="4" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/><xf numFmtId="164" fontId="4" fillId="4" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>""")
            entry("xl/worksheets/sheet1.xml", sheetXml)
        }
        return out.toByteArray()
    }

    private fun rowXml(r: Int, height: Int, inner: String): String =
        if (height > 0) "<row r=\"$r\" ht=\"$height\" customHeight=\"1\">$inner</row>" else "<row r=\"$r\">$inner</row>"

    private fun columnLetter(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A' + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.toString()
    }
}
