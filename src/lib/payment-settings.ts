export type PaymentSettings = {
  id: boolean
  bank_name: string
  bank_account_number: string
  bank_account_name: string
  qris_image_url: string
  instructions: string
  enabled_methods: string[]
  customer_service_whatsapp: string
  updated_at: string
}

export type PaymentMethodRow = {
  id: string
  code: string
  label: string
  kind: 'bank_transfer' | 'qris' | 'midtrans' | 'custom' | string
  instructions: string | null
  image_url: string | null
  bank_name: string | null
  account_number: string | null
  account_name: string | null
  is_active: boolean
  is_system: boolean
  sort_order: number
  created_at?: string
  updated_at?: string
}

export const paymentMethodColumns =
  'id, code, label, kind, instructions, image_url, bank_name, account_number, account_name, is_active, is_system, sort_order, created_at, updated_at'

export const emptyPaymentSettings: PaymentSettings = {
  id: true,
  bank_name: '',
  bank_account_number: '',
  bank_account_name: '',
  qris_image_url: '',
  instructions: '',
  enabled_methods: [],
  customer_service_whatsapp: '6281213429736',
  updated_at: '',
}

export const normalizeWhatsappNumber = (value: string): string | null => {
  const digits = value.replace(/\D/g, '')
  const normalized = digits.startsWith('00')
    ? digits.slice(2)
    : digits.startsWith('0')
      ? `62${digits.slice(1)}`
      : digits.startsWith('8')
        ? `62${digits}`
        : digits

  return /^[1-9]\d{7,14}$/.test(normalized) ? normalized : null
}

export const createPaymentContactLink = (
  whatsappNumber: string,
  reference: string,
  description: string,
  amount: number,
) => {
  const message = [
    'Halo NEW RAJAWALI MOTOR, saya ingin membayar tagihan servis.',
    `Referensi tagihan: ${reference}`,
    `Rincian: ${description}`,
    `Sisa tagihan: Rp ${amount.toLocaleString('id-ID')}`,
    'Saya akan mengirim bukti pembayaran untuk diverifikasi admin.',
  ].join('\n')

  return `https://wa.me/${whatsappNumber}?text=${encodeURIComponent(message)}`
}
