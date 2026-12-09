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
