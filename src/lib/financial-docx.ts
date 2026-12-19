// Minimal .docx writer (landscape A4), no dependency.
import { zipStored, type FinancialCell, type FinancialReconciliation } from './financial-xlsx.ts'

const esc = (value: string) => value
  .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, '')
  .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

const rupiah = (value: number) => `Rp ${new Intl.NumberFormat('id-ID').format(value)}`

// Urutan elemen rPr mengikuti skema OOXML: rFonts, b, color, sz, szCs.
const paragraph = (text: string, bold = false, size = 18, color = '17202A', align = 'left') =>
  `<w:p><w:pPr><w:spacing w:before="40" w:after="80"/><w:jc w:val="${align}"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii="Calibri" w:hAnsi="Calibri"/>${bold ? '<w:b/>' : ''}<w:color w:val="${color}"/><w:sz w:val="${size}"/><w:szCs w:val="${size}"/></w:rPr><w:t xml:space="preserve">${esc(text)}</w:t></w:r></w:p>`

export function buildFinancialDocx(headers: string[], rows: FinancialCell[][], amountColumn: number, period: string, reconciliation?: FinancialReconciliation): Uint8Array {
  const total = (kind: string) => rows.reduce((sum, row) => sum + (row[0] === kind ? Number(row[amountColumn]) : 0), 0)
  const income = total('Pemasukan')
  const expense = total('Pengeluaran')
  // Lebar kolom (twips) berjumlah 15398 = lebar isi A4 landscape dikurangi margin 720+720.
  const widths = [1000, 1400, 1400, 1400, 1600, 1400, 1250, 1150, 1350, 2598, 900]
  const line = (cells: string[], header = false, shaded = false) =>
    `<w:tr><w:trPr><w:cantSplit/>${header ? '<w:tblHeader/>' : ''}</w:trPr>${cells.map((cell, i) => `<w:tc><w:tcPr><w:tcW w:w="${widths[i] ?? 1600}" w:type="dxa"/>${header || shaded ? `<w:shd w:val="clear" w:fill="${header ? 'C40023' : 'F5F6F8'}"/>` : ''}</w:tcPr>${paragraph(cell, header, 16, header ? 'FFFFFF' : '17202A', i === amountColumn ? 'right' : 'left')}</w:tc>`).join('')}</w:tr>`
  const borders = ['top', 'left', 'bottom', 'right', 'insideH', 'insideV']
    .map((side) => `<w:${side} w:val="single" w:sz="4" w:color="999999"/>`).join('')
  const table = `<w:tbl><w:tblPr><w:tblW w:w="5000" w:type="pct"/><w:tblBorders>${borders}</w:tblBorders><w:tblLayout w:type="fixed"/></w:tblPr><w:tblGrid>${headers.map((_, i) => `<w:gridCol w:w="${widths[i] ?? 1600}"/>`).join('')}</w:tblGrid>${line(headers, true)}${rows.map((row, n) => line(headers.map((_, i) => i === amountColumn ? rupiah(Number(row[i])) : String(row[i] ?? '')), false, n % 2 === 1)).join('')}</w:tbl>`
  const body = paragraph('NEW RAJAWALI MOTOR', true, 36, 'C40023') + paragraph('Laporan Keuangan (basis kas)', true, 24) + paragraph(`Periode: ${period}`)
    + table + paragraph(`Total Pemasukan: ${rupiah(income)}`, true) + paragraph(`Total Pengeluaran: ${rupiah(expense)}`, true) + paragraph(`Arus Kas Bersih: ${rupiah(income - expense)}`, true)
    + (reconciliation
      ? paragraph(`Saldo Awal Periode: ${rupiah(reconciliation.opening)}`, true)
        + paragraph(`Saldo Akhir Periode: ${rupiah(reconciliation.closing)}`, true)
      : '')
    + paragraph(' ') + paragraph('Dibuat oleh: ____________________          Disetujui oleh: ____________________')

  const encoder = new TextEncoder()
  const entry = (name: string, xml: string) => ({ name, data: encoder.encode(`<?xml version="1.0" encoding="UTF-8" standalone="yes"?>${xml}`) })
  return zipStored([
    entry('[Content_Types].xml', '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>'),
    entry('_rels/.rels', '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>'),
    entry('word/document.xml', `<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>${body}<w:sectPr><w:pgSz w:w="16838" w:h="11906" w:orient="landscape"/><w:pgMar w:top="720" w:right="720" w:bottom="720" w:left="720"/></w:sectPr></w:body></w:document>`),
  ])
}
