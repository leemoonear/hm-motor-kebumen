import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import {
  ChevronDown, Plus, Printer, RefreshCw, Search, Trash2,
} from 'lucide-react'
import { supabase } from './lib/supabase'
import { FileUploadField } from './ui/Field'
import { uploadToBucket } from './lib/upload'
import {
  contentTypeFromFileName, PAYMENT_FILE_MAX_BYTES, paymentFileExtension, paymentUploadContentType,
} from './lib/payment-files'
import PaymentFileActions from './PaymentFileActions'
import { printDocument } from './lib/print-document'
import {
  manualPaymentMethodLabels,
  paymentStatusLabel,
  type ManualTransaction,
  type ManualTransactionAudit,
  type ManualTransactionItem,
  type ManualTransactionPayment,
  type PaymentInstruction,
  type PaymentInstructionTarget,
} from './lib/manual-transactions'

type DraftItem = {
  category: string
  description: string
  quantity: string
  unitPrice: string
  discount: string
  tax: string
}

const draftItem = (category: string): DraftItem => ({
  category,
  description: '',
  quantity: '1',
  unitPrice: '',
  discount: '',
  tax: '',
})

const lineTotal = (item: DraftItem): number => {
  const quantity = Number(item.quantity)
  const unitPrice = Number(item.unitPrice)
  if (!Number.isFinite(quantity) || !Number.isFinite(unitPrice)) return 0
  return Math.round((quantity * unitPrice - (Number(item.discount) || 0) + (Number(item.tax) || 0)) * 100) / 100
}

const toLocalDateTimeInput = (value?: string | null): string => {
  if (!value) {
    const now = new Date(Date.now() - new Date().getTimezoneOffset() * 60000)
    return now.toISOString().slice(0, 16)
  }
  const local = new Date(new Date(value).getTime() - new Date(value).getTimezoneOffset() * 60000)
  return local.toISOString().slice(0, 16)
}

const todayInput = () => new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 10)

// ---------------------------------------------------------------------------
// Editor instruksi pembayaran KHUSUS satu transaksi
// ---------------------------------------------------------------------------
const instructionMethods = [
  ['bank_transfer', 'Transfer bank'],
  ['qris', 'QRIS'],
  ['e_wallet', 'E-wallet'],
  ['cash', 'Tunai'],
  ['midtrans', 'Midtrans'],
  ['other', 'Lainnya'],
] as const

export function PaymentInstructionEditor({
  target,
  instruction,
  language,
  title,
  defaultAmount,
  onSaved,
  onPickerStart,
  onPickerEnd,
}: {
  target: PaymentInstructionTarget
  instruction: PaymentInstruction | undefined
  language: 'id' | 'en'
  title?: string
  defaultAmount?: number
  onSaved: () => void | Promise<void>
  onPickerStart?: () => void
  onPickerEnd?: () => void
}) {
  const t = (text: string) => language === 'en' ? text : ({
    'Set a payment instruction': 'Atur instruksi pembayaran',
    'Payment method': 'Metode pembayaran',
    'Provider / bank': 'Penyedia / bank',
    'Account number / payment destination': 'Nomor rekening / tujuan pembayaran',
    'Account holder name': 'Atas nama penerima',
    'Amount to pay (Rp)': 'Nominal yang harus dibayar (Rp)',
    'Notes / instructions': 'Catatan / instruksi',
    'Attachment (optional, JPG/PNG/PDF max. 5 MB)': 'Lampiran (opsional, JPG/PNG/PDF maks. 5 MB)',
    'Save instruction': 'Simpan instruksi',
    'Deactivate': 'Nonaktifkan',
    'No payment instruction has been sent yet.': 'Belum ada instruksi pembayaran yang dikirim.',
    'Waiting for admin payment instructions.': 'Menunggu instruksi pembayaran dari admin.',
    'Fill the account number for this method.': 'Isi nomor rekening untuk metode ini.',
    'Payment instruction saved.': 'Instruksi pembayaran tersimpan.',
  }[text] ?? text)
  const [open, setOpen] = useState(false)
  const [method, setMethod] = useState(instruction?.method ?? 'bank_transfer')
  const [providerName, setProviderName] = useState(instruction?.provider_name ?? '')
  const [accountNumber, setAccountNumber] = useState(instruction?.account_number ?? '')
  const [accountName, setAccountName] = useState(instruction?.account_name ?? '')
  const [amount, setAmount] = useState(instruction?.amount != null ? String(instruction.amount) : defaultAmount ? String(Math.round(defaultAmount)) : '')
  const [notes, setNotes] = useState(instruction?.notes ?? '')
  const [attachment, setAttachment] = useState<File | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    setMethod(instruction?.method ?? 'bank_transfer')
    setProviderName(instruction?.provider_name ?? '')
    setAccountNumber(instruction?.account_number ?? '')
    setAccountName(instruction?.account_name ?? '')
    setAmount(instruction?.amount != null ? String(instruction.amount) : defaultAmount ? String(Math.round(defaultAmount)) : '')
    setNotes(instruction?.notes ?? '')
    setAttachment(null)
  }, [instruction, defaultAmount])

  const summary = instruction
    ? [
        manualPaymentMethodLabels[instruction.method] ?? instruction.method,
        instruction.provider_name,
        instruction.account_number,
      ].filter(Boolean).join(' · ')
    : t('No payment instruction has been sent yet.')

  const save = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    if (['bank_transfer', 'e_wallet', 'other'].includes(method) && !accountNumber.trim()) {
      setError(t('Fill the account number for this method.'))
      return
    }
    const parsedAmount = amount.trim() ? Number(amount) : null
    if (parsedAmount !== null && (!Number.isSafeInteger(parsedAmount) || parsedAmount < 0)) {
      setError('Nominal harus berupa rupiah utuh.')
      return
    }
    setBusy(true)
    try {
      let attachmentPath: string | null = instruction?.attachment_path ?? null
      if (attachment) {
        const contentType = paymentUploadContentType(attachment.type, attachment.name)
        const extension = contentType ? paymentFileExtension(contentType) : null
        if (!contentType || !extension || attachment.size > PAYMENT_FILE_MAX_BYTES) {
          throw new Error('Lampiran harus JPG, PNG, atau PDF maksimal 5 MB.')
        }
        const { data: userData } = await supabase.auth.getUser()
        const uploaderId = userData.user?.id
        if (!uploaderId) throw new Error('Sesi admin berakhir. Silakan masuk kembali.')
        const objectPath = `${uploaderId}/${crypto.randomUUID()}.${extension}`
        await uploadToBucket('payment-instruction-attachments', objectPath, attachment, contentType)
        attachmentPath = objectPath
      }
      const payload = {
        method,
        provider_name: providerName.trim() || null,
        account_number: accountNumber.trim() || null,
        account_name: accountName.trim() || null,
        amount: parsedAmount,
        notes: notes.trim() || null,
        attachment_path: attachmentPath,
        is_active: true,
      }
      if (instruction) {
        const { error: updateError } = await supabase
          .from('payment_instructions')
          .update(payload)
          .eq('id', instruction.id)
        if (updateError) throw updateError
      } else {
        const { error: insertError } = await supabase
          .from('payment_instructions')
          .insert({
            ...payload,
            invoice_id: target.invoiceId ?? null,
            proposal_id: target.proposalId ?? null,
            manual_transaction_id: target.manualTransactionId ?? null,
          })
        if (insertError) throw insertError
      }
      setAttachment(null)
      setOpen(false)
      await onSaved()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Instruksi pembayaran gagal disimpan.')
    } finally {
      setBusy(false)
    }
  }

  const deactivate = async () => {
    if (!instruction) return
    if (!window.confirm('Nonaktifkan instruksi pembayaran ini? Customer akan melihat pesan menunggu instruksi baru.')) return
    setBusy(true)
    setError('')
    try {
      const { error: deactivateError } = await supabase
        .from('payment_instructions')
        .update({ is_active: false })
        .eq('id', instruction.id)
      if (deactivateError) throw deactivateError
      setOpen(false)
      await onSaved()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Instruksi gagal dinonaktifkan.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="payment-instruction-editor">
      <div className="payment-instruction-summary">
        <div>
          <strong>{title ?? 'Instruksi pembayaran transaksi'}</strong>
          <small>{summary}</small>
        </div>
        <button type="button" className="secondary-button" onClick={() => setOpen((value) => !value)}>
          {open ? 'Tutup' : t('Set a payment instruction')} <ChevronDown size={15} />
        </button>
      </div>
      {open && (
        <form className="payment-instruction-form" onSubmit={(event) => { void save(event) }}>
          <div className="admin-invoice-amounts">
            <label>{t('Payment method')}
              <select value={method} onChange={(event) => setMethod(event.target.value)}>
                {instructionMethods.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select>
            </label>
            <label>{t('Provider / bank')}
              <input maxLength={100} value={providerName} onChange={(event) => setProviderName(event.target.value)} placeholder="BCA / QRIS / OVO" />
            </label>
            <label>{t('Account number / payment destination')}
              <input maxLength={120} value={accountNumber} onChange={(event) => setAccountNumber(event.target.value)} placeholder="1234567890" />
            </label>
            <label>{t('Account holder name')}
              <input maxLength={160} value={accountName} onChange={(event) => setAccountName(event.target.value)} placeholder="PT / nama pemilik" />
            </label>
            <label>{t('Amount to pay (Rp)')}
              <input type="number" min={0} step={1} value={amount} onChange={(event) => setAmount(event.target.value)} placeholder="Nominal tagihan" />
            </label>
          </div>
          <label>{t('Notes / instructions')}
            <textarea maxLength={1000} rows={3} value={notes} onChange={(event) => setNotes(event.target.value)} placeholder="Contoh: transfer sesuai nominal, cantumkan nomor transaksi." />
          </label>
          <FileUploadField
            label={t('Attachment (optional, JPG/PNG/PDF max. 5 MB)')}
            accept="image/jpeg,image/png,application/pdf"
            disabled={busy}
            onPickerStart={onPickerStart}
            onPickerEnd={onPickerEnd}
            onFileSelect={(file) => { setAttachment(file); onPickerEnd?.() }}
          />
          {error && <p className="admin-error" role="alert">{error}</p>}
          <div className="payment-instruction-actions">
            <button className="primary-button" type="submit" disabled={busy}>{busy ? 'Menyimpan...' : t('Save instruction')}</button>
            {instruction && <button className="secondary-button" type="button" disabled={busy} onClick={() => { void deactivate() }}>{t('Deactivate')}</button>}
          </div>
        </form>
      )}
    </div>
  )
}

// ---------------------------------------------------------------------------
// Panel transaksi manual / walk-in
// ---------------------------------------------------------------------------
export function ManualTransactionsPanel({
  staffRole,
  language,
  locale,
  paymentMethods,
  incomeCategories,
  expenseCategories,
  transactions,
  items,
  payments,
  audit,
  instructions,
  onRefresh,
  onInstructionsChanged,
  onPickerStart,
  onPickerEnd,
}: {
  staffRole: string
  language: 'id' | 'en'
  locale: string
  paymentMethods: [string, string][]
  incomeCategories: string[]
  expenseCategories: string[]
  transactions: ManualTransaction[]
  items: ManualTransactionItem[]
  payments: ManualTransactionPayment[]
  audit: ManualTransactionAudit[]
  instructions: PaymentInstruction[]
  onRefresh: () => void | Promise<void>
  onInstructionsChanged: () => void | Promise<void>
  onPickerStart: () => void
  onPickerEnd: () => void
}) {
  const canWrite = ['super_admin', 'owner', 'manager', 'admin', 'cashier'].includes(staffRole)
  const canEdit = ['super_admin', 'owner', 'manager', 'admin'].includes(staffRole)
  const money = (value: number) => new Intl.NumberFormat(locale, { style: 'currency', currency: 'IDR', maximumFractionDigits: 0 }).format(value || 0)

  const [showForm, setShowForm] = useState(false)
  const [kind, setKind] = useState<'income' | 'expense'>('income')
  const [source, setSource] = useState<'manual' | 'adjustment'>('manual')
  const [customerName, setCustomerName] = useState('')
  const [customerPhone, setCustomerPhone] = useState('')
  const [customerAddress, setCustomerAddress] = useState('')
  const [vehicleBrand, setVehicleBrand] = useState('')
  const [vehicleModel, setVehicleModel] = useState('')
  const [vehiclePlate, setVehiclePlate] = useState('')
  const [vehicleNotes, setVehicleNotes] = useState('')
  const [description, setDescription] = useState('')
  const [dueDate, setDueDate] = useState('')
  const [paidAt, setPaidAt] = useState(toLocalDateTimeInput())
  const [initialPayment, setInitialPayment] = useState('')
  const [paymentMethod, setPaymentMethod] = useState(paymentMethods[0]?.[0] ?? 'cash')
  const [notes, setNotes] = useState('')
  const [attachmentFile, setAttachmentFile] = useState<File | null>(null)
  const [formItems, setFormItems] = useState<DraftItem[]>([draftItem(incomeCategories[0] ?? 'Lainnya')])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const [expandedId, setExpandedId] = useState('')
  const [editId, setEditId] = useState('')
  const [editDescription, setEditDescription] = useState('')
  const [editReason, setEditReason] = useState('')
  const [paymentDrafts, setPaymentDrafts] = useState<Record<string, { amount: string; method: string; paidAt: string; reference: string }>>({})
  const [paymentBusyId, setPaymentBusyId] = useState('')
  const [voidBusyId, setVoidBusyId] = useState('')

  const [query, setQuery] = useState('')
  const [kindFilter, setKindFilter] = useState<'all' | 'income' | 'expense'>('all')
  const [statusFilter, setStatusFilter] = useState('all')
  const [categoryFilter, setCategoryFilter] = useState('all')
  const [dateFrom, setDateFrom] = useState('')
  const [dateTo, setDateTo] = useState('')

  const categories = kind === 'income' ? incomeCategories : expenseCategories
  const draftTotal = formItems.reduce((sum, item) => sum + lineTotal(item), 0)

  const changeKind = (next: 'income' | 'expense') => {
    setKind(next)
    const nextCategories = next === 'income' ? incomeCategories : expenseCategories
    setFormItems((current) => current.map((item) => ({
      ...item,
      category: nextCategories.includes(item.category) ? item.category : nextCategories[0] ?? 'Lainnya',
    })))
  }

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    setNotice('')
    const parsedItems = formItems.map((item) => ({
      category: item.category,
      description: item.description.trim(),
      quantity: Number(item.quantity),
      unit_price: Number(item.unitPrice),
      discount: Number(item.discount || 0),
      tax: Number(item.tax || 0),
    }))
    if (!description.trim() || parsedItems.some((item) => !item.description || !(item.quantity > 0) || item.unit_price < 0)) {
      setError('Lengkapi keterangan transaksi dan setiap item (kategori, uraian, jumlah, harga).')
      return
    }
    const initial = initialPayment.trim() ? Number(initialPayment) : 0
    if (!Number.isSafeInteger(initial) || initial < 0 || initial > draftTotal) {
      setError('Pembayaran awal harus rupiah utuh antara 0 dan total transaksi.')
      return
    }
    setBusy(true)
    let attachmentPath: string | null = null
    let transactionSaved = false
    try {
      if (attachmentFile) {
        const contentType = paymentUploadContentType(attachmentFile.type, attachmentFile.name)
        const extension = contentType ? paymentFileExtension(contentType) : null
        if (!contentType || !extension || attachmentFile.size > PAYMENT_FILE_MAX_BYTES) {
          throw new Error('Lampiran harus JPG, PNG, atau PDF maksimal 5 MB.')
        }
        const { data: userData } = await supabase.auth.getUser()
        const uploaderId = userData.user?.id
        if (!uploaderId) throw new Error('Sesi admin berakhir. Silakan masuk kembali.')
        attachmentPath = `${uploaderId}/${crypto.randomUUID()}.${extension}`
        await uploadToBucket('expense-receipts', attachmentPath, attachmentFile, contentType)
      }
      const { error: rpcError } = await supabase.rpc('record_manual_transaction', {
        p_kind: kind,
        p_description: description.trim(),
        p_items: parsedItems,
        p_customer_name: customerName.trim() || null,
        p_customer_phone: customerPhone.trim() || null,
        p_customer_address: customerAddress.trim() || null,
        p_customer_id: null,
        p_vehicle_brand: vehicleBrand.trim() || null,
        p_vehicle_model: vehicleModel.trim() || null,
        p_vehicle_plate: vehiclePlate.trim() || null,
        p_vehicle_notes: vehicleNotes.trim() || null,
        p_due_at: dueDate ? new Date(`${dueDate}T23:59:59`).toISOString() : null,
        p_initial_payment: initial,
        p_payment_method: initial > 0 ? paymentMethod : null,
        p_paid_at: initial > 0 && paidAt ? new Date(paidAt).toISOString() : null,
        p_notes: notes.trim() || null,
        p_source: source,
        p_attachment_path: attachmentPath,
      })
      if (rpcError) throw rpcError
      transactionSaved = true
      setNotice('Transaksi manual tersimpan dan masuk ke laporan keuangan utama.')
      setDescription('')
      setCustomerName('')
      setCustomerPhone('')
      setCustomerAddress('')
      setVehicleBrand('')
      setVehicleModel('')
      setVehiclePlate('')
      setVehicleNotes('')
      setNotes('')
      setInitialPayment('')
      setAttachmentFile(null)
      setFormItems([draftItem(categories[0] ?? 'Lainnya')])
      await onRefresh()
    } catch (cause) {
      if (attachmentPath && !transactionSaved) {
        void supabase.storage.from('expense-receipts').remove([attachmentPath]).catch(() => undefined)
      }
      setError(cause instanceof Error ? cause.message : 'Transaksi manual gagal disimpan.')
    } finally {
      setBusy(false)
    }
  }

  const addPayment = async (transaction: ManualTransaction) => {
    const draft = paymentDrafts[transaction.id]
    if (!draft) return
    const amount = Number(draft.amount)
    setPaymentBusyId(transaction.id)
    setError('')
    try {
      const { error: rpcError } = await supabase.rpc('add_manual_transaction_payment', {
        p_transaction_id: transaction.id,
        p_amount: amount,
        p_payment_method: draft.method || 'cash',
        p_paid_at: draft.paidAt ? new Date(draft.paidAt).toISOString() : null,
        p_reference: null,
        p_notes: draft.reference.trim() || null,
      })
      if (rpcError) throw rpcError
      setPaymentDrafts((current) => {
        const next = { ...current }
        delete next[transaction.id]
        return next
      })
      await onRefresh()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Pembayaran gagal dicatat.')
    } finally {
      setPaymentBusyId('')
    }
  }

  const saveEdit = async (transaction: ManualTransaction) => {
    setBusy(true)
    setError('')
    try {
      const { error: rpcError } = await supabase.rpc('update_manual_transaction', {
        p_transaction_id: transaction.id,
        p_description: editDescription.trim() || transaction.description,
        p_customer_name: transaction.customer_name,
        p_customer_phone: transaction.customer_phone,
        p_customer_address: transaction.customer_address,
        p_vehicle_brand: transaction.vehicle_brand,
        p_vehicle_model: transaction.vehicle_model,
        p_vehicle_plate: transaction.vehicle_plate,
        p_due_at: transaction.due_at,
        p_notes: transaction.notes,
        p_reason: editReason.trim(),
      })
      if (rpcError) throw rpcError
      setEditId('')
      setEditReason('')
      await onRefresh()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Perubahan gagal disimpan.')
    } finally {
      setBusy(false)
    }
  }

  const voidTransaction = async (transaction: ManualTransaction) => {
    const reason = window.prompt(`Alasan pembatalan ${transaction.transaction_number} wajib diisi:`)
    if (!reason?.trim()) return
    setVoidBusyId(transaction.id)
    setError('')
    try {
      const { error: rpcError } = await supabase.rpc('void_manual_transaction', {
        p_transaction_id: transaction.id,
        p_reason: reason.trim(),
      })
      if (rpcError) throw rpcError
      await onRefresh()
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Transaksi gagal dibatalkan.')
    } finally {
      setVoidBusyId('')
    }
  }

  const printReceipt = (transaction: ManualTransaction) => {
    const transactionItems = items.filter((item) => item.transaction_id === transaction.id)
    const transactionPayments = payments.filter((payment) => payment.transaction_id === transaction.id && payment.status === 'paid')
    printDocument('receipt', {
      number: transaction.transaction_number,
      date: transaction.created_at,
      kind: transaction.kind,
      source: transaction.source,
      description: transaction.description,
      customer: transaction.customer_name,
      phone: transaction.customer_phone,
      address: transaction.customer_address,
      vehicle: [transaction.vehicle_brand, transaction.vehicle_model, transaction.vehicle_plate].filter(Boolean).join(' '),
      total: Number(transaction.total_amount),
      paid: Number(transaction.paid_amount),
      remaining: Math.max(0, Number(transaction.total_amount) - Number(transaction.paid_amount)),
      paymentStatus: transaction.payment_status,
      status: transaction.status,
      voidReason: transaction.void_reason,
      notes: transaction.notes,
      items: transactionItems.map((item) => ({
        description: item.description,
        category: item.category,
        qty: Number(item.quantity),
        price: Number(item.unit_price),
        discount: Number(item.discount),
        tax: Number(item.tax),
        total: Number(item.line_total),
      })),
      payments: transactionPayments.map((payment) => ({
        date: payment.paid_at,
        number: payment.id.slice(0, 8).toUpperCase(),
        method: payment.payment_method,
        amount: Number(payment.amount),
        notes: payment.notes,
      })),
    })
  }

  const filtered = transactions.filter((transaction) => {
    if (kindFilter !== 'all' && transaction.kind !== kindFilter) return false
    if (statusFilter !== 'all' && transaction.payment_status !== statusFilter) return false
    if (categoryFilter !== 'all' && transaction.category !== categoryFilter) return false
    const day = transaction.created_at.slice(0, 10)
    if (dateFrom && day < dateFrom) return false
    if (dateTo && day > dateTo) return false
    const needle = query.trim().toLowerCase()
    if (!needle) return true
    return [
      transaction.transaction_number,
      transaction.customer_name,
      transaction.vehicle_plate,
      transaction.description,
      transaction.category,
    ].some((value) => String(value ?? '').toLowerCase().includes(needle))
  })

  return (
    <section className="admin-table-card manual-transactions" data-page="admin-transactions-manual">
      <div className="admin-table-heading">
        <h2><Plus size={18} /> Tambah Transaksi Manual</h2>
        <span>Walk-in · satu pembukuan dengan transaksi aplikasi</span>
      </div>
      <p className="payment-method-note">
        Pemasukan dan pengeluaran walk-in masuk ke dashboard, arus kas, serta ekspor PDF/Excel/Word yang sama.
        Hanya pembayaran yang benar-benar diterima yang dihitung sebagai kas; sisa tagihan menjadi piutang/utang.
      </p>
      {error && <p className="admin-error" role="alert">{error}</p>}
      {notice && <p className="account-notice" role="status">{notice}</p>}
      {canWrite && (
        <>
          <button type="button" className="primary-button manual-transactions-toggle" onClick={() => setShowForm((value) => !value)}>
            <Plus size={16} /> {showForm ? 'Tutup form' : 'Tambah Transaksi Manual'}
          </button>
          {showForm && (
            <form className="admin-invoice-form manual-transaction-form" onSubmit={(event) => { void submit(event) }}>
              <div className="admin-invoice-amounts">
                <label>Jenis transaksi
                  <select value={kind} onChange={(event) => changeKind(event.target.value === 'expense' ? 'expense' : 'income')}>
                    <option value="income">Pemasukan</option>
                    <option value="expense">Pengeluaran</option>
                  </select>
                </label>
                <label>Sumber
                  <select value={source} onChange={(event) => setSource(event.target.value === 'adjustment' ? 'adjustment' : 'manual')}>
                    <option value="manual">Manual / Walk-in</option>
                    <option value="adjustment">Penyesuaian (audit trail)</option>
                  </select>
                </label>
                <label>Tanggal & jam transaksi
                  <input type="datetime-local" required value={paidAt} onChange={(event) => setPaidAt(event.target.value)} />
                </label>
                <label>Jatuh tempo (opsional)
                  <input type="date" min={todayInput()} value={dueDate} onChange={(event) => setDueDate(event.target.value)} />
                </label>
              </div>
              <label>Keterangan transaksi
                <input maxLength={500} required value={description} onChange={(event) => setDescription(event.target.value)} placeholder="Contoh: Servis berkala Toyota Avanza" />
              </label>
              <div className="admin-invoice-amounts">
                <label>Nama pelanggan (opsional)
                  <input maxLength={160} value={customerName} onChange={(event) => setCustomerName(event.target.value)} />
                </label>
                <label>Nomor WhatsApp (opsional)
                  <input inputMode="tel" maxLength={30} value={customerPhone} onChange={(event) => setCustomerPhone(event.target.value)} />
                </label>
                <label>Alamat (opsional)
                  <input maxLength={250} value={customerAddress} onChange={(event) => setCustomerAddress(event.target.value)} />
                </label>
              </div>
              <div className="admin-invoice-amounts">
                <label>Merek kendaraan
                  <input maxLength={80} value={vehicleBrand} onChange={(event) => setVehicleBrand(event.target.value)} placeholder="Toyota" />
                </label>
                <label>Model kendaraan
                  <input maxLength={80} value={vehicleModel} onChange={(event) => setVehicleModel(event.target.value)} placeholder="Avanza" />
                </label>
                <label>Nomor polisi
                  <input maxLength={20} value={vehiclePlate} onChange={(event) => setVehiclePlate(event.target.value.toUpperCase())} placeholder="B 1234 XX" />
                </label>
                <label>Info kendaraan tambahan
                  <input maxLength={250} value={vehicleNotes} onChange={(event) => setVehicleNotes(event.target.value)} placeholder="Tahun, warna, keluhan..." />
                </label>
              </div>

              <div className="invoice-lines-heading">
                <strong>{kind === 'income' ? 'Rincian pemasukan' : 'Rincian pengeluaran'}</strong>
                <button type="button" className="secondary-button" onClick={() => setFormItems((current) => [...current, draftItem(categories[0] ?? 'Lainnya')])}>
                  <Plus size={16} /> Tambah item
                </button>
              </div>
              <div className="manual-transaction-items">
                {formItems.map((item, index) => (
                  <div className="manual-transaction-item" key={index}>
                    <label>Kategori
                      <select value={item.category} onChange={(event) => setFormItems((current) => current.map((line, lineIndex) => lineIndex === index ? { ...line, category: event.target.value } : line))}>
                        {categories.map((category) => <option key={category} value={category}>{category}</option>)}
                        {!categories.includes('Lainnya') && <option value="Lainnya">Lainnya</option>}
                      </select>
                    </label>
                    <label>Uraian
                      <input maxLength={250} required value={item.description} onChange={(event) => setFormItems((current) => current.map((line, lineIndex) => lineIndex === index ? { ...line, description: event.target.value } : line))} />
                    </label>
                    <label>Jumlah
                      <input type="number" min="0.001" step="0.001" required value={item.quantity} onChange={(event) => setFormItems((current) => current.map((line, lineIndex) => lineIndex === index ? { ...line, quantity: event.target.value } : line))} />
                    </label>
                    <label>Harga satuan
                      <input type="number" min="0" step="0.01" required value={item.unitPrice} onChange={(event) => setFormItems((current) => current.map((line, lineIndex) => lineIndex === index ? { ...line, unitPrice: event.target.value } : line))} />
                    </label>
                    <label>Diskon
                      <input type="number" min="0" step="0.01" value={item.discount} onChange={(event) => setFormItems((current) => current.map((line, lineIndex) => lineIndex === index ? { ...line, discount: event.target.value } : line))} />
                    </label>
                    <label>Pajak
                      <input type="number" min="0" step="0.01" value={item.tax} onChange={(event) => setFormItems((current) => current.map((line, lineIndex) => lineIndex === index ? { ...line, tax: event.target.value } : line))} />
                    </label>
                    <span className="manual-transaction-item-total">Subtotal <strong>{money(lineTotal(item))}</strong></span>
                    <button type="button" className="icon-button" aria-label={`Hapus item ${index + 1}`} disabled={formItems.length === 1} onClick={() => setFormItems((current) => current.filter((_, lineIndex) => lineIndex !== index))}>
                      <Trash2 size={16} />
                    </button>
                  </div>
                ))}
              </div>
              <div className="manual-transaction-total">
                <span>Total transaksi</span>
                <strong>{money(draftTotal)}</strong>
              </div>
              <div className="admin-invoice-amounts">
                <label>{kind === 'income' ? 'Sudah diterima (Rp)' : 'Sudah dibayar (Rp)'}
                  <input type="number" min={0} step={1} max={Math.max(0, draftTotal)} value={initialPayment} onChange={(event) => setInitialPayment(event.target.value)} placeholder="0 = belum dibayar" />
                </label>
                <label>Metode pembayaran
                  <select value={paymentMethod} onChange={(event) => setPaymentMethod(event.target.value)}>
                    {paymentMethods.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                  </select>
                </label>
                <label>Catatan transaksi
                  <input maxLength={1000} value={notes} onChange={(event) => setNotes(event.target.value)} />
                </label>
              </div>
              <FileUploadField
                label="Lampiran bukti transaksi (opsional, JPG/PNG/PDF maks. 5 MB)"
                accept="image/jpeg,image/png,application/pdf"
                disabled={busy}
                onPickerStart={onPickerStart}
                onPickerEnd={onPickerEnd}
                onFileSelect={(file) => { setAttachmentFile(file); onPickerEnd() }}
              />
              <button className="primary-button" type="submit" disabled={busy || draftTotal <= 0}>
                {busy ? 'Menyimpan transaksi...' : 'Simpan transaksi manual'}
              </button>
            </form>
          )}
        </>
      )}

      <div className="manual-transaction-filters">
        <label className="history-search-field"><Search size={16} /><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Cari nomor, pelanggan, plat..." /></label>
        <select aria-label="Filter jenis" value={kindFilter} onChange={(event) => setKindFilter(event.target.value as typeof kindFilter)}>
          <option value="all">Semua jenis</option>
          <option value="income">Pemasukan</option>
          <option value="expense">Pengeluaran</option>
        </select>
        <select aria-label="Filter status pembayaran" value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
          <option value="all">Semua status</option>
          <option value="paid">Lunas</option>
          <option value="partial">Sebagian</option>
          <option value="unpaid">Belum dibayar</option>
        </select>
        <select aria-label="Filter kategori" value={categoryFilter} onChange={(event) => setCategoryFilter(event.target.value)}>
          <option value="all">Semua kategori</option>
          {[...new Set(transactions.map((transaction) => transaction.category).filter((value): value is string => Boolean(value)))].sort().map((category) => (
            <option key={category} value={category}>{category}</option>
          ))}
        </select>
        <input aria-label="Dari tanggal" type="date" value={dateFrom} onChange={(event) => setDateFrom(event.target.value)} />
        <input aria-label="Sampai tanggal" type="date" value={dateTo} onChange={(event) => setDateTo(event.target.value)} />
        <button type="button" className="secondary-button" onClick={() => { void onRefresh() }}><RefreshCw size={15} /> Muat ulang</button>
      </div>

      {filtered.length === 0 ? (
        <div className="admin-empty">Belum ada transaksi manual pada filter ini.</div>
      ) : filtered.map((transaction) => {
        const transactionItems = items.filter((item) => item.transaction_id === transaction.id)
        const transactionPayments = payments.filter((payment) => payment.transaction_id === transaction.id)
        const transactionAudit = audit.filter((row) => row.transaction_id === transaction.id)
        const instruction = instructions.find((row) => row.is_active && row.manual_transaction_id === transaction.id)
        const paymentDraft = paymentDrafts[transaction.id] ?? { amount: '', method: paymentMethods[0]?.[0] ?? 'cash', paidAt: toLocalDateTimeInput(), reference: '' }
        const remaining = Math.max(0, Number(transaction.total_amount) - Number(transaction.paid_amount))
        const expanded = expandedId === transaction.id
        return (
          <article className={transaction.status === 'voided' ? 'manual-transaction-card voided' : 'manual-transaction-card'} key={transaction.id}>
            <header className="manual-transaction-head">
              <div>
                <span className="mobile-eyebrow">{transaction.kind === 'income' ? 'Pemasukan' : 'Pengeluaran'} · {transaction.source === 'adjustment' ? 'Penyesuaian' : 'Manual / Walk-in'}</span>
                <strong>{transaction.transaction_number}</strong>
                <small>{new Date(transactionPayments[0]?.paid_at ?? transaction.created_at).toLocaleString(locale)} · {transaction.description}</small>
              </div>
              <span className={`invoice-status ${transaction.payment_status === 'paid' ? 'is-paid' : ''}`}>
                {transaction.status === 'voided' ? 'Dibatalkan' : paymentStatusLabel(transaction.payment_status, language)}
              </span>
            </header>
            <div className="manual-transaction-summary">
              <span>{transaction.customer_name || 'Tanpa nama pelanggan'}{transaction.customer_phone ? ` · ${transaction.customer_phone}` : ''}</span>
              {(transaction.vehicle_brand || transaction.vehicle_plate) && <span>{[transaction.vehicle_brand, transaction.vehicle_model, transaction.vehicle_plate].filter(Boolean).join(' · ')}</span>}
              <div><small>Total <strong>{money(Number(transaction.total_amount))}</strong></small><small>Dibayar <strong>{money(Number(transaction.paid_amount))}</strong></small><small>Sisa <strong>{money(remaining)}</strong></small></div>
            </div>
            <div className="manual-transaction-actions">
              <button type="button" className="secondary-button" onClick={() => setExpandedId(expanded ? '' : transaction.id)}>{expanded ? 'Tutup detail' : 'Detail'}</button>
              <button type="button" className="secondary-button" onClick={() => printReceipt(transaction)}><Printer size={15} /> Bukti</button>
              {canEdit && transaction.status === 'recorded' && remaining > 0 && (
                <button type="button" className="secondary-button" onClick={() => setExpandedId(transaction.id)}>Catat pembayaran</button>
              )}
              {canEdit && transaction.status === 'recorded' && (
                <button type="button" className="secondary-button" onClick={() => { setEditId(editId === transaction.id ? '' : transaction.id); setEditDescription(transaction.description); setEditReason('') }}>Edit keterangan</button>
              )}
              {canEdit && transaction.status === 'recorded' && (
                <button type="button" className="secondary-button" disabled={voidBusyId === transaction.id} onClick={() => { void voidTransaction(transaction) }}>
                  {voidBusyId === transaction.id ? 'Membatalkan...' : 'Batalkan'}
                </button>
              )}
            </div>

            {editId === transaction.id && (
              <div className="manual-transaction-edit">
                <label>Keterangan baru
                  <input maxLength={500} value={editDescription} onChange={(event) => setEditDescription(event.target.value)} />
                </label>
                <label>Alasan perubahan (wajib, masuk audit log)
                  <input maxLength={500} value={editReason} onChange={(event) => setEditReason(event.target.value)} />
                </label>
                <button type="button" className="primary-button" disabled={busy || !editReason.trim() || !editDescription.trim()} onClick={() => { void saveEdit(transaction) }}>Simpan perubahan</button>
              </div>
            )}

            {expanded && (
              <div className="manual-transaction-detail">
                <div className="manual-transaction-detail-grid">
                  <div><span>Pelanggan</span><strong>{transaction.customer_name || '—'}</strong></div>
                  <div><span>WhatsApp</span><strong>{transaction.customer_phone || '—'}</strong></div>
                  <div><span>Kendaraan</span><strong>{[transaction.vehicle_brand, transaction.vehicle_model].filter(Boolean).join(' ') || '—'}</strong></div>
                  <div><span>Nomor polisi</span><strong>{transaction.vehicle_plate || '—'}</strong></div>
                  <div><span>Jatuh tempo</span><strong>{transaction.due_at ? new Date(transaction.due_at).toLocaleDateString(locale) : '—'}</strong></div>
                  <div><span>Status</span><strong>{transaction.status === 'voided' ? `Dibatalkan: ${transaction.void_reason ?? ''}` : 'Tercatat'}</strong></div>
                </div>
                {transaction.attachment_path && (
                  <PaymentFileActions
                    fileName={`Lampiran transaksi.${paymentFileExtension(contentTypeFromFileName(transaction.attachment_path)) ?? 'pdf'}`}
                    contentType={contentTypeFromFileName(transaction.attachment_path)}
                    language={language}
                    resolveUrl={async () => {
                      const { data, error } = await supabase.storage
                        .from('expense-receipts')
                        .createSignedUrl(transaction.attachment_path as string, 60)
                      if (error) throw error
                      return data.signedUrl
                    }}
                  />
                )}
                <div className="manual-transaction-detail-block">
                  <strong>Item transaksi</strong>
                  {transactionItems.map((item) => (
                    <div key={item.id} className="manual-transaction-detail-line">
                      <small>{item.category} · {item.description} · {Number(item.quantity).toLocaleString(locale)} × {money(Number(item.unit_price))}</small>
                      <strong>{money(Number(item.line_total))}</strong>
                    </div>
                  ))}
                </div>
                <div className="manual-transaction-detail-block">
                  <strong>Riwayat pembayaran</strong>
                  {transactionPayments.length === 0 ? <small>Belum ada pembayaran.</small> : transactionPayments.map((payment) => (
                    <div key={payment.id} className="manual-transaction-detail-line">
                      <small>{new Date(payment.paid_at).toLocaleString(locale)} · {manualPaymentMethodLabels[payment.payment_method] ?? payment.payment_method}{payment.notes ? ` · ${payment.notes}` : ''}{payment.status === 'voided' ? ' · DIBATALKAN' : ''}</small>
                      <strong>{money(Number(payment.amount))}</strong>
                    </div>
                  ))}
                </div>
                {transaction.status === 'recorded' && remaining > 0 && canWrite && (
                  <div className="manual-transaction-payment-form">
                    <div className="admin-invoice-amounts">
                      <label>Nominal diterima
                        <input type="number" min={1} max={remaining} step={1} value={paymentDraft.amount} onChange={(event) => setPaymentDrafts((current) => ({ ...current, [transaction.id]: { ...paymentDraft, amount: event.target.value } }))} />
                      </label>
                      <label>Metode
                        <select value={paymentDraft.method} onChange={(event) => setPaymentDrafts((current) => ({ ...current, [transaction.id]: { ...paymentDraft, method: event.target.value } }))}>
                          {paymentMethods.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                        </select>
                      </label>
                      <label>Tanggal bayar
                        <input type="datetime-local" value={paymentDraft.paidAt} onChange={(event) => setPaymentDrafts((current) => ({ ...current, [transaction.id]: { ...paymentDraft, paidAt: event.target.value } }))} />
                      </label>
                      <label>Catatan
                        <input maxLength={300} value={paymentDraft.reference} onChange={(event) => setPaymentDrafts((current) => ({ ...current, [transaction.id]: { ...paymentDraft, reference: event.target.value } }))} />
                      </label>
                    </div>
                    <button type="button" className="primary-button" disabled={paymentBusyId === transaction.id || !(Number(paymentDraft.amount) > 0)} onClick={() => { void addPayment(transaction) }}>
                      {paymentBusyId === transaction.id ? 'Menyimpan...' : 'Simpan pembayaran'}
                    </button>
                  </div>
                )}
                <PaymentInstructionEditor
                  target={{ manualTransactionId: transaction.id }}
                  instruction={instruction}
                  language={language}
                  title="Instruksi pembayaran ke customer"
                  defaultAmount={remaining}
                  onSaved={onInstructionsChanged}
                  onPickerStart={onPickerStart}
                  onPickerEnd={onPickerEnd}
                />
                <div className="manual-transaction-detail-block">
                  <strong>Audit log</strong>
                  {transactionAudit.map((row) => (
                    <small key={row.id}>{new Date(row.created_at).toLocaleString(locale)} · {row.action}{row.reason ? ` · ${row.reason}` : ''}</small>
                  ))}
                  {transactionAudit.length === 0 && <small>Belum ada perubahan tercatat.</small>}
                </div>
              </div>
            )}
          </article>
        )
      })}
    </section>
  )
}
