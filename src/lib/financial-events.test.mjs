// Jalankan: npm test
// Menguji aturan normalisasi keuangan terhadap view database
// finance_income_events / finance_expense_events dan memastikan PDF,
// Excel, dan Word menerima total yang sama.
import test from 'node:test'
import assert from 'node:assert/strict'
import {
  buildFinancialRows,
  normalizeIncomeEvents,
  splitExpenseEvents,
  sumByKind,
} from './financial-events.ts'
import { renderDocument } from '../../shared/print/document.js'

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
