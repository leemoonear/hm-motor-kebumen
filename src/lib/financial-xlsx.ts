// Minimal professional .xlsx writer (OOXML, stored ZIP, no dependency).
// Mirrors the Android FinancialExcel layout: title block, period line,
// styled header, bordered rows, SUMIF totals, freeze panes, AutoFilter,
// fit-to-page print setup. Values pass through unchanged.

export type FinancialCell = string | number | null | undefined

/** Angka rekonsiliasi yang dipakai PDF, Excel, dan Word. */
export type FinancialReconciliation = {
  opening: number
  income: number
  expense: number
  closing: number
}

const WIDTHS = [13, 19, 17, 15, 15, 15, 12, 16, 34, 16]

function columnLetter(index: number): string {
  let n = index + 1
  let out = ''
  while (n > 0) {
    const rem = (n - 1) % 26
    out = String.fromCharCode(65 + rem) + out
    n = Math.floor((n - 1) / 26)
  }
  return out
}

function esc(s: string): string {
  return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;').replace(/'/g, '&apos;')
}

const CRC_TABLE = (() => {
  const table = new Uint32Array(256)
  for (let n = 0; n < 256; n++) {
    let c = n
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
    table[n] = c >>> 0
  }
  return table
})()

function crc32(data: Uint8Array): number {
  let crc = 0xffffffff
  for (let i = 0; i < data.length; i++) crc = CRC_TABLE[(crc ^ data[i]) & 0xff] ^ (crc >>> 8)
  return (crc ^ 0xffffffff) >>> 0
}

export function zipStored(entries: { name: string; data: Uint8Array }[]): Uint8Array {
  const encoder = new TextEncoder()
  const chunks: Uint8Array[] = []
  const central: Uint8Array[] = []
  let offset = 0
  const push = (arr: Uint8Array) => { chunks.push(arr); offset += arr.length }
  for (const { name, data } of entries) {
    const nameBytes = encoder.encode(name)
    const crc = crc32(data)
    const local = new DataView(new ArrayBuffer(30))
    local.setUint32(0, 0x04034b50, true)
    local.setUint16(4, 20, true)
    local.setUint16(6, 0x0800, true)
    local.setUint16(8, 0, true) // stored
    local.setUint32(14, crc, true)
    local.setUint32(18, data.length, true)
    local.setUint32(22, data.length, true)
    local.setUint16(26, nameBytes.length, true)
    const localOffset = offset
    push(new Uint8Array(local.buffer))
    push(nameBytes)
    push(data)
    const cen = new DataView(new ArrayBuffer(46))
    cen.setUint32(0, 0x02014b50, true)
    cen.setUint16(4, 20, true)
    cen.setUint16(6, 20, true)
    cen.setUint16(8, 0x0800, true)
    cen.setUint16(10, 0, true)
    cen.setUint32(16, crc, true)
    cen.setUint32(20, data.length, true)
    cen.setUint32(24, data.length, true)
    cen.setUint16(28, nameBytes.length, true)
    cen.setUint32(42, localOffset, true)
    central.push(new Uint8Array(cen.buffer))
    central.push(nameBytes)
  }
  const centralStart = offset
  for (const c of central) push(c)
  const end = new DataView(new ArrayBuffer(22))
  end.setUint32(0, 0x06054b50, true)
  end.setUint16(8, entries.length, true)
  end.setUint16(10, entries.length, true)
  end.setUint32(12, offset - centralStart, true)
  end.setUint32(16, centralStart, true)
  push(new Uint8Array(end.buffer))
  const out = new Uint8Array(offset)
  let pos = 0
  for (const c of chunks) { out.set(c, pos); pos += c.length }
  return out
}

export type ExtraFinancialSheet = {
  name: string
  headers: string[]
  rows: FinancialCell[][]
  amountColumnIndex?: number
}

// Lembar tambahan (Pemasukan, Pengeluaran, Rekap, ...) memakai nilai dan
// aturan yang sama dengan lembar utama; tidak menghitung ulang apa pun.
function simpleSheetXml(sheet: ExtraFinancialSheet): string {
  const { headers, rows, amountColumnIndex = -1 } = sheet
  const cols = headers.length
  const lastCol = columnLetter(Math.max(0, cols - 1))
  const lastRow = rows.length + 1
  const cell = (ref: string, style: number, value: FinancialCell): string => {
    if (value === null || value === undefined) return `<c r="${ref}" s="${style}"/>`
    if (typeof value === 'number') return `<c r="${ref}" s="${style}"><v>${value}</v></c>`
    return `<c r="${ref}" s="${style}" t="inlineStr"><is><t xml:space="preserve">${esc(String(value))}</t></is></c>`
  }
  const body = `<row r="1" ht="20" customHeight="1">${headers.map((h, i) => cell(`${columnLetter(i)}1`, 3, h)).join('')}</row>`
    + rows.map((row, r) => `<row r="${r + 2}">${headers.map((_, c) =>
      cell(`${columnLetter(c)}${r + 2}`, c === amountColumnIndex ? 5 : 4, row[c] ?? null)).join('')}</row>`).join('')
  const colsXml = WIDTHS.slice(0, cols).map((w, i) => `<col min="${i + 1}" max="${i + 1}" width="${w}" customWidth="1"/>`).join('')
  return `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><dimension ref="A1:${lastCol}${lastRow}"/><sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><sheetFormatPr defaultRowHeight="15"/><cols>${colsXml}</cols><sheetData>${body}</sheetData><autoFilter ref="A1:${lastCol}${lastRow}"/><pageMargins left="0.35" right="0.35" top="0.5" bottom="0.5" header="0.3" footer="0.3"/><pageSetup paperSize="9" orientation="landscape" fitToWidth="1" fitToHeight="0"/></worksheet>`
}

export function buildFinancialXlsx(
  headers: string[],
  rows: FinancialCell[][],
  amountColumnIndex: number,
  periodLabel: string,
  createdLabel: string,
  reconciliation?: FinancialReconciliation,
  extraSheets: ExtraFinancialSheet[] = [],
): Uint8Array {
  const cols = headers.length
  const lastCol = columnLetter(cols - 1)
  const amountCol = columnLetter(amountColumnIndex)
  const headerRow = 6
  const firstDataRow = headerRow + 1
  const lastDataRow = firstDataRow + Math.max(rows.length - 1, 0)
  const incomeTotalRow = lastDataRow + 1
  const expenseTotalRow = lastDataRow + 2
  const balanceRow = lastDataRow + 3
  const openingRow = balanceRow + 1
  const closingRow = balanceRow + 2
  const lastRow = reconciliation ? closingRow : balanceRow

  const cell = (ref: string, style: number, value: FinancialCell): string => {
    if (value === null || value === undefined) return `<c r="${ref}" s="${style}"/>`
    if (typeof value === 'number') return `<c r="${ref}" s="${style}"><v>${value}</v></c>`
    return `<c r="${ref}" s="${style}" t="inlineStr"><is><t xml:space="preserve">${esc(String(value))}</t></is></c>`
  }
  // Nilai cache ditulis sama dengan hasil formula agar benar sebelum recalc.
  const formulaCell = (ref: string, style: number, formula: string, cached: number) =>
    `<c r="${ref}" s="${style}"><f>${esc(formula)}</f><v>${cached}</v></c>`
  const rowXml = (r: number, height: number, inner: string) =>
    height > 0 ? `<row r="${r}" ht="${height}" customHeight="1">${inner}</row>` : `<row r="${r}">${inner}</row>`

  let body = ''
  body += rowXml(1, 24, cell('A1', 1, 'NEW RAJAWALI MOTOR'))
  body += rowXml(2, 16, cell('A2', 2, 'Laporan Keuangan'))
  body += rowXml(3, 14, cell('A3', 2, `Periode: ${periodLabel}`))
  body += rowXml(4, 14, cell('A4', 2, `Tanggal dibuat: ${createdLabel}`))
  body += '<row r="5" ht="6" customHeight="1"/>'
  body += rowXml(headerRow, 20, headers.map((h, i) => cell(`${columnLetter(i)}${headerRow}`, 3, h)).join(''))
  rows.forEach((row, rIdx) => {
    const rn = firstDataRow + rIdx
    const cells = Array.from({ length: cols }, (_, cIdx) =>
      cell(`${columnLetter(cIdx)}${rn}`, cIdx === amountColumnIndex ? 5 : 4, row[cIdx] ?? null))
    body += rowXml(rn, 0, cells.join(''))
  })
  const sumByKind = (kind: string) => rows.reduce((sum, row) => {
    const value = row[amountColumnIndex]
    return sum + (row[0] === kind && typeof value === 'number' ? value : 0)
  }, 0)
  const incomeCached = sumByKind('Pemasukan')
  const expenseCached = sumByKind('Pengeluaran')
  const totalRow = (rn: number, label: string, formula: string | null, cached: number) => {
    const cells: string[] = [cell(`A${rn}`, 6, label)]
    for (let c = 1; c < cols; c++) cells.push(cell(`${columnLetter(c)}${rn}`, 6, null))
    cells[amountColumnIndex] = formula ? formulaCell(`${amountCol}${rn}`, 7, formula, cached) : cell(`${amountCol}${rn}`, 7, cached)
    body += rowXml(rn, 18, cells.join(''))
  }
  totalRow(incomeTotalRow, 'Total Pemasukan', `SUMIF($A$${firstDataRow}:$A$${lastDataRow},"Pemasukan",$${amountCol}$${firstDataRow}:$${amountCol}$${lastDataRow})`, incomeCached)
  totalRow(expenseTotalRow, 'Total Pengeluaran', `SUMIF($A$${firstDataRow}:$A$${lastDataRow},"Pengeluaran",$${amountCol}$${firstDataRow}:$${amountCol}$${lastDataRow})`, expenseCached)
  totalRow(balanceRow, 'Saldo (Pemasukan - Pengeluaran)', `${amountCol}${incomeTotalRow}-${amountCol}${expenseTotalRow}`, incomeCached - expenseCached)
  if (reconciliation) {
    // Sama dengan PDF: saldo awal = saldo akhir - pemasukan + pengeluaran.
    totalRow(openingRow, 'Saldo Awal Periode', null, reconciliation.opening)
    totalRow(closingRow, 'Saldo Akhir Periode', `${amountCol}${openingRow}+${amountCol}${balanceRow}`, reconciliation.closing)
  }

  const merges = [1, 2, 3, 4].map((n) => `<mergeCell ref="A${n}:${lastCol}${n}"/>`).join('')
  const colsXml = WIDTHS.slice(0, cols).map((w, i) => `<col min="${i + 1}" max="${i + 1}" width="${w}" customWidth="1"/>`).join('')

  const sheetXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><dimension ref="A1:${lastCol}${lastRow}"/><sheetViews><sheetView workbookViewId="0"><pane ySplit="${headerRow}" topLeftCell="A${headerRow + 1}" activePane="bottomLeft" state="frozen"/><selection pane="bottomLeft" activeCell="A${headerRow + 1}" sqref="A${headerRow + 1}"/></sheetView></sheetViews><sheetFormatPr defaultRowHeight="15"/><cols>${colsXml}</cols><sheetData>${body}</sheetData><autoFilter ref="A${headerRow}:${lastCol}${lastDataRow}"/><mergeCells count="4">${merges}</mergeCells><pageMargins left="0.35" right="0.35" top="0.5" bottom="0.5" header="0.3" footer="0.3"/><pageSetup paperSize="9" orientation="landscape" fitToWidth="1" fitToHeight="0"/><sheetPr><pageSetUpPr fitToPage="1"/></sheetPr></worksheet>`

  const sheetNames = ['Laporan Keuangan', ...extraSheets.map((sheet) => sheet.name)]
  const sheetXmls = [sheetXml, ...extraSheets.map((sheet) => simpleSheetXml(sheet))]

  const enc = new TextEncoder()
  const entry = (name: string, xml: string) => ({ name, data: enc.encode(xml) })
  return zipStored([
    entry('[Content_Types].xml', `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>${sheetNames.map((_, i) => `<Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>`).join('')}<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>`),
    entry('_rels/.rels', `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>`),
    entry('xl/workbook.xml', `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>${sheetNames.map((name, i) => `<sheet name="${esc(name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>`).join('')}</sheets><definedNames><definedName name="Print_Titles" localSheetId="0">'Laporan Keuangan'!$${headerRow}:$${headerRow}</definedName><definedName name="Print_Area" localSheetId="0">'Laporan Keuangan'!$A$1:$${lastCol}$${lastRow}</definedName></definedNames><calcPr fullCalcOnLoad="1"/></workbook>`),
    entry('xl/_rels/workbook.xml.rels', `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">${sheetNames.map((_, i) => `<Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>`).join('')}<Relationship Id="rId${sheetNames.length + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>`),
    entry('xl/styles.xml', `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><numFmts count="1"><numFmt numFmtId="164" formatCode="#,##0"/></numFmts><fonts count="5"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font><font><b/><sz val="16"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font><font><sz val="10"/><color rgb="FF595959"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts><fills count="5"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FF141414"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFC40023"/></patternFill></fill><fill><patternFill patternType="solid"><fgColor rgb="FFF2F2F2"/></patternFill></fill></fills><borders count="2"><border/><border><left style="thin"><color rgb="FFD9D9D9"/></left><right style="thin"><color rgb="FFD9D9D9"/></right><top style="thin"><color rgb="FFD9D9D9"/></top><bottom style="thin"><color rgb="FFD9D9D9"/></bottom></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="8"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="2" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/><xf numFmtId="0" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1"/><xf numFmtId="0" fontId="1" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/><xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/><xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1"/><xf numFmtId="0" fontId="4" fillId="4" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/><xf numFmtId="164" fontId="4" fillId="4" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>`),
    ...sheetXmls.map((xml, index) => entry(`xl/worksheets/sheet${index + 1}.xml`, xml)),
  ])
}
