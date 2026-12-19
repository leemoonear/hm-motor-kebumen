// Aturan pemasukan/pengeluaran yang SAMA dengan view database
// finance_income_events dan finance_expense_events
// (supabase/migrations/20261219000003_finance_integrity.sql).
//
// PDF, Excel, dan Word wajib memakai dataset hasil normalisasi ini supaya
// ketiga format tidak pernah menampilkan angka yang berbeda. Basisnya kas:
// pemasukan = pembayaran terverifikasi (termasuk invoice lama tanpa ledger),
// pengeluaran = hanya yang sudah dibayar. Utang belum dibayar dipisahkan.

export type InvoiceLike = {
  id: string
  invoice_number?: string | null
  customer_name_snapshot?: string | null
  created_at: string
  due_at?: string | null
  payment_status: string
  amount: number | string
  deposit_amount?: number | string | null
}

export type PaymentLike = {
  invoice_id: string
  status: string
  amount: number | string
  payment_method: string
  created_at: string
  paid_at?: string | null
  transaction_number?: string | null
  reference?: string | null
  notes?: string | null
}

export type ExpenseLike = {
  id: string
  amount: number | string
  payment_method: string
  category: string
  incurred_at: string
  paid_at?: string | null
  status?: string | null
  payment_status?: string | null
  description?: string | null
  recipient_name?: string | null
  transaction_number?: string | null
  notes?: string | null
  /** Penanda sumber untuk filter laporan; tidak memengaruhi perhitungan. */
  origin?: TransactionOrigin
}

/**
 * Sumber transaksi yang ditampilkan di filter keuangan:
 * aplikasi (customer), manual/walk-in (admin), atau penyesuaian.
 */
export type TransactionOrigin = 'app' | 'manual' | 'adjustment'

export const ORIGIN_LABELS: Record<TransactionOrigin, string> = {
  app: 'Aplikasi',
  manual: 'Manual / Walk-in',
  adjustment: 'Penyesuaian',
}

/** Satu baris pemasukan kas: pembayaran ledger, invoice lama, atau manual. */
export type IncomeEvent = {
  source: 'payment' | 'legacy' | 'manual'
  date: string
  amount: number
  method: string
  invoiceId: string
  invoiceNumber: string
  customer: string
  reference: string
  notes: string
  origin?: TransactionOrigin
}

export type FinancialRow = [string, string, string, string, string, string, string, string, number, string, string]

/** Status invoice yang tidak dihitung sebagai pemasukan (sama dengan view DB). */
export const NON_REVENUE_INVOICE_STATUSES = ['Draft', 'Dibatalkan', 'Gagal', 'Refund']

const METHOD_LABELS: Record<string, string> = {
  cash: 'Tunai',
  bank_transfer: 'Transfer bank',
  qris: 'QRIS',
  e_wallet: 'E-wallet',
  credit_card: 'Kartu kredit',
  other: 'Lainnya',
}

const jakartaParts = (value: string | Date) => {
  const parts = Object.fromEntries(new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Jakarta', year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', hourCycle: 'h23',
  }).formatToParts(new Date(value)).map((part) => [part.type, part.value]))
  return parts as Record<string, string>
}

export const jakartaDay = (value: string | Date) => {
  if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)) return value
  const parts = jakartaParts(value)
  return `${parts.year}-${parts.month}-${parts.day}`
}

export const jakartaDateTime = (value: string | Date) => {
  const parts = jakartaParts(value)
  return `${parts.year}-${parts.month}-${parts.day} ${parts.hour}:${parts.minute}`
}

/** Inklusif terhadap start dan end (tanggal WIB), sama dengan filter RPC dashboard. */
export const inJakartaRange = (value: string | Date, start: string, end: string) => {
  const date = jakartaDay(value)
  return date >= start && date <= end
}

export const methodLabel = (method: string, name?: (method: string) => string | undefined) =>
  name?.(method) ?? METHOD_LABELS[method] ?? method

/**
 * Pemasukan kas: semua invoice_payments berstatus paid + invoice lama yang
 * belum punya baris pembayaran paid, persis seperti finance_income_events.
 * Invoice yang sudah punya pembayaran paid tidak pernah dihitung dua kali.
 */
export function normalizeIncomeEvents(
  payments: PaymentLike[],
  invoices: InvoiceLike[],
  customerName?: (invoice: InvoiceLike | undefined) => string,
  extraIncomeEvents: IncomeEvent[] = [],
): IncomeEvent[] {
  const invoiceById = new Map(invoices.map((invoice) => [invoice.id, invoice]))
  const events: IncomeEvent[] = []
  const paidInvoiceIds = new Set<string>()

  for (const payment of payments) {
    if (payment.status !== 'paid') continue
    paidInvoiceIds.add(payment.invoice_id)
    const invoice = invoiceById.get(payment.invoice_id)
    events.push({
      source: 'payment',
      date: payment.paid_at || payment.created_at,
      amount: Number(payment.amount),
      method: payment.payment_method,
      invoiceId: payment.invoice_id,
      invoiceNumber: invoice?.invoice_number || '',
      customer: customerName?.(invoice) || invoice?.customer_name_snapshot?.trim() || '-',
      reference: payment.transaction_number || payment.reference || '',
      notes: payment.notes || payment.reference || '',
      origin: 'app',
    })
  }

  for (const invoice of invoices) {
    if (NON_REVENUE_INVOICE_STATUSES.includes(invoice.payment_status)) continue
    if (paidInvoiceIds.has(invoice.id)) continue
    const amount = invoice.payment_status === 'Dibayar'
      ? Number(invoice.amount)
      : Number(invoice.deposit_amount ?? 0)
    if (!(amount > 0)) continue
    events.push({
      source: 'legacy',
      date: invoice.created_at,
      amount,
      method: 'other',
      invoiceId: invoice.id,
      invoiceNumber: invoice.invoice_number || '',
      customer: customerName?.(invoice) || invoice.customer_name_snapshot?.trim() || '-',
      reference: '',
      notes: 'Invoice lama tanpa catatan pembayaran',
      origin: 'app',
    })
  }

  // Transaksi manual sudah dinormalisasi pemanggil dari pembayaran yang
  // benar-benar diterima (bukan nilai invoice), sama dengan view database.
  events.push(...extraIncomeEvents)
  return events
}

/** Tanggal kas keluar; sama dengan COALESCE(paid_at, incurred_at) di view DB. */
export const expenseEventDate = (expense: ExpenseLike) => expense.paid_at || expense.incurred_at

export function splitExpenseEvents(expenses: ExpenseLike[]) {
  const active = expenses.filter((expense) => expense.status !== 'voided')
  return {
    paid: active.filter((expense) => (expense.payment_status ?? 'paid') === 'paid'),
    unpaid: active.filter((expense) => expense.payment_status === 'unpaid'),
  }
}

/**
 * Baris laporan yang dipakai Excel dan Word. Jenis "Utang belum dibayar"
 * sengaja berbeda dari "Pengeluaran" supaya SUMIF kas keluar tidak
 * menghitung utang sebagai arus kas.
 */
export function buildFinancialRows(params: {
  incomeEvents: IncomeEvent[]
  expenses: ExpenseLike[]
  start: string
  end: string
  methodName?: (method: string) => string | undefined
}): FinancialRow[] {
  const { incomeEvents, expenses, start, end, methodName } = params
  const rows: FinancialRow[] = []
  const inRange = (value: string) => inJakartaRange(value, start, end)

  incomeEvents
    .filter((event) => inRange(event.date))
    .sort((left, right) => left.date.localeCompare(right.date))
    .forEach((event) => rows.push([
      'Pemasukan', jakartaDateTime(event.date), event.reference, event.invoiceNumber,
      event.customer, '', methodLabel(event.method, methodName), 'Terbayar',
      event.amount, event.notes, ORIGIN_LABELS[event.origin ?? 'app'],
    ]))

  const { paid, unpaid } = splitExpenseEvents(expenses)
  paid
    .filter((expense) => inRange(expenseEventDate(expense)))
    .sort((left, right) => expenseEventDate(left).localeCompare(expenseEventDate(right)))
    .forEach((expense) => rows.push([
      'Pengeluaran', jakartaDateTime(expenseEventDate(expense)), expense.transaction_number || '', '',
      expense.recipient_name || '', expense.category, methodLabel(expense.payment_method, methodName),
      'Terbayar', Number(expense.amount),
      [expense.description, expense.notes].filter(Boolean).join(' · '),
      ORIGIN_LABELS[expense.origin ?? 'manual'],
    ]))
  unpaid
    .filter((expense) => inRange(expense.incurred_at))
    .sort((left, right) => left.incurred_at.localeCompare(right.incurred_at))
    .forEach((expense) => rows.push([
      'Utang belum dibayar', jakartaDateTime(expense.incurred_at), expense.transaction_number || '', '',
      expense.recipient_name || '', expense.category, methodLabel(expense.payment_method, methodName),
      'Belum dibayar', Number(expense.amount),
      [expense.description, expense.notes].filter(Boolean).join(' · '),
      ORIGIN_LABELS[expense.origin ?? 'manual'],
    ]))

  return rows
}

/** Sama dengan SUMIF(kolom jenis, kind, kolom nominal) di Excel/Word. */
export function sumByKind(rows: FinancialRow[], kind: string, amountIndex = 8): number {
  return rows.reduce((sum, row) => {
    const value = row[amountIndex]
    return sum + (row[0] === kind && typeof value === 'number' ? value : 0)
  }, 0)
}

// ---------------------------------------------------------------------------
// Piutang & utang: rumus yang sama dengan get_financial_dashboard
// (receivable_total / payable_total) supaya panel, dashboard, dan laporan
// tidak pernah berbeda.
// ---------------------------------------------------------------------------

const dayNumber = (value: string) => Date.parse(`${value}T00:00:00Z`) / 86400000
const ageInDays = (value: string, today: string) => Math.round(dayNumber(today) - dayNumber(value))

export type ReceivableItem = {
  invoiceId: string
  invoiceNumber: string
  customer: string
  dueDate: string
  ageDays: number
  amount: number
}

/**
 * Sisa tagihan invoice aktif. Invoice dengan pembayaran lama hasil backfill
 * tidak mengurangi deposit lagi (sama dengan dashboard), karena depositnya
 * sudah dipindahkan ke ledger.
 */
export function receivableItems(
  invoices: InvoiceLike[],
  payments: PaymentLike[],
  customerName?: (invoice: InvoiceLike | undefined) => string,
  today: string = jakartaDay(new Date()),
): ReceivableItem[] {
  const paidByInvoice = new Map<string, number>()
  const backfilled = new Set<string>()
  for (const payment of payments) {
    if (payment.status !== 'paid') continue
    paidByInvoice.set(payment.invoice_id, (paidByInvoice.get(payment.invoice_id) ?? 0) + Number(payment.amount))
    if (payment.reference === 'legacy-backfill') backfilled.add(payment.invoice_id)
  }
  return invoices
    .filter((invoice) => invoice.payment_status === 'Belum Bayar' || invoice.payment_status === 'Sebagian')
    .map((invoice) => {
      const dueDate = invoice.due_at ? jakartaDay(invoice.due_at) : jakartaDay(invoice.created_at)
      const remaining = Math.max(
        Number(invoice.amount)
          - (backfilled.has(invoice.id) ? 0 : Number(invoice.deposit_amount ?? 0))
          - (paidByInvoice.get(invoice.id) ?? 0),
        0,
      )
      return {
        invoiceId: invoice.id,
        invoiceNumber: invoice.invoice_number || '',
        customer: customerName?.(invoice) || invoice.customer_name_snapshot?.trim() || '-',
        dueDate,
        ageDays: ageInDays(dueDate, today),
        amount: remaining,
      }
    })
    .filter((item) => item.amount > 0)
}

export type PayableItem = {
  expenseId: string
  recipient: string
  category: string
  incurredDate: string
  ageDays: number
  amount: number
}

/** Semua pengeluaran aktif yang belum dibayar (utang dashboard). */
export function payableItems(
  expenses: ExpenseLike[],
  today: string = jakartaDay(new Date()),
): PayableItem[] {
  return expenses
    .filter((expense) => expense.status === 'recorded' && expense.payment_status === 'unpaid')
    .map((expense) => ({
      expenseId: expense.id,
      recipient: expense.recipient_name || '',
      category: expense.category,
      incurredDate: jakartaDay(expense.incurred_at),
      ageDays: ageInDays(jakartaDay(expense.incurred_at), today),
      amount: Number(expense.amount),
    }))
    .filter((item) => item.amount > 0)
}

export const AGING_BUCKETS = ['Belum jatuh tempo', '1-30 hari', '31-60 hari', '61-90 hari', '>90 hari'] as const

/** Total nominal per umur, untuk grafik analisis piutang/utang. */
export function agingBuckets(items: { ageDays: number; amount: number }[]): Record<string, number> {
  const buckets: Record<string, number> = Object.fromEntries(AGING_BUCKETS.map((label) => [label, 0]))
  for (const item of items) {
    const age = item.ageDays
    const label = age <= 0 ? AGING_BUCKETS[0]
      : age <= 30 ? AGING_BUCKETS[1]
        : age <= 60 ? AGING_BUCKETS[2]
          : age <= 90 ? AGING_BUCKETS[3]
            : AGING_BUCKETS[4]
    buckets[label] += item.amount
  }
  return buckets
}

/**
 * Rekonsiliasi saldo yang dipakai PDF, Excel, dan Word sekaligus:
 * saldo akhir - pemasukan + pengeluaran = saldo awal.
 */
export function reconciliationFor(rows: FinancialRow[], closing: number) {
  const income = sumByKind(rows, 'Pemasukan')
  const expense = sumByKind(rows, 'Pengeluaran')
  return { opening: closing - income + expense, income, expense, closing }
}
