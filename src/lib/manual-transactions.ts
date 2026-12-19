// Tipe dan normalisasi transaksi manual/walk-in NEW RAJAWALI MOTOR.
// Aturan kas sengaja sama dengan view database finance_income_events /
// finance_expense_events: hanya pembayaran berstatus paid dari transaksi
// recorded yang dihitung. Sisa tagihan menjadi piutang/utang, bukan kas.

import type { ExpenseLike, IncomeEvent, TransactionOrigin } from './financial-events.ts'

export type ManualTransactionKind = 'income' | 'expense'
export type ManualTransactionSource = 'manual' | 'adjustment'
export type ManualPaymentStatus = 'paid' | 'partial' | 'unpaid'

export type ManualTransaction = {
  id: string
  transaction_number: string
  kind: ManualTransactionKind
  source: ManualTransactionSource
  status: 'recorded' | 'voided'
  customer_id: string | null
  customer_name: string | null
  customer_phone: string | null
  customer_address: string | null
  vehicle_brand: string | null
  vehicle_model: string | null
  vehicle_plate: string | null
  vehicle_notes: string | null
  description: string
  category: string | null
  total_amount: number
  paid_amount: number
  payment_status: ManualPaymentStatus
  due_at: string | null
  notes: string | null
  attachment_path: string | null
  created_by: string | null
  created_at: string
  updated_at: string
  voided_at: string | null
  voided_by: string | null
  void_reason: string | null
}

export type ManualTransactionItem = {
  id: string
  transaction_id: string
  category: string
  description: string
  quantity: number
  unit_price: number
  discount: number
  tax: number
  line_total: number
  created_at: string
}

export type ManualTransactionPayment = {
  id: string
  transaction_id: string
  amount: number
  payment_method: string
  status: 'paid' | 'voided'
  paid_at: string
  reference: string | null
  notes: string | null
  created_by: string | null
  created_at: string
  voided_at: string | null
  voided_by: string | null
}

export type ManualTransactionAudit = {
  id: number
  transaction_id: string
  action: 'created' | 'payment_added' | 'updated' | 'voided'
  actor_id: string | null
  reason: string | null
  details: Record<string, unknown>
  created_at: string
}

export type PaymentInstructionTarget = {
  invoiceId?: string
  proposalId?: string
  manualTransactionId?: string
}

export type PaymentInstruction = {
  id: string
  invoice_id: string | null
  proposal_id: string | null
  manual_transaction_id: string | null
  method: string
  provider_name: string | null
  account_number: string | null
  account_name: string | null
  amount: number | null
  notes: string | null
  attachment_path: string | null
  is_active: boolean
  created_by: string | null
  created_at: string
  updated_at: string
}

export const manualTransactionColumns =
  'id, transaction_number, kind, source, status, customer_id, customer_name, customer_phone, customer_address, vehicle_brand, vehicle_model, vehicle_plate, vehicle_notes, description, category, total_amount, paid_amount, payment_status, due_at, notes, attachment_path, created_by, created_at, updated_at, voided_at, voided_by, void_reason'

export const manualTransactionItemColumns =
  'id, transaction_id, category, description, quantity, unit_price, discount, tax, line_total, created_at'

export const manualTransactionPaymentColumns =
  'id, transaction_id, amount, payment_method, status, paid_at, reference, notes, created_by, created_at, voided_at, voided_by'

export const manualTransactionAuditColumns =
  'id, transaction_id, action, actor_id, reason, details, created_at'

export const paymentInstructionColumns =
  'id, invoice_id, proposal_id, manual_transaction_id, method, provider_name, account_number, account_name, amount, notes, attachment_path, is_active, created_by, created_at, updated_at'

export const manualPaymentMethodLabels: Record<string, string> = {
  cash: 'Tunai',
  bank_transfer: 'Transfer bank',
  qris: 'QRIS',
  e_wallet: 'E-wallet',
  credit_card: 'Kartu kredit',
  other: 'Lainnya',
}

export const paymentStatusLabel = (status: string, language: 'id' | 'en' = 'id'): string => {
  const labels: Record<string, [string, string]> = {
    paid: ['Lunas', 'Paid'],
    partial: ['Pembayaran sebagian', 'Partially paid'],
    unpaid: ['Belum dibayar', 'Unpaid'],
    pending: ['Menunggu verifikasi', 'Awaiting verification'],
    verified: ['Terverifikasi', 'Verified'],
    rejected: ['Ditolak', 'Rejected'],
    voided: ['Dibatalkan', 'Voided'],
    recorded: ['Tercatat', 'Recorded'],
  }
  const entry = labels[status]
  return entry ? entry[language === 'en' ? 1 : 0] : status
}

export const transactionOriginLabel = (origin: TransactionOrigin): string =>
  origin === 'app' ? 'Aplikasi' : origin === 'manual' ? 'Manual / Walk-in' : 'Penyesuaian'

/** Pembayaran manual yang benar-benar diterima -> baris pemasukan kas. */
export function manualIncomeEvents(
  transactions: ManualTransaction[],
  payments: ManualTransactionPayment[],
): IncomeEvent[] {
  const byId = new Map(transactions.map((transaction) => [transaction.id, transaction]))
  return payments
    .filter((payment) => payment.status === 'paid')
    .flatMap((payment) => {
      const transaction = byId.get(payment.transaction_id)
      if (!transaction || transaction.status !== 'recorded' || transaction.kind !== 'income') return []
      return [{
        source: 'manual' as const,
        date: payment.paid_at || payment.created_at,
        amount: Number(payment.amount),
        method: payment.payment_method,
        invoiceId: '',
        invoiceNumber: transaction.transaction_number,
        customer: transaction.customer_name?.trim() || '-',
        reference: payment.reference || transaction.transaction_number,
        notes: [transaction.description, payment.notes].filter(Boolean).join(' · '),
        origin: transaction.source === 'adjustment' ? 'adjustment' as const : 'manual' as const,
      }]
    })
}

/**
 * Pembayaran manual untuk pengeluaran -> bentuk ExpenseLike supaya bisa
 * memakai splitExpenseEvents/buildFinancialRows yang sama.
 */
export function manualExpenseCash(
  transactions: ManualTransaction[],
  payments: ManualTransactionPayment[],
): ExpenseLike[] {
  const byId = new Map(transactions.map((transaction) => [transaction.id, transaction]))
  return payments
    .filter((payment) => payment.status === 'paid')
    .flatMap((payment) => {
      const transaction = byId.get(payment.transaction_id)
      if (!transaction || transaction.status !== 'recorded' || transaction.kind !== 'expense') return []
      return [{
        id: payment.id,
        amount: Number(payment.amount),
        payment_method: payment.payment_method,
        category: transaction.category || 'Lainnya',
        incurred_at: payment.paid_at || payment.created_at,
        paid_at: payment.paid_at || payment.created_at,
        status: 'recorded',
        payment_status: 'paid',
        description: transaction.description,
        recipient_name: transaction.customer_name || '',
        transaction_number: transaction.transaction_number,
        notes: payment.notes,
        origin: transaction.source === 'adjustment' ? 'adjustment' as const : 'manual' as const,
      }]
    })
}

/** Utang manual yang belum dibayar (bukan kas keluar). */
export function manualUnpaidExpenses(transactions: ManualTransaction[]): ExpenseLike[] {
  return transactions
    .filter((transaction) => transaction.kind === 'expense' && transaction.status === 'recorded' && transaction.payment_status !== 'paid')
    .map((transaction) => ({
      id: transaction.id,
      amount: Math.max(0, Number(transaction.total_amount) - Number(transaction.paid_amount)),
      payment_method: 'other',
      category: transaction.category || 'Lainnya',
      incurred_at: transaction.created_at,
      paid_at: null,
      status: 'recorded',
      payment_status: 'unpaid',
      description: transaction.description,
      recipient_name: transaction.customer_name || '',
      transaction_number: transaction.transaction_number,
      notes: transaction.notes,
      origin: transaction.source === 'adjustment' ? 'adjustment' as const : 'manual' as const,
    }))
    .filter((expense) => Number(expense.amount) > 0)
}

/** Piutang manual: sisa tagihan pemasukan yang belum lunas. */
export function manualReceivableItems(transactions: ManualTransaction[], today: string) {
  return transactions
    .filter((transaction) => transaction.kind === 'income' && transaction.status === 'recorded' && transaction.payment_status !== 'paid')
    .map((transaction) => {
      const dueDate = (transaction.due_at || transaction.created_at).slice(0, 10)
      const ageDays = Math.round((Date.parse(`${today}T00:00:00Z`) - Date.parse(`${dueDate}T00:00:00Z`)) / 86400000)
      return {
        invoiceId: transaction.id,
        invoiceNumber: transaction.transaction_number,
        customer: transaction.customer_name || '-',
        dueDate,
        ageDays,
        amount: Math.max(0, Number(transaction.total_amount) - Number(transaction.paid_amount)),
      }
    })
    .filter((item) => item.amount > 0)
}

/** Utang manual: sisa tagihan pengeluaran yang belum lunas. */
export function manualPayableItems(transactions: ManualTransaction[], today: string) {
  return transactions
    .filter((transaction) => transaction.kind === 'expense' && transaction.status === 'recorded' && transaction.payment_status !== 'paid')
    .map((transaction) => {
      const incurredDate = transaction.created_at.slice(0, 10)
      const ageDays = Math.round((Date.parse(`${today}T00:00:00Z`) - Date.parse(`${incurredDate}T00:00:00Z`)) / 86400000)
      return {
        expenseId: transaction.id,
        recipient: transaction.customer_name || '',
        category: transaction.category || 'Lainnya',
        incurredDate,
        ageDays,
        amount: Math.max(0, Number(transaction.total_amount) - Number(transaction.paid_amount)),
      }
    })
    .filter((item) => item.amount > 0)
}
