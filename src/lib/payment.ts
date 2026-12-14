export type PaymentMethod = 'all' | 'bank_transfer' | 'qris' | 'e_wallet' | 'credit_card'

export const paymentMethodOptions: { value: PaymentMethod; label: string }[] = [
  { value: 'all', label: 'Semua metode pembayaran' },
  { value: 'bank_transfer', label: 'Transfer bank / Virtual Account' },
  { value: 'qris', label: 'QRIS' },
  { value: 'e_wallet', label: 'E-wallet' },
  { value: 'credit_card', label: 'Kartu kredit' },
]

export const isPaymentMethod = (value: string): value is PaymentMethod =>
  paymentMethodOptions.some((option) => option.value === value)

type PaidInvoice = {
  id: string
  amount: number
  deposit_amount: number
  payment_status: string
}

type PaidInvoicePayment = {
  invoice_id: string
  amount: number
  status: string
}

/** Total paid for an invoice, including its deposit and paid ledger rows. */
export const calculatePaidForInvoice = (
  invoice: PaidInvoice,
  payments: readonly PaidInvoicePayment[],
): number => {
  const invoicePayments = payments.filter((payment) => payment.invoice_id === invoice.id)
  if (!invoicePayments.some((payment) => payment.status === 'paid') && invoice.payment_status === 'Dibayar') {
    return Number(invoice.amount)
  }
  return Number(invoice.deposit_amount) + invoicePayments.reduce(
    (sum, payment) => sum + (payment.status === 'paid' ? Number(payment.amount) : 0),
    0,
  )
}
