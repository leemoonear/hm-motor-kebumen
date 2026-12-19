// Jalankan: npm test
// Menguji aturan normalisasi keuangan terhadap view database
// finance_income_events / finance_expense_events dan memastikan PDF,
// Excel, dan Word menerima total yang sama.
import test from 'node:test'
import assert from 'node:assert/strict'
import {
  agingBuckets,
  buildFinancialRows,
  normalizeIncomeEvents,
  payableItems,
  receivableItems,
  reconciliationFor,
  splitExpenseEvents,
  sumByKind,
} from './financial-events.ts'
import {
  manualExpenseCash,
  manualIncomeEvents,
  manualPayableItems,
  manualReceivableItems,
  manualUnpaidExpenses,
} from './manual-transactions.ts'
import { renderDocument } from '../../shared/print/document.js'
import { buildFinancialXlsx } from './financial-xlsx.ts'
import { buildFinancialDocx } from './financial-docx.ts'

// Membaca ZIP "stored" hasil writer sendiri (tanpa dependency).
const readStoredZip = (bytes) => {
  const view = new DataView(bytes.buffer, bytes.byteOffset, bytes.byteLength)
  const files = {}
  const decoder = new TextDecoder()
  let pos = 0
  while (pos + 30 <= bytes.length && view.getUint32(pos, true) === 0x04034b50) {
    const size = view.getUint32(pos + 18, true)
    const nameLength = view.getUint16(pos + 26, true)
    const extraLength = view.getUint16(pos + 28, true)
    const name = decoder.decode(bytes.slice(pos + 30, pos + 30 + nameLength))
    const start = pos + 30 + nameLength + extraLength
    files[name] = bytes.slice(start, start + size)
    pos = start + size
  }
  return files
}

const invoice = (overrides = {}) => ({
  id: 'inv-1',
  invoice_number: 'INV-001',
  customer_name_snapshot: 'Budi',
  created_at: '2026-12-10T03:00:00Z',
  payment_status: 'Belum Bayar',
  amount: 100000,
  deposit_amount: 0,
  ...overrides,
})

const payment = (overrides = {}) => ({
  invoice_id: 'inv-1',
  status: 'paid',
  amount: 50000,
  payment_method: 'bank_transfer',
  created_at: '2026-12-11T03:00:00Z',
  paid_at: '2026-12-11T03:00:00Z',
  transaction_number: 'TRX-1',
  ...overrides,
})

const expense = (overrides = {}) => ({
  id: 'exp-1',
  amount: 25000,
  payment_method: 'cash',
  category: 'Operasional',
  incurred_at: '2026-12-05T03:00:00Z',
  paid_at: '2026-12-06T03:00:00Z',
  status: 'recorded',
  payment_status: 'paid',
  description: 'Beli oli',
  ...overrides,
})

const range = { start: '2026-12-01', end: '2026-12-15' }

// Total yang dipakai Excel/Word (SUMIF per jenis baris).
const rowTotals = (rows) => ({
  income: sumByKind(rows, 'Pemasukan'),
  expense: sumByKind(rows, 'Pengeluaran'),
})

// Total yang benar-benar tercetak di PDF.
const pdfTotals = (data) => {
  const { body } = renderDocument('finance', data)
  const number = (pattern) => {
    const match = body.match(pattern)
    assert.ok(match, `pola tidak ditemukan: ${pattern}`)
    return Number(match[1].replace(/\./g, ''))
  }
  return {
    body,
    income: number(/Total pemasukan<\/span><strong>Rp ([\d.]+)/),
    expense: number(/Total pengeluaran<\/span><strong>Rp ([\d.]+)/),
    opening: number(/Saldo awal periode \([^)]*\)<\/td><td class="r">([\d.]+)/),
    closing: number(/SALDO AKHIR PERIODE \([^)]*\)<\/b><\/td><td class="r"><b>([\d.]+)/),
  }
}

const pdfData = (payments, expenses, balances = null) => ({
  startDate: range.start,
  endDate: range.end,
  printedAt: '2026-12-16T03:00:00Z',
  logoUrl: 'logo.png',
  fontUrl: 'font.ttf',
  payments,
  expenses,
  balances,
})

test('1. invoice dengan pembayaran paid normal', () => {
  const events = normalizeIncomeEvents([payment()], [invoice()])
  assert.equal(events.length, 1)
  assert.equal(events[0].source, 'payment')
  assert.equal(events[0].amount, 50000)
  assert.equal(events[0].method, 'bank_transfer')
  assert.equal(events[0].invoiceNumber, 'INV-001')
})

test('2. invoice lama lunas tanpa ledger pembayaran', () => {
  const events = normalizeIncomeEvents([], [invoice({ payment_status: 'Dibayar' })])
  assert.equal(events.length, 1)
  assert.equal(events[0].source, 'legacy')
  assert.equal(events[0].amount, 100000)
  assert.equal(events[0].method, 'other')
  assert.equal(events[0].date, '2026-12-10T03:00:00Z')
})

test('3. invoice lama sebagian (deposit) tanpa ledger', () => {
  const events = normalizeIncomeEvents([], [invoice({ payment_status: 'Sebagian', deposit_amount: 30000 })])
  assert.equal(events.length, 1)
  assert.equal(events[0].amount, 30000)
})

test('4. invoice sudah punya pembayaran tidak diduplikasi', () => {
  const events = normalizeIncomeEvents([payment()], [invoice({ payment_status: 'Dibayar' })])
  assert.equal(events.length, 1)
  assert.equal(events[0].source, 'payment')
})

test('5. invoice dibatalkan tidak dihitung', () => {
  assert.equal(normalizeIncomeEvents([], [invoice({ payment_status: 'Dibatalkan' })]).length, 0)
})

test('6. invoice draft tidak dihitung', () => {
  assert.equal(normalizeIncomeEvents([], [invoice({ payment_status: 'Draft', deposit_amount: 10000 })]).length, 0)
})

test('7. pengeluaran belum dibayar bukan kas keluar tetapi tetap terlihat sebagai utang', () => {
  const unpaid = expense({ payment_status: 'unpaid', paid_at: null })
  const { paid, unpaid: liabilities } = splitExpenseEvents([unpaid])
  assert.equal(paid.length, 0)
  assert.equal(liabilities.length, 1)
  const rows = buildFinancialRows({ incomeEvents: [], expenses: [unpaid], ...range })
  assert.equal(rows.length, 1)
  assert.equal(rows[0][0], 'Utang belum dibayar')
  assert.equal(rowTotals(rows).expense, 0)
})

test('8. pengeluaran terbayar dihitung pada tanggal bayar', () => {
  const rows = buildFinancialRows({ incomeEvents: [], expenses: [expense()], ...range })
  assert.equal(rows.length, 1)
  assert.equal(rows[0][0], 'Pengeluaran')
  assert.equal(rows[0][1], '2026-12-06 10:00')
  assert.equal(rowTotals(rows).expense, 25000)
})

test('9. pengeluaran void tidak dihitung sama sekali', () => {
  const { paid, unpaid } = splitExpenseEvents([expense({ status: 'voided' })])
  assert.equal(paid.length, 0)
  assert.equal(unpaid.length, 0)
  assert.equal(buildFinancialRows({ incomeEvents: [], expenses: [expense({ status: 'voided' })], ...range }).length, 0)
})

test('10. transaksi di luar periode tidak memengaruhi saldo awal maupun total periode', () => {
  const payments = [
    { date: '2026-11-20T03:00:00Z', amount: 111111, method: 'cash', invoice: '', customer: '' }, // sebelum periode
    { date: '2026-12-10T03:00:00Z', amount: 200000, method: 'cash', invoice: '', customer: '' }, // dalam periode
    { date: '2026-12-20T03:00:00Z', amount: 999999, method: 'cash', invoice: '', customer: '' }, // setelah periode
  ]
  const expenses = [{ date: '2026-12-12T03:00:00Z', amount: 50000, method: 'cash', category: '', voided: false, unpaid: false }]
  const balances = { cash: 600000, bank: 300000, qris: 100000, ewallet: 0, other: 0, receivable: 0, payable: 0 }
  const totals = pdfTotals(pdfData(payments, expenses, balances))
  assert.equal(totals.income, 200000)
  assert.equal(totals.expense, 50000)
  // Saldo akhir (1.000.000) - pemasukan periode + pengeluaran periode.
  assert.equal(totals.opening, 850000)
  assert.equal(totals.closing, 1000000)
})

test('11. rekonsiliasi saldo awal + pemasukan - pengeluaran = saldo akhir', () => {
  const balances = { cash: 400000, bank: 500000, qris: 80000, ewallet: 20000, other: 0, receivable: 0, payable: 0 }
  const totals = pdfTotals(pdfData(
    [{ date: '2026-12-10T03:00:00Z', amount: 125000, method: 'qris', invoice: '', customer: '' }],
    [{ date: '2026-12-11T03:00:00Z', amount: 75000, method: 'cash', category: '', voided: false, unpaid: false }],
    balances,
  ))
  assert.equal(totals.opening + totals.income - totals.expense, totals.closing)
  assert.match(totals.body, /Posisi keuangan per 15 Desember 2026/)
})

test('PDF, Excel, dan Word memakai total yang identik', () => {
  const invoices = [invoice({ id: 'inv-1' }), invoice({ id: 'inv-2', invoice_number: 'INV-002', payment_status: 'Dibayar', amount: 70000 })]
  const payments = [payment()]
  const expenses = [expense(), expense({ id: 'exp-2', payment_status: 'unpaid', paid_at: null }), expense({ id: 'exp-3', status: 'voided' })]
  const incomeEvents = normalizeIncomeEvents(payments, invoices)
  const rows = buildFinancialRows({ incomeEvents, expenses, ...range })
  const balances = { cash: 500000, bank: 200000, qris: 0, ewallet: 0, other: 0, receivable: 0, payable: 0 }

  const totals = pdfTotals(pdfData(
    incomeEvents.map((event) => ({ date: event.date, amount: event.amount, method: event.method, invoice: event.invoiceNumber, customer: event.customer })),
    expenses.map((item) => ({
      date: item.payment_status === 'unpaid' ? item.incurred_at : item.paid_at || item.incurred_at,
      amount: item.amount, method: item.payment_method, category: item.category,
      description: item.description, recipient: item.recipient_name,
      voided: item.status === 'voided', unpaid: item.payment_status === 'unpaid',
    })),
    balances,
  ))
  const fromRows = rowTotals(rows)
  assert.equal(fromRows.income, totals.income)
  assert.equal(fromRows.expense, totals.expense)
  assert.equal(totals.opening + totals.income - totals.expense, totals.closing)
})

test('piutang: sisa tagihan = nominal - deposit - pembayaran', () => {
  const items = receivableItems(
    [invoice({ payment_status: 'Sebagian', amount: 100000, deposit_amount: 20000, due_at: '2026-12-05T03:00:00Z' })],
    [payment({ amount: 30000 })],
    undefined,
    '2026-12-10',
  )
  assert.equal(items.length, 1)
  assert.equal(items[0].amount, 50000)
  assert.equal(items[0].ageDays, 5)
})

test('piutang: deposit tidak dikurangi lagi bila sudah di-backfill ke ledger', () => {
  const items = receivableItems(
    [invoice({ payment_status: 'Sebagian', amount: 100000, deposit_amount: 20000 })],
    [payment({ amount: 20000, reference: 'legacy-backfill' })],
    undefined,
    '2026-12-10',
  )
  assert.equal(items[0].amount, 80000)
})

test('utang: hanya pengeluaran aktif yang belum dibayar', () => {
  const items = payableItems([
    expense({ id: 'a', payment_status: 'unpaid', paid_at: null }),
    expense({ id: 'b', payment_status: 'paid' }),
    expense({ id: 'c', payment_status: 'unpaid', status: 'voided' }),
  ], '2026-12-10')
  assert.equal(items.length, 1)
  assert.equal(items[0].expenseId, 'a')
})

test('aging buckets mengelompokkan piutang/utang menurut umur', () => {
  const buckets = agingBuckets([
    { ageDays: -3, amount: 1000 }, { ageDays: 10, amount: 2000 },
    { ageDays: 45, amount: 3000 }, { ageDays: 75, amount: 4000 }, { ageDays: 200, amount: 5000 },
  ])
  assert.deepEqual(buckets, {
    'Belum jatuh tempo': 1000, '1-30 hari': 2000, '31-60 hari': 3000, '61-90 hari': 4000, '>90 hari': 5000,
  })
})

test('reconciliationFor sama dengan angka rekonsiliasi PDF', () => {
  const incomeEvents = normalizeIncomeEvents([payment()], [invoice({ payment_status: 'Dibayar' })])
  const rows = buildFinancialRows({ incomeEvents, expenses: [expense()], ...range })
  const closing = 1000000
  const rec = reconciliationFor(rows, closing)
  const totals = pdfTotals(pdfData(
    incomeEvents.map((event) => ({ date: event.date, amount: event.amount, method: event.method, invoice: event.invoiceNumber, customer: event.customer })),
    [expense()].map((item) => ({ date: item.paid_at || item.incurred_at, amount: item.amount, method: item.payment_method, category: item.category, voided: false, unpaid: false })),
    { cash: closing, bank: 0, qris: 0, ewallet: 0, other: 0, receivable: 0, payable: 0 },
  ))
  assert.equal(rec.income, totals.income)
  assert.equal(rec.expense, totals.expense)
  assert.equal(rec.opening, totals.opening)
  assert.equal(rec.closing, totals.closing)
})

test('file Excel dan Word memuat rekonsiliasi saldo yang sama dengan PDF', () => {
  const incomeEvents = normalizeIncomeEvents([payment()], [invoice({ payment_status: 'Dibayar' })])
  const rows = buildFinancialRows({ incomeEvents, expenses: [expense()], ...range })
  const rec = reconciliationFor(rows, 1000000)
  const headers = ['Jenis', 'Tanggal (WIB)', 'Nomor', 'Invoice', 'Pelanggan', 'Kategori', 'Metode', 'Status', 'Nominal', 'Catatan']
  const decoder = new TextDecoder()

  const xlsx = readStoredZip(buildFinancialXlsx(headers, rows, 8, '2026-12-01 s/d 2026-12-15', '2026-12-16', rec))
  const sheet = decoder.decode(xlsx['xl/worksheets/sheet1.xml'])
  assert.match(sheet, /Saldo Awal Periode/)
  assert.match(sheet, /Saldo Akhir Periode/)
  assert.ok(sheet.includes(`<v>${rec.opening}</v>`), 'saldo awal Excel')
  assert.ok(sheet.includes(`<v>${rec.closing}</v>`), 'saldo akhir Excel')

  const docx = readStoredZip(buildFinancialDocx(headers, rows, 8, '2026-12-01 s/d 2026-12-15', rec))
  const document = decoder.decode(docx['word/document.xml'])
  assert.match(document, /Saldo Awal Periode/)
  assert.match(document, /Saldo Akhir Periode/)
})

// ---------------------------------------------------------------------------
// Transaksi manual / walk-in: aturan kas harus sama dengan transaksi aplikasi.
// ---------------------------------------------------------------------------
const manualTx = (overrides = {}) => ({
  id: 'mtx-1', transaction_number: 'RJW-MAN-IN-202612-00001', kind: 'income',
  source: 'manual', status: 'recorded', customer_name: 'Walk-in Budi',
  total_amount: 300000, paid_amount: 100000, payment_status: 'partial',
  created_at: '2026-12-09T03:00:00Z', due_at: null, ...overrides,
})
const manualPayment = (overrides = {}) => ({
  id: 'mp-1', transaction_id: 'mtx-1', amount: 100000, payment_method: 'cash',
  status: 'paid', paid_at: '2026-12-09T04:00:00Z', ...overrides,
})

test('transaksi manual: hanya pembayaran yang diterima menjadi kas', () => {
  const events = manualIncomeEvents([manualTx()], [manualPayment()])
  assert.equal(events.length, 1)
  assert.equal(events[0].amount, 100000)
  assert.equal(events[0].origin, 'manual')
  const rows = buildFinancialRows({ incomeEvents: events, expenses: [], ...range })
  assert.equal(sumByKind(rows, 'Pemasukan'), 100000)
})

test('transaksi manual: pembayaran void atau transaksi void tidak dihitung', () => {
  assert.equal(manualIncomeEvents([manualTx()], [manualPayment({ status: 'voided' })]).length, 0)
  assert.equal(manualIncomeEvents([manualTx({ status: 'voided' })], [manualPayment()]).length, 0)
})

test('transaksi manual pengeluaran belum dibayar bukan kas keluar tetapi utang', () => {
  const unpaid = manualTx({ id: 'mtx-2', kind: 'expense', payment_status: 'unpaid', paid_amount: 0, total_amount: 50000 })
  assert.equal(manualExpenseCash([unpaid], []).length, 0)
  const liabilities = manualUnpaidExpenses([unpaid])
  assert.equal(liabilities.length, 1)
  const rows = buildFinancialRows({ incomeEvents: [], expenses: liabilities, ...range })
  assert.equal(rows[0][0], 'Utang belum dibayar')
  assert.equal(sumByKind(rows, 'Pengeluaran'), 0)
})

test('transaksi manual: piutang dan utang = total - dibayar', () => {
  const today = '2026-12-10'
  assert.equal(manualReceivableItems([manualTx()], today)[0].amount, 200000)
  assert.equal(manualPayableItems([manualTx({ id: 'mtx-3', kind: 'expense', total_amount: 80000, paid_amount: 30000 })], today)[0].amount, 50000)
})

test('Excel multi-sheet diturunkan dari baris yang sama dengan lembar utama', () => {
  const incomeEvents = normalizeIncomeEvents([payment()], [invoice({ payment_status: 'Dibayar' })])
  const rows = buildFinancialRows({ incomeEvents, expenses: [expense()], ...range })
  const headers = ['Jenis', 'Tanggal (WIB)', 'Nomor', 'Invoice', 'Pelanggan', 'Kategori', 'Metode', 'Status', 'Nominal', 'Catatan', 'Sumber']
  const decoder = new TextDecoder()
  const xlsx = readStoredZip(buildFinancialXlsx(headers, rows, 8, '2026-12-01 s/d 2026-12-15', '2026-12-16', undefined, [
    { name: 'Pemasukan', headers, rows: rows.filter((row) => row[0] === 'Pemasukan'), amountColumnIndex: 8 },
    { name: 'Rekap Kategori', headers: ['Kategori', 'Nominal'], rows: [['Servis Mesin', 125000]], amountColumnIndex: 1 },
  ]))
  const workbook = decoder.decode(xlsx['xl/workbook.xml'])
  assert.match(workbook, /name="Pemasukan"/)
  assert.match(workbook, /name="Rekap Kategori"/)
  const incomeSheet = decoder.decode(xlsx['xl/worksheets/sheet2.xml'])
  assert.match(incomeSheet, /Pemasukan/)
  assert.ok(incomeSheet.includes('<v>50000</v>'), 'nominal pemasukan pada sheet 2')
})
