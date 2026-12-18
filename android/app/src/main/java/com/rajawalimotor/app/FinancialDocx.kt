package com.rajawalimotor.app

import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Minimal .docx writer (landscape A4, OOXML WordprocessingML, no dependency).
 *
 * Mirrors the web src/lib/financial-docx.ts: title block, period line,
 * shaded header row, bordered table, cash totals and a signature line.
 * Values pass through unchanged.
 */
object FinancialDocx {
    // Lebar kolom (twips) berjumlah 15398 = lebar isi A4 landscape dikurangi margin 720+720.
    private val WIDTHS = listOf(1100, 1500, 1500, 1500, 1700, 1500, 1300, 1200, 1400, 2698)
    private val CONTROL_CHARS = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")

    private fun esc(value: String): String = value
        .replace(CONTROL_CHARS, "")
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun rupiah(value: Double): String =
        "Rp " + java.text.NumberFormat.getNumberInstance(Locale("id", "ID")).format(value)

    // Urutan elemen rPr mengikuti skema OOXML: rFonts, b, color, sz, szCs.
    private fun paragraph(
        text: String,
        bold: Boolean = false,
        size: Int = 18,
        color: String = "17202A",
        align: String = "left"
    ): String =
        "<w:p><w:pPr><w:spacing w:before=\"40\" w:after=\"80\"/><w:jc w:val=\"$align\"/></w:pPr>" +
            "<w:r><w:rPr><w:rFonts w:ascii=\"Calibri\" w:hAnsi=\"Calibri\"/>${if (bold) "<w:b/>" else ""}" +
            "<w:color w:val=\"$color\"/><w:sz w:val=\"$size\"/><w:szCs w:val=\"$size\"/></w:rPr>" +
            "<w:t xml:space=\"preserve\">${esc(text)}</w:t></w:r></w:p>"

    fun build(
        headers: List<String>,
        rows: List<List<Any?>>,
        amountColumnIndex: Int,
        periodLabel: String,
        openingBalance: Double? = null,
        closingBalance: Double? = null
    ): ByteArray {
        fun total(kind: String): Double = rows.sumOf { row ->
            val value = row.getOrNull(amountColumnIndex)
            if (row.firstOrNull() == kind && value is Number) value.toDouble() else 0.0
        }
        val income = total("Pemasukan")
        val expense = total("Pengeluaran")

        fun cell(value: String, index: Int, header: Boolean, shaded: Boolean): String {
            val fill = when {
                header -> "<w:shd w:val=\"clear\" w:fill=\"C40023\"/>"
                shaded -> "<w:shd w:val=\"clear\" w:fill=\"F5F6F8\"/>"
                else -> ""
            }
            val align = if (index == amountColumnIndex) "right" else "left"
            return "<w:tc><w:tcPr><w:tcW w:w=\"${WIDTHS.getOrElse(index) { 1600 }}\" w:type=\"dxa\"/>$fill</w:tcPr>" +
                paragraph(value, header, 16, if (header) "FFFFFF" else "17202A", align) + "</w:tc>"
        }

        fun line(cells: List<String>, header: Boolean = false, shaded: Boolean = false): String =
            "<w:tr><w:trPr><w:cantSplit/>${if (header) "<w:tblHeader/>" else ""}</w:trPr>" +
                cells.mapIndexed { index, value -> cell(value, index, header, shaded) }.joinToString("") + "</w:tr>"

        val borders = listOf("top", "left", "bottom", "right", "insideH", "insideV")
            .joinToString("") { side -> "<w:$side w:val=\"single\" w:sz=\"4\" w:color=\"999999\"/>" }
        val headerRow = line(headers, header = true)
        val dataRows = rows.mapIndexed { rowIndex, row ->
            line(headers.indices.map { index ->
                val value = row.getOrNull(index)
                if (index == amountColumnIndex) rupiah((value as? Number)?.toDouble() ?: 0.0)
                else value?.toString() ?: ""
            }, shaded = rowIndex % 2 == 1)
        }.joinToString("")
        val table = "<w:tbl><w:tblPr><w:tblW w:w=\"5000\" w:type=\"pct\"/><w:tblBorders>$borders</w:tblBorders>" +
            "<w:tblLayout w:type=\"fixed\"/></w:tblPr><w:tblGrid>${
                headers.indices.joinToString("") { i -> "<w:gridCol w:w=\"${WIDTHS.getOrElse(i) { 1600 }}\"/>" }
            }</w:tblGrid>$headerRow$dataRows</w:tbl>"

        val body = paragraph("NEW RAJAWALI MOTOR", true, 36, "C40023") +
            paragraph("Laporan Keuangan (basis kas)", true, 24) +
            paragraph("Periode: $periodLabel") +
            table +
            paragraph("Total Pemasukan: ${rupiah(income)}", true) +
            paragraph("Total Pengeluaran: ${rupiah(expense)}", true) +
            paragraph("Arus Kas Bersih: ${rupiah(income - expense)}", true) +
            (if (openingBalance != null && closingBalance != null)
                paragraph("Saldo Awal Periode: ${rupiah(openingBalance)}", true) +
                    paragraph("Saldo Akhir Periode: ${rupiah(closingBalance)}", true)
            else "") +
            paragraph(" ") +
            paragraph("Dibuat oleh: ____________________          Disetujui oleh: ____________________")

        val declaration = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
        val contentTypes = declaration + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>"
        val rels = declaration + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>"
        val document = declaration +
            "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>$body" +
            "<w:sectPr><w:pgSz w:w=\"16838\" w:h=\"11906\" w:orient=\"landscape\"/>" +
            "<w:pgMar w:top=\"720\" w:right=\"720\" w:bottom=\"720\" w:left=\"720\"/></w:sectPr></w:body></w:document>"

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entry("[Content_Types].xml", contentTypes)
            entry("_rels/.rels", rels)
            entry("word/document.xml", document)
        }
        return out.toByteArray()
    }
}
