import { useCallback, useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import type { Session } from '@supabase/supabase-js'
import {
  Archive, ArchiveRestore, ArrowLeftRight, ArrowRight, Banknote, Boxes, CalendarCheck, CalendarDays,
  CalendarRange, Car, CarFront, ChartPie, ChevronDown, ChevronsLeft, ChevronsRight, ClipboardList, Clock,
  CreditCard, Download, FileSpreadsheet, FileText, Gauge, Landmark, Languages, LayoutDashboard, LogOut,
  MessageCircle, Moon, Plus, Printer, QrCode, ReceiptText, RefreshCw, Search, Settings, Smartphone, Sun,
  Trash2, TrendingDown, TrendingUp, Users, Wallet, WalletCards, Wrench,
} from 'lucide-react'
import { AnimatePresence, motion } from 'framer-motion'
import PaymentFileActions from './PaymentFileActions'
import AdminSupportChat from './AdminSupportChat'
import { ManualTransactionsPanel, PaymentInstructionEditor } from './ManualTransactionsAdmin'
import {
  manualExpenseCash,
  manualIncomeEvents,
  manualPayableItems,
  manualReceivableItems,
  manualUnpaidExpenses,
  manualTransactionAuditColumns,
  manualTransactionColumns,
  manualTransactionItemColumns,
  manualTransactionPaymentColumns,
  paymentInstructionColumns,
  type ManualTransaction,
  type ManualTransactionAudit,
  type ManualTransactionItem,
  type ManualTransactionPayment,
  type PaymentInstruction,
} from './lib/manual-transactions'
import {
  contentTypeFromFileName,
  PAYMENT_FILE_MAX_BYTES,
  paymentFileExtension,
  paymentUploadContentType,
} from './lib/payment-files'
import { supabase } from './lib/supabase'
import { APP_RELEASE } from './lib/app-release'
import { buildFinancialXlsx } from './lib/financial-xlsx'
import { buildFinancialDocx } from './lib/financial-docx'
import {
  agingBuckets,
  buildFinancialRows,
  normalizeIncomeEvents,
  payableItems,
  receivableItems,
  reconciliationFor,
  sumByKind,
  type TransactionOrigin,
} from './lib/financial-events'
import { CUSTOMER_SERVICE_DISPLAY_NUMBER } from './lib/contact'
import { bookingDisplayCode } from './lib/booking'
import { calculatePaidForInvoice } from './lib/payment'
import { printDocument } from './lib/print-document'
import { emptyPaymentSettings, normalizeWhatsappNumber, paymentMethodColumns, type PaymentMethodRow, type PaymentSettings } from './lib/payment-settings'
import { FileUploadField } from './ui/Field'
import { uploadToBucket } from './lib/upload'
import { readThemePreference, saveThemePreference } from './lib/theme'
import { localizeUiNode, readLanguagePreference, saveLanguagePreference, translateUi } from './lib/language'

type AdminBooking = {
  id: string
  booking_code?: string | null
  name: string
  phone: string
  brand: string
  model: string
  plate: string
  service: string
  date: string
  time: string
  status: string
  customer_id: string | null
}

type AdminInvoice = {
  id: string
  invoice_number: string
  description: string
  booking_id: string | null
  amount: number
  deposit_amount: number
  payment_status: string
  due_at: string | null
  created_at: string
  created_by?: string | null
  customer_name_snapshot?: string | null
  customer_phone_snapshot?: string | null
  customer_address_snapshot?: string | null
  vehicle_brand_snapshot?: string | null
  vehicle_model_snapshot?: string | null
  vehicle_plate_snapshot?: string | null
  cancelled_at?: string | null
  cancellation_reason?: string | null
}

type InvoiceItem = {
  id: string
  invoice_id: string
  item_type: string
  description: string
  quantity: number
  unit_price: number
  line_total: number
  category: string | null
  unit: string | null
}

type InvoicePayment = {
  id: string
  invoice_id: string
  amount: number
  payment_method: string
  status: string
  provider: string | null
  reference: string | null
  receipt_object_path: string | null
  created_at: string
  transaction_number?: string | null
  paid_at?: string | null
  notes?: string | null
}

type PaymentProof = {
  id: string
  invoice_id: string
  customer_id: string
  object_path: string
  amount: number
  payment_method: string
  transaction_at: string
  status: 'pending' | 'verified' | 'rejected'
  customer_note: string | null
  reviewer_note: string | null
  reviewed_by: string | null
  reviewed_at: string | null
  created_at: string
}

type BillingProposalItem = {
  item_type: string
  description: string
  quantity: number
  unit_price: number
  category?: string | null
  unit?: string | null
}

type BillingProposalAttachment = {
  path: string
  file_name: string
  content_type: string
}

type BillingProposal = {
  id: string
  booking_id: string
  customer_id: string
  description: string
  items: BillingProposalItem[]
  amount: number
  due_at: string | null
  payment_method: string
  payment_instructions: string
  qris_image_url: string
  status: string
  customer_payment_status: string
  payment_status: string
  payment_amount: number
  proof_object_path: string | null
  attachments: BillingProposalAttachment[]
  admin_payment_status: string
  transaction_at: string | null
  customer_note: string | null
  reviewer_note: string | null
  invoice_id: string | null
  created_at: string
}

type Expense = {
  id: string
  category: string
  description: string
  amount: number
  payment_method: string
  incurred_at: string
  paid_at?: string | null
  transaction_number?: string | null
  supplier_id?: string | null
  recipient_name?: string | null
  attachment_path?: string | null
  status?: string
  payment_status?: string
  notes?: string | null
  void_reason?: string | null
}

type FinancialDashboard = {
  income_cash: number
  expense_total: number
  net_total: number
  receivable_total: number
  payable_total: number
  cash_balance: number
  bank_balance: number
  qris_balance: number
  ewallet_balance: number
  other_balance: number
  income_by_method: Record<string, number>
  revenue_by_category: Record<string, number>
  expense_by_category: Record<string, number>
  opening_balance_total: number
  closing_balance_total: number
  unpaid_expense_period: number
}

const EXPENSE_CATEGORIES = [
  'Sparepart', 'Perlengkapan Bengkel', 'Peralatan', 'Perawatan Peralatan',
  'Gaji Karyawan', 'Insentif Staf', 'Listrik', 'Air', 'Internet', 'Sewa',
  'Transportasi', 'Operasional Kendaraan', 'Marketing', 'Iklan',
  'Administrasi', 'Pajak & Retribusi', 'Pembayaran Supplier',
  'Perawatan Operasional', 'Lainnya',
]

const INCOME_CATEGORIES = [
  'Servis Umum', 'Servis Mesin', 'Servis AC', 'Modifikasi', 'Body & Cat',
  'Kelistrikan', 'Sparepart', 'Aksesori', 'Jasa Tenaga Kerja', 'Lainnya',
]

type DailyFinancialRow = {
  report_date: string
  income_total: number
  expense_total: number
  net_total: number
  income_count: number
  expense_count: number
}

type StaffMember = {
  user_id: string
  email: string
  role: string
}

type Supplier = {
  id: string
  name: string
  phone: string | null
}

type InventoryItem = {
  id: string
  sku: string
  name: string
  category: string
  unit: string
  stock_on_hand: number
  reorder_point: number
  cost_price: number
  sale_price: number
  supplier_id: string | null
  is_active: boolean
}

type InventoryMovement = {
  id: string
  inventory_item_id: string
  movement_type: string
  quantity_delta: number
  stock_before: number
  stock_after: number
  reason: string
  reference: string | null
  created_at: string
}

type InvoiceLineDraft = {
  item_type: 'service' | 'part' | 'labor' | 'fee' | 'discount' | 'tax'
  description: string
  quantity: string
  unit_price: string
  category: string
  unit: string
}

const newInvoiceLine = (): InvoiceLineDraft => ({
  item_type: 'service',
  description: '',
  quantity: '1',
  unit_price: '',
  category: '',
  unit: '',
})

const bookingStatuses = [
  'Menunggu konfirmasi',
  'Dikonfirmasi',
  'Dijadwalkan',
  'Kendaraan masuk',
  'Sedang diperbaiki',
  'Dikerjakan',
  'Menunggu sparepart',
  'Selesai',
  'Siap Diambil',
  'Dibatalkan',
]

const paymentMethods = [
  ['cash', 'Tunai'],
  ['bank_transfer', 'Transfer bank'],
  ['qris', 'QRIS'],
  ['e_wallet', 'E-wallet'],
  ['credit_card', 'Kartu kredit'],
  ['other', 'Lainnya'],
] as const

const jakartaParts = (value: string | Date) => {
  const parts = Object.fromEntries(new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Jakarta', year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', hourCycle: 'h23',
  }).formatToParts(new Date(value)).map((part) => [part.type, part.value]))
  return parts as Record<string, string>
}
const toJakartaDay = (value: string | Date) => {
  const parts = jakartaParts(value)
  return `${parts.year}-${parts.month}-${parts.day}`
}
// NON_REVENUE_INVOICE_STATUSES ada di lib/financial-events (aturan yang
// sama dengan view finance_income_events).
// Kas keluar dicatat pada tanggal bayar; utang yang belum lunas memakai tanggal tagihan.
const invoiceCustomerName = (invoice: { customer_name_snapshot?: string | null; booking_id?: string | null } | undefined, bookings: { id: string; name?: string | null }[]) =>
  invoice?.customer_name_snapshot?.trim() || bookings.find((booking) => booking.id === invoice?.booking_id)?.name?.trim() || '-'
const expenseCashAt = (expense: { paid_at?: string | null; incurred_at: string }) => expense.paid_at || expense.incurred_at

const getJakartaDateInput = () => {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Jakarta',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(new Date())
  const part = (type: Intl.DateTimeFormatPartTypes) =>
    parts.find((item) => item.type === type)?.value ?? ''
  return `${part('year')}-${part('month')}-${part('day')}`
}

const isFinanceStaffRole = (role: string | null) =>
  ['super_admin', 'owner', 'manager', 'admin', 'cashier'].includes(role ?? '')

// preview_operational_counts returns per-table categories; roll them up into
// the DATA MANAGEMENT category totals shown in the UI.
const dmPreviewCategoryMap: Record<string, string> = {
  bookings: 'bookings',
  invoices: 'invoices',
  invoice_items: 'invoices',
  invoice_payments: 'payments',
  payment_transactions: 'payments',
  payments: 'payments',
  payment_proofs: 'payment_proofs',
  billing_proposals: 'billing_proposals',
  expenses: 'expenses',
  inventory_movements: 'inventory_movements',
  support_messages: 'support_chat',
  support_conversations: 'support_chat',
  support_chat: 'support_chat',
  history_archive_batches: 'archives',
  history_archive_entries: 'archives',
  archives: 'archives',
}

function mapDmPreviewCounts(rows: { category?: string; record_count?: number; count?: number }[]): Record<string, number> {
  const counts: Record<string, number> = {}
  for (const row of rows) {
    if (!row.category) continue
    const mapped = dmPreviewCategoryMap[row.category] ?? row.category
    counts[mapped] = (counts[mapped] ?? 0) + Number(row.record_count ?? row.count ?? 0)
  }
  return counts
}

async function functionErrorMessage(error: unknown, fallback: string): Promise<string> {
  const context = (error as { context?: unknown } | null)?.context
  if (context instanceof Response) {
    try {
      const payload = await context.clone().json() as { error?: unknown; message?: unknown }
      const message = typeof payload.error === 'string' ? payload.error : typeof payload.message === 'string' ? payload.message : ''
      if (message) return message
    } catch { /* response body is not JSON */ }
  }
  return error instanceof Error && error.message ? error.message : fallback
}

const formatReportDate = (date: string, locale = 'id-ID') =>
  new Date(`${date}T00:00:00Z`).toLocaleDateString(locale, {
    timeZone: 'UTC',
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  })

type AdminMobileTab = {
  id: string
  label: string
  sections: { id: string; label: string }[]
}

// Phone-only navigation mirroring the native Kotlin admin shell: a
// horizontally scrollable tab row (Booking, Chat, Keuangan, Stok, Staf) with
// chips for tabs that group several web sections. Hidden above 640px by CSS,
// so the desktop sidebar stays the only navigation there.
function AdminMobileNav({
  activeSection,
  chatWaitingCount,
  staffRole,
  t,
  onSelect,
}: {
  activeSection: string
  chatWaitingCount: number
  staffRole: string
  t: (text: string) => string
  onSelect: (section: string) => void
}) {
  const lastSectionByTab = useRef<Record<string, string>>({})
  const canReadFinance = isFinanceStaffRole(staffRole)
  const canManageCustomerPayments = ['super_admin', 'owner', 'manager', 'admin'].includes(staffRole)
  const canManageData = staffRole === 'super_admin' || staffRole === 'owner'
  const tabs: AdminMobileTab[] = [
    {
      id: 'booking',
      label: t('Booking'),
      sections: [
        { id: 'overview', label: t('Ringkasan') },
        { id: 'admin-bookings', label: t('Booking') },
      ],
    },
    {
      id: 'chat',
      label: chatWaitingCount > 0 ? `${t('Chat')} ${chatWaitingCount}` : t('Chat'),
      sections: [{ id: 'admin-support-chat', label: t('Chat pelanggan') }],
    },
    {
      id: 'keuangan',
      label: t('Keuangan'),
      sections: [
        ...(canReadFinance ? [
          { id: 'admin-finance', label: t('Ringkasan') },
          { id: 'admin-billing-proposals', label: t('Penawaran') },
        ] : []),
        { id: 'admin-invoices', label: t('Invoice') },
        { id: 'admin-payments', label: t('Pembayaran') },
        { id: 'admin-expenses', label: t('Pengeluaran') },
        ...(canReadFinance ? [{ id: 'admin-transactions-manual', label: t('Transaksi Manual') }] : []),
        ...(canManageCustomerPayments ? [{ id: 'admin-customer-payments', label: t('Customer') }] : []),
      ],
    },
    {
      id: 'inventaris',
      label: t('Stok'),
      sections: [{ id: 'admin-inventory', label: t('Stok') }],
    },
    ...(staffRole === 'super_admin' || staffRole === 'owner'
      ? [{
          id: 'staf',
          label: t('Staf'),
          sections: [
            ...(staffRole === 'super_admin' ? [{ id: 'admin-staff', label: t('Staf') }] : []),
            ...(canManageData ? [{ id: 'admin-data-management', label: t('Data') }] : []),
          ],
        }]
      : []),
  ]
  const activeTab = tabs.find((tab) => tab.sections.some((section) => section.id === activeSection)) ?? tabs[0]
  const selectTab = (tab: AdminMobileTab) => {
    if (tab.sections.some((section) => section.id === activeSection)) return
    onSelect(lastSectionByTab.current[tab.id] ?? tab.sections[0].id)
  }
  const selectSection = (section: { id: string; label: string }) => {
    lastSectionByTab.current[activeTab.id] = section.id
    onSelect(section.id)
  }
  return (
    <nav className="admin-mobile-nav" aria-label={t('Navigasi admin')}>
      <div className="admin-mobile-tabs" role="tablist" aria-label={t('Menu admin')}>
        {tabs.map((tab) => (
          <button
            key={tab.id}
            type="button"
            role="tab"
            aria-selected={activeTab.id === tab.id}
            className={activeTab.id === tab.id ? 'admin-mobile-tab active' : 'admin-mobile-tab'}
            onClick={() => selectTab(tab)}
          >
            {tab.label}
          </button>
        ))}
      </div>
      {activeTab.sections.length > 1 && (
        <div className="admin-mobile-chips">
          {activeTab.sections.map((section) => (
            <button
              key={section.id}
              type="button"
              aria-current={activeSection === section.id ? 'page' : undefined}
              className={activeSection === section.id ? 'admin-mobile-chip active' : 'admin-mobile-chip'}
              onClick={() => selectSection(section)}
            >
              {section.label}
            </button>
          ))}
        </div>
      )}
    </nav>
  )
}

function AdminBillingProposalCard({
  proposal,
  booking,
  locale,
  language,
  busy,
  onReview,
  onSetPaymentStatus,
  onIssueInvoice,
}: {
  proposal: BillingProposal
  booking: AdminBooking | undefined
  locale: string
  language: 'id' | 'en'
  busy: boolean
  onReview: (decision: 'verified' | 'rejected', note: string) => void
  onSetPaymentStatus: (decision: 'paid' | 'unpaid') => void
  onIssueInvoice: () => void
}) {
  const [reviewerNote, setReviewerNote] = useState('')
  const formatRupiah = (value: number) => new Intl.NumberFormat(locale, {
    style: 'currency',
    currency: 'IDR',
    maximumFractionDigits: 0,
  }).format(value)
  const statusText = proposal.status === 'sent'
    ? 'Menunggu konfirmasi customer'
    : proposal.status === 'accepted'
      ? 'Disetujui customer'
      : proposal.status === 'declined'
        ? 'Ditolak customer'
        : proposal.status === 'invoiced'
          ? 'Invoice resmi diterbitkan'
          : proposal.status
  const paymentStateText = proposal.payment_status === 'pending'
    ? 'Bukti menunggu verifikasi'
    : proposal.payment_status === 'verified'
      ? 'Pembayaran terverifikasi'
      : proposal.admin_payment_status === 'paid'
        ? 'Admin konfirmasi sudah dibayar'
        : proposal.admin_payment_status === 'unpaid'
          ? 'Admin konfirmasi belum dibayar'
          : proposal.payment_status === 'rejected'
            ? 'Bukti perlu dikirim ulang'
            : proposal.customer_payment_status === 'unpaid'
              ? 'Customer konfirmasi belum dibayar'
              : proposal.customer_payment_status === 'paid'
                ? 'Customer konfirmasi sudah dibayar'
                : 'Belum ada konfirmasi pembayaran'
  const canReview = proposal.status === 'accepted' && proposal.payment_status === 'pending'
  const canSetPaymentStatus = proposal.status === 'accepted' &&
    proposal.payment_status !== 'pending' && proposal.payment_status !== 'verified'
  const canIssueInvoice = proposal.status === 'accepted' && !proposal.invoice_id && (
    proposal.payment_status === 'verified' ||
    (
      (proposal.payment_status === 'unpaid' || proposal.payment_status === 'rejected') &&
      (proposal.customer_payment_status === 'unpaid' ||
        proposal.admin_payment_status === 'paid' ||
        proposal.admin_payment_status === 'unpaid')
    )
  )
  const paid = proposal.payment_status === 'verified' || proposal.admin_payment_status === 'paid'
  return localizeUiNode((
    <article className="admin-proposal-card">
      <div className="admin-proposal-head">
        <div>
          <strong>{proposal.description}</strong>
          <small>
            {booking
              ? `${booking.name} · ${booking.brand} ${booking.model} · ${booking.plate}`
              : `Booking ${proposal.booking_id}`}
          </small>
        </div>
        <span className={`invoice-status ${paid ? 'is-paid' : ''}`}>{statusText}</span>
      </div>
      <div className="admin-proposal-items">
        {(proposal.items || []).map((item, index) => (
          <div key={`${proposal.id}-item-${index}`}>
            <small>{item.description} · {Number(item.quantity).toLocaleString(locale)} × {formatRupiah(Number(item.unit_price))}</small>
            <strong>{formatRupiah(Number(item.quantity) * Number(item.unit_price))}</strong>
          </div>
        ))}
      </div>
      <div className="admin-proposal-total">
        <span>{'Total'} {formatRupiah(Number(proposal.amount))}</span>
        <small>{proposal.payment_method === 'qris' ? 'QRIS' : 'Transfer bank'} · {paymentStateText}</small>
      </div>
      {proposal.due_at && <small>{'Batas penawaran'} {new Date(proposal.due_at).toLocaleDateString(locale)}</small>}
      {proposal.payment_instructions && <small className="admin-proposal-note">{proposal.payment_instructions}</small>}
      {proposal.payment_method === 'qris' && proposal.qris_image_url && (
        <img className="admin-proposal-qris" src={proposal.qris_image_url} alt="QRIS penawaran" />
      )}
      {proposal.proof_object_path && (
        <PaymentFileActions
          fileName={proposal.proof_object_path.split('/').pop() || 'proposal-proof'}
          contentType={contentTypeFromFileName(proposal.proof_object_path)}
          language={language}
          resolveUrl={async () => {
            const { data, error } = await supabase.storage
              .from('payment-proofs')
              .createSignedUrl(proposal.proof_object_path as string, 300)
            if (error) throw error
            return data.signedUrl
          }}
        />
      )}
      {(proposal.attachments || []).map((attachment) => (
        <div className="admin-proposal-attachment" key={attachment.path}>
          <small>{attachment.file_name}</small>
          <PaymentFileActions
            fileName={attachment.file_name}
            contentType={attachment.content_type}
            language={language}
            resolveUrl={async () => {
              const { data, error } = await supabase.storage
                .from('billing-attachments')
                .createSignedUrl(attachment.path, 300)
              if (error) throw error
              return data.signedUrl
            }}
          />
        </div>
      ))}
      {proposal.customer_note && (
        <small className="admin-proposal-note"><strong>Catatan customer</strong><br />{proposal.customer_note}</small>
      )}
      {proposal.reviewer_note && (
        <small className="admin-proposal-note"><strong>Catatan admin</strong><br />{proposal.reviewer_note}</small>
      )}
      {canReview && (
        <div className="admin-proposal-actions">
          <small>{'Bukti'} {formatRupiah(Number(proposal.payment_amount))}
            {proposal.transaction_at ? ` · ${new Date(proposal.transaction_at).toLocaleDateString(locale)}` : ''}
          </small>
          <input
            value={reviewerNote}
            onChange={(event) => setReviewerNote(event.target.value.slice(0, 500))}
            placeholder="Catatan penolakan (wajib jika ditolak)"
            aria-label="Catatan penolakan bukti pembayaran penawaran"
            maxLength={500}
          />
          <div>
            <button
              type="button"
              className="secondary-button"
              disabled={busy || !reviewerNote.trim()}
              onClick={() => onReview('rejected', reviewerNote)}
            >
              Minta kirim ulang
            </button>
            <button type="button" disabled={busy} onClick={() => onReview('verified', '')}>
              Konfirmasi sudah dibayar
            </button>
          </div>
        </div>
      )}
      {canSetPaymentStatus && (
        <div className="admin-proposal-actions">
          <small>Konfirmasi status pembayaran</small>
          <div>
            <button
              type="button"
              className="secondary-button"
              disabled={busy || proposal.admin_payment_status === 'unpaid'}
              onClick={() => onSetPaymentStatus('unpaid')}
            >
              Belum dibayar
            </button>
            <button
              type="button"
              disabled={busy || proposal.admin_payment_status === 'paid'}
              onClick={() => onSetPaymentStatus('paid')}
            >
              Sudah dibayar
            </button>
          </div>
        </div>
      )}
      {canIssueInvoice && (
        <button type="button" className="admin-proposal-issue" disabled={busy} onClick={onIssueInvoice}>
          {proposal.payment_status === 'verified'
            ? <>{'Terbitkan invoice · pembayaran'} {formatRupiah(Number(proposal.payment_amount))}</>
            : proposal.admin_payment_status === 'paid'
              ? <>{'Terbitkan invoice · lunas'} {formatRupiah(Number(proposal.amount))}</>
              : 'Terbitkan invoice · belum dibayar'}
        </button>
      )}
      {proposal.status === 'accepted' && !canIssueInvoice && !canReview && !canSetPaymentStatus && (
        <small className="admin-proposal-note">
          Menunggu customer mengonfirmasi status pembayaran atau mengirim bukti.
        </small>
      )}
      {proposal.status === 'invoiced' && proposal.invoice_id && (
        <small className="admin-proposal-note">Invoice ID: {proposal.invoice_id}</small>
      )}
    </article>
  ), language)
}

function AdminApp() {
  const [theme, setTheme] = useState(() => readThemePreference('rajawalimotor-admin-theme'))
  const [language, setLanguage] = useState(() => readLanguagePreference('rajawalimotor-admin-language'))
  const t = (text: string) => translateUi(text, language)
  const locale = language === 'en' ? 'en-US' : 'id-ID'
  const money = (value: number) => new Intl.NumberFormat(locale, {
    style: 'currency',
    currency: 'IDR',
    maximumFractionDigits: 0,
  }).format(value)
  const filePickerActive = useRef(false)
  const filePickerReleaseTimer = useRef<number | null>(null)
  const startAdminFilePicker = useCallback(() => {
    if (filePickerReleaseTimer.current !== null) {
      window.clearTimeout(filePickerReleaseTimer.current)
      filePickerReleaseTimer.current = null
    }
    filePickerActive.current = true
  }, [])
  const releaseAdminFilePicker = useCallback(() => {
    if (filePickerReleaseTimer.current !== null) window.clearTimeout(filePickerReleaseTimer.current)
    filePickerReleaseTimer.current = window.setTimeout(() => {
      filePickerActive.current = false
      filePickerReleaseTimer.current = null
    }, 2500)
  }, [])
  const cancelAdminFilePickerGuard = useCallback(() => {
    if (filePickerReleaseTimer.current !== null) {
      window.clearTimeout(filePickerReleaseTimer.current)
      filePickerReleaseTimer.current = null
    }
    filePickerActive.current = false
  }, [])
  const [session, setSession] = useState<Session | null>(null)
  const [authLoading, setAuthLoading] = useState(true)
  const [checkedAccessToken, setCheckedAccessToken] = useState<string | null>(null)
  const [staffRole, setStaffRole] = useState<string | null>(null)
  const [adminEmail, setAdminEmail] = useState('')
  const [adminPassword, setAdminPassword] = useState('')
  const [adminDisplayName, setAdminDisplayName] = useState('')
  const [adminAvatarPath, setAdminAvatarPath] = useState('')
  const [adminAvatarUrl, setAdminAvatarUrl] = useState('')
  const [pendingAdminAvatar, setPendingAdminAvatar] = useState<File | null>(null)
  const [pendingAdminAvatarUrl, setPendingAdminAvatarUrl] = useState('')
  const [adminProfileBusy, setAdminProfileBusy] = useState(false)
  const [adminProfileNotice, setAdminProfileNotice] = useState('')
  const [loginBusy, setLoginBusy] = useState(false)
  const [adminError, setAdminError] = useState('')
  const [staffDirectory, setStaffDirectory] = useState<StaffMember[]>([])
  const [staffError, setStaffError] = useState('')
  const [paymentSettings, setPaymentSettings] = useState<PaymentSettings>(emptyPaymentSettings)
  const [paymentSettingsBusy, setPaymentSettingsBusy] = useState(false)
  const [customerServiceBusy, setCustomerServiceBusy] = useState(false)
  const [qrisUploadBusy, setQrisUploadBusy] = useState(false)
  const [qrisUploadProgress, setQrisUploadProgress] = useState<number | null>(null)
  const [paymentMethodsRows, setPaymentMethodsRows] = useState<PaymentMethodRow[]>([])
  const [paymentMethodsBusy, setPaymentMethodsBusy] = useState(false)
  const [paymentMethodsNotice, setPaymentMethodsNotice] = useState('')
  const [paymentMethodsError, setPaymentMethodsError] = useState('')
  const [newPaymentMethod, setNewPaymentMethod] = useState({ label: '', kind: 'custom', instructions: '', bank_name: '', account_number: '', account_name: '' })
  const [newPaymentMethodFile, setNewPaymentMethodFile] = useState<File | null>(null)
  const [newPaymentMethodPreview, setNewPaymentMethodPreview] = useState('')
  const [paymentMethodImageBusyId, setPaymentMethodImageBusyId] = useState('')
  const [paymentMethodImageProgress, setPaymentMethodImageProgress] = useState<number | null>(null)
  const [dmCategories, setDmCategories] = useState<string[]>([])
  const [dmDateFrom, setDmDateFrom] = useState('')
  const [dmDateTo, setDmDateTo] = useState('')
  const [dmStatus, setDmStatus] = useState('')
  const [dmCounts, setDmCounts] = useState<Record<string, number>>({})
  const [dmPreview, setDmPreview] = useState<Record<string, number> | null>(null)
  const [dmUnderstood, setDmUnderstood] = useState(false)
  const [dmConfirmText, setDmConfirmText] = useState('')
  const [dmRestartSequences, setDmRestartSequences] = useState(false)
  const [dmBusy, setDmBusy] = useState(false)
  const [dmNotice, setDmNotice] = useState('')
  const [dmError, setDmError] = useState('')
  const [dmResult, setDmResult] = useState<{ deleted?: Record<string, number>; storage_deleted?: number } | null>(null)
  const [paymentSettingsNotice, setPaymentSettingsNotice] = useState('')
  const [paymentSettingsError, setPaymentSettingsError] = useState('')
  const [adminBookings, setAdminBookings] = useState<AdminBooking[]>([])
  const [adminInvoices, setAdminInvoices] = useState<AdminInvoice[]>([])
  const [invoiceItems, setInvoiceItems] = useState<InvoiceItem[]>([])
  const [invoicePayments, setInvoicePayments] = useState<InvoicePayment[]>([])
  const [paymentProofs, setPaymentProofs] = useState<PaymentProof[]>([])
  const [proofReviewBusyId, setProofReviewBusyId] = useState<string | null>(null)
  const [billingProposals, setBillingProposals] = useState<BillingProposal[]>([])
  const [proposalBusyId, setProposalBusyId] = useState('')
  const [proposalNotice, setProposalNotice] = useState('')
  const [proposalError, setProposalError] = useState('')
  const [proposalFormBusy, setProposalFormBusy] = useState(false)
  const [expenses, setExpenses] = useState<Expense[]>([])
  const [archivedHistory, setArchivedHistory] = useState<Set<string>>(new Set())
  const [manualTransactions, setManualTransactions] = useState<ManualTransaction[]>([])
  const [manualTransactionItems, setManualTransactionItems] = useState<ManualTransactionItem[]>([])
  const [manualTransactionPayments, setManualTransactionPayments] = useState<ManualTransactionPayment[]>([])
  const [manualTransactionAudit, setManualTransactionAudit] = useState<ManualTransactionAudit[]>([])
  const [paymentInstructions, setPaymentInstructions] = useState<PaymentInstruction[]>([])
  const [financeSourceFilter, setFinanceSourceFilter] = useState<'all' | TransactionOrigin>('all')
  const [instructionInvoiceId, setInstructionInvoiceId] = useState('')
  const [inventoryItems, setInventoryItems] = useState<InventoryItem[]>([])
  const [suppliers, setSuppliers] = useState<Supplier[]>([])
  const [inventoryMovements, setInventoryMovements] = useState<InventoryMovement[]>([])
  const [invoiceLines, setInvoiceLines] = useState<InvoiceLineDraft[]>([newInvoiceLine()])
  const [previewInvoiceId, setPreviewInvoiceId] = useState<string | null>(null)
  const [invoiceBusy, setInvoiceBusy] = useState(false)
  const [paymentBusy, setPaymentBusy] = useState(false)
  const [voidingPaymentId, setVoidingPaymentId] = useState<string | null>(null)
  const [confirmingPaymentId, setConfirmingPaymentId] = useState<string | null>(null)
  const [expenseBusy, setExpenseBusy] = useState(false)
  const [inventoryBusy, setInventoryBusy] = useState(false)
  const [dailyRange, setDailyRange] = useState(() => {
    const today = getJakartaDateInput()
    return { start: today, end: today }
  })
  const [dailyReportRange, setDailyReportRange] = useState(dailyRange)
  const [dailyReportRefresh, setDailyReportRefresh] = useState(0)
  const [dailyReport, setDailyReport] = useState<DailyFinancialRow[]>([])
  const [dailyReportLoading, setDailyReportLoading] = useState(false)
  const [dailyReportError, setDailyReportError] = useState('')
  const [financialDashboard, setFinancialDashboard] = useState<FinancialDashboard | null>(null)
  const [financialDashboardRange, setFinancialDashboardRange] = useState<{ start: string; end: string } | null>(null)
  const [financialDashboardError, setFinancialDashboardError] = useState('')
  const [openingBalances, setOpeningBalances] = useState<Record<string, number>>({})
  const [openingBusy, setOpeningBusy] = useState(false)
  const [openingNotice, setOpeningNotice] = useState('')
  const [settleMethods, setSettleMethods] = useState<Record<string, string>>({})
  const [settlingExpenseId, setSettlingExpenseId] = useState<string | null>(null)
  const [editingInvoiceId, setEditingInvoiceId] = useState<string | null>(null)
  const [adminRefreshToken, setAdminRefreshToken] = useState(0)
  const adminPtrIndicatorRef = useRef<HTMLDivElement | null>(null)
  const adminPtrStartYRef = useRef<number | null>(null)
  const adminPtrAtTopRef = useRef(false)
  const adminPtrDistanceRef = useRef(0)
  const adminPtrTimerRef = useRef<number | null>(null)
  const [archiveBusy, setArchiveBusy] = useState(false)
  const [archiveNotice, setArchiveNotice] = useState('')
  const [activeAdminSection, setActiveAdminSection] = useState('overview')
  const [adminSidebarCollapsed, setAdminSidebarCollapsed] = useState(false)
  // The redesigned chrome is desktop-only; below 981px the original
  // sidebar/header markup is rendered so the HP/tablet UI stays untouched.
  const [isWideAdmin, setIsWideAdmin] = useState(() => window.matchMedia('(min-width: 981px)').matches)
  useEffect(() => {
    const query = window.matchMedia('(min-width: 981px)')
    const onChange = () => setIsWideAdmin(query.matches)
    onChange()
    query.addEventListener('change', onChange)
    return () => query.removeEventListener('change', onChange)
  }, [])
  const [adminDownloadOpen, setAdminDownloadOpen] = useState(false)
  const [activeFinancePreset, setActiveFinancePreset] = useState('today')
  const adminDownloadRef = useRef<HTMLDivElement | null>(null)
  const [supportWaitingCount, setSupportWaitingCount] = useState(0)
  // Floating admin header: hides on scroll down, returns on scroll up
  // (accumulated delta, so slow drags trigger it too). Main is the scroller.
  const [adminHeaderHidden, setAdminHeaderHidden] = useState(false)
  const adminHeaderLastTopRef = useRef(0)
  const adminHeaderPendingRef = useRef(0)
  const adminHeaderRafRef = useRef<number | null>(null)
  const handleAdminMainScroll = (pos: number) => {
    if (adminHeaderRafRef.current !== null) return
    adminHeaderRafRef.current = window.requestAnimationFrame(() => {
      adminHeaderRafRef.current = null
      adminHeaderPendingRef.current += pos - adminHeaderLastTopRef.current
      adminHeaderLastTopRef.current = pos
      if (pos < 100) {
        adminHeaderPendingRef.current = 0
        setAdminHeaderHidden(false)
      } else if (adminHeaderPendingRef.current > 24) {
        adminHeaderPendingRef.current = 0
        setAdminHeaderHidden(true)
      } else if (adminHeaderPendingRef.current < -24) {
        adminHeaderPendingRef.current = 0
        setAdminHeaderHidden(false)
      }
    })
  }

  const selectAdminMobileSection = (section: string) => {
    setAdminError('')
    setProposalError('')
    setActiveAdminSection(section)
    document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' })
  }

  // NOTE: no scroll-spy - the sidebar is paged navigation; switching
  // pages is driven only by sidebar clicks, never by scrolling.

  useEffect(() => {
    saveThemePreference('rajawalimotor-admin-theme', theme)
  }, [theme])

  useEffect(() => {
    if (!adminDownloadOpen) return
    const closeOnOutside = (event: MouseEvent | TouchEvent) => {
      if (adminDownloadRef.current && !adminDownloadRef.current.contains(event.target as Node)) {
        setAdminDownloadOpen(false)
      }
    }
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setAdminDownloadOpen(false)
    }
    document.addEventListener('mousedown', closeOnOutside)
    document.addEventListener('touchstart', closeOnOutside)
    document.addEventListener('keydown', closeOnEscape)
    return () => {
      document.removeEventListener('mousedown', closeOnOutside)
      document.removeEventListener('touchstart', closeOnOutside)
      document.removeEventListener('keydown', closeOnEscape)
    }
  }, [adminDownloadOpen])

  // Pull-to-refresh for the admin dashboard. .admin-main does not scroll
  // (the window does — sidebar is sticky, main is min-width:0 with no
  // overflow), so listeners attach to window and engage only when a touch
  // starts at window scrollY 0. Form controls and nested chat scrollers
  // are excluded; reset cleanly on touchcancel.
  useEffect(() => {
    if (!session || !staffRole) return
    const updateIndicator = (distance: number, active: boolean) => {
      const indicator = adminPtrIndicatorRef.current
      if (!indicator) return
      const opacity = active ? 1 : Math.min(1, Math.max(0, distance / 48))
      indicator.style.opacity = String(opacity)
      indicator.style.transform = `translate(-50%, ${active ? 0 : -10 + Math.min(18, distance * 0.35)}px)`
      indicator.classList.toggle('ptr-active', active || distance > 64)
    }
    const finishPull = (shouldTrigger: boolean) => {
      const distance = adminPtrDistanceRef.current
      adminPtrStartYRef.current = null
      adminPtrAtTopRef.current = false
      adminPtrDistanceRef.current = 0
      if (shouldTrigger && distance > 64) {
        setAdminRefreshToken((current) => current + 1)
        updateIndicator(distance, true)
        if (adminPtrTimerRef.current !== null) window.clearTimeout(adminPtrTimerRef.current)
        adminPtrTimerRef.current = window.setTimeout(() => {
          adminPtrTimerRef.current = null
          updateIndicator(0, false)
        }, 800)
      } else {
        updateIndicator(0, false)
      }
    }
    const onTouchStart = (event: TouchEvent) => {
      const target = event.target as HTMLElement | null
      if (target?.closest('input, textarea, select, .admin-support-thread, .admin-support-list')) {
        adminPtrAtTopRef.current = false
        adminPtrStartYRef.current = null
        return
      }
      adminPtrAtTopRef.current = window.scrollY <= 0
      adminPtrStartYRef.current = adminPtrAtTopRef.current ? (event.touches[0]?.clientY ?? null) : null
      adminPtrDistanceRef.current = 0
    }
    const onTouchMove = (event: TouchEvent) => {
      if (!adminPtrAtTopRef.current || adminPtrStartYRef.current === null) return
      const dy = (event.touches[0]?.clientY ?? adminPtrStartYRef.current) - adminPtrStartYRef.current
      if (dy <= 0) {
        adminPtrDistanceRef.current = 0
        updateIndicator(0, false)
        return
      }
      const capped = Math.min(dy, 90)
      adminPtrDistanceRef.current = capped
      updateIndicator(capped, false)
      if (dy > 8 && window.scrollY <= 0) event.preventDefault()
    }
    const onTouchEnd = () => finishPull(true)
    const onTouchCancel = () => finishPull(false)
    window.addEventListener('touchstart', onTouchStart, { passive: true })
    window.addEventListener('touchmove', onTouchMove, { passive: false })
    window.addEventListener('touchend', onTouchEnd, { passive: true })
    window.addEventListener('touchcancel', onTouchCancel, { passive: true })
    return () => {
      window.removeEventListener('touchstart', onTouchStart)
      window.removeEventListener('touchmove', onTouchMove)
      window.removeEventListener('touchend', onTouchEnd)
      window.removeEventListener('touchcancel', onTouchCancel)
      if (adminPtrTimerRef.current !== null) window.clearTimeout(adminPtrTimerRef.current)
      adminPtrTimerRef.current = null
    }
  }, [session, staffRole])

  useEffect(() => {
    const handleWindowFocus = () => {
      // Delayed release (2500ms inside releaseAdminFilePicker): the picker
      // return can still fire scroll/focus bursts that reset the section.
      if (filePickerActive.current) releaseAdminFilePicker()
    }
    const handleVisibility = () => {
      if (document.visibilityState === 'visible' && filePickerActive.current) {
        releaseAdminFilePicker()
      }
    }
    const handlePopState = () => {
      if (filePickerActive.current) {
        window.history.pushState(window.history.state, '', window.location.href)
        cancelAdminFilePickerGuard()
      }
    }
    window.addEventListener('focus', handleWindowFocus)
    window.addEventListener('visibilitychange', handleVisibility)
    window.addEventListener('popstate', handlePopState)
    window.addEventListener('hashchange', handlePopState)
    return () => {
      window.removeEventListener('focus', handleWindowFocus)
      document.removeEventListener('visibilitychange', handleVisibility)
      window.removeEventListener('popstate', handlePopState)
      window.removeEventListener('hashchange', handlePopState)
      if (filePickerReleaseTimer.current !== null) window.clearTimeout(filePickerReleaseTimer.current)
      filePickerActive.current = false
    }
  }, [releaseAdminFilePicker, cancelAdminFilePickerGuard])

  useEffect(() => {
    saveLanguagePreference('rajawalimotor-admin-language', language)
    document.documentElement.lang = language
  }, [language])

  useEffect(() => {
    let active = true
    const { data: { subscription } } = supabase.auth.onAuthStateChange((_event, nextSession) => {
      if (!active) return
      setSession(nextSession)
      setAuthLoading(false)
      setAdminError('')
      if (!nextSession) {
        setStaffRole(null)
        setStaffDirectory([])
        setStaffError('')
        setPaymentSettingsError('')
        setDailyReport([])
        setDailyReportError('')
        setDailyReportLoading(false)
        setBillingProposals([])
        setProposalNotice('')
        setProposalError('')
      }
    })

    void supabase.auth.getSession().then(({ data, error }) => {
      if (!active) return
      if (error) setAdminError(error.message)
      setSession(data.session)
      setAuthLoading(false)
    }).catch((error: unknown) => {
      if (!active) return
      setAdminError(error instanceof Error ? error.message : 'Sesi login tidak dapat diperiksa.')
      setAuthLoading(false)
    })

    return () => {
      active = false
      subscription.unsubscribe()
    }
  }, [])

  const profileUserId = session?.user.id
  useEffect(() => {
    let active = true
    if (!profileUserId) return
    const loadProfile = async () => {
      try {
        const { data, error } = await supabase.from('staff_profiles')
          .select('full_name, avatar_path')
          .eq('user_id', profileUserId)
          .maybeSingle()
        if (!active) return
        if (error) {
          setAdminError(error.message)
          return
        }
        const name = data?.full_name || ''
        const path = data?.avatar_path || ''
        setAdminDisplayName(name)
        setAdminAvatarPath(path)
        if (!path) {
          setAdminAvatarUrl('')
          return
        }
        const { data: avatar, error: avatarError } = await supabase.storage
          .from('profile-avatars')
          .createSignedUrl(path, 3600)
        if (!active) return
        if (avatarError) setAdminError(avatarError.message)
        else setAdminAvatarUrl(avatar.signedUrl)
      } catch (error) {
        if (active) setAdminError(error instanceof Error ? error.message : 'Profil staf gagal dimuat.')
      }
    }
    void loadProfile()
    return () => { active = false }
  }, [profileUserId])

  useEffect(() => {
    let active = true
    if (authLoading) return
    if (!session) return

    const loadAdminBookings = async () => {
      const { data: role, error: roleError } = await supabase
        .from('staff_roles')
        .select('role')
        .eq('user_id', session.user.id)
        .maybeSingle()

      if (!active) return
      if (roleError) {
        setStaffRole(null)
        setAdminBookings([])
        setDailyReport([])
        setDailyReportError('')
        setDailyReportLoading(false)
        setAdminError(roleError.message)
        setCheckedAccessToken(session.access_token)
        return
      }
      if (!role) {
        setStaffRole(null)
        setAdminBookings([])
        setDailyReport([])
        setDailyReportError('')
        setDailyReportLoading(false)
        setAdminError('Akun ini belum diberi role staf. Minta super admin menambahkan akses.')
        setCheckedAccessToken(session.access_token)
        return
      }

      setDailyReport([])
      setDailyReportError('')
      setDailyReportLoading(isFinanceStaffRole(role.role))
      setStaffRole(role.role)
      const [bookingResult, invoiceResult, itemResult, paymentResult, proofResult, proposalResult, expenseResult, inventoryResult, supplierResult, movementResult, paymentSettingsResult, manualTxResult, manualItemResult, manualPaymentResult, manualAuditResult, instructionResult] = await Promise.all([
        // booking_code exists only after the master-fix migration; fall
        // back to the pre-migration column list so older databases still work.
        (async () => {
          const cols = 'id, name, phone, brand, model, plate, service, date, time, status, customer_id'
          const withCode = await supabase.from('bookings').select(`${cols}, booking_code`).order('created_at', { ascending: false })
          if (!withCode.error) return withCode
          return supabase.from('bookings').select(cols).order('created_at', { ascending: false })
        })(),
        supabase
          .from('invoices')
          .select('id, invoice_number, description, booking_id, amount, deposit_amount, payment_status, due_at, created_at, created_by, customer_name_snapshot, customer_phone_snapshot, customer_address_snapshot, vehicle_brand_snapshot, vehicle_model_snapshot, vehicle_plate_snapshot, cancelled_at, cancellation_reason')
          .order('created_at', { ascending: false }),
        supabase
          .from('invoice_items')
          .select('id, invoice_id, item_type, description, quantity, unit_price, line_total, category, unit')
          .order('created_at'),
        supabase
          .from('invoice_payments')
          .select('id, invoice_id, amount, payment_method, status, provider, reference, receipt_object_path, created_at, transaction_number, paid_at, notes')
          .order('created_at', { ascending: false }),
        supabase
          .from('payment_proofs')
          .select('id, invoice_id, customer_id, object_path, amount, payment_method, transaction_at, status, customer_note, reviewer_note, reviewed_by, reviewed_at, created_at')
          .order('created_at', { ascending: false }),
        supabase
          .from('billing_proposals')
          .select('id, booking_id, customer_id, description, items, amount, due_at, payment_method, payment_instructions, qris_image_url, status, customer_payment_status, payment_status, payment_amount, proof_object_path, attachments, admin_payment_status, transaction_at, customer_note, reviewer_note, invoice_id, created_at')
          .order('created_at', { ascending: false }),
        supabase
          .from('expenses')
          .select('id, category, description, amount, payment_method, incurred_at, paid_at, transaction_number, supplier_id, recipient_name, attachment_path, status, payment_status, notes, void_reason')
          .order('incurred_at', { ascending: false }),
        supabase
          .from('inventory_items')
          .select('id, sku, name, category, unit, stock_on_hand, reorder_point, cost_price, sale_price, supplier_id, is_active')
          .order('name'),
        supabase
          .from('suppliers')
          .select('id, name, phone')
          .order('name'),
        supabase
          .from('inventory_movements')
          .select('id, inventory_item_id, movement_type, quantity_delta, stock_before, stock_after, reason, reference, created_at')
          .order('created_at', { ascending: false })
          .limit(50),
        supabase
          .from('payment_settings')
          .select('id, bank_name, bank_account_number, bank_account_name, qris_image_url, instructions, enabled_methods, customer_service_whatsapp, updated_at')
          .eq('id', true)
          .maybeSingle(),
        supabase
          .from('manual_transactions')
          .select(manualTransactionColumns)
          .order('created_at', { ascending: false }),
        supabase
          .from('manual_transaction_items')
          .select(manualTransactionItemColumns)
          .order('created_at', { ascending: false }),
        supabase
          .from('manual_transaction_payments')
          .select(manualTransactionPaymentColumns)
          .order('paid_at', { ascending: false }),
        supabase
          .from('manual_transaction_audit')
          .select(manualTransactionAuditColumns)
          .order('created_at', { ascending: false })
          .limit(500),
        supabase
          .from('payment_instructions')
          .select(paymentInstructionColumns)
          .eq('is_active', true)
          .order('updated_at', { ascending: false }),
      ])

      if (!active) return
      let archivedKeys = new Set<string>()
      if (isFinanceStaffRole(role.role)) {
        try {
          const { data: archivedData, error: archivedError } = await supabase.rpc('list_archived_history')
          if (!archivedError && Array.isArray(archivedData)) {
            archivedKeys = new Set((archivedData as { record_type: string; record_id: string }[]).map((row) => `${row.record_type}:${row.record_id}`))
          }
        } catch { /* ignore: archive filtering is best-effort */ }
        if (!active) return
      }
      setArchivedHistory(archivedKeys)
      if (bookingResult.error) {
        setAdminError(bookingResult.error.message)
        setAdminBookings([])
      } else {
        setAdminBookings((bookingResult.data || []).filter((booking) => !archivedKeys.has(`booking:${booking.id}`)).map((booking) => ({
          ...booking,
          time: String(booking.time).slice(0, 5),
        })))
      }
      if (invoiceResult.error) {
        setAdminError(invoiceResult.error.message)
        setAdminInvoices([])
      } else setAdminInvoices(invoiceResult.data || [])
      if (itemResult.error) {
        setAdminError(itemResult.error.message)
        setInvoiceItems([])
      } else setInvoiceItems(itemResult.data || [])
      if (paymentResult.error) {
        setAdminError(paymentResult.error.message)
        setInvoicePayments([])
      } else setInvoicePayments(paymentResult.data || [])
      if (proofResult.error) {
        setAdminError(proofResult.error.message)
        setPaymentProofs([])
      } else setPaymentProofs((proofResult.data || []).filter((proof) => !archivedKeys.has(`payment_proof:${proof.id}`)))
      if (proposalResult.error) {
        setProposalError(proposalResult.error.message)
        setBillingProposals([])
      } else setBillingProposals(((proposalResult.data as BillingProposal[] | null) || []).filter((proposal) => !archivedKeys.has(`billing_proposal:${proposal.id}`)))
      if (expenseResult.error) {
        setAdminError(expenseResult.error.message)
        setExpenses([])
      } else setExpenses(expenseResult.data || [])
      if (inventoryResult.error) {
        setAdminError(inventoryResult.error.message)
        setInventoryItems([])
      } else setInventoryItems(inventoryResult.data || [])
      if (supplierResult.error) {
        setAdminError(supplierResult.error.message)
        setSuppliers([])
      } else setSuppliers(supplierResult.data || [])
      if (movementResult.error) {
        setAdminError(movementResult.error.message)
        setInventoryMovements([])
      } else setInventoryMovements((movementResult.data || []).filter((movement) => !archivedKeys.has(`inventory_movement:${movement.id}`)))
      if (paymentSettingsResult.error) {
        setPaymentSettingsError(paymentSettingsResult.error.message)
      } else if (paymentSettingsResult.data) {
        setPaymentSettings({ ...emptyPaymentSettings, ...paymentSettingsResult.data })
        setPaymentSettingsError('')
      }
      // Tabel baru boleh belum ada saat deploy bertahap; jangan hentikan dashboard.
      const missingOptionalTable = (error: { code?: string } | null) =>
        Boolean(error && ['42P01', 'PGRST205', '42703'].includes(error.code ?? ''))
      if (manualTxResult.error && !missingOptionalTable(manualTxResult.error)) setAdminError(manualTxResult.error.message)
      else setManualTransactions((manualTxResult.data as ManualTransaction[] | null) ?? [])
      if (manualItemResult.error && !missingOptionalTable(manualItemResult.error)) setAdminError(manualItemResult.error.message)
      else setManualTransactionItems((manualItemResult.data as ManualTransactionItem[] | null) ?? [])
      if (manualPaymentResult.error && !missingOptionalTable(manualPaymentResult.error)) setAdminError(manualPaymentResult.error.message)
      else setManualTransactionPayments((manualPaymentResult.data as ManualTransactionPayment[] | null) ?? [])
      if (manualAuditResult.error && !missingOptionalTable(manualAuditResult.error)) setAdminError(manualAuditResult.error.message)
      else setManualTransactionAudit((manualAuditResult.data as ManualTransactionAudit[] | null) ?? [])
      if (instructionResult.error && !missingOptionalTable(instructionResult.error)) setAdminError(instructionResult.error.message)
      else setPaymentInstructions((instructionResult.data as PaymentInstruction[] | null) ?? [])
      setCheckedAccessToken(session.access_token)
    }

    void loadAdminBookings()
    return () => { active = false }
  }, [authLoading, session, adminRefreshToken])

  useEffect(() => {
    let active = true
    if (staffRole !== 'super_admin') return

    void supabase.functions.invoke('staff-management', { body: { action: 'list' } })
      .then(({ data, error }) => {
        if (!active) return
        if (error) {
          setStaffError(error.message)
          return
        }
        setStaffDirectory(Array.isArray(data?.staff) ? data.staff as StaffMember[] : [])
      })
      .catch((error: unknown) => {
        if (active) setStaffError(error instanceof Error ? error.message : 'Daftar staf tidak dapat dimuat.')
      })

    return () => { active = false }
  }, [staffRole])

  const realtimeUserId = session?.user.id
  useEffect(() => {
    if (!realtimeUserId || !isFinanceStaffRole(staffRole)) return

    let active = true
    const refreshPaymentProofs = async () => {
      const { data, error } = await supabase
        .from('payment_proofs')
        .select('id, invoice_id, customer_id, object_path, amount, payment_method, transaction_at, status, customer_note, reviewer_note, reviewed_by, reviewed_at, created_at')
        .order('created_at', { ascending: false })
      if (!active) return
      if (error) {
        setAdminError(error.message)
        return
      }
      setPaymentProofs(data || [])
    }

    const refreshBillingProposals = async () => {
      const { data, error } = await supabase
        .from('billing_proposals')
        .select('id, booking_id, customer_id, description, items, amount, due_at, payment_method, payment_instructions, qris_image_url, status, customer_payment_status, payment_status, payment_amount, proof_object_path, attachments, admin_payment_status, transaction_at, customer_note, reviewer_note, invoice_id, created_at')
        .order('created_at', { ascending: false })
      if (!active) return
      if (error) {
        setProposalError(error.message)
        return
      }
      setBillingProposals((data as BillingProposal[] | null) || [])
    }

    const channel = supabase
      .channel(`admin-payment-proofs-${realtimeUserId}`)
      .on('postgres_changes', {
        event: '*',
        schema: 'public',
        table: 'payment_proofs',
      }, () => { void refreshPaymentProofs() })
      // No billing_proposals binding: the table is not in the realtime
      // publication; proposals refresh via the 15s poll below.
      .subscribe((status) => {
        if (active && (status === 'CHANNEL_ERROR' || status === 'TIMED_OUT')) {
          setAdminError('Pembaruan bukti transaksi tidak tersambung. Muat ulang aplikasi.')
        }
      })

    const proposalPoll = window.setInterval(() => {
      if (document.visibilityState === 'visible') void refreshBillingProposals()
    }, 15000)

    return () => {
      active = false
      window.clearInterval(proposalPoll)
      void supabase.removeChannel(channel)
    }
  }, [realtimeUserId, staffRole])

  useEffect(() => {
    if (!session || !isFinanceStaffRole(staffRole)) return

    let active = true
    const loadDailyReport = async () => {
      try {
        const { data, error } = await supabase.rpc('get_daily_financial_summary', {
          p_start_date: dailyReportRange.start,
          p_end_date: dailyReportRange.end,
        })
        if (!active) return
        if (error) {
          setDailyReportError(error.message)
          return
        }
        if (!Array.isArray(data)) {
          setDailyReportError('Format data laporan keuangan tidak valid.')
          return
        }
        setDailyReport(data.map((row) => ({
          report_date: String(row.report_date),
          income_total: Number(row.income_total),
          expense_total: Number(row.expense_total),
          net_total: Number(row.net_total),
          income_count: Number(row.income_count),
          expense_count: Number(row.expense_count),
        })))
        try {
          const { data: dashData, error: dashError } = await supabase.rpc('get_financial_dashboard', {
            p_start_date: dailyReportRange.start,
            p_end_date: dailyReportRange.end,
          })
          if (!active) return
          if (dashError) {
            setFinancialDashboard(null)
            setFinancialDashboardRange(null)
            setFinancialDashboardError('Dashboard keuangan belum tersedia. Terapkan migration 20261218130000_finance_integrity.sql.')
          } else {
            const row = (Array.isArray(dashData) ? dashData[0] : dashData) as FinancialDashboard | null
            setFinancialDashboard(row ?? null)
            setFinancialDashboardRange({ start: dailyReportRange.start, end: dailyReportRange.end })
            setFinancialDashboardError('')
            const { data: openingData } = await supabase.from('finance_opening_balances').select('account, amount')
            if (active && Array.isArray(openingData)) {
              setOpeningBalances(Object.fromEntries(openingData.map((entry) => [String(entry.account), Number(entry.amount)])))
            }
          }
        } catch {
          if (active) {
            setFinancialDashboardRange(null)
            setFinancialDashboardError('Dashboard keuangan belum tersedia. Terapkan migration 20261218130000_finance_integrity.sql.')
          }
        }
        // Sumber baris laporan dimuat ulang bersamaan dengan dashboard supaya
        // peringatan integritas tidak membandingkan dashboard baru dengan
        // daftar pembayaran/pengeluaran lama (mis. input dari perangkat lain).
        const [paymentRefresh, expenseRefresh, manualRefresh, manualPayRefresh] = await Promise.all([
          supabase.from('invoice_payments').select('id, invoice_id, amount, payment_method, status, provider, reference, receipt_object_path, created_at, transaction_number, paid_at, notes').order('created_at', { ascending: false }),
          supabase.from('expenses').select('id, category, description, amount, payment_method, incurred_at, paid_at, transaction_number, supplier_id, recipient_name, attachment_path, status, payment_status, notes, void_reason').order('incurred_at', { ascending: false }),
          supabase.from('manual_transactions').select(manualTransactionColumns).order('created_at', { ascending: false }),
          supabase.from('manual_transaction_payments').select(manualTransactionPaymentColumns).order('paid_at', { ascending: false }),
        ])
        if (!active) return
        if (!paymentRefresh.error) setInvoicePayments(paymentRefresh.data || [])
        if (!expenseRefresh.error) setExpenses(expenseRefresh.data || [])
        if (!manualRefresh.error) setManualTransactions((manualRefresh.data as ManualTransaction[] | null) ?? [])
        if (!manualPayRefresh.error) setManualTransactionPayments((manualPayRefresh.data as ManualTransactionPayment[] | null) ?? [])
      } catch (error) {
        if (active) {
          setDailyReportError(error instanceof Error ? error.message : 'Laporan keuangan tidak dapat dimuat.')
        }
      } finally {
        if (active) setDailyReportLoading(false)
      }
    }

    void loadDailyReport()

    return () => { active = false }
  }, [session, staffRole, dailyReportRange.start, dailyReportRange.end, dailyReportRefresh])

  const applyReportPreset = (kind: 'today' | 'yesterday' | 'week' | 'month' | 'prevMonth' | 'year') => {
    const fmt = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    const now = new Date()
    const daysAgo = (n: number) => { const d = new Date(now); d.setDate(d.getDate() - n); return d }
    const range =
      kind === 'today' ? { start: fmt(now), end: fmt(now) } :
      kind === 'yesterday' ? { start: fmt(daysAgo(1)), end: fmt(daysAgo(1)) } :
      kind === 'week' ? { start: fmt(daysAgo((now.getDay() + 6) % 7)), end: fmt(now) } :
      kind === 'prevMonth' ? { start: fmt(new Date(now.getFullYear(), now.getMonth() - 1, 1)), end: fmt(new Date(now.getFullYear(), now.getMonth(), 0)) } :
      kind === 'year' ? { start: fmt(new Date(now.getFullYear(), 0, 1)), end: fmt(now) } :
      { start: fmt(new Date(now.getFullYear(), now.getMonth(), 1)), end: fmt(now) }
    setDailyRange(range)
    setDailyReportRange(range)
    setActiveFinancePreset(kind)
    setDailyReportRefresh((current) => current + 1)
  }

  // Satu dataset pemasukan untuk PDF, Excel, dan Word; aturannya sama
  // dengan view finance_income_events (pembayaran ledger + invoice lama
  // tanpa baris pembayaran + pembayaran transaksi manual, tanpa duplikasi).
  const allIncomeEvents = () =>
    normalizeIncomeEvents(
      invoicePayments,
      adminInvoices,
      (invoice) => invoiceCustomerName(invoice, adminBookings),
      manualIncomeEvents(manualTransactions, manualTransactionPayments),
    )
  const sourceMatches = (origin: TransactionOrigin | undefined) =>
    financeSourceFilter === 'all' || (origin ?? 'app') === financeSourceFilter
  const financialIncomeEvents = () => allIncomeEvents().filter((event) => sourceMatches(event.origin))
  // Pengeluaran operasional admin dihitung sebagai sumber manual; pengeluaran
  // dari pembayaran manual membawa penandanya sendiri.
  const financialExpenseRows = () => [
    ...expenses.map((expense) => ({ ...expense, origin: 'manual' as TransactionOrigin })),
    ...manualExpenseCash(manualTransactions, manualTransactionPayments),
    ...manualUnpaidExpenses(manualTransactions),
  ].filter((expense) => sourceMatches(expense.origin))
  // Sumber baris sama untuk PDF, Excel, dan Word.
  const financialDataset = () => {
    const headers = ['Jenis', 'Tanggal (WIB)', 'Nomor', 'Invoice', 'Pelanggan', 'Kategori', 'Metode', 'Status', 'Nominal', 'Catatan', 'Sumber']
    const incomeEvents = financialIncomeEvents()
    const expenseEvents = financialExpenseRows()
    const rows = buildFinancialRows({
      incomeEvents,
      expenses: expenseEvents,
      start: dailyReportRange.start,
      end: dailyReportRange.end,
      methodName: (method) => paymentMethods.find(([value]) => value === method)?.[1],
    })
    return { headers, rows, amountColumn: 8, incomeEvents, expenseEvents }
  }
  const financialExportRows = () => {
    const { headers, rows, amountColumn } = financialDataset()
    return { headers, rows, amountColumn }
  }
  // Lembar Excel tambahan diturunkan dari baris yang SAMA dengan lembar utama,
  // jadi tidak ada rumus atau pengambilan data yang berbeda per format.
  const extraFinancialSheets = () => {
    const { headers, rows } = financialDataset()
    const byKind = (kinds: string[]) => rows.filter((row) => kinds.includes(row[0]))
    const daily = new Map<string, { income: number; expense: number; count: number }>()
    const categories = new Map<string, { income: number; expense: number }>()
    rows.forEach((row) => {
      const day = String(row[1]).slice(0, 10)
      const amount = typeof row[8] === 'number' ? row[8] : 0
      const isIncome = row[0] === 'Pemasukan'
      const isExpense = row[0] === 'Pengeluaran'
      const dailyEntry = daily.get(day) ?? { income: 0, expense: 0, count: 0 }
      if (isIncome) dailyEntry.income += amount
      if (isExpense) dailyEntry.expense += amount
      if (isIncome || isExpense) dailyEntry.count += 1
      daily.set(day, dailyEntry)
      const category = String(row[5] || 'Lainnya')
      const categoryEntry = categories.get(category) ?? { income: 0, expense: 0 }
      if (isIncome) categoryEntry.income += amount
      if (isExpense) categoryEntry.expense += amount
      categories.set(category, categoryEntry)
    })
    return [
      { name: 'Pemasukan', headers, rows: byKind(['Pemasukan']), amountColumnIndex: 8 },
      { name: 'Pengeluaran', headers, rows: byKind(['Pengeluaran', 'Utang belum dibayar']), amountColumnIndex: 8 },
      { name: 'Transaksi Manual', headers, rows: rows.filter((row) => String(row[10]).startsWith('Manual')), amountColumnIndex: 8 },
      { name: 'Transaksi Aplikasi', headers, rows: rows.filter((row) => String(row[10]).startsWith('Aplikasi')), amountColumnIndex: 8 },
      {
        name: 'Rekap Harian',
        headers: ['Tanggal', 'Pemasukan', 'Pengeluaran', 'Bersih', 'Jumlah transaksi'],
        rows: [...daily.entries()].sort(([left], [right]) => left.localeCompare(right)).map(([day, value]) =>
          [day, value.income, value.expense, value.income - value.expense, value.count]),
        amountColumnIndex: 1,
      },
      {
        name: 'Rekap Kategori',
        headers: ['Kategori', 'Pemasukan', 'Pengeluaran', 'Selisih'],
        rows: [...categories.entries()].sort(([left], [right]) => left.localeCompare(right)).map(([category, value]) =>
          [category, value.income, value.expense, value.income - value.expense]),
        amountColumnIndex: 1,
      },
    ]
  }
  // Rekonsiliasi yang sama untuk PDF, Excel, dan Word. Null bila dashboard
  // belum termuat supaya tidak mencetak angka saldo palsu.
  const financialReconciliation = () => {
    if (!financialDashboard) return undefined
    return reconciliationFor(financialExportRows().rows, Number(financialDashboard.closing_balance_total))
  }
  const exportPeriodLabel = () => `${dailyReportRange.start} s/d ${dailyReportRange.end}`
  const saveFile = (bytes: Uint8Array, type: string, extension: string) => {
    const url = URL.createObjectURL(new Blob([bytes.buffer as ArrayBuffer], { type }))
    const link = document.createElement('a')
    link.href = url
    link.download = `laporan-keuangan-${dailyReportRange.start}-${dailyReportRange.end}.${extension}`
    document.body.append(link)
    link.click()
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  }
  const exportFinancialExcel = () => {
    const { headers, rows, amountColumn } = financialExportRows()
    saveFile(
      buildFinancialXlsx(headers, rows, amountColumn, exportPeriodLabel(), getJakartaDateInput(), financialReconciliation(), extraFinancialSheets()),
      'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', 'xlsx')
  }
  const exportFinancialWord = () => {
    const { headers, rows, amountColumn } = financialExportRows()
    saveFile(
      buildFinancialDocx(headers, rows, amountColumn, exportPeriodLabel(), financialReconciliation()),
      'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 'docx')
  }

  const showDailyReport = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const startTime = Date.parse(`${dailyRange.start}T00:00:00Z`)
    const endTime = Date.parse(`${dailyRange.end}T00:00:00Z`)
    if (!Number.isFinite(startTime) || !Number.isFinite(endTime) || endTime < startTime) {
      setDailyReportError('Pilih rentang tanggal yang valid dan tidak terbalik.')
      return
    }
    if ((endTime - startTime) / 86_400_000 > 365) {
      setDailyReportError('Rentang laporan maksimal 366 hari.')
      return
    }

    setDailyReportError('')
    setDailyReport([])
    setDailyReportLoading(true)
    setActiveFinancePreset('custom')
    if (dailyRange.start === dailyReportRange.start && dailyRange.end === dailyReportRange.end) {
      setDailyReportRefresh((current) => current + 1)
    } else {
      setDailyReportRange(dailyRange)
    }
  }

  const adminLogin = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setLoginBusy(true)
    setAdminError('')
    const { error } = await supabase.auth.signInWithPassword({
      email: adminEmail,
      password: adminPassword,
    })
    if (error) setAdminError(error.message)
    setLoginBusy(false)
  }

  const adminLogout = async () => {
    const { error } = await supabase.auth.signOut()
    if (error) setAdminError(error.message)
    setAdminDisplayName('')
    setAdminAvatarUrl('')
    setAdminAvatarPath('')
    setPendingAdminAvatar(null)
    setPendingAdminAvatarUrl('')
  }

  const saveAdminProfile = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!session) return
    setAdminProfileBusy(true)
    setAdminProfileNotice('')
    setAdminError('')
    const oldPath = adminAvatarPath
    let newPath: string | null = null
    let avatarUploaded = false
    try {
      if (pendingAdminAvatar) {
        const extensions: Record<string, string> = {
          'image/jpeg': 'jpg',
          'image/png': 'png',
          'image/webp': 'webp',
        }
        const extension = extensions[pendingAdminAvatar.type]
        if (!extension || pendingAdminAvatar.size > 2 * 1024 * 1024) {
          setAdminError('Pilih gambar JPG, PNG, atau WebP maksimal 2 MB.')
          return
        }
        newPath = `${session.user.id}/${crypto.randomUUID()}.${extension}`
        const { error: uploadError } = await supabase.storage
          .from('profile-avatars')
          .upload(newPath, pendingAdminAvatar, { contentType: pendingAdminAvatar.type, cacheControl: '3600' })
        if (uploadError) throw uploadError
        avatarUploaded = true
      }
      const { error } = await supabase.from('staff_profiles').upsert({
        user_id: session.user.id,
        full_name: adminDisplayName.trim(),
        avatar_path: (newPath ?? adminAvatarPath) || null,
      }, { onConflict: 'user_id' })
      if (error) throw error
      if (newPath) {
        setAdminAvatarPath(newPath)
        const { data: avatar, error: avatarError } = await supabase.storage
          .from('profile-avatars')
          .createSignedUrl(newPath, 3600)
        if (avatarError) {
          setAdminAvatarUrl('')
          setAdminProfileNotice('Profil tersimpan. Pratinjau avatar baru belum dapat dimuat.')
        } else {
          setAdminAvatarUrl(avatar.signedUrl)
          setAdminProfileNotice('Profil dan avatar staf berhasil diperbarui.')
        }
        if (oldPath) {
          const { error: cleanupError } = await supabase.storage.from('profile-avatars').remove([oldPath])
          if (cleanupError) console.warn('Avatar staf lama belum dapat dihapus.', cleanupError)
        }
      } else {
        setAdminProfileNotice('Profil staf berhasil disimpan.')
      }
      setPendingAdminAvatar(null)
      setPendingAdminAvatarUrl('')
    } catch (error) {
      if (avatarUploaded && newPath) {
        await supabase.storage.from('profile-avatars').remove([newPath])
      }
      setAdminError(error instanceof Error ? error.message : 'Profil staf gagal disimpan.')
    } finally {
      setAdminProfileBusy(false)
    }
  }

  const uploadAdminAvatar = async (file: File) => {
    releaseAdminFilePicker()
    if (!file || !session) return
    const extensions: Record<string, string> = {
      'image/jpeg': 'jpg',
      'image/png': 'png',
      'image/webp': 'webp',
    }
    const extension = extensions[file.type]
    if (!extension || file.size > 2 * 1024 * 1024) {
      setAdminError('Pilih gambar JPG, PNG, atau WebP maksimal 2 MB.')
      return
    }
    setAdminError('')
    setPendingAdminAvatar(file)
    setPendingAdminAvatarUrl(URL.createObjectURL(file))
    setAdminProfileNotice('Pratinjau avatar siap. Tekan Simpan profil untuk menyimpan.')
  }

  const removeAdminAvatar = async () => {
    if (!session || adminProfileBusy) return
    setAdminProfileBusy(true)
    setAdminError('')
    setAdminProfileNotice('')
    const oldPath = adminAvatarPath
    try {
      const { error } = await supabase.from('staff_profiles').upsert({
        user_id: session.user.id,
        full_name: adminDisplayName.trim(),
        avatar_path: null,
      }, { onConflict: 'user_id' })
      if (error) throw error
      setAdminAvatarPath('')
      setAdminAvatarUrl('')
      setPendingAdminAvatar(null)
      setPendingAdminAvatarUrl('')
      if (oldPath) {
        const { error: cleanupError } = await supabase.storage.from('profile-avatars').remove([oldPath])
        if (cleanupError) throw cleanupError
      }
      setAdminProfileNotice('Avatar staf berhasil dihapus.')
    } catch (error) {
      setAdminError(error instanceof Error ? error.message : 'Avatar staf gagal dihapus.')
    } finally {
      setAdminProfileBusy(false)
    }
  }

  const updateBookingStatus = async (id: string, status: string) => {
    const { error } = await supabase
      .from('bookings')
      .update({ status })
      .eq('id', id)
    if (error) {
      setAdminError(error.message)
      return
    }
    setAdminBookings((current) =>
      current.map((booking) => booking.id === id ? { ...booking, status } : booking),
    )
  }

  const startEditInvoice = (invoice: AdminInvoice) => {
    setEditingInvoiceId(invoice.id)
    const existing = invoiceItems.filter((item) => item.invoice_id === invoice.id)
    setInvoiceLines(existing.length > 0
      ? existing.map((item) => ({
          item_type: item.item_type as InvoiceLineDraft['item_type'],
          description: item.description,
          quantity: String(item.quantity),
          unit_price: String(item.unit_price),
          category: item.category ?? '',
          unit: item.unit ?? '',
        }))
      : [newInvoiceLine()])
    window.requestAnimationFrame(() => {
      const form = document.getElementById('admin-invoice-form') as HTMLFormElement | null
      if (form) {
        const setField = (name: string, value: string) => {
          const el = form.elements.namedItem(name) as HTMLInputElement | HTMLSelectElement | null
          if (el) el.value = value
        }
        setField('bookingId', invoice.booking_id ?? '')
        setField('description', invoice.description)
        setField('dueDate', invoice.due_at ? invoice.due_at.slice(0, 10) : '')
      }
      document.getElementById('admin-invoice-form')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    })
  }

  const cancelInvoice = async (invoice: AdminInvoice) => {
    const reason = window.prompt(`Alasan pembatalan invoice ${invoice.invoice_number} wajib diisi:`)
    if (!reason?.trim()) return
    const { error } = await supabase.rpc('cancel_invoice', { p_invoice_id: invoice.id, p_reason: reason.trim() })
    if (error) {
      setAdminError(error.message)
      return
    }
    setAdminInvoices((current) => current.map((item) => item.id === invoice.id ? { ...item, payment_status: 'Dibatalkan', cancellation_reason: reason.trim() } : item))
  }

  const createInvoice = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const bookingId = String(form.get('bookingId') || '')
    const booking = adminBookings.find((item) => item.id === bookingId && item.customer_id)
    const description = String(form.get('description') || '').trim()
    const dueDate = String(form.get('dueDate') || '')
    const initialPayment = Number(form.get('initialPayment') || 0)
    const paymentMethod = String(form.get('paymentMethod') || '')
    const paymentReference = String(form.get('paymentReference') || '').trim()
    const parsedItems = invoiceLines.map((item) => ({
      item_type: item.item_type,
      description: item.description.trim(),
      quantity: Number(item.quantity),
      unit_price: Number(item.unit_price),
      category: item.category || null,
      unit: item.unit.trim() || null,
    }))
    const total = parsedItems.reduce((sum, item) => {
      const lineTotal = Math.round(item.quantity * item.unit_price * 100) / 100
      return sum + (item.item_type === 'discount' ? -lineTotal : lineTotal)
    }, 0)
    if (editingInvoiceId) {
      if (!description || description.length > 500 || parsedItems.length === 0 ||
        parsedItems.some((item) =>
          !item.description || item.description.length > 250 ||
          !Number.isFinite(item.quantity) || item.quantity <= 0 ||
          !Number.isFinite(item.unit_price) || item.unit_price < 0 ||
          item.unit_price > 9_999_999_999.99
        ) || !Number.isFinite(total) || total <= 0 || total > 9_999_999_999.99 || !Number.isInteger(total)) {
        setAdminError('Periksa uraian, rincian pekerjaan/suku cadang, dan total draf invoice.')
        return
      }
      setInvoiceBusy(true)
      setAdminError('')
      const { error: updateError } = await supabase.rpc('update_invoice_draft', {
        p_invoice_id: editingInvoiceId,
        p_description: description,
        p_items: parsedItems,
        p_due_at: dueDate ? new Date(`${dueDate}T23:59:59`).toISOString() : null,
        p_payment_method: paymentMethod || null,
      })
      if (updateError) {
        setAdminError(updateError.message)
      } else {
        const [invoiceResult, itemResult] = await Promise.all([
          supabase
            .from('invoices')
            .select('id, invoice_number, description, booking_id, amount, deposit_amount, payment_status, due_at, created_at, created_by, customer_name_snapshot, customer_phone_snapshot, customer_address_snapshot, vehicle_brand_snapshot, vehicle_model_snapshot, vehicle_plate_snapshot, cancelled_at, cancellation_reason')
            .order('created_at', { ascending: false }),
          supabase
            .from('invoice_items')
            .select('id, invoice_id, item_type, description, quantity, unit_price, line_total, category, unit')
            .order('created_at'),
        ])
        if (invoiceResult.error || itemResult.error) {
          setAdminError('Draf invoice tersimpan, tetapi data turunannya gagal dimuat ulang.')
        } else {
          setAdminInvoices(invoiceResult.data || [])
          setInvoiceItems(itemResult.data || [])
        }
        setEditingInvoiceId(null)
        formElement.reset()
        setInvoiceLines([newInvoiceLine()])
      }
      setInvoiceBusy(false)
      return
    }
    if (!booking?.customer_id) {
      setAdminError('Pilih booking pelanggan yang sudah terhubung ke akun.')
      return
    }
    if (!description || description.length > 500 || parsedItems.length === 0 ||
      parsedItems.some((item) =>
        !item.description || item.description.length > 250 ||
        !Number.isFinite(item.quantity) || item.quantity <= 0 ||
        !Number.isFinite(item.unit_price) || item.unit_price < 0 ||
        item.unit_price > 9_999_999_999.99
      ) || !Number.isFinite(total) || total <= 0 || total > 9_999_999_999.99 || !Number.isInteger(total) ||
      !Number.isFinite(initialPayment) || initialPayment < 0 || !Number.isInteger(initialPayment) || initialPayment > total ||
      (initialPayment > 0 && !paymentMethods.some(([value]) => value === paymentMethod))) {
      setAdminError('Periksa uraian, rincian pekerjaan/suku cadang, total, dan pembayaran awal.')
      return
    }

    setInvoiceBusy(true)
    setAdminError('')
    const { error } = await supabase.rpc('create_invoice', {
      p_booking_id: booking.id,
      p_description: description,
      p_items: parsedItems,
      p_due_at: dueDate ? new Date(`${dueDate}T23:59:59`).toISOString() : null,
      p_initial_payment: initialPayment,
      p_payment_method: initialPayment > 0 ? paymentMethod : null,
      p_payment_reference: paymentReference || null,
    })
    if (error) {
      setAdminError(error.message)
    } else {
      const [invoiceResult, itemResult, paymentResult] = await Promise.all([
        supabase
          .from('invoices')
          .select('id, invoice_number, description, booking_id, amount, deposit_amount, payment_status, due_at, created_at, created_by, customer_name_snapshot, customer_phone_snapshot, customer_address_snapshot, vehicle_brand_snapshot, vehicle_model_snapshot, vehicle_plate_snapshot, cancelled_at, cancellation_reason')
          .order('created_at', { ascending: false }),
        supabase
          .from('invoice_items')
          .select('id, invoice_id, item_type, description, quantity, unit_price, line_total, category, unit')
          .order('created_at'),
        supabase
          .from('invoice_payments')
          .select('id, invoice_id, amount, payment_method, status, provider, reference, receipt_object_path, created_at, transaction_number, paid_at, notes')
          .order('created_at', { ascending: false }),
      ])
      if (invoiceResult.error || itemResult.error || paymentResult.error) {
        setAdminError(
          invoiceResult.error?.message ||
          itemResult.error?.message ||
          paymentResult.error?.message ||
          'Invoice tersimpan, tetapi data turunannya gagal dimuat ulang.',
        )
      } else {
        setAdminInvoices(invoiceResult.data || [])
        setInvoiceItems(itemResult.data || [])
        setInvoicePayments(paymentResult.data || [])
      }
      formElement.reset()
      setInvoiceLines([newInvoiceLine()])
    }
    setInvoiceBusy(false)
  }

  const reloadBillingProposals = async () => {
    const { data, error } = await supabase
      .from('billing_proposals')
      .select('id, booking_id, customer_id, description, items, amount, due_at, payment_method, payment_instructions, qris_image_url, status, customer_payment_status, payment_status, payment_amount, proof_object_path, attachments, admin_payment_status, transaction_at, customer_note, reviewer_note, invoice_id, created_at')
      .order('created_at', { ascending: false })
    if (error) throw error
    setBillingProposals((data as BillingProposal[] | null) || [])
  }

  const reloadPaymentInstructions = async () => {
    const { data, error } = await supabase
      .from('payment_instructions')
      .select(paymentInstructionColumns)
      .eq('is_active', true)
      .order('updated_at', { ascending: false })
    if (error) throw error
    setPaymentInstructions((data as PaymentInstruction[] | null) || [])
  }

  const createBillingProposal = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const bookingId = String(form.get('proposalBookingId') || '')
    const booking = adminBookings.find((item) => item.id === bookingId && item.customer_id)
    const description = String(form.get('proposalDescription') || '').trim()
    const lineDescription = String(form.get('proposalLineDescription') || '').trim()
    const quantity = Number(form.get('proposalQuantity') || 0)
    const unitPrice = Number(form.get('proposalUnitPrice') || 0)
    const dueDate = String(form.get('proposalDueDate') || '')
    const paymentMethod = String(form.get('proposalPaymentMethod') || '')
    const attachmentEntry = form.get('proposalAttachment')
    const attachment = attachmentEntry && typeof attachmentEntry !== 'string' && attachmentEntry.size > 0
      ? attachmentEntry
      : null
    const adminId = session?.user.id

    if (!adminId) {
      setProposalError('Sesi admin berakhir. Silakan masuk kembali.')
      return
    }
    if (!booking) {
      setProposalError('Pilih booking pelanggan yang sudah terhubung ke akun.')
      return
    }
    if (!description || description.length > 500 || !lineDescription || lineDescription.length > 250 ||
      !Number.isFinite(quantity) || quantity <= 0 || quantity > 999999 ||
      !Number.isFinite(unitPrice) || unitPrice <= 0 || unitPrice > 9_999_999_999) {
      setProposalError('Lengkapi judul, rincian, jumlah, dan harga penawaran yang valid.')
      return
    }
    const total = Math.round(quantity * unitPrice * 100) / 100
    if (!Number.isFinite(total) || total <= 0 || total > 9_999_999_999 || !Number.isInteger(total)) {
      setProposalError('Total penawaran harus berupa rupiah utuh dan tidak melebihi batas sistem.')
      return
    }
    if (!['bank_transfer', 'qris'].includes(paymentMethod)) {
      setProposalError('Pilih metode pembayaran transfer bank atau QRIS.')
      return
    }
    if (dueDate && Number.isNaN(new Date(`${dueDate}T23:59:59`).getTime())) {
      setProposalError('Gunakan tanggal batas penawaran yang valid.')
      return
    }
    let attachmentContentType: string | null = null
    let attachmentExtension: string | null = null
    if (attachment) {
      attachmentContentType = paymentUploadContentType(attachment.type, attachment.name)
      attachmentExtension = attachmentContentType ? paymentFileExtension(attachmentContentType) : null
      if (!attachmentContentType || !attachmentExtension || attachment.size > PAYMENT_FILE_MAX_BYTES) {
        setProposalError('Lampiran harus JPG, PNG, atau PDF dan maksimal 5 MB.')
        return
      }
    }

    setProposalFormBusy(true)
    setProposalError('')
    setProposalNotice('')
    let attachmentPath: string | null = null
    try {
      const attachments: BillingProposalAttachment[] = []
      if (attachment && attachmentContentType && attachmentExtension) {
        attachmentPath = `${adminId}/${crypto.randomUUID()}.${attachmentExtension}`
        const { error: uploadError } = await supabase.storage
          .from('billing-attachments')
          .upload(attachmentPath, attachment, { contentType: attachmentContentType, upsert: false })
        if (uploadError) throw uploadError
        attachments.push({
          path: attachmentPath,
          file_name: attachment.name.slice(0, 250),
          content_type: attachmentContentType,
        })
      }
      const { error } = await supabase.rpc('create_billing_proposal_with_attachments', {
        p_booking_id: booking.id,
        p_description: description,
        p_items: [{
          item_type: 'service',
          description: lineDescription,
          quantity,
          unit_price: unitPrice,
        }],
        p_due_at: dueDate ? new Date(`${dueDate}T23:59:59`).toISOString() : null,
        p_payment_method: paymentMethod,
        p_attachments: attachments,
      })
      if (error) {
        if (attachmentPath) {
          const { error: cleanupError } = await supabase.storage.from('billing-attachments').remove([attachmentPath])
          if (cleanupError) console.error('Could not clean up an unsubmitted proposal attachment.', cleanupError)
        }
        throw error
      }
      await reloadBillingProposals()
      formElement.reset()
      setProposalNotice(`Penawaran ${total.toLocaleString(locale)} dikirim ke customer.`)
    } catch (error) {
      setProposalError(error instanceof Error ? error.message : 'Penawaran tagihan gagal dikirim.')
    } finally {
      setProposalFormBusy(false)
    }
  }

  const reviewProposalPayment = async (
    proposal: BillingProposal,
    decision: 'verified' | 'rejected',
    note: string,
  ) => {
    if (proposalBusyId) return
    if (decision === 'rejected' && !note.trim()) {
      setProposalError('Catatan wajib diisi saat meminta customer mengirim ulang bukti.')
      return
    }
    setProposalBusyId(proposal.id)
    setProposalError('')
    setProposalNotice('')
    try {
      const { error } = await supabase.rpc('review_billing_proposal_payment', {
        p_proposal_id: proposal.id,
        p_decision: decision,
        p_reviewer_note: note.trim() || null,
      })
      if (error) throw error
      await reloadBillingProposals()
      setProposalNotice(decision === 'verified'
        ? 'Pembayaran penawaran diverifikasi.'
        : 'Customer diminta mengirim ulang bukti pembayaran.')
    } catch (error) {
      setProposalError(error instanceof Error ? error.message : 'Bukti pembayaran penawaran gagal ditinjau.')
    } finally {
      setProposalBusyId('')
    }
  }

  const setProposalPaymentStatus = async (proposal: BillingProposal, decision: 'paid' | 'unpaid') => {
    if (proposalBusyId) return
    setProposalBusyId(proposal.id)
    setProposalError('')
    setProposalNotice('')
    try {
      const { error } = await supabase.rpc('admin_set_billing_proposal_payment_status', {
        p_proposal_id: proposal.id,
        p_decision: decision,
      })
      if (error) throw error
      await reloadBillingProposals()
      setProposalNotice(decision === 'paid'
        ? 'Status pembayaran ditandai sudah dibayar.'
        : 'Status pembayaran ditandai belum dibayar.')
    } catch (error) {
      setProposalError(error instanceof Error ? error.message : 'Status pembayaran penawaran gagal disimpan.')
    } finally {
      setProposalBusyId('')
    }
  }

  const issueProposalInvoice = async (proposal: BillingProposal) => {
    if (proposalBusyId) return
    setProposalBusyId(proposal.id)
    setProposalError('')
    setProposalNotice('')
    try {
      const { error } = await supabase.rpc('issue_invoice_from_billing_proposal', {
        p_proposal_id: proposal.id,
      })
      if (error) throw error
      await reloadBillingProposals()
      setAdminRefreshToken((current) => current + 1)
      setProposalNotice('Invoice resmi diterbitkan dari penawaran tagihan.')
    } catch (error) {
      setProposalError(error instanceof Error ? error.message : 'Invoice penawaran gagal diterbitkan.')
    } finally {
      setProposalBusyId('')
    }
  }

  const recordPayment = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const invoiceId = String(form.get('invoiceId') || '')
    const amount = Number(form.get('paymentAmount'))
    const paymentMethod = String(form.get('recordPaymentMethod') || '')
    const reference = String(form.get('paymentReference') || '').trim()
    const paymentNotes = String(form.get('paymentNotes') || '').trim()
    const receiptEntry = form.get('paymentReceipt')
    const receiptFile = receiptEntry && typeof receiptEntry !== 'string' && receiptEntry.size > 0
      ? receiptEntry
      : null
    const receiptContentType = receiptFile
      ? paymentUploadContentType(receiptFile.type, receiptFile.name)
      : null
    const receiptExtension = receiptContentType ? paymentFileExtension(receiptContentType) : null
    if (!invoiceId || !Number.isSafeInteger(amount) || amount <= 0 ||
      !paymentMethods.some(([value]) => value === paymentMethod)) {
      setAdminError('Pilih invoice dan masukkan jumlah serta metode pembayaran yang valid.')
      return
    }
    if (receiptFile && (
      !receiptContentType ||
      !receiptExtension ||
      receiptFile.size > PAYMENT_FILE_MAX_BYTES
    )) {
      setAdminError('Bukti harus JPG, PNG, atau PDF dan maksimal 5 MB.')
      return
    }
    const uploaderId = session?.user.id
    if (!uploaderId) {
      setAdminError('Sesi admin berakhir. Silakan masuk kembali.')
      return
    }

    setPaymentBusy(true)
    setAdminError('')
    let receiptPath: string | null = null
    let paymentSaved = false
    try {
      if (receiptFile && receiptContentType && receiptExtension) {
        receiptPath = `${uploaderId}/${crypto.randomUUID()}.${receiptExtension}`
        const { error: uploadError } = await supabase.storage
          .from('payment-proofs')
          .upload(receiptPath, receiptFile, {
            contentType: receiptContentType,
            upsert: false,
          })
        if (uploadError) throw uploadError
      }

      const { error: insertError } = await supabase.from('invoice_payments').insert({
        invoice_id: invoiceId,
        amount,
        payment_method: paymentMethod,
        status: 'paid',
        reference: reference || null,
        received_by: uploaderId,
        receipt_object_path: receiptPath,
        notes: paymentNotes || null,
      })
      if (insertError) throw insertError
      paymentSaved = true

      const [invoiceResult, paymentResult] = await Promise.all([
        supabase
          .from('invoices')
          .select('id, invoice_number, description, booking_id, amount, deposit_amount, payment_status, due_at, created_at, created_by, customer_name_snapshot, customer_phone_snapshot, customer_address_snapshot, vehicle_brand_snapshot, vehicle_model_snapshot, vehicle_plate_snapshot, cancelled_at, cancellation_reason')
          .order('created_at', { ascending: false }),
        supabase
          .from('invoice_payments')
          .select('id, invoice_id, amount, payment_method, status, provider, reference, receipt_object_path, created_at, transaction_number, paid_at, notes')
          .order('created_at', { ascending: false }),
      ])
      if (invoiceResult.error) throw invoiceResult.error
      if (paymentResult.error) throw paymentResult.error
      setAdminInvoices(invoiceResult.data || [])
      setInvoicePayments(paymentResult.data || [])
      formElement.reset()
    } catch (error) {
      if (receiptPath && !paymentSaved) {
        try {
          const { error: cleanupError } = await supabase.storage
            .from('payment-proofs')
            .remove([receiptPath])
          if (cleanupError) console.error('Could not clean up an unlinked invoice receipt.', cleanupError)
        } catch (cleanupError) {
          console.error('Could not clean up an unlinked invoice receipt.', cleanupError)
        }
      }
      const message = error instanceof Error
        ? error.message
        : error && typeof error === 'object' && 'message' in error && typeof error.message === 'string'
          ? error.message
          : 'Pembayaran tidak dapat disimpan.'
      setAdminError(message)
    } finally {
      setPaymentBusy(false)
    }
  }

  const voidPayment = async (payment: InvoicePayment) => {
    if (!['super_admin', 'owner', 'manager', 'admin'].includes(staffRole ?? '') ||
      payment.provider !== null || payment.status !== 'paid') return
    if (!window.confirm(t(
      'Hapus transaksi manual ini dari riwayat? Transaksi akan ditandai dibatalkan dan tidak lagi dihitung pada invoice, tetapi jejak auditnya tetap disimpan.',
    ))) return

    setVoidingPaymentId(payment.id)
    setAdminError('')
    try {
      const { error } = await supabase.rpc('void_invoice_payment', {
        p_payment_id: payment.id,
      })
      if (error) {
        setAdminError(error.message)
        return
      }

      setInvoicePayments((current) => current.map((item) =>
        item.id === payment.id ? { ...item, status: 'voided' } : item,
      ))
      const { data: invoice, error: invoiceError } = await supabase
        .from('invoices')
        .select('payment_status')
        .eq('id', payment.invoice_id)
        .single()
      if (invoiceError) {
        setAdminError(`Transaksi dibatalkan, tetapi status invoice gagal dimuat ulang: ${invoiceError.message}`)
      } else {
        setAdminInvoices((current) => current.map((item) =>
          item.id === payment.invoice_id
            ? { ...item, payment_status: invoice.payment_status }
            : item,
        ))
      }
    } catch (error) {
      setAdminError(error instanceof Error ? error.message : 'Transaksi tidak dapat dibatalkan.')
    } finally {
      setVoidingPaymentId(null)
    }
  }

  const confirmPayment = async (payment: InvoicePayment) => {
    if (!['super_admin', 'owner', 'manager', 'admin'].includes(staffRole ?? '') ||
      payment.provider !== null || payment.status !== 'pending') return
    if (!window.confirm(t(
      'Konfirmasi bahwa dana untuk transaksi ini sudah benar-benar diterima? Status invoice akan diperbarui setelah konfirmasi.',
    ))) return

    setConfirmingPaymentId(payment.id)
    setAdminError('')
    try {
      const { error } = await supabase.rpc('confirm_manual_payment', {
        p_payment_id: payment.id,
      })
      if (error) {
        setAdminError(error.message)
        return
      }
      setInvoicePayments((current) => current.map((item) =>
        item.id === payment.id ? { ...item, status: 'paid' } : item,
      ))
      const { data: invoice, error: invoiceError } = await supabase
        .from('invoices')
        .select('payment_status')
        .eq('id', payment.invoice_id)
        .single()
      if (invoiceError) {
        setAdminError(`Pembayaran dikonfirmasi, tetapi status invoice gagal dimuat ulang: ${invoiceError.message}`)
      } else {
        setAdminInvoices((current) => current.map((item) =>
          item.id === payment.invoice_id
            ? { ...item, payment_status: invoice.payment_status }
            : item,
        ))
      }
    } catch (error) {
      setAdminError(error instanceof Error ? error.message : 'Pembayaran tidak dapat dikonfirmasi.')
    } finally {
      setConfirmingPaymentId(null)
    }
  }

  const reviewPaymentProof = async (proof: PaymentProof, decision: 'verified' | 'rejected') => {
    if (!['super_admin', 'owner', 'manager', 'admin', 'cashier'].includes(staffRole ?? '') || proof.status !== 'pending') return

    const reviewerNote = decision === 'rejected'
      ? window.prompt(t('Jelaskan alasan penolakan agar customer tahu yang perlu diperbaiki:'))
      : null
    if (decision === 'rejected' && !reviewerNote?.trim()) {
      if (reviewerNote !== null) setAdminError('Catatan wajib diisi saat menolak bukti pembayaran.')
      return
    }
    if (decision === 'verified' && !window.confirm(
      translateUi(`Pastikan dana ${money(Number(proof.amount))} benar-benar diterima sebelum menyetujui bukti ini.`, language),
    )) return

    setProofReviewBusyId(proof.id)
    setAdminError('')
    try {
      const { error } = await supabase.rpc('review_payment_proof', {
        p_proof_id: proof.id,
        p_decision: decision,
        p_reviewer_note: reviewerNote?.trim() || null,
      })
      if (error) throw error

      const [proofResult, paymentResult, invoiceResult] = await Promise.all([
        supabase
          .from('payment_proofs')
          .select('id, invoice_id, customer_id, object_path, amount, payment_method, transaction_at, status, customer_note, reviewer_note, reviewed_by, reviewed_at, created_at')
          .order('created_at', { ascending: false }),
        supabase
          .from('invoice_payments')
          .select('id, invoice_id, amount, payment_method, status, provider, reference, receipt_object_path, created_at, transaction_number, paid_at, notes')
          .order('created_at', { ascending: false }),
        supabase
          .from('invoices')
          .select('id, payment_status'),
      ])
      if (proofResult.error) throw proofResult.error
      if (paymentResult.error) throw paymentResult.error
      if (invoiceResult.error) throw invoiceResult.error

      setPaymentProofs(proofResult.data || [])
      setInvoicePayments(paymentResult.data || [])
      setAdminInvoices((current) => current.map((invoice) => ({
        ...invoice,
        payment_status: invoiceResult.data?.find((item) => item.id === invoice.id)?.payment_status ?? invoice.payment_status,
      })))
    } catch (error) {
      setAdminError(error instanceof Error ? `Bukti pembayaran gagal diproses: ${error.message}` : 'Bukti pembayaran gagal diproses.')
    } finally {
      setProofReviewBusyId(null)
    }
  }

  const savePaymentSettings = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const bankFields = [
      paymentSettings.bank_name.trim(),
      paymentSettings.bank_account_number.trim(),
      paymentSettings.bank_account_name.trim(),
    ]
    const hasAnyBankField = bankFields.some(Boolean)
    if (hasAnyBankField && bankFields.some((value) => !value)) {
      setPaymentSettingsError('Isi nama bank, nomor rekening, dan nama pemilik secara lengkap.')
      return
    }
    if (paymentSettings.enabled_methods.includes('bank_transfer') && bankFields.some((value) => !value)) {
      setPaymentSettingsError('Lengkapi rekening sebelum mempublikasikan metode transfer bank.')
      return
    }
    if (paymentSettings.enabled_methods.includes('qris') && !paymentSettings.qris_image_url.trim()) {
      setPaymentSettingsError('Unggah gambar QRIS sebelum mempublikasikan metode QRIS.')
      return
    }
    const customerServiceWhatsapp = normalizeWhatsappNumber(paymentSettings.customer_service_whatsapp)
    if (!customerServiceWhatsapp) {
      setPaymentSettingsError('Masukkan nomor CS yang benar, misalnya 0812 3456 7890 atau +62 812 3456 7890.')
      return
    }
    if (paymentSettings.qris_image_url && !/^https:\/\/\S+$/i.test(paymentSettings.qris_image_url.trim())) {
      setPaymentSettingsError('Tautan QRIS harus menggunakan alamat HTTPS yang valid.')
      return
    }

    setPaymentSettingsBusy(true)
    setPaymentSettingsError('')
    setPaymentSettingsNotice('')
    try {
      const nextSettings = {
        bank_name: bankFields[0],
        bank_account_number: bankFields[1],
        bank_account_name: bankFields[2],
        qris_image_url: paymentSettings.qris_image_url.trim(),
        instructions: paymentSettings.instructions.trim(),
        enabled_methods: paymentSettings.enabled_methods,
        customer_service_whatsapp: customerServiceWhatsapp,
        updated_at: new Date().toISOString(),
      }
      const { data, error } = await supabase
        .from('payment_settings')
        .update(nextSettings)
        .eq('id', true)
        .select('id')
        .maybeSingle()
      if (error) {
        setPaymentSettingsError(error.message)
      } else if (!data) {
        setPaymentSettingsError('Pengaturan tidak tersimpan. Periksa akses admin dan coba lagi.')
      } else {
        setPaymentSettings((current) => ({ ...current, ...nextSettings }))
        setPaymentSettingsNotice('Pengaturan customer berhasil disimpan.')
      }
    } catch (error) {
      setPaymentSettingsError(error instanceof Error ? error.message : 'Pengaturan pembayaran gagal disimpan.')
    } finally {
      setPaymentSettingsBusy(false)
    }
  }

  const saveCustomerServiceWhatsapp = async () => {
    const customerServiceWhatsapp = normalizeWhatsappNumber(paymentSettings.customer_service_whatsapp)
    if (!customerServiceWhatsapp) {
      setPaymentSettingsError('Masukkan nomor CS yang benar, misalnya 0812 3456 7890 atau +62 812 3456 7890.')
      return
    }

    setCustomerServiceBusy(true)
    setPaymentSettingsError('')
    setPaymentSettingsNotice('')
    try {
      const { data, error } = await supabase
        .from('payment_settings')
        .update({
          customer_service_whatsapp: customerServiceWhatsapp,
          updated_at: new Date().toISOString(),
        })
        .eq('id', true)
        .select('id')
        .maybeSingle()

      if (error) {
        setPaymentSettingsError(`Nomor CS gagal disimpan: ${error.message}`)
      } else if (!data) {
        setPaymentSettingsError('Nomor CS tidak tersimpan. Pastikan akun ini memiliki akses admin.')
      } else {
        setPaymentSettings((current) => ({ ...current, customer_service_whatsapp: customerServiceWhatsapp }))
        setPaymentSettingsNotice('Nomor CS tersimpan. Tombol WhatsApp customer akan memakai nomor ini.')
      }
    } catch (error) {
      setPaymentSettingsError(error instanceof Error ? `Nomor CS gagal disimpan: ${error.message}` : 'Nomor CS gagal disimpan. Coba lagi.')
    } finally {
      setCustomerServiceBusy(false)
    }
  }

  const deletePaymentQris = async () => {
    if (!paymentSettings.qris_image_url) return
    if (!window.confirm('Hapus gambar QRIS dari tampilan customer? Metode bank transfer dan Midtrans tidak berubah. QRIS akan dinonaktifkan sampai gambar baru diunggah.')) return
    setQrisUploadBusy(true)
    setPaymentSettingsError('')
    setPaymentSettingsNotice('')
    try {
      const marker = '/payment-qris/'
      const objectPath = paymentSettings.qris_image_url.includes(marker)
        ? paymentSettings.qris_image_url.split(marker).pop()?.split('?')[0]
        : undefined
      if (objectPath) void supabase.storage.from('payment-qris').remove([objectPath])
      const remainingMethods = paymentSettings.enabled_methods.filter((method) => method !== 'qris')
      const { error } = await supabase
        .from('payment_settings')
        .update({ qris_image_url: '', enabled_methods: remainingMethods, updated_at: new Date().toISOString() })
        .eq('id', true)
      if (error) {
        setPaymentSettingsError(`Gambar QRIS gagal dihapus: ${error.message}`)
        return
      }
      try {
        await supabase.from('payment_methods').update({ image_url: '', is_active: false }).eq('kind', 'qris')
      } catch { /* payment_methods may not be deployed yet */ }
      setPaymentSettings((current) => ({
        ...current,
        qris_image_url: '',
        enabled_methods: current.enabled_methods.filter((method) => method !== 'qris'),
      }))
      setPaymentSettingsNotice('Gambar QRIS dihapus dari tampilan customer. Metode pembayaran lain tidak berubah.')
    } finally {
      setQrisUploadBusy(false)
    }
  }

  const uploadPaymentQris = async (file: File) => {
    releaseAdminFilePicker()
    if (!file) return

    const allowedTypes = new Set(['image/png', 'image/jpeg', 'image/webp'])
    if (!allowedTypes.has(file.type)) {
      setPaymentSettingsError('Pilih gambar QRIS berformat PNG, JPG, atau WebP.')
      return
    }
    if (file.size > 5 * 1024 * 1024) {
      setPaymentSettingsError('Ukuran gambar QRIS maksimal 5 MB.')
      return
    }

    setQrisUploadBusy(true)
    setQrisUploadProgress(0)
    setPaymentSettingsError('')
    setPaymentSettingsNotice('')
    try {
      const extensionByType: Record<string, string> = {
        'image/png': 'png',
        'image/jpeg': 'jpg',
        'image/webp': 'webp',
      }
      const objectPath = `qris/${crypto.randomUUID()}.${extensionByType[file.type]}`
      const discardUploadedQris = async () => {
        await supabase.storage.from('payment-qris').remove([objectPath]).catch(() => undefined)
      }
      try {
        await uploadToBucket('payment-qris', objectPath, file, file.type, setQrisUploadProgress)
      } catch (uploadError) {
        setPaymentSettingsError(`Gambar QRIS gagal diunggah: ${uploadError instanceof Error ? uploadError.message : 'Terjadi kesalahan.'}`)
        return
      }

      const { data: currentSettings, error: currentSettingsError } = await supabase
        .from('payment_settings')
        .select('enabled_methods')
        .eq('id', true)
        .maybeSingle()
      if (currentSettingsError) {
        await discardUploadedQris()
        setPaymentSettingsError(`QRIS terunggah, tetapi konfigurasi belum dapat dibaca: ${currentSettingsError.message}`)
        return
      }
      if (!currentSettings) {
        await discardUploadedQris()
        setPaymentSettingsError('QRIS terunggah, tetapi konfigurasi pembayaran tidak ditemukan.')
        return
      }

      const { data } = supabase.storage.from('payment-qris').getPublicUrl(objectPath)
      const enabledMethods = [...new Set([...currentSettings.enabled_methods, 'qris'])]
      const { data: savedSettings, error: saveError } = await supabase
        .from('payment_settings')
        .update({
          qris_image_url: data.publicUrl,
          enabled_methods: enabledMethods,
          updated_at: new Date().toISOString(),
        })
        .eq('id', true)
        .select('id')
        .maybeSingle()
      if (saveError) {
        await discardUploadedQris()
        setPaymentSettingsError(`QRIS terunggah, tetapi gagal dipublikasikan: ${saveError.message}`)
        return
      }
      if (!savedSettings) {
        await discardUploadedQris()
        setPaymentSettingsError('QRIS terunggah, tetapi belum dipublikasikan. Pastikan akun ini memiliki akses admin.')
        return
      }

      setPaymentSettings((current) => ({
        ...current,
        qris_image_url: data.publicUrl,
        enabled_methods: [...new Set([...current.enabled_methods, 'qris'])],
      }))
      setPaymentSettingsNotice('QRIS berhasil diunggah dan langsung dipublikasikan ke aplikasi customer.')
      try {
        await supabase.from('payment_methods').update({ image_url: data.publicUrl, is_active: true }).eq('kind', 'qris')
      } catch { /* payment_methods may not be deployed yet */ }
    } catch (error) {
      setPaymentSettingsError(`Gambar QRIS gagal diproses: ${error instanceof Error ? error.message : 'Terjadi kesalahan.'}`)
    } finally {
      setQrisUploadBusy(false)
      setQrisUploadProgress(null)
    }
  }

  const paymentQrisObjectPath = (url: string | null): string | null => {
    if (!url) return null
    const marker = '/payment-qris/'
    return url.includes(marker) ? url.split(marker).pop()?.split('?')[0] ?? null : null
  }

  const loadPaymentMethods = useCallback(async () => {
    try {
      const { data, error } = await supabase
        .from('payment_methods')
        .select(paymentMethodColumns)
        .order('sort_order', { ascending: true })
      if (error) {
        setPaymentMethodsError(`Metode pembayaran belum dapat dimuat: ${error.message}`)
        return
      }
      setPaymentMethodsRows((data as PaymentMethodRow[]) || [])
      setPaymentMethodsError('')
    } catch (error) {
      setPaymentMethodsError(error instanceof Error ? error.message : 'Metode pembayaran belum dapat dimuat.')
    }
  }, [])

  useEffect(() => {
    if (session && isFinanceStaffRole(staffRole)) void loadPaymentMethods()
  }, [session, staffRole, loadPaymentMethods])

  const updatePaymentMethodRowLocal = (id: string, patch: Partial<PaymentMethodRow>) => {
    setPaymentMethodsRows((current) => current.map((row) => row.id === id ? { ...row, ...patch } : row))
  }

  const savePaymentMethodRow = async (row: PaymentMethodRow) => {
    setPaymentMethodsBusy(true)
    setPaymentMethodsError('')
    setPaymentMethodsNotice('')
    try {
      const patch = {
        label: row.label.trim(),
        instructions: row.instructions?.trim() || '',
        bank_name: row.bank_name?.trim() || '',
        account_number: row.account_number?.trim() || '',
        account_name: row.account_name?.trim() || '',
        is_active: row.is_active,
      }
      if (!patch.label) throw new Error('Label metode pembayaran wajib diisi.')
      const { error } = await supabase.from('payment_methods').update(patch).eq('id', row.id)
      if (error) throw error
      updatePaymentMethodRowLocal(row.id, patch)
      setPaymentMethodsNotice('Metode pembayaran tersimpan.')
      await loadPaymentMethods()
    } catch (error) {
      setPaymentMethodsError(error instanceof Error ? error.message : 'Metode pembayaran gagal disimpan.')
    } finally {
      setPaymentMethodsBusy(false)
    }
  }

  const togglePaymentMethodActive = async (row: PaymentMethodRow, isActive: boolean) => {
    updatePaymentMethodRowLocal(row.id, { is_active: isActive })
    const { error } = await supabase.from('payment_methods').update({ is_active: isActive }).eq('id', row.id)
    if (error) {
      updatePaymentMethodRowLocal(row.id, { is_active: row.is_active })
      setPaymentMethodsError(error.message)
    }
  }

  const movePaymentMethod = async (row: PaymentMethodRow, direction: -1 | 1) => {
    const sorted = [...paymentMethodsRows].sort((a, b) => Number(a.sort_order) - Number(b.sort_order))
    const index = sorted.findIndex((item) => item.id === row.id)
    const neighbor = sorted[index + direction]
    if (!neighbor) return
    setPaymentMethodsBusy(true)
    setPaymentMethodsError('')
    try {
      const { error: firstError } = await supabase.from('payment_methods').update({ sort_order: neighbor.sort_order }).eq('id', row.id)
      if (firstError) throw firstError
      const { error: secondError } = await supabase.from('payment_methods').update({ sort_order: row.sort_order }).eq('id', neighbor.id)
      if (secondError) throw secondError
      await loadPaymentMethods()
    } catch (error) {
      setPaymentMethodsError(error instanceof Error ? error.message : 'Urutan metode gagal diubah.')
    } finally {
      setPaymentMethodsBusy(false)
    }
  }

  const deletePaymentMethodImage = async (row: PaymentMethodRow) => {
    if (!row.image_url) return
    if (!window.confirm('Hapus gambar metode pembayaran ini?')) return
    setPaymentMethodImageBusyId(row.id)
    setPaymentMethodsError('')
    try {
      const objectPath = paymentQrisObjectPath(row.image_url)
      const { error } = await supabase.from('payment_methods').update({ image_url: '' }).eq('id', row.id)
      if (error) throw error
      updatePaymentMethodRowLocal(row.id, { image_url: '' })
      if (objectPath) void supabase.storage.from('payment-qris').remove([objectPath])
      setPaymentMethodsNotice('Gambar metode pembayaran dihapus.')
    } catch (error) {
      setPaymentMethodsError(error instanceof Error ? error.message : 'Gambar metode gagal dihapus.')
    } finally {
      setPaymentMethodImageBusyId('')
    }
  }

  const deletePaymentMethodRow = async (row: PaymentMethodRow) => {
    if (row.is_system) {
      if (!window.confirm(`Nonaktifkan metode sistem "${row.label}"? Untuk QRIS, gambar juga akan dihapus.`)) return
      setPaymentMethodsBusy(true)
      setPaymentMethodsError('')
      try {
        const patch: Partial<PaymentMethodRow> = { is_active: false }
        if (row.kind === 'qris') patch.image_url = ''
        const { error } = await supabase.from('payment_methods').update(patch).eq('id', row.id)
        if (error) throw error
        const objectPath = row.kind === 'qris' ? paymentQrisObjectPath(row.image_url) : null
        if (objectPath) void supabase.storage.from('payment-qris').remove([objectPath])
        updatePaymentMethodRowLocal(row.id, patch)
        setPaymentMethodsNotice('Metode sistem dinonaktifkan.')
      } catch (error) {
        setPaymentMethodsError(error instanceof Error ? error.message : 'Metode gagal dinonaktifkan.')
      } finally {
        setPaymentMethodsBusy(false)
      }
      return
    }
    if (!window.confirm(`Hapus metode pembayaran "${row.label}" secara permanen?`)) return
    setPaymentMethodsBusy(true)
    setPaymentMethodsError('')
    try {
      const { error } = await supabase.from('payment_methods').delete().eq('id', row.id)
      if (error) throw error
      const objectPath = paymentQrisObjectPath(row.image_url)
      if (objectPath) void supabase.storage.from('payment-qris').remove([objectPath])
      setPaymentMethodsRows((current) => current.filter((item) => item.id !== row.id))
      setPaymentMethodsNotice('Metode pembayaran dihapus.')
    } catch (error) {
      setPaymentMethodsError(error instanceof Error ? error.message : 'Metode pembayaran gagal dihapus.')
    } finally {
      setPaymentMethodsBusy(false)
    }
  }

  const replacePaymentMethodImage = async (row: PaymentMethodRow, file: File) => {
    releaseAdminFilePicker()
    if (!['image/png', 'image/jpeg', 'image/webp'].includes(file.type) || file.size > 5 * 1024 * 1024) {
      setPaymentMethodsError('Gambar metode harus PNG, JPG, atau WebP maksimal 5 MB.')
      return
    }
    setPaymentMethodImageBusyId(row.id)
    setPaymentMethodImageProgress(0)
    setPaymentMethodsError('')
    setPaymentMethodsNotice('')
    const extensionByType: Record<string, string> = { 'image/png': 'png', 'image/jpeg': 'jpg', 'image/webp': 'webp' }
    const objectPath = `qris/${crypto.randomUUID()}.${extensionByType[file.type]}`
    try {
      await uploadToBucket('payment-qris', objectPath, file, file.type, setPaymentMethodImageProgress)
      const { data } = supabase.storage.from('payment-qris').getPublicUrl(objectPath)
      const { error } = await supabase.from('payment_methods').update({ image_url: data.publicUrl }).eq('id', row.id)
      if (error) throw error
      updatePaymentMethodRowLocal(row.id, { image_url: data.publicUrl })
      setPaymentMethodsNotice('Gambar metode pembayaran diperbarui.')
    } catch (error) {
      void supabase.storage.from('payment-qris').remove([objectPath]).catch(() => undefined)
      setPaymentMethodsError(error instanceof Error ? error.message : 'Gambar metode gagal diunggah.')
    } finally {
      setPaymentMethodImageBusyId('')
      setPaymentMethodImageProgress(null)
    }
  }

  const createPaymentMethod = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const label = newPaymentMethod.label.trim()
    if (!label) {
      setPaymentMethodsError('Label metode baru wajib diisi.')
      return
    }
    if (!['custom', 'qris', 'bank_transfer'].includes(newPaymentMethod.kind)) {
      setPaymentMethodsError('Kind metode baru harus custom, qris, atau bank_transfer.')
      return
    }
    setPaymentMethodsBusy(true)
    setPaymentMethodsError('')
    setPaymentMethodsNotice('')
    let uploadedPath: string | null = null
    try {
      let imageUrl: string | null = null
      if (newPaymentMethodFile) {
        if (!['image/png', 'image/jpeg', 'image/webp'].includes(newPaymentMethodFile.type) || newPaymentMethodFile.size > 5 * 1024 * 1024) {
          throw new Error('Gambar metode harus PNG, JPG, atau WebP maksimal 5 MB.')
        }
        const extensionByType: Record<string, string> = { 'image/png': 'png', 'image/jpeg': 'jpg', 'image/webp': 'webp' }
        uploadedPath = `qris/${crypto.randomUUID()}.${extensionByType[newPaymentMethodFile.type]}`
        await uploadToBucket('payment-qris', uploadedPath, newPaymentMethodFile, newPaymentMethodFile.type)
        imageUrl = supabase.storage.from('payment-qris').getPublicUrl(uploadedPath).data.publicUrl
      }
      const maxOrder = paymentMethodsRows.reduce((max, row) => Math.max(max, Number(row.sort_order) || 0), 0)
      const slug = label.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '') || 'metode'
      const code = `${slug}-${crypto.randomUUID().slice(0, 8)}`
      const { data, error } = await supabase.from('payment_methods').insert({
        code,
        label,
        kind: newPaymentMethod.kind,
        instructions: newPaymentMethod.instructions.trim() || '',
        image_url: imageUrl ?? '',
        bank_name: newPaymentMethod.bank_name.trim() || '',
        account_number: newPaymentMethod.account_number.trim() || '',
        account_name: newPaymentMethod.account_name.trim() || '',
        is_active: true,
        is_system: false,
        sort_order: maxOrder + 1,
      }).select(paymentMethodColumns).single()
      if (error) throw error
      setPaymentMethodsRows((current) => [...current, data as PaymentMethodRow].sort((a, b) => Number(a.sort_order) - Number(b.sort_order)))
      setNewPaymentMethod({ label: '', kind: 'custom', instructions: '', bank_name: '', account_number: '', account_name: '' })
      setNewPaymentMethodFile(null)
      setNewPaymentMethodPreview('')
      setPaymentMethodsNotice('Metode pembayaran baru ditambahkan.')
    } catch (error) {
      if (uploadedPath) void supabase.storage.from('payment-qris').remove([uploadedPath]).catch(() => undefined)
      setPaymentMethodsError(error instanceof Error ? error.message : 'Metode pembayaran baru gagal disimpan.')
    } finally {
      setPaymentMethodsBusy(false)
    }
  }

  const dmCategoryList = ['bookings', 'invoices', 'payments', 'payment_proofs', 'billing_proposals', 'expenses', 'inventory_movements', 'support_chat', 'archives']

  const previewDataManagement = async () => {
    setDmBusy(true)
    setDmError('')
    setDmNotice('')
    try {
      const { data, error } = await supabase.rpc('preview_operational_counts', {
        p_date_from: dmDateFrom || null,
        p_date_to: dmDateTo || null,
        p_status: dmStatus.trim() || null,
      })
      if (error) throw error
      const counts = Array.isArray(data)
        ? mapDmPreviewCounts(data as { category?: string; record_count?: number; count?: number }[])
        : {}
      setDmCounts(counts)
      setDmPreview(counts)
      setDmNotice('Pratinjau dampak diperbarui di bawah.')
    } catch (error) {
      setDmError(`Pratinjau belum tersedia: ${error instanceof Error ? error.message : 'RPC preview_operational_counts belum diterapkan.'}`)
    } finally {
      setDmBusy(false)
    }
  }

  useEffect(() => {
    if (staffRole !== 'super_admin' && staffRole !== 'owner') return
    let active = true
    void (async () => {
      try {
        const { data, error } = await supabase.rpc('preview_operational_counts', { p_date_from: null, p_date_to: null, p_status: null })
        if (!active || error || !Array.isArray(data)) return
        setDmCounts(mapDmPreviewCounts(data as { category?: string; record_count?: number; count?: number }[]))
      } catch { /* preview counts are best-effort on load */ }
    })()
    return () => { active = false }
  }, [staffRole])

  const executeDataManagement = async () => {
    if (!dmUnderstood || dmConfirmText !== 'RESET' || dmCategories.length === 0 || dmBusy) return
    setDmBusy(true)
    setDmError('')
    setDmNotice('')
    setDmResult(null)
    try {
      const { data, error } = await supabase.functions.invoke('data-management', {
        body: {
          categories: dmCategories,
          date_from: dmDateFrom || null,
          date_to: dmDateTo || null,
          status: dmStatus.trim() || null,
          restart_sequences: dmRestartSequences,
        },
      })
      if (error) throw error
      const result = (data ?? {}) as { deleted?: Record<string, number>; storage_deleted?: number; error?: string }
      if (result.error) throw new Error(result.error)
      setDmResult({ deleted: result.deleted ?? {}, storage_deleted: Number(result.storage_deleted ?? 0) })
      setDmNotice('Reset data selesai. Dashboard dimuat ulang dari database.')
      setDmConfirmText('')
      setDmUnderstood(false)
      setAdminRefreshToken((current) => current + 1)
      void loadPaymentMethods()
    } catch (error) {
      const message = await functionErrorMessage(error, 'Fungsi data-management belum diterapkan.')
      setDmError(`Reset belum dapat dijalankan: ${message}`)
    } finally {
      setDmBusy(false)
    }
  }

  const settleExpense = async (expense: Expense) => {
    const method = settleMethods[expense.id] || expense.payment_method
    if (!window.confirm(`Tandai utang "${expense.description}" sebesar ${money(Number(expense.amount))} sebagai LUNAS via ${paymentMethods.find(([value]) => value === method)?.[1] ?? method}? Kas keluar akan dicatat hari ini.`)) return
    setSettlingExpenseId(expense.id)
    setAdminError('')
    const { error } = await supabase.rpc('settle_expense', { p_expense_id: expense.id, p_payment_method: method })
    setSettlingExpenseId(null)
    if (error) {
      setAdminError(error.message)
      return
    }
    const paidAt = new Date().toISOString()
    setExpenses((current) => current.map((item) => item.id === expense.id ? { ...item, payment_status: 'paid', payment_method: method, paid_at: paidAt } : item))
    setDailyReportRefresh((current) => current + 1)
  }

  const saveOpeningBalances = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const accounts = ['cash', 'bank', 'qris', 'ewallet', 'other']
    const values = accounts.map((account) => [account, Number(form.get(`opening_${account}`) || 0)] as const)
    if (values.some(([, amount]) => !Number.isSafeInteger(amount) || amount < 0)) {
      setOpeningNotice('Saldo awal harus berupa rupiah utuh dan tidak boleh negatif.')
      return
    }
    if (!window.confirm('Simpan saldo awal? Angka ini menjadi dasar seluruh saldo kas, bank, QRIS, dan e-wallet pada laporan.')) return
    setOpeningBusy(true)
    setOpeningNotice('')
    for (const [account, amount] of values) {
      const { error } = await supabase.rpc('set_opening_balance', { p_account: account, p_amount: amount })
      if (error) {
        setOpeningNotice(error.message)
        setOpeningBusy(false)
        return
      }
    }
    setOpeningBalances(Object.fromEntries(values))
    setOpeningNotice('Saldo awal tersimpan.')
    setOpeningBusy(false)
    setDailyReportRefresh((current) => current + 1)
  }

  const voidExpense = async (expense: Expense) => {
    const reason = window.prompt('Alasan void pengeluaran ini wajib diisi:')
    if (!reason?.trim()) return
    const { error } = await supabase.rpc('void_expense', { p_expense_id: expense.id, p_reason: reason.trim() })
    if (error) {
      setAdminError(error.message)
      return
    }
    setExpenses((current) => current.map((item) => item.id === expense.id ? { ...item, status: 'voided', void_reason: reason.trim() } : item))
    setDailyReportRefresh((current) => current + 1)
  }

  const recordExpense = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const category = String(form.get('expenseCategory') || '').trim()
    const description = String(form.get('expenseDescription') || '').trim()
    const amount = Number(form.get('expenseAmount'))
    const paymentMethod = String(form.get('expensePaymentMethod') || '')
    const incurredAt = String(form.get('incurredAt') || '')
    const reference = String(form.get('expenseReference') || '').trim()
    const recipientName = String(form.get('expenseRecipient') || '').trim()
    const supplierId = String(form.get('expenseSupplier') || '')
    const paymentStatus = String(form.get('expensePaymentStatus') || 'paid')
    const notes = String(form.get('expenseNotes') || '').trim()
    const attachmentFile = form.get('expenseAttachment')
    if (!EXPENSE_CATEGORIES.includes(category) || !description || description.length > 500 ||
      !Number.isSafeInteger(amount) || amount <= 0 ||
      !paymentMethods.some(([value]) => value === paymentMethod)) {
      setAdminError('Periksa kategori, uraian, nominal, dan metode pembayaran pengeluaran.')
      return
    }
    if (incurredAt && incurredAt > getJakartaDateInput() && paymentStatus !== 'unpaid') {
      setAdminError('Tanggal pengeluaran yang sudah dibayar tidak boleh di masa depan.')
      return
    }
    setExpenseBusy(true)
    setAdminError('')
    let attachmentPath: string | null = null
    if (attachmentFile instanceof File && attachmentFile.size > 0) {
      if (!session) {
        setAdminError('Sesi admin berakhir. Silakan masuk kembali.')
        setExpenseBusy(false)
        return
      }
      const expenseContentType = paymentUploadContentType(attachmentFile.type, attachmentFile.name)
      const ext = expenseContentType ? paymentFileExtension(expenseContentType) : null
      if (!expenseContentType || !ext || attachmentFile.size > PAYMENT_FILE_MAX_BYTES) {
        setAdminError('Bukti pengeluaran harus JPG/PNG/PDF maksimal 5 MB.')
        setExpenseBusy(false)
        return
      }
      attachmentPath = `${session.user.id}/${crypto.randomUUID()}.${ext}`
      const { error: uploadError } = await supabase.storage.from('expense-receipts').upload(attachmentPath, attachmentFile, { contentType: expenseContentType, upsert: false })
      if (uploadError) {
        setAdminError(uploadError.message)
        setExpenseBusy(false)
        return
      }
    }
    const { data, error } = await supabase.from('expenses').insert({
      category,
      description,
      amount,
      payment_method: paymentMethod,
      incurred_at: incurredAt ? new Date(`${incurredAt}T12:00:00`).toISOString() : undefined,
      reference: reference || null,
      recipient_name: recipientName || null,
      supplier_id: supplierId || null,
      attachment_path: attachmentPath,
      payment_status: paymentStatus === 'unpaid' ? 'unpaid' : 'paid',
      notes: notes || null,
    }).select('id, category, description, amount, payment_method, incurred_at, paid_at, transaction_number, supplier_id, recipient_name, attachment_path, status, payment_status, notes, void_reason').single()
    if (error) {
      if (attachmentPath) void supabase.storage.from('expense-receipts').remove([attachmentPath])
      setAdminError(error.message)
    } else {
      setExpenses((current) => [data, ...current])
      formElement.reset()
    }
    setExpenseBusy(false)
  }

  const createSupplier = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const name = String(form.get('supplierName') || '').trim()
    const phone = String(form.get('supplierPhone') || '').trim()
    if (!name || name.length > 160 || phone.length > 40) {
      setAdminError('Periksa nama dan nomor telepon pemasok.')
      return
    }
    setInventoryBusy(true)
    setAdminError('')
    const { data, error } = await supabase.from('suppliers')
      .insert({ name, phone: phone || null })
      .select('id, name, phone')
      .single()
    if (error) {
      setAdminError(error.message)
    } else {
      setSuppliers((current) => [...current, data].sort((a, b) => a.name.localeCompare(b.name)))
      formElement.reset()
    }
    setInventoryBusy(false)
  }

  const createInventoryItem = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const sku = String(form.get('inventorySku') || '').trim()
    const name = String(form.get('inventoryName') || '').trim()
    const category = String(form.get('inventoryCategory') || '').trim()
    const unit = String(form.get('inventoryUnit') || '').trim()
    const reorderPoint = Number(form.get('reorderPoint') || 0)
    const costPrice = Number(form.get('costPrice') || 0)
    const salePrice = Number(form.get('salePrice') || 0)
    const supplierId = String(form.get('inventorySupplier') || '')
    if (!sku || sku.length > 80 || !name || name.length > 180 ||
      !category || category.length > 100 || !unit || unit.length > 32 ||
      !Number.isFinite(reorderPoint) || reorderPoint < 0 ||
      !Number.isSafeInteger(costPrice) || costPrice < 0 ||
      !Number.isSafeInteger(salePrice) || salePrice < 0) {
      setAdminError('Periksa SKU, nama, kategori, satuan, batas minimum stok, dan harga.')
      return
    }
    setInventoryBusy(true)
    setAdminError('')
    const { data, error } = await supabase.from('inventory_items')
      .insert({
        sku,
        name,
        category,
        unit,
        reorder_point: reorderPoint,
        cost_price: costPrice,
        sale_price: salePrice,
        supplier_id: supplierId || null,
      })
      .select('id, sku, name, category, unit, stock_on_hand, reorder_point, cost_price, sale_price, supplier_id, is_active')
      .single()
    if (error) {
      setAdminError(error.message)
    } else {
      setInventoryItems((current) => [...current, data].sort((a, b) => a.name.localeCompare(b.name)))
      formElement.reset()
    }
    setInventoryBusy(false)
  }

  const recordInventoryMovement = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const itemId = String(form.get('inventoryItemId') || '')
    const movementType = String(form.get('movementType') || '')
    const quantity = Number(form.get('movementQuantity'))
    const reason = String(form.get('movementReason') || '').trim()
    const reference = String(form.get('movementReference') || '').trim()
    if (!itemId || !Number.isFinite(quantity) || quantity === 0 || !reason || reason.length > 300 ||
      (movementType !== 'adjustment' && quantity < 0) ||
      !['receipt', 'consumption', 'adjustment', 'return'].includes(movementType)) {
      setAdminError('Pilih barang dan jenis pergerakan, lalu isi jumlah serta alasan yang valid.')
      return
    }
    const quantityDelta = movementType === 'consumption'
      ? -Math.abs(quantity)
      : movementType === 'adjustment'
        ? quantity
        : Math.abs(quantity)
    setInventoryBusy(true)
    setAdminError('')
    const { error } = await supabase.rpc('record_inventory_movement', {
      p_inventory_item_id: itemId,
      p_movement_type: movementType,
      p_quantity_delta: quantityDelta,
      p_reason: reason,
      p_reference: reference || null,
    })
    if (error) {
      setAdminError(error.message)
    } else {
      const [itemsResult, movementsResult] = await Promise.all([
        supabase
          .from('inventory_items')
          .select('id, sku, name, category, unit, stock_on_hand, reorder_point, cost_price, sale_price, supplier_id, is_active')
          .order('name'),
        supabase
          .from('inventory_movements')
          .select('id, inventory_item_id, movement_type, quantity_delta, stock_before, stock_after, reason, reference, created_at')
          .order('created_at', { ascending: false })
          .limit(50),
      ])
      if (itemsResult.error || movementsResult.error) {
        setAdminError(itemsResult.error?.message || movementsResult.error?.message || 'Stok tercatat, tetapi daftar inventaris gagal dimuat ulang.')
      } else {
        setInventoryItems(itemsResult.data || [])
        setInventoryMovements(movementsResult.data || [])
      }
      formElement.reset()
    }
    setInventoryBusy(false)
  }

  const paidForInvoice = (invoice: AdminInvoice) =>
    calculatePaidForInvoice(invoice, invoicePayments)

  const selectedPreview = adminInvoices.find((invoice) => invoice.id === previewInvoiceId)
  const selectedPreviewBooking = selectedPreview
    ? adminBookings.find((booking) => booking.id === selectedPreview.booking_id)
    : undefined
  const selectedPreviewItems = selectedPreview
    ? invoiceItems.filter((item) => item.invoice_id === selectedPreview.id)
    : []
  const selectedPreviewPayments = selectedPreview
    ? invoicePayments.filter((payment) => payment.invoice_id === selectedPreview.id && payment.status === 'paid')
    : []
  const printSubtotal = selectedPreviewItems
    .filter((item) => !['discount', 'tax'].includes(item.item_type))
    .reduce((sum, item) => sum + Number(item.line_total), 0)
  const printDiscount = Math.abs(selectedPreviewItems
    .filter((item) => item.item_type === 'discount')
    .reduce((sum, item) => sum + Number(item.line_total), 0))
  const printTax = selectedPreviewItems
    .filter((item) => item.item_type === 'tax')
    .reduce((sum, item) => sum + Number(item.line_total), 0)
  const currentMonthKey = getJakartaDateInput().slice(0, 7)
  const inCurrentMonth = (value: string) => toJakartaDay(value).slice(0, 7) === currentMonthKey
  const monthlyRevenue = allIncomeEvents()
    .filter((event) => inCurrentMonth(event.date))
    .reduce((sum, event) => sum + event.amount, 0)
  // Rincian piutang/utang dengan rumus yang sama seperti dashboard.
  const receivableList = [
    ...receivableItems(adminInvoices, invoicePayments, (invoice) => invoiceCustomerName(invoice, adminBookings)),
    ...manualReceivableItems(manualTransactions, getJakartaDateInput()),
  ]
  const payableList = [
    ...payableItems(expenses),
    ...manualPayableItems(manualTransactions, getJakartaDateInput()),
  ]
  // Hanya kas keluar: pengeluaran void dan utang (belum dibayar) tidak dihitung.
  const monthlyExpenses = [
    ...expenses.filter((expense) => expense.status !== 'voided' && (expense.payment_status ?? 'paid') === 'paid'),
    ...manualExpenseCash(manualTransactions, manualTransactionPayments),
  ]
    .filter((expense) => inCurrentMonth(expenseCashAt(expense)))
    .reduce((sum, expense) => sum + Number(expense.amount), 0)
  const dailyReportTotals = dailyReport.reduce((totals, row) => ({
    income: totals.income + row.income_total,
    expenses: totals.expenses + row.expense_total,
    net: totals.net + row.net_total,
    incomeCount: totals.incomeCount + row.income_count,
    expenseCount: totals.expenseCount + row.expense_count,
  }), { income: 0, expenses: 0, net: 0, incomeCount: 0, expenseCount: 0 })
  // Saat filter sumber aktif, kartu ringkasan mengikuti dataset ekspor yang
  // sama supaya layar, PDF, Excel, dan Word menampilkan angka identik.
  const sourceFilteredTotals = financeSourceFilter === 'all' ? null : (() => {
    const rows = financialExportRows().rows
    const income = sumByKind(rows, 'Pemasukan')
    const expenseRows = sumByKind(rows, 'Pengeluaran')
    return {
      income,
      expenses: expenseRows,
      net: income - expenseRows,
      incomeCount: rows.filter((row) => row[0] === 'Pemasukan').length,
      expenseCount: rows.filter((row) => row[0] === 'Pengeluaran').length,
    }
  })()
  const reportTotals = sourceFilteredTotals ?? dailyReportTotals
  const printFinancialReport = () => {
    const d = financialDashboard
    const dataset = financialDataset()
    void printDocument('finance', {
      startDate: dailyReportRange.start,
      endDate: dailyReportRange.end,
      printedAt: new Date().toISOString(),
      payments: dataset.incomeEvents.map((event) => ({
        date: event.date,
        amount: event.amount,
        method: event.method,
        invoice: event.invoiceNumber || event.reference,
        customer: event.customer,
      })),
      expenses: dataset.expenseEvents.map((expense) => ({
        // Kas keluar dicatat pada tanggal bayar; utang memakai tanggal tagihan.
        date: expense.payment_status === 'unpaid' ? expense.incurred_at : expenseCashAt(expense),
        amount: Number(expense.amount),
        method: expense.payment_method,
        category: expense.category,
        description: expense.description,
        recipient: expense.recipient_name,
        voided: expense.status === 'voided',
        unpaid: expense.payment_status === 'unpaid',
      })),
      balances: d ? {
        cash: d.cash_balance, bank: d.bank_balance, qris: d.qris_balance, ewallet: d.ewallet_balance,
        other: d.other_balance, receivable: d.receivable_total, payable: d.payable_total,
      } : null,
    })
  }
  const printInvoice = () => {
    if (!selectedPreview) return
    const invoice = selectedPreview
    const booking = selectedPreviewBooking
    const instruction = paymentInstructions.find((row) => row.invoice_id === invoice.id && row.is_active)
    void printDocument('invoice', {
      number: invoice.invoice_number,
      date: invoice.created_at,
      dueDate: invoice.due_at,
      bookingCode: booking ? bookingDisplayCode(booking) : invoice.booking_id,
      customer: invoice.customer_name_snapshot || booking?.name,
      phone: invoice.customer_phone_snapshot || booking?.phone,
      address: invoice.customer_address_snapshot,
      vehicle: [invoice.vehicle_brand_snapshot || booking?.brand, invoice.vehicle_model_snapshot || booking?.model, invoice.vehicle_plate_snapshot || booking?.plate].filter(Boolean).join(' '),
      description: invoice.description,
      items: selectedPreviewItems.map((item) => ({
        description: item.description, type: item.item_type, category: item.category, unit: item.unit,
        qty: Number(item.quantity), price: Number(item.unit_price), total: Number(item.line_total),
      })),
      amount: Number(invoice.amount),
      deposit: Number(invoice.deposit_amount),
      paidAmount: paidForInvoice(invoice),
      status: invoice.payment_status,
      payments: selectedPreviewPayments.map((payment) => ({
        date: payment.paid_at || payment.created_at, number: payment.transaction_number, amount: Number(payment.amount),
        method: payment.payment_method, reference: payment.reference, notes: payment.notes,
      })),
      bank: instruction
        ? [instruction.provider_name, instruction.account_number, instruction.account_name ? `a.n. ${instruction.account_name}` : ''].filter(Boolean).join(' · ')
        : '',
      instructions: instruction?.notes || '',
    })
  }
  const archiveCompletedHistory = async () => {
    if (staffRole !== 'super_admin' || archiveBusy) return
    if (!window.confirm('Arsipkan riwayat selesai? Booking, pembayaran final, bukti ditinjau, penawaran ditutup, pengeluaran, dan mutasi stok akan disembunyikan tetapi tetap dapat dipulihkan.')) return
    setArchiveBusy(true)
    setArchiveNotice('')
    setAdminError('')
    try {
      const { error } = await supabase.rpc('archive_completed_history')
      if (error) throw error
      setArchiveNotice('Riwayat selesai berhasil diarsipkan dan dapat dipulihkan.')
      setAdminRefreshToken((current) => current + 1)
    } catch (error) {
      setAdminError(error instanceof Error ? error.message : 'Riwayat selesai gagal diarsipkan.')
    } finally {
      setArchiveBusy(false)
    }
  }
  const restoreArchivedHistory = async () => {
    if (staffRole !== 'super_admin' || archiveBusy) return
    if (!window.confirm('Pulihkan semua riwayat yang sebelumnya diarsipkan?')) return
    setArchiveBusy(true)
    setArchiveNotice('')
    setAdminError('')
    try {
      const { error } = await supabase.rpc('restore_archived_history')
      if (error) throw error
      setArchiveNotice('Semua arsip riwayat berhasil dipulihkan.')
      setAdminRefreshToken((current) => current + 1)
    } catch (error) {
      setAdminError(error instanceof Error ? error.message : 'Riwayat arsip gagal dipulihkan.')
    } finally {
      setArchiveBusy(false)
    }
  }
  const draftTotal = invoiceLines.reduce((sum, item) => {
    const quantity = Number(item.quantity)
    const unitPrice = Number(item.unit_price)
    if (!Number.isFinite(quantity) || !Number.isFinite(unitPrice)) return sum
    const lineTotal = Math.round(quantity * unitPrice * 100) / 100
    return sum + (item.item_type === 'discount' ? -lineTotal : lineTotal)
  }, 0)
  const canManageInvoices = staffRole !== 'mekanik' && staffRole !== 'mechanic'
  const canVoidPayments = ['super_admin', 'owner', 'manager', 'admin'].includes(staffRole ?? '')
  const visiblePayments = invoicePayments.filter((payment) =>
    payment.status !== 'voided' && !archivedHistory.has(`invoice_payment:${payment.id}`))
  const visibleExpenses = expenses.filter((expense) => !archivedHistory.has(`expense:${expense.id}`))
  const canManageInventory = ['super_admin', 'owner', 'manager', 'admin'].includes(staffRole ?? '')
  const lowStockCount = inventoryItems.filter((item) =>
    item.is_active && Number(item.stock_on_hand) <= Number(item.reorder_point),
  ).length
  const inventoryCostValue = inventoryItems.reduce((sum, item) =>
    sum + Number(item.stock_on_hand) * Number(item.cost_price),
  0)
  const todayCount = adminBookings.filter((booking) =>
    booking.date === new Date().toISOString().split('T')[0],
  ).length
  const activeCount = adminBookings.filter((booking) =>
    ['Kendaraan masuk', 'Sedang diperbaiki', 'Dikerjakan', 'Menunggu sparepart'].includes(booking.status),
  ).length
  const isLoading = authLoading || Boolean(session && checkedAccessToken !== session.access_token)
  const pendingProofCount = paymentProofs.filter((proof) => proof.status === 'pending').length
  const adminNavGroups: { title: string; items: { section: string; label: string; icon: typeof LayoutDashboard; badge?: number }[] }[] = [
    {
      title: 'Operasional',
      items: [
        { section: 'overview', label: 'Ringkasan', icon: LayoutDashboard },
        { section: 'admin-bookings', label: 'Booking', icon: CalendarDays },
        { section: 'admin-support-chat', label: 'Chat pelanggan', icon: MessageCircle, badge: supportWaitingCount },
      ],
    },
    {
      title: 'Keuangan',
      items: [
        ...(isFinanceStaffRole(staffRole) ? [
          { section: 'admin-billing-proposals', label: 'Penawaran', icon: WalletCards },
          { section: 'admin-finance', label: 'Keuangan', icon: Wallet },
        ] : []),
        { section: 'admin-invoices', label: 'Invoice', icon: ReceiptText },
        { section: 'admin-payments', label: 'Pembayaran', icon: CreditCard, badge: pendingProofCount },
        { section: 'admin-expenses', label: 'Pengeluaran', icon: ClipboardList },
        ...(isFinanceStaffRole(staffRole) ? [{ section: 'admin-transactions-manual', label: 'Transaksi Manual', icon: Plus }] : []),
      ],
    },
    {
      title: 'Manajemen',
      items: [
        { section: 'admin-inventory', label: 'Stok', icon: Boxes },
        { section: 'admin-customer-payments', label: 'Pembayaran Customer', icon: Settings },
        ...(staffRole === 'super_admin' ? [{ section: 'admin-staff', label: 'Staf', icon: Users }] : []),
        ...(staffRole === 'super_admin' || staffRole === 'owner' ? [{ section: 'admin-data-management', label: 'Data Management', icon: Trash2 }] : []),
      ],
    },
  ]
  const activeNavEntry = adminNavGroups.flatMap((group) => group.items).find((item) => item.section === activeAdminSection)
  const activeGroupTitle = adminNavGroups.find((group) => group.items.some((item) => item.section === activeAdminSection))?.title
  const activeSectionTitle = activeNavEntry ? t(activeNavEntry.label) : t('Ringkasan')

  return localizeUiNode((
    <div className={`admin-shell theme-${theme}${adminSidebarCollapsed ? ' sidebar-collapsed' : ''}`}>
      {!isLoading && session && staffRole && (
        isWideAdmin ? (
        <aside className="admin-sidebar">
          <div className="admin-sidebar-head">
            <a className="brand admin-brand" href="/" aria-label="NEW RAJAWALI MOTOR beranda">
              <span className="brand-mark"><img className="brand-logo-light" src="/logo/rajawali-logo-animated.svg" alt="" /><img className="brand-logo-dark" src="/logo/rajawali-logo-dark-animated.svg" alt="" /></span>
              <small className="brand-tagline">OPERASIONAL BENGKEL</small>
            </a>
            <button
              type="button"
              className="admin-sidebar-collapse"
              aria-label={adminSidebarCollapsed ? t('Perluas sidebar') : t('Ringkas sidebar')}
              aria-expanded={!adminSidebarCollapsed}
              onClick={() => setAdminSidebarCollapsed((current) => !current)}
            >
              {adminSidebarCollapsed ? <ChevronsRight size={16} /> : <ChevronsLeft size={16} />}
            </button>
          </div>
          <span className="admin-sidebar-divider" aria-hidden="true" />
          <nav className="admin-nav" aria-label={language === 'en' ? 'Admin navigation' : 'Navigasi admin'}>
            {adminNavGroups.map((group) => group.items.length > 0 && (
              <div className="admin-nav-group" key={group.title}>
                <span className="admin-nav-group-title">{t(group.title)}</span>
                {group.items.map((item) => {
                  const Icon = item.icon
                  const isActive = activeAdminSection === item.section
                  return (
                    <button
                      key={item.section}
                      type="button"
                      title={t(item.label)}
                      className={isActive ? 'active' : undefined}
                      aria-current={isActive ? 'page' : undefined}
                      onClick={() => selectAdminMobileSection(item.section)}
                    >
                      <span className="admin-nav-icon"><Icon size={18} /></span>
                      <span className="admin-nav-label">{t(item.label)}</span>
                      {Boolean(item.badge) && <i className="admin-nav-badge">{item.badge}</i>}
                    </button>
                  )
                })}
              </div>
            ))}
          </nav>
          <div className="admin-sidebar-foot">
            <div className="admin-brand-panel">
              <span className="admin-brand-panel-icon"><Wrench size={15} /></span>
              <div className="admin-brand-panel-copy">
                <strong>Rajawali Motor</strong>
                <span>Workshop Suite · v{APP_RELEASE.versionName}</span>
              </div>
              <CarFront size={15} className="admin-brand-panel-car" aria-hidden="true" />
            </div>
            <a className="admin-back" href="/"><ArrowRight size={15} /> <span>{t('Website')}</span></a>
          </div>
        </aside>
        ) : (
        <aside className="admin-sidebar">
          <a className="brand admin-brand" href="/" aria-label="NEW RAJAWALI MOTOR beranda">
            <span className="brand-mark"><img className="brand-logo-light" src="/logo/rajawali-logo-animated.svg" alt="" /><img className="brand-logo-dark" src="/logo/rajawali-logo-dark-animated.svg" alt="" /></span>
            <small className="brand-tagline">OPERASIONAL BENGKEL</small>
          </a>
          <nav className="admin-nav" aria-label={language === 'en' ? 'Admin navigation' : 'Navigasi admin'}>
            <button className={activeAdminSection === 'overview' ? 'active' : ''} aria-current={activeAdminSection === 'overview' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('overview'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><LayoutDashboard size={18} /> {t('Ringkasan')}</button>
            <button className={activeAdminSection === 'admin-bookings' ? 'active' : ''} aria-current={activeAdminSection === 'admin-bookings' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-bookings'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><CalendarDays size={18} /> {t('Booking')}</button>
            {isFinanceStaffRole(staffRole) && (
              <>
                <button className={activeAdminSection === 'admin-billing-proposals' ? 'active' : ''} aria-current={activeAdminSection === 'admin-billing-proposals' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-billing-proposals'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><WalletCards size={18} /> {t('Penawaran')}</button>
                <button className={activeAdminSection === 'admin-finance' ? 'active' : ''} aria-current={activeAdminSection === 'admin-finance' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-finance'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><Wallet size={18} /> {t('Keuangan')}</button>
              </>
            )}
            <button className={activeAdminSection === 'admin-support-chat' ? 'active' : ''} aria-current={activeAdminSection === 'admin-support-chat' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-support-chat'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><MessageCircle size={18} /> {t('Chat pelanggan')}</button>
            <button className={activeAdminSection === 'admin-invoices' ? 'active' : ''} aria-current={activeAdminSection === 'admin-invoices' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-invoices'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><ReceiptText size={18} /> {t('Invoice')}</button>
            <button className={activeAdminSection === 'admin-payments' ? 'active' : ''} aria-current={activeAdminSection === 'admin-payments' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-payments'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><CreditCard size={18} /> {t('Pembayaran')}</button>
            <button className={activeAdminSection === 'admin-expenses' ? 'active' : ''} aria-current={activeAdminSection === 'admin-expenses' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-expenses'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><ClipboardList size={18} /> {t('Pengeluaran')}</button>
            {isFinanceStaffRole(staffRole) && (
              <button className={activeAdminSection === 'admin-transactions-manual' ? 'active' : ''} aria-current={activeAdminSection === 'admin-transactions-manual' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-transactions-manual'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><Plus size={18} /> {t('Transaksi Manual')}</button>
            )}
            <button className={activeAdminSection === 'admin-inventory' ? 'active' : ''} aria-current={activeAdminSection === 'admin-inventory' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-inventory'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><Boxes size={18} /> {t('Stok')}</button>
            <button className={activeAdminSection === 'admin-customer-payments' ? 'active' : ''} aria-current={activeAdminSection === 'admin-customer-payments' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-customer-payments'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><Settings size={18} /> {t('Pembayaran Customer')}</button>
            {staffRole === 'super_admin' && (
              <button className={activeAdminSection === 'admin-staff' ? 'active' : ''} aria-current={activeAdminSection === 'admin-staff' ? 'page' : undefined} onClick={() => { setAdminError(''); setProposalError(''); setActiveAdminSection('admin-staff'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}><Users size={18} /> {t('Staf')}</button>
            )}
            {(staffRole === 'super_admin' || staffRole === 'owner') && (
              <button className={activeAdminSection === 'admin-data-management' ? 'active' : ''} aria-current={activeAdminSection === 'admin-data-management' ? 'page' : undefined} onClick={() => { setAdminError(''); setActiveAdminSection('admin-data-management'); document.querySelector('.admin-main')?.scrollTo({ top: 0, behavior: 'smooth' }) }}>
                <Trash2 size={18} /> Data Management
              </button>
            )}
          </nav>
          <a className="admin-back" href="/"><ArrowRight size={16} /> {t('Website')}</a>
        </aside>
        )
      )}

      <main className="admin-main" data-admin-page={activeAdminSection} onScroll={(event) => handleAdminMainScroll(event.currentTarget.scrollTop)}>
        {isLoading ? (
          <div className="admin-loading" role="status">Memuat dashboard...</div>
        ) : !session ? (
          <section className="admin-login">
            <div className="admin-login-card">
              <span className="brand-mark"><img className="brand-logo-light" src="/logo/rajawali-logo-animated.svg" alt="NEW RAJAWALI MOTOR" /><img className="brand-logo-dark" src="/logo/rajawali-logo-dark-animated.svg" alt="" /></span><small className="brand-tagline">OPERASIONAL BENGKEL</small>
              <select
                className="admin-language-select"
                aria-label={t('Pilih bahasa')}
                value={language}
                onChange={(event) => setLanguage(event.target.value === 'en' ? 'en' : 'id')}
              >
                <option value="id">ID</option>
                <option value="en">EN</option>
              </select>
              <div className="section-label">Admin portal</div>
              <h1>Masuk ke NEW RAJAWALI MOTOR</h1>
              <p>Gunakan akun staf yang sudah diberi akses admin.</p>
              <form onSubmit={adminLogin}>
                <label>Email<input type="email" autoComplete="username" value={adminEmail} onChange={(event) => setAdminEmail(event.target.value)} required placeholder="Email akun staf" /></label>
                <label>Password<input type="password" autoComplete="current-password" value={adminPassword} onChange={(event) => setAdminPassword(event.target.value)} required placeholder="Password akun" /></label>
                {adminError && <div className="admin-error" role="alert">{adminError}</div>}
                {archiveNotice && <div className="account-notice" role="status">{archiveNotice}</div>}
                <button className="primary-button" type="submit" disabled={loginBusy}>
                  {loginBusy ? 'Memeriksa akun...' : 'Masuk Dashboard'} <ArrowRight size={17} />
                </button>
              </form>
              <a className="text-button" href="/">Kembali ke website pelanggan</a>
              <a className="text-button" href={APP_RELEASE.adminApkUrl} download>Unduh Aplikasi Admin (Android) · v{APP_RELEASE.versionName}</a>
              <p className="payment-method-note"><a href="/privacy.html">Privacy Policy</a> · <a href="/privacy.html#penghapusan-akun">Penghapusan Akun</a></p>
            </div>
          </section>
        ) : !staffRole ? (
          <section className="admin-login">
            <div className="admin-login-card">
              <span className="brand-mark"><img className="brand-logo-light" src="/logo/rajawali-logo-animated.svg" alt="NEW RAJAWALI MOTOR" /><img className="brand-logo-dark" src="/logo/rajawali-logo-dark-animated.svg" alt="" /></span><small className="brand-tagline">OPERASIONAL BENGKEL</small>
              <div className="section-label">{t('Akses admin')}</div>
              <h1>{t('Akun staf diperlukan')}</h1>
              <p>{adminError || t('Akun ini tidak memiliki akses ke dashboard admin.')}</p>
              <button className="primary-button" onClick={() => { void adminLogout() }}>{t('Keluar')} <ArrowRight size={17} /></button>
              <a className="text-button" href="/">{t('Kembali ke website pelanggan')}</a>
            </div>
          </section>
        ) : (
          <>
            {isWideAdmin ? (
            <header className={adminHeaderHidden ? 'admin-header admin-header-hidden' : 'admin-header'}>
              <div className="admin-header-title">
                <span className="admin-breadcrumb">
                  <Gauge size={12} aria-hidden="true" />
                  {t('Dashboard')}
                  <i aria-hidden="true">/</i>
                  {t(activeGroupTitle ?? 'Ringkasan')}
                </span>
                <h1>{activeSectionTitle}</h1>
              </div>
              <div className="admin-header-actions">
                {staffRole === 'super_admin' && (
                  <button
                    className="admin-header-action admin-header-action-archive"
                    type="button"
                    disabled={archiveBusy}
                    title={t('Arsipkan riwayat')}
                    onClick={() => { void archiveCompletedHistory() }}
                  >
                    <Archive size={16} />
                    <span>{archiveBusy ? t('Mengarsipkan...') : t('Arsipkan riwayat')}</span>
                  </button>
                )}
                {staffRole === 'super_admin' && (
                  <button
                    className="admin-header-action admin-header-action-restore"
                    type="button"
                    disabled={archiveBusy}
                    title={t('Pulihkan arsip')}
                    onClick={() => { void restoreArchivedHistory() }}
                  >
                    <ArchiveRestore size={16} />
                    <span>{t('Pulihkan arsip')}</span>
                  </button>
                )}
                <button
                  className="admin-profile-trigger"
                  type="button"
                  aria-label={t('Profil staf')}
                  title={t('Profil staf')}
                  onClick={() => { setActiveAdminSection('overview'); window.setTimeout(() => document.getElementById('admin-profile')?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 60) }}
                >
                  {adminAvatarUrl
                    ? <img src={adminAvatarUrl} alt="" />
                    : <span aria-hidden="true">{adminDisplayName.trim().charAt(0).toUpperCase() || (session?.user.email?.charAt(0).toUpperCase() ?? 'S')}</span>}
                  <span className="admin-profile-name" aria-hidden="true">{adminDisplayName.trim() || session?.user.email || ''}</span>
                </button>
                <label className="admin-lang-select" title={t('Pilih bahasa')}>
                  <Languages size={15} aria-hidden="true" />
                  <select
                    aria-label={t('Pilih bahasa')}
                    value={language}
                    onChange={(event) => setLanguage(event.target.value === 'en' ? 'en' : 'id')}
                  >
                    <option value="id">ID</option>
                    <option value="en">EN</option>
                  </select>
                </label>
                <button
                  className="admin-header-action admin-theme-toggle"
                  type="button"
                  aria-label={t(theme === 'dark' ? 'Beralih ke mode terang' : 'Beralih ke mode gelap')}
                  aria-pressed={theme === 'light'}
                  onClick={() => setTheme((current) => current === 'dark' ? 'light' : 'dark')}
                >
                  {theme === 'dark' ? <Sun size={16} /> : <Moon size={16} />}
                  <span>{t(theme === 'dark' ? 'Mode terang' : 'Mode gelap')}</span>
                </button>
                <div className="admin-download" ref={adminDownloadRef}>
                  <button
                    className="admin-header-action admin-download-trigger"
                    type="button"
                    aria-haspopup="menu"
                    aria-expanded={adminDownloadOpen}
                    onClick={() => setAdminDownloadOpen((current) => !current)}
                  >
                    <Download size={16} />
                    <span>{t('Unduh')}</span>
                    <ChevronDown size={14} className="admin-download-chevron" aria-hidden="true" />
                  </button>
                  <AnimatePresence>
                    {adminDownloadOpen && (
                      <motion.div
                        className="admin-download-menu"
                        role="menu"
                        initial={{ opacity: 0, y: -6, scale: 0.98 }}
                        animate={{ opacity: 1, y: 0, scale: 1 }}
                        exit={{ opacity: 0, y: -6, scale: 0.98 }}
                        transition={{ duration: 0.16, ease: 'easeOut' }}
                      >
                        <span className="admin-download-heading">{t('Aplikasi Android')}</span>
                        <a role="menuitem" href={APP_RELEASE.adminApkUrl} download onClick={() => setAdminDownloadOpen(false)}>
                          <span className="admin-download-icon"><Smartphone size={16} /></span>
                          <span><strong>{t('Aplikasi Admin')}</strong><small>APK · v{APP_RELEASE.versionName}</small></span>
                        </a>
                        <a role="menuitem" href={APP_RELEASE.customerApkUrl} download onClick={() => setAdminDownloadOpen(false)}>
                          <span className="admin-download-icon"><Smartphone size={16} /></span>
                          <span><strong>{t('Aplikasi Customer')}</strong><small>APK · v{APP_RELEASE.versionName}</small></span>
                        </a>
                      </motion.div>
                    )}
                  </AnimatePresence>
                </div>
                <a className="admin-header-action admin-download-mobile" href={APP_RELEASE.adminApkUrl} download aria-label={t('Unduh Aplikasi Admin (Android)')} title={`${t('Unduh Aplikasi Admin (Android)')} · v${APP_RELEASE.versionName}`}>
                  <Download size={16} />
                  <span>APK</span>
                </a>
                <button className="admin-logout-btn" type="button" title={t('Keluar')} onClick={() => { void adminLogout() }}>
                  <LogOut size={16} />
                  <span>{t('Keluar')}</span>
                </button>
              </div>
            </header>
            ) : (
            <header className={adminHeaderHidden ? 'admin-header admin-header-hidden' : 'admin-header'}>
              <div><span>{t('Dashboard')} · {staffRole.replace('_', ' ')}</span><h1>{t('Booking bengkel')}</h1></div>
              {staffRole === 'super_admin' && (
                <button
                  className="admin-theme-toggle"
                  type="button"
                  disabled={archiveBusy}
                  onClick={() => { void archiveCompletedHistory() }}
                >
                  <Trash2 size={18} />
                  <span>{archiveBusy ? t('Mengarsipkan...') : t('Arsipkan riwayat')}</span>
                </button>
              )}
              {staffRole === 'super_admin' && (
                <button
                  className="admin-theme-toggle"
                  type="button"
                  disabled={archiveBusy}
                  onClick={() => { void restoreArchivedHistory() }}
                >
                  <RefreshCw size={18} />
                  <span>{t('Pulihkan arsip')}</span>
                </button>
              )}
              <button
                className="admin-header-profile"
                type="button"
                aria-label={t('Profil staf')}
                onClick={() => { setActiveAdminSection('overview'); window.setTimeout(() => document.getElementById('admin-profile')?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 60) }}
              >
                {adminAvatarUrl
                  ? <img src={adminAvatarUrl} alt="" />
                  : <span aria-hidden="true">{adminDisplayName.trim().charAt(0).toUpperCase() || (session?.user.email?.charAt(0).toUpperCase() ?? 'S')}</span>}
                <span className="admin-header-profile-name" aria-hidden="true">{adminDisplayName.trim() || session?.user.email || ''}</span>
              </button>
              <select
                className="admin-language-select"
                aria-label={t('Pilih bahasa')}
                value={language}
                onChange={(event) => setLanguage(event.target.value === 'en' ? 'en' : 'id')}
              >
                <option value="id">ID</option>
                <option value="en">EN</option>
              </select>
              <button
                className="admin-theme-toggle"
                type="button"
                aria-label={t(theme === 'dark' ? 'Beralih ke mode terang' : 'Beralih ke mode gelap')}
                aria-pressed={theme === 'light'}
                onClick={() => setTheme((current) => current === 'dark' ? 'light' : 'dark')}
              >
                {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
                <span>{t(theme === 'dark' ? 'Mode terang' : 'Mode gelap')}</span>
              </button>
              <a
                className="header-apk-button"
                href={APP_RELEASE.adminApkUrl}
                download
                aria-label={t('Unduh Aplikasi Admin (Android)')}
                title={`${t('Unduh Aplikasi Admin (Android)')} · v${APP_RELEASE.versionName}`}
              >
                <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor" aria-hidden="true">
                  <path d="M17.6 9.48l1.84-3.18c.16-.31.04-.69-.26-.85-.29-.15-.65-.06-.83.22l-1.88 3.24c-1.4-.6-2.96-.94-4.6-.94s-3.2.34-4.6.94L5.4 5.67c-.19-.29-.58-.38-.87-.2-.28.18-.37.54-.22.83L6.15 9.48C3.3 11.06 1.28 13.95.9 17.4h22.2c-.38-3.45-2.4-6.34-5.5-7.92zM6.6 14.83c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1zm10.8 0c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1z" />
                </svg>
                <span>DOWNLOAD</span>
              </a>
              <button className="admin-logout" onClick={() => { void adminLogout() }}>{t('Keluar')}</button>
            </header>
            )}

            <AdminMobileNav
              activeSection={activeAdminSection}
              chatWaitingCount={supportWaitingCount}
              staffRole={staffRole}
              t={t}
              onSelect={selectAdminMobileSection}
            />

            <div ref={adminPtrIndicatorRef} className="ptr-indicator admin-ptr-indicator" aria-hidden="true">
              <span className="ptr-spinner" />
              <span>{language === 'en' ? 'Reloading…' : 'Memuat ulang…'}</span>
            </div>

            {adminError && <div className="admin-error" role="alert">{adminError}</div>}

            <section className="admin-table-card admin-profile-card" id="admin-profile" data-page="overview">
              <div className="admin-profile-avatar">
                {pendingAdminAvatarUrl
                  ? <img src={pendingAdminAvatarUrl} alt="Pratinjau avatar staf" />
                  : adminAvatarUrl
                  ? <img src={adminAvatarUrl} alt="Avatar staf" />
                  : <span>{adminDisplayName.trim().charAt(0).toUpperCase() || 'S'}</span>}
              </div>
              <form onSubmit={saveAdminProfile}>
                <strong>{t('Profil staf')}</strong>
                <input
                  aria-label={t('Nama tampilan staf')}
                  value={adminDisplayName}
                  onChange={(event) => setAdminDisplayName(event.target.value)}
                  maxLength={120}
                  placeholder={language === 'en' ? 'Display name' : 'Nama tampilan'}
                  required
                />
                <FileUploadField
                  label={adminProfileBusy ? (language === 'en' ? 'Uploading...' : 'Mengunggah...') : (language === 'en' ? 'Choose avatar' : 'Pilih avatar')}
                  accept="image/jpeg,image/png,image/webp"
                  busy={adminProfileBusy}
                  disabled={adminProfileBusy}
                  previewUrl={pendingAdminAvatarUrl || undefined}
                  onPickerStart={startAdminFilePicker}
                  onPickerEnd={releaseAdminFilePicker}
                  onFileSelect={(file) => { void uploadAdminAvatar(file) }}
                />
                {(adminAvatarPath || pendingAdminAvatarUrl) && (
                  <button type="button" className="secondary-button" onClick={() => { void removeAdminAvatar() }} disabled={adminProfileBusy}>
                    {language === 'en' ? 'Remove avatar' : 'Hapus avatar'}
                  </button>
                )}
                <button type="submit" disabled={adminProfileBusy}>{adminProfileBusy ? (language === 'en' ? 'Saving...' : 'Menyimpan...') : (language === 'en' ? 'Save profile' : 'Simpan profil')}</button>
                {adminProfileNotice && <small role="status">{adminProfileNotice}</small>}
              </form>
            </section>

            <section className="admin-stats admin-overview-stats" data-page="overview">
              <article className="tone-blue">
                <span className="admin-stat-icon"><CalendarCheck size={18} /></span>
                <span className="admin-stat-label">{t('Total booking')}</span>
                <strong>{adminBookings.length}</strong>
              </article>
              <article className="tone-green">
                <span className="admin-stat-icon"><Car size={18} /></span>
                <span className="admin-stat-label">{t('Booking hari ini')}</span>
                <strong>{todayCount}</strong>
              </article>
              <article className="tone-purple">
                <span className="admin-stat-icon"><Wrench size={18} /></span>
                <span className="admin-stat-label">{t('Sedang aktif')}</span>
                <strong>{activeCount}</strong>
              </article>
              <article className="tone-red">
                <span className="admin-stat-icon"><Clock size={18} /></span>
                <span className="admin-stat-label">{t('Menunggu konfirmasi')}</span>
                <strong>{adminBookings.filter((booking) => booking.status === 'Menunggu konfirmasi').length}</strong>
              </article>
            </section>

            <section className="admin-stats finance-stats admin-overview-stats" data-page="overview">
              <article className="tone-blue">
                <span className="admin-stat-icon"><TrendingUp size={18} /></span>
                <span className="admin-stat-label">Pemasukan tercatat bulan ini</span>
                <strong>{money(monthlyRevenue)}</strong>
              </article>
              <article className="tone-red">
                <span className="admin-stat-icon"><TrendingDown size={18} /></span>
                <span className="admin-stat-label">Pengeluaran bulan ini</span>
                <strong>{money(monthlyExpenses)}</strong>
              </article>
              <article className="tone-green">
                <span className="admin-stat-icon"><ArrowLeftRight size={18} /></span>
                <span className="admin-stat-label">Arus kas bersih bulan ini</span>
                <strong>{money(monthlyRevenue - monthlyExpenses)}</strong>
              </article>
              <article className="tone-purple">
                <span className="admin-stat-icon"><ReceiptText size={18} /></span>
                <span className="admin-stat-label">Piutang invoice</span>
                <strong>{money(receivableList.reduce((sum, item) => sum + item.amount, 0))}</strong>
              </article>
            </section>

            <div data-page="admin-support-chat"><AdminSupportChat staffId={session.user.id} t={t} locale={locale} onWaitingCountChange={setSupportWaitingCount} /></div>

            {isFinanceStaffRole(staffRole) && (
              <section className="admin-table-card daily-report-card" id="admin-finance" data-page="admin-finance">
                <div className="finance-report-head">
                  <div className="finance-report-title">
                    <span className="finance-report-icon" aria-hidden="true"><ChartPie size={20} /></span>
                    <div>
                      <h2>{t('Laporan pendapatan harian')}</h2>
                      <p>{t('Pembayaran yang sudah terverifikasi dan pengeluaran berdasarkan waktu WIB.')}</p>
                    </div>
                  </div>
                  <span className="finance-period-chip"><CalendarRange size={14} aria-hidden="true" /> {t('Maks. 366 hari')}</span>
                </div>
                <div className="daily-report-content">
                  <form className="daily-report-filters finance-filter-bar" onSubmit={showDailyReport}>
                    <label className="finance-date-field">
                      <span>{t('Dari tanggal')}</span>
                      <div className="finance-date-input">
                        <CalendarDays size={16} aria-hidden="true" />
                        <input
                          type="date"
                          required
                          value={dailyRange.start}
                          onChange={(event) => setDailyRange((current) => ({ ...current, start: event.target.value }))}
                        />
                      </div>
                    </label>
                    <label className="finance-date-field">
                      <span>{t('Sampai tanggal')}</span>
                      <div className="finance-date-input">
                        <CalendarDays size={16} aria-hidden="true" />
                        <input
                          type="date"
                          required
                          value={dailyRange.end}
                          onChange={(event) => setDailyRange((current) => ({ ...current, end: event.target.value }))}
                        />
                      </div>
                    </label>
                    <button className="primary-button finance-show-button" type="submit" disabled={dailyReportLoading}>
                      <Search size={16} aria-hidden="true" />
                      {dailyReportLoading ? 'Memuat...' : t('Tampilkan laporan')}
                    </button>
                  </form>
                  {dailyReportError && <p className="daily-report-error" role="alert">{dailyReportError}</p>}
                  <div className="finance-summary-grid">
                    <article className="finance-summary-card tone-blue">
                      <span className="finance-card-icon"><TrendingUp size={18} /></span>
                      <div>
                        <span className="finance-card-label">Total Pemasukan</span>
                        <strong>{money(reportTotals.income)}</strong>
                      </div>
                    </article>
                    <article className="finance-summary-card tone-red">
                      <span className="finance-card-icon"><TrendingDown size={18} /></span>
                      <div>
                        <span className="finance-card-label">Total Pengeluaran</span>
                        <strong>{money(reportTotals.expenses)}</strong>
                      </div>
                    </article>
                    <article className="finance-summary-card tone-green">
                      <span className="finance-card-icon"><ArrowLeftRight size={18} /></span>
                      <div>
                        <span className="finance-card-label">Arus Kas Bersih</span>
                        <strong>{money(reportTotals.net)}</strong>
                      </div>
                    </article>
                    <article className="finance-summary-card tone-purple">
                      <span className="finance-card-icon"><ReceiptText size={18} /></span>
                      <div>
                        <span className="finance-card-label">Jumlah Transaksi</span>
                        <strong>{reportTotals.incomeCount + reportTotals.expenseCount}</strong>
                      </div>
                    </article>
                  </div>
                  <div className="finance-presets" role="group" aria-label="Preset periode laporan">
                    {([['today', 'Hari ini'], ['yesterday', 'Kemarin'], ['week', 'Minggu ini'], ['month', 'Bulan ini'], ['prevMonth', 'Bulan lalu'], ['year', 'Tahun ini']] as const).map(([kind, label]) => (
                      <button
                        key={kind}
                        type="button"
                        aria-pressed={activeFinancePreset === kind}
                        className={`finance-preset${activeFinancePreset === kind ? ' active' : ''}`}
                        onClick={() => applyReportPreset(kind)}
                      >
                        {label}
                      </button>
                    ))}
                    <span className="finance-presets-sep" aria-hidden="true" />
                    <button type="button" className="finance-preset finance-export export-excel" onClick={exportFinancialExcel} disabled={dailyReportLoading}><FileSpreadsheet size={15} /> Ekspor Excel</button>
                    <button type="button" className="finance-preset finance-export export-word" onClick={exportFinancialWord} disabled={dailyReportLoading}><FileText size={15} /> Ekspor Word</button>
                  </div>
                  <div className="finance-source-filter" role="group" aria-label="Filter sumber transaksi">
                    <span>Filter sumber:</span>
                    {([['all', 'Semua transaksi'], ['app', 'Aplikasi'], ['manual', 'Manual / Walk-in'], ['adjustment', 'Penyesuaian']] as const).map(([value, label]) => (
                      <button
                        key={value}
                        type="button"
                        aria-pressed={financeSourceFilter === value}
                        className={financeSourceFilter === value ? 'finance-source-chip active' : 'finance-source-chip'}
                        onClick={() => setFinanceSourceFilter(value)}
                      >
                        {label}
                      </button>
                    ))}
                  </div>
                  {financeSourceFilter !== 'all' && (
                    <p className="payment-method-note">
                      Kartu ringkasan dan ekspor mengikuti filter sumber. Tabel ringkasan harian dari database tetap memuat semua sumber.
                    </p>
                  )}
                  {financialDashboardError && <p className="daily-report-error" role="alert">{financialDashboardError}</p>}
                  {financialDashboard && !dailyReportLoading
                    && financialDashboardRange?.start === dailyReportRange.start
                    && financialDashboardRange?.end === dailyReportRange.end
                    && (() => {
                    const rec = financialReconciliation()
                    if (!rec) return null
                    const delta = rec.opening - Number(financialDashboard.opening_balance_total)
                    if (Math.abs(delta) < 0.5) return null
                    return (
                      <p className="daily-report-error" role="alert">
                        Peringatan integritas: saldo awal laporan ({money(rec.opening)}) selisih {money(Math.abs(delta))} dari dashboard ({money(Number(financialDashboard.opening_balance_total))}). Periksa transaksi di luar periode atau data yang belum sinkron sebelum mencetak.
                      </p>
                    )
                  })()}
                  {financialDashboard && (
                    <>
                      <div className="finance-balance-grid">
                        <article className="finance-balance-card tone-blue">
                          <span className="finance-card-icon"><Wallet size={18} /></span>
                          <span className="finance-card-label">Saldo Awal Periode</span>
                          <strong>{money(Number(financialDashboard.opening_balance_total))}</strong>
                        </article>
                        <article className="finance-balance-card tone-green">
                          <span className="finance-card-icon"><Banknote size={18} /></span>
                          <span className="finance-card-label">Pemasukan Kas</span>
                          <strong>{money(Number(financialDashboard.income_cash))}</strong>
                        </article>
                        <article className="finance-balance-card tone-red">
                          <span className="finance-card-icon"><TrendingDown size={18} /></span>
                          <span className="finance-card-label">Pengeluaran Terbayar</span>
                          <strong>{money(Number(financialDashboard.expense_total))}</strong>
                        </article>
                        <article className="finance-balance-card tone-purple">
                          <span className="finance-card-icon"><Landmark size={18} /></span>
                          <span className="finance-card-label">Saldo Akhir Periode</span>
                          <strong>{money(Number(financialDashboard.closing_balance_total))}</strong>
                        </article>
                      </div>
                      <div className="finance-secondary-grid">
                        <article><span><ReceiptText size={14} /> Piutang pelanggan</span><strong>{money(Number(financialDashboard.receivable_total))}</strong></article>
                        <article><span><CreditCard size={14} /> Utang belum dibayar</span><strong>{money(Number(financialDashboard.payable_total))}</strong></article>
                        <article><span><Banknote size={14} /> Saldo kas</span><strong>{money(Number(financialDashboard.cash_balance))}</strong></article>
                        <article><span><Landmark size={14} /> Saldo bank</span><strong>{money(Number(financialDashboard.bank_balance))}</strong></article>
                        <article><span><QrCode size={14} /> Saldo QRIS</span><strong>{money(Number(financialDashboard.qris_balance))}</strong></article>
                        <article><span><Smartphone size={14} /> Saldo e-wallet</span><strong>{money(Number(financialDashboard.ewallet_balance))}</strong></article>
                      </div>
                      {([
                        // Basis berbeda: kategori dari item invoice memakai
                        // tanggal TERBIT invoice, bukan tanggal kas diterima.
                        ['Pendapatan invoice per kategori (tgl terbit)', financialDashboard.revenue_by_category],
                        ['Pemasukan per metode (kas)', financialDashboard.income_by_method],
                        ['Pengeluaran per kategori (kas)', financialDashboard.expense_by_category],
                        ['Umur piutang (hari)', agingBuckets(receivableList)],
                        ['Umur utang (hari)', agingBuckets(payableList)],
                      ] as [string, Record<string, number>][]).map(([title, breakdown]) => {
                        const entries = Object.entries((breakdown ?? {}) as Record<string, number>).sort((a, b) => Number(b[1]) - Number(a[1]))
                        const max = Math.max(1, ...entries.map(([, value]) => Math.abs(Number(value))))
                        return (
                          <div className="finance-breakdown finance-breakdown-card" key={String(title)}>
                            <strong>{title}</strong>
                            {entries.length === 0 ? <span>Tidak ada data.</span> : entries.map(([label, value]) => (
                              <div className="finance-breakdown-row" key={label}>
                                <span>{label}</span>
                                <i><b style={{ width: `${Math.max(3, (Math.abs(Number(value)) / max) * 100)}%` }} /></i>
                                <em>{money(Number(value))}</em>
                              </div>
                            ))}
                          </div>
                        )
                      })}
                    </>
                  )}
                  {['super_admin', 'owner'].includes(staffRole ?? '') && (
                    <form className="daily-report-filters finance-opening-form" onSubmit={saveOpeningBalances} key={JSON.stringify(openingBalances)}>
                      <strong>Saldo awal (sebelum transaksi pertama dicatat)</strong>
                      {([['cash', 'Kas tunai'], ['bank', 'Bank'], ['qris', 'QRIS'], ['ewallet', 'E-wallet'], ['other', 'Lainnya']] as const).map(([account, label]) => (
                        <label key={account}>{label}
                          <input name={`opening_${account}`} type="number" min={0} step={1} defaultValue={openingBalances[account] ?? 0} />
                        </label>
                      ))}
                      <button className="secondary-button" type="submit" disabled={openingBusy}>{openingBusy ? 'Menyimpan...' : 'Simpan saldo awal'}</button>
                      {openingNotice && <small role="status">{openingNotice}</small>}
                    </form>
                  )}
                  <button
                    className="secondary-button finance-print-button"
                    type="button"
                    onClick={printFinancialReport}
                    disabled={dailyReportLoading || Boolean(dailyReportError)}
                  >
                    <Printer size={16} /> Cetak / Unduh laporan PDF
                  </button>
                  {dailyReportLoading ? (
                    <div className="daily-report-message" role="status">Memuat laporan keuangan...</div>
                  ) : dailyReport.length === 0 && !dailyReportError ? (
                    <div className="daily-report-message">Tidak ada transaksi pada rentang tanggal ini.</div>
                  ) : dailyReport.length > 0 && (
                    <div className="admin-table-wrap">
                      <table className="admin-table daily-report-table">
                        <thead>
                          <tr><th>Tanggal</th><th>Pemasukan</th><th>Transaksi</th><th>Pengeluaran</th><th>Transaksi</th><th>Bersih</th></tr>
                        </thead>
                        <tbody>{dailyReport.map((row) => (
                          <tr key={row.report_date}>
                            <td>{formatReportDate(row.report_date, locale)}</td>
                            <td>{money(row.income_total)}</td>
                            <td>{row.income_count}</td>
                            <td>{money(row.expense_total)}</td>
                            <td>{row.expense_count}</td>
                            <td><strong>{money(row.net_total)}</strong></td>
                          </tr>
                        ))}</tbody>
                      </table>
                    </div>
                  )}
                </div>
              </section>
            )}

            {staffRole === 'super_admin' && (
              <section className="admin-table-card" id="admin-staff" data-page="admin-staff">
                <div className="admin-table-heading"><h2>Kelola akun staf</h2><span>Khusus super admin</span></div>
                <p className="payment-method-note">Penambahan staf dilakukan manual oleh pemilik melalui Supabase Auth / SQL (insert ke staff_roles). Halaman ini hanya menampilkan direktori staf.</p>
                <p className="payment-method-note">Permintaan penghapusan akun pelanggan diproses melalui tombol “Hapus akun” di akun pelanggan atau WhatsApp CS; lihat <a href="/privacy.html#penghapusan-akun">Privacy Policy — Penghapusan Akun</a>.</p>
                {staffError && <p className="admin-error" role="alert">{staffError}</p>}
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead><tr><th>Email</th><th>Role</th></tr></thead>
                    <tbody>{staffDirectory.map((staff) => (
                      <tr key={staff.user_id}><td>{staff.email || 'Email tidak tersedia'}</td><td>{staff.role}</td></tr>
                    ))}</tbody>
                  </table>
                </div>
              </section>
            )}

            {canManageInventory && (
              <section className="admin-table-card" data-page="admin-customer-payments">
                <div className="admin-table-heading"><h2>Kontak CS dan pembayaran customer</h2><span>Nomor CS tersimpan terpisah dari pengaturan pembayaran</span></div>
                <form className="admin-invoice-form" onSubmit={(event) => { void savePaymentSettings(event) }}>
                <label>Nomor WhatsApp CS
                    <input
                      type="tel"
                    inputMode="tel"
                    maxLength={20}
                      value={paymentSettings.customer_service_whatsapp}
                      onChange={(event) => setPaymentSettings((current) => ({
                        ...current,
                      customer_service_whatsapp: event.target.value,
                      }))}
                    placeholder="0812 3456 7890 atau +62 812 3456 7890"
                      required
                    />
                  <small>Nomor ini dipakai tombol WhatsApp di aplikasi customer. Format 08 atau +62 diterima.</small>
                  </label>
                <button className="secondary-button" type="button" onClick={() => { void saveCustomerServiceWhatsapp() }} disabled={customerServiceBusy || paymentSettingsBusy}>
                  {customerServiceBusy ? 'Menyimpan nomor CS...' : 'Simpan Nomor CS'}
                </button>
                  <fieldset className="admin-payment-methods">
                    <legend>Metode yang dipublikasikan ke aplikasi customer</legend>
                    {[
                      ['bank_transfer', 'Transfer bank'],
                      ['qris', 'QRIS'],
                      ['midtrans', 'Pembayaran online Midtrans'],
                    ].map(([method, label]) => (
                      <label key={method}>
                        <input
                          type="checkbox"
                          checked={paymentSettings.enabled_methods.includes(method)}
                          onChange={(event) => setPaymentSettings((current) => ({
                            ...current,
                            enabled_methods: event.target.checked
                              ? [...new Set([...current.enabled_methods, method])]
                              : current.enabled_methods.filter((enabled) => enabled !== method),
                          }))}
                        />
                        {label}
                      </label>
                    ))}
                    <small>Midtrans memerlukan konfigurasi server key di Supabase Edge Function Secrets.</small>
                  </fieldset>
                  <div className="admin-invoice-amounts">
                    <label>Nama bank
                      <input maxLength={100} value={paymentSettings.bank_name} onChange={(event) => setPaymentSettings((current) => ({ ...current, bank_name: event.target.value }))} placeholder="Contoh: BCA" />
                    </label>
                    <label>Nomor rekening
                      <input maxLength={80} inputMode="numeric" value={paymentSettings.bank_account_number} onChange={(event) => setPaymentSettings((current) => ({ ...current, bank_account_number: event.target.value }))} placeholder="Nomor rekening" />
                    </label>
                    <label>Nama pemilik rekening
                      <input maxLength={160} value={paymentSettings.bank_account_name} onChange={(event) => setPaymentSettings((current) => ({ ...current, bank_account_name: event.target.value }))} placeholder="Nama sesuai rekening" />
                    </label>
                  </div>
                  <FileUploadField
                    label="Gambar QRIS (PNG, JPG, atau WebP · maksimal 5 MB)"
                    accept="image/png,image/jpeg,image/webp"
                    busy={qrisUploadBusy}
                    disabled={qrisUploadBusy || paymentSettingsBusy}
                    progress={qrisUploadProgress}
                    previewUrl={paymentSettings.qris_image_url || undefined}
                    onPickerStart={startAdminFilePicker}
                    onPickerEnd={releaseAdminFilePicker}
                    onFileSelect={(file) => { void uploadPaymentQris(file) }}
                  />
                  <p className="payment-method-note">QRIS akan tersimpan dan langsung tampil untuk customer setelah unggah berhasil.</p>
                  <label>Petunjuk pembayaran
                    <textarea maxLength={500} rows={3} value={paymentSettings.instructions} onChange={(event) => setPaymentSettings((current) => ({ ...current, instructions: event.target.value }))} placeholder="Contoh: Cantumkan nomor tagihan pada berita transfer." />
                  </label>
                  {paymentSettings.qris_image_url && (
                    <div className="admin-payment-qris-file">
                      <img className="admin-payment-qris-preview" src={paymentSettings.qris_image_url} alt="Pratinjau QRIS customer" />
                      <PaymentFileActions
                        fileName="QRIS pembayaran"
                        contentType="image/jpeg"
                        language={language}
                        resolveUrl={() => paymentSettings.qris_image_url}
                      />
                      <button className="secondary-button" type="button" onClick={() => { void deletePaymentQris() }} disabled={qrisUploadBusy || paymentSettingsBusy}>Hapus gambar QRIS</button>
                    </div>
                  )}
                  {paymentSettingsError && <p className="admin-error" role="alert">{paymentSettingsError}</p>}
                  {paymentSettingsNotice && <p className="account-notice" role="status">{paymentSettingsNotice}</p>}
                  <button className="primary-button" type="submit" disabled={paymentSettingsBusy || qrisUploadBusy}>
                    {paymentSettingsBusy ? 'Menyimpan...' : 'Simpan pengaturan pembayaran'} <ArrowRight size={17} />
                  </button>
                </form>
              </section>
            )}

            {canManageInventory && (
              <section className="admin-table-card payment-methods-admin" id="admin-payment-methods" data-page="admin-customer-payments">
                <div className="admin-table-heading"><h2>Metode pembayaran</h2><span>Tambah, ubah label, urutan, dan aktif/nonaktif</span></div>
                <div className="admin-invoice-form">
                  {paymentMethodsError && <p className="admin-error" role="alert">{paymentMethodsError}</p>}
                  {paymentMethodsNotice && <p className="account-notice" role="status">{paymentMethodsNotice}</p>}
                  {paymentMethodsRows.length === 0 && <p className="payment-method-note">Belum ada metode pembayaran. Tambahkan metode baru di bawah, atau metode sistem akan tampil setelah migrasi payment_methods diterapkan.</p>}
                  {[...paymentMethodsRows].sort((a, b) => Number(a.sort_order) - Number(b.sort_order)).map((row, rowIndex, sortedRows) => (
                    <article className="payment-method-row" key={row.id}>
                      <div className="payment-method-row-head">
                        <span className="payment-kind-badge">{row.kind}</span>
                        {row.is_system && <span className="payment-kind-badge">Sistem</span>}
                        <span className="payment-method-order-actions">
                          <button type="button" className="secondary-button" disabled={paymentMethodsBusy || rowIndex === 0} onClick={() => { void movePaymentMethod(row, -1) }} aria-label={`Naikkan ${row.label}`}>↑</button>
                          <button type="button" className="secondary-button" disabled={paymentMethodsBusy || rowIndex === sortedRows.length - 1} onClick={() => { void movePaymentMethod(row, 1) }} aria-label={`Turunkan ${row.label}`}>↓</button>
                        </span>
                      </div>
                      <label>Label
                        <input className="field-input" maxLength={80} value={row.label} onChange={(event) => updatePaymentMethodRowLocal(row.id, { label: event.target.value })} />
                      </label>
                      <label className="payment-method-active-toggle">
                        <input type="checkbox" checked={row.is_active} onChange={(event) => { void togglePaymentMethodActive(row, event.target.checked) }} />
                        Aktif untuk customer
                      </label>
                      <label>Petunjuk pembayaran
                        <textarea className="field-input" maxLength={500} rows={3} value={row.instructions ?? ''} onChange={(event) => updatePaymentMethodRowLocal(row.id, { instructions: event.target.value })} placeholder="Contoh: Cantumkan nomor tagihan pada berita transfer." />
                      </label>
                      {(row.kind === 'bank_transfer' || row.kind === 'custom') && (
                        <div className="admin-invoice-amounts">
                          <label>Nama bank
                            <input className="field-input" maxLength={100} value={row.bank_name ?? ''} onChange={(event) => updatePaymentMethodRowLocal(row.id, { bank_name: event.target.value })} placeholder="Contoh: BCA (opsional)" />
                          </label>
                          <label>Nomor rekening
                            <input className="field-input" maxLength={80} value={row.account_number ?? ''} onChange={(event) => updatePaymentMethodRowLocal(row.id, { account_number: event.target.value })} placeholder="Opsional" />
                          </label>
                          <label>Atas nama
                            <input className="field-input" maxLength={160} value={row.account_name ?? ''} onChange={(event) => updatePaymentMethodRowLocal(row.id, { account_name: event.target.value })} placeholder="Opsional" />
                          </label>
                        </div>
                      )}
                      {row.image_url && (
                        <div className="payment-method-image-row">
                          <img className="admin-payment-qris-preview" src={row.image_url} alt={`Gambar ${row.label}`} />
                          <button type="button" className="secondary-button" disabled={paymentMethodImageBusyId === row.id || paymentMethodsBusy} onClick={() => { void deletePaymentMethodImage(row) }}>Hapus gambar</button>
                        </div>
                      )}
                      <FileUploadField
                        label="Ganti gambar metode (PNG/JPG/WebP, maks. 5 MB)"
                        accept="image/png,image/jpeg,image/webp"
                        busy={paymentMethodImageBusyId === row.id}
                        disabled={paymentMethodImageBusyId === row.id || paymentMethodsBusy}
                        progress={paymentMethodImageBusyId === row.id ? paymentMethodImageProgress : null}
                        onPickerStart={startAdminFilePicker}
                        onPickerEnd={releaseAdminFilePicker}
                        onFileSelect={(file) => { void replacePaymentMethodImage(row, file) }}
                      />
                      <div className="payment-method-row-actions">
                        <button type="button" className="primary-button" disabled={paymentMethodsBusy} onClick={() => { void savePaymentMethodRow(row) }}>Simpan</button>
                        <button type="button" className="secondary-button" disabled={paymentMethodsBusy} onClick={() => { void deletePaymentMethodRow(row) }}>{row.is_system ? 'Nonaktifkan' : 'Hapus metode'}</button>
                      </div>
                    </article>
                  ))}
                </div>
                <form className="admin-invoice-form add-payment-method-form" onSubmit={(event) => { void createPaymentMethod(event) }}>
                  <h3>Tambah metode</h3>
                  <label>Label
                    <input className="field-input" maxLength={80} value={newPaymentMethod.label} onChange={(event) => setNewPaymentMethod((current) => ({ ...current, label: event.target.value }))} placeholder="Contoh: E-wallet OVO" required />
                  </label>
                  <label>Kind
                    <select className="field-input" value={newPaymentMethod.kind} onChange={(event) => setNewPaymentMethod((current) => ({ ...current, kind: event.target.value }))}>
                      <option value="custom">Custom</option>
                      <option value="qris">QRIS</option>
                      <option value="bank_transfer">Transfer bank</option>
                    </select>
                  </label>
                  <label>Petunjuk pembayaran
                    <textarea className="field-input" maxLength={500} rows={3} value={newPaymentMethod.instructions} onChange={(event) => setNewPaymentMethod((current) => ({ ...current, instructions: event.target.value }))} placeholder="Opsional" />
                  </label>
                  <div className="admin-invoice-amounts">
                    <label>Nama bank (opsional)
                      <input className="field-input" maxLength={100} value={newPaymentMethod.bank_name} onChange={(event) => setNewPaymentMethod((current) => ({ ...current, bank_name: event.target.value }))} />
                    </label>
                    <label>Nomor rekening (opsional)
                      <input className="field-input" maxLength={80} value={newPaymentMethod.account_number} onChange={(event) => setNewPaymentMethod((current) => ({ ...current, account_number: event.target.value }))} />
                    </label>
                    <label>Atas nama (opsional)
                      <input className="field-input" maxLength={160} value={newPaymentMethod.account_name} onChange={(event) => setNewPaymentMethod((current) => ({ ...current, account_name: event.target.value }))} />
                    </label>
                  </div>
                  <FileUploadField
                    label="Gambar metode (opsional, PNG/JPG/WebP maks. 5 MB)"
                    accept="image/png,image/jpeg,image/webp"
                    disabled={paymentMethodsBusy}
                    previewUrl={newPaymentMethodPreview || undefined}
                    onPickerStart={startAdminFilePicker}
                    onPickerEnd={releaseAdminFilePicker}
                    onFileSelect={(file) => {
                      if (newPaymentMethodPreview) URL.revokeObjectURL(newPaymentMethodPreview)
                      setNewPaymentMethodFile(file)
                      setNewPaymentMethodPreview(URL.createObjectURL(file))
                    }}
                  />
                  <button className="primary-button" type="submit" disabled={paymentMethodsBusy}>
                    {paymentMethodsBusy ? 'Menyimpan...' : 'Tambah metode'} <ArrowRight size={17} />
                  </button>
                </form>
              </section>
            )}

            {(staffRole === 'super_admin' || staffRole === 'owner') && (
              <section className="admin-table-card data-management" id="admin-data-management" data-page="admin-data-management">
                <div className="admin-table-heading"><h2>DATA MANAGEMENT / RESET DATA</h2><span>Khusus super admin / owner</span></div>
                <div className="admin-invoice-form">
                  <p className="payment-method-note">Pilih kategori, batasi dengan tanggal/status bila perlu, lalu pratinjau dampak sebelum menjalankan reset. Tindakan ini menghapus data operasional terpilih dan objek storage terkait, serta tercatat pada audit log server.</p>
                  <div className="dm-category-list">
                    {dmCategoryList.map((category) => (
                      <label className="dm-category" key={category}>
                        <input
                          type="checkbox"
                          checked={dmCategories.includes(category)}
                          onChange={(event) => setDmCategories((current) => event.target.checked ? [...current, category] : current.filter((item) => item !== category))}
                        />
                        <span>{category} <small>({dmCounts[category] ?? '—'} data)</small></span>
                      </label>
                    ))}
                  </div>
                  <div className="admin-invoice-amounts">
                    <label>Tanggal dari (opsional)
                      <input className="field-input" type="date" value={dmDateFrom} onChange={(event) => setDmDateFrom(event.target.value)} />
                    </label>
                    <label>Tanggal sampai (opsional)
                      <input className="field-input" type="date" value={dmDateTo} onChange={(event) => setDmDateTo(event.target.value)} />
                    </label>
                    <label>Status (opsional)
                      <input className="field-input" value={dmStatus} onChange={(event) => setDmStatus(event.target.value)} placeholder="Contoh: Selesai" />
                    </label>
                  </div>
                  <label className="dm-category">
                    <input type="checkbox" checked={dmRestartSequences} onChange={(event) => setDmRestartSequences(event.target.checked)} />
                    <span>Restart sequences</span>
                  </label>
                  <button type="button" className="secondary-button" disabled={dmBusy} onClick={() => { void previewDataManagement() }}>
                    {dmBusy ? 'Memuat pratinjau...' : 'Pratinjau dampak'}
                  </button>
                  {dmPreview && (
                    <div className="dm-preview" role="status">
                      <strong>Pratinjau dampak</strong>
                      <ul>
                        {Object.entries(dmPreview).map(([category, count]) => <li key={category}>{category}: {count} data</li>)}
                      </ul>
                      <p>Peringatan: kategori dan filter di atas menentukan data yang akan dihapus permanen. Pastikan pratinjau sudah sesuai sebelum melanjutkan.</p>
                    </div>
                  )}
                  {dmError && <p className="admin-error" role="alert">{dmError}</p>}
                  {dmNotice && <p className="account-notice" role="status">{dmNotice}</p>}
                  {dmResult && (
                    <div className="dm-preview" role="status">
                      <strong>Hasil reset</strong>
                      <ul>{Object.entries(dmResult.deleted ?? {}).map(([category, count]) => <li key={category}>{category}: {count} dihapus</li>)}</ul>
                      <p>Storage terhapus: {dmResult.storage_deleted ?? 0} objek</p>
                    </div>
                  )}
                  <label className="dm-category">
                    <input type="checkbox" checked={dmUnderstood} onChange={(event) => setDmUnderstood(event.target.checked)} />
                    <span>Saya mengerti</span>
                  </label>
                  <label>Ketik RESET untuk konfirmasi
                    <input className="field-input" value={dmConfirmText} onChange={(event) => setDmConfirmText(event.target.value)} placeholder="RESET" autoComplete="off" />
                  </label>
                  <button type="button" className="dm-execute-button" disabled={dmBusy || !dmUnderstood || dmConfirmText !== 'RESET' || dmCategories.length === 0} onClick={() => { void executeDataManagement() }}>
                    {dmBusy ? 'Memproses reset...' : 'Jalankan reset data'}
                  </button>
                </div>
              </section>
            )}

            {isFinanceStaffRole(staffRole) && (
              <section className="admin-table-card admin-billing-proposals" id="admin-billing-proposals" data-page="admin-billing-proposals">
                <div className="admin-table-heading">
                  <h2><WalletCards size={18} /> Penawaran tagihan customer</h2>
                  <span>{`${billingProposals.length} penawaran`}</span>
                </div>
                <p className="admin-empty">
                  Customer menyetujui penawaran dan mengirim bukti sebelum invoice resmi diterbitkan.
                </p>
                <form className="admin-proposal-form" onSubmit={(event) => { void createBillingProposal(event) }}>
                  <label>Booking pelanggan
                    <select name="proposalBookingId" required defaultValue="">
                      <option value="" disabled>Pilih pelanggan dan booking</option>
                      {adminBookings.filter((booking) => booking.customer_id).map((booking) => (
                        <option key={booking.id} value={booking.id}>{booking.name} · {booking.brand} {booking.model} · {bookingDisplayCode(booking)}</option>
                      ))}
                    </select>
                  </label>
                  <label>Judul / keterangan penawaran
                    <input name="proposalDescription" maxLength={500} required placeholder="Contoh: Servis berkala dan ganti oli" />
                  </label>
                  <label>Rincian jasa / suku cadang
                    <input name="proposalLineDescription" maxLength={250} required placeholder="Contoh: Ganti oli mesin sintetik" />
                  </label>
                  <div className="admin-proposal-grid">
                    <label>Jumlah
                      <input name="proposalQuantity" type="number" min="1" max="999999" step="1" defaultValue="1" required />
                    </label>
                    <label>Harga satuan (Rp)
                      <input name="proposalUnitPrice" type="number" min="1" max="9999999999" step="1" required />
                    </label>
                    <label>Batas penawaran (opsional)
                      <input name="proposalDueDate" type="date" />
                    </label>
                    <label>Metode pembayaran
                      <select name="proposalPaymentMethod" defaultValue="bank_transfer">
                        <option value="bank_transfer">Transfer bank</option>
                        <option value="qris">QRIS</option>
                      </select>
                    </label>
                  </div>
                  <FileUploadField
                    label="Lampiran gambar atau PDF (opsional)"
                    name="proposalAttachment"
                    keepValue
                    accept="image/jpeg,image/png,application/pdf"
                    disabled={proposalFormBusy}
                    onPickerStart={startAdminFilePicker}
                    onPickerEnd={releaseAdminFilePicker}
                    onFileSelect={() => releaseAdminFilePicker()}
                  />
                  <button type="submit" disabled={proposalFormBusy || adminBookings.every((booking) => !booking.customer_id)}>
                    {proposalFormBusy ? 'Mengirim penawaran...' : 'Kirim penawaran ke customer'}
                  </button>
                </form>
                {proposalNotice && <p className="account-notice" role="status">{proposalNotice}</p>}
                {proposalError && <p className="admin-error" role="alert">{proposalError}</p>}
                {billingProposals.length === 0 ? (
                  <div className="admin-empty">Belum ada penawaran tagihan.</div>
                ) : (
                  <div className="admin-proposal-list">
                    {billingProposals.map((proposal) => (
                      <div className="admin-proposal-wrap" key={proposal.id}>
                        <AdminBillingProposalCard
                          proposal={proposal}
                          booking={adminBookings.find((booking) => booking.id === proposal.booking_id)}
                          locale={locale}
                          language={language}
                          busy={proposalBusyId === proposal.id}
                          onReview={(decision, note) => { void reviewProposalPayment(proposal, decision, note) }}
                          onSetPaymentStatus={(decision) => { void setProposalPaymentStatus(proposal, decision) }}
                          onIssueInvoice={() => { void issueProposalInvoice(proposal) }}
                        />
                        <PaymentInstructionEditor
                          target={{ proposalId: proposal.id }}
                          instruction={paymentInstructions.find((row) => row.proposal_id === proposal.id)}
                          language={language}
                          title={`Instruksi pembayaran · ${proposal.description}`}
                          defaultAmount={Number(proposal.amount)}
                          onSaved={reloadPaymentInstructions}
                          onPickerStart={startAdminFilePicker}
                          onPickerEnd={releaseAdminFilePicker}
                        />
                      </div>
                    ))}
                  </div>
                )}
              </section>
            )}

            <section className="admin-table-card" data-page="admin-invoices">
              <div className="admin-table-heading"><h2><ReceiptText size={18} /> Buat invoice servis</h2><span>Nomor dibuat sistem · rincian dicatat admin</span></div>
              {!canManageInvoices ? (
                <div className="admin-empty">Akses penerbitan invoice hanya untuk admin.</div>
              ) : (
                <form className="admin-invoice-form" id="admin-invoice-form" onSubmit={(event) => { void createInvoice(event) }}>
                  <label>Booking pelanggan
                    <select name="bookingId" required={!editingInvoiceId} defaultValue="">
                      <option value="" disabled>Pilih pelanggan dan booking</option>
                      {adminBookings.filter((booking) => booking.customer_id).map((booking) => (
                        <option key={booking.id} value={booking.id}>{booking.name} · {booking.brand} {booking.model} · {bookingDisplayCode(booking)}</option>
                      ))}
                    </select>
                  </label>
                  <label>Uraian invoice<input name="description" maxLength={500} required placeholder="Contoh: Servis mesin dan penggantian oli" /></label>
                  <div className="invoice-lines-heading">
                    <strong>Rincian jasa dan suku cadang</strong>
                    <button className="secondary-button" type="button" onClick={() => setInvoiceLines((current) => [...current, newInvoiceLine()])}>
                      <Plus size={16} /> Tambah baris
                    </button>
                  </div>
                  <div className="invoice-lines">
                    {invoiceLines.map((item, index) => (
                      <div className="invoice-line-row" key={index}>
                        <label>Jenis
                          <select
                            value={item.item_type}
                            onChange={(event) => setInvoiceLines((current) => current.map((line, lineIndex) =>
                              lineIndex === index ? { ...line, item_type: event.target.value as InvoiceLineDraft['item_type'] } : line,
                            ))}
                          >
                            <option value="service">Jasa servis</option>
                            <option value="part">Suku cadang</option>
                            <option value="labor">Tenaga kerja</option>
                            <option value="fee">Biaya lain</option>
                            <option value="tax">Pajak</option>
                            <option value="discount">Diskon</option>
                          </select>
                        </label>
                        <label>Uraian
                          <input
                            maxLength={250}
                            required
                            value={item.description}
                            onChange={(event) => setInvoiceLines((current) => current.map((line, lineIndex) =>
                              lineIndex === index ? { ...line, description: event.target.value } : line,
                            ))}
                            placeholder="Contoh: Ganti oli mesin"
                          />
                        </label>
                        <label>Jumlah
                          <input
                            type="number"
                            min="0.001"
                            step="0.001"
                            required
                            value={item.quantity}
                            onChange={(event) => setInvoiceLines((current) => current.map((line, lineIndex) =>
                              lineIndex === index ? { ...line, quantity: event.target.value } : line,
                            ))}
                          />
                        </label>
                        <label>Harga satuan (Rp)
                          <input
                            type="number"
                            min="0"
                            step="0.01"
                            required
                            value={item.unit_price}
                            onChange={(event) => setInvoiceLines((current) => current.map((line, lineIndex) =>
                              lineIndex === index ? { ...line, unit_price: event.target.value } : line,
                            ))}
                          />
                        </label>
                        <label>Kategori
                          <select
                            value={item.category}
                            onChange={(event) => setInvoiceLines((current) => current.map((line, lineIndex) =>
                              lineIndex === index ? { ...line, category: event.target.value } : line,
                            ))}
                          >
                            <option value="">Tanpa kategori</option>
                            {INCOME_CATEGORIES.map((category) => <option key={category} value={category}>{category}</option>)}
                          </select>
                        </label>
                        <label>Satuan
                          <input
                            maxLength={30}
                            value={item.unit}
                            onChange={(event) => setInvoiceLines((current) => current.map((line, lineIndex) =>
                              lineIndex === index ? { ...line, unit: event.target.value } : line,
                            ))}
                            placeholder="pcs"
                          />
                        </label>
                        <button
                          className="icon-button"
                          type="button"
                          aria-label={`Hapus rincian ${index + 1}`}
                          disabled={invoiceLines.length === 1}
                          onClick={() => setInvoiceLines((current) => current.filter((_, lineIndex) => lineIndex !== index))}
                        >
                          <Trash2 size={16} />
                        </button>
                      </div>
                    ))}
                  </div>
                  <div className="admin-invoice-amounts">
                    <div className="invoice-total-preview"><span>Total invoice</span><strong>{money(Math.max(0, draftTotal))}</strong></div>
                    {!editingInvoiceId && (
                      <>
                        <label>Sudah diterima (Rp)<input name="initialPayment" type="number" min="0" step="1" defaultValue="0" required /></label>
                        <label>Metode pembayaran awal
                          <select name="paymentMethod" defaultValue="cash">
                            {paymentMethods.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                          </select>
                        </label>
                        <label>Referensi pembayaran<input name="paymentReference" maxLength={160} placeholder="Opsional: nomor bukti transfer" /></label>
                      </>
                    )}
                    <label>Jatuh tempo<input name="dueDate" type="date" /></label>
                  </div>
                  <button className="primary-button" type="submit" disabled={invoiceBusy || (!editingInvoiceId && !adminBookings.some((booking) => booking.customer_id))}>
                    {invoiceBusy ? (editingInvoiceId ? 'Menyimpan draf...' : 'Menerbitkan invoice...') : editingInvoiceId ? 'Simpan perubahan draf' : 'Terbitkan invoice'} <ArrowRight size={17} />
                  </button>
                  {editingInvoiceId && (
                    <button
                      className="secondary-button"
                      type="button"
                      onClick={(event) => {
                        setEditingInvoiceId(null)
                        setInvoiceLines([newInvoiceLine()])
                        event.currentTarget.closest('form')?.reset()
                      }}
                    >
                      Batal edit
                    </button>
                  )}
                  {!adminBookings.some((booking) => booking.customer_id) && <p className="admin-empty">Belum ada booking yang terhubung ke akun pelanggan. Invoice bisa diterbitkan untuk booking akun yang sudah terdaftar.</p>}
                </form>
              )}
            </section>

            <section className="admin-table-card" data-page="admin-invoices">
              <div className="admin-table-heading"><h2>Invoice diterbitkan</h2><span>{adminInvoices.length} data</span></div>
              {adminInvoices.length === 0 ? <div className="admin-empty">Belum ada invoice.</div> : (
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead><tr><th>Invoice</th><th>Pelanggan</th><th>Total / Terbayar</th><th>Status</th><th>Jatuh tempo</th><th>Aksi</th></tr></thead>
                    <tbody>{adminInvoices.map((invoice) => {
                      const booking = adminBookings.find((item) => item.id === invoice.booking_id)
                      const paidAmount = paidForInvoice(invoice)
                      return <tr key={invoice.id}>
                        <td><strong>{invoice.invoice_number}</strong><small>{invoice.description}</small></td>
                        <td>{booking?.name ?? 'Pelanggan'}<small>{booking?.id ?? 'Booking tidak tersedia'}</small></td>
                        <td>{money(Number(invoice.amount))}<small>Terbayar {money(paidAmount)}</small></td>
                        <td><span className={`invoice-status ${invoice.payment_status === 'Dibayar' ? 'is-paid' : ''}`}>{invoice.payment_status}</span></td>
                        <td>{invoice.due_at ? new Date(invoice.due_at).toLocaleDateString(locale) : '—'}</td>
                        <td>
                          <button className="secondary-button" type="button" onClick={() => setPreviewInvoiceId(invoice.id)}><Printer size={15} /> Cetak / PDF</button>
                          <button className="secondary-button" type="button" onClick={() => setInstructionInvoiceId(instructionInvoiceId === invoice.id ? '' : invoice.id)}>Instruksi bayar</button>
                          {invoice.payment_status === 'Draft' && (
                            <button className="secondary-button" type="button" onClick={() => startEditInvoice(invoice)}>Edit draf</button>
                          )}
                          {invoice.payment_status !== 'Dibatalkan' && (
                            <button className="secondary-button" type="button" onClick={() => { void cancelInvoice(invoice) }}>Batalkan</button>
                          )}
                        </td>
                      </tr>
                    })}</tbody>
                  </table>
                </div>
              )}
              {instructionInvoiceId && (() => {
                const invoice = adminInvoices.find((item) => item.id === instructionInvoiceId)
                if (!invoice) return null
                return (
                  <PaymentInstructionEditor
                    key={invoice.id}
                    target={{ invoiceId: invoice.id }}
                    instruction={paymentInstructions.find((row) => row.invoice_id === invoice.id)}
                    language={language}
                    title={`Instruksi pembayaran · ${invoice.invoice_number}`}
                    defaultAmount={Math.max(0, Number(invoice.amount) - paidForInvoice(invoice))}
                    onSaved={reloadPaymentInstructions}
                    onPickerStart={startAdminFilePicker}
                    onPickerEnd={releaseAdminFilePicker}
                  />
                )
              })()}
            </section>

            {selectedPreview && (
              <section className="admin-table-card invoice-print-view" data-page="admin-invoices">
                <div className="admin-table-heading print-hide">
                  <h2>Pratinjau {selectedPreview.invoice_number}</h2>
                  <div className="invoice-preview-actions">
                    {selectedPreviewBooking?.phone && (
                      <a
                        className="secondary-button"
                        href={`https://wa.me/${selectedPreviewBooking.phone.replace(/\D/g, '').replace(/^0/, '62')}?text=${encodeURIComponent(`Invoice ${selectedPreview.invoice_number} NEW RAJAWALI MOTOR: total ${money(Number(selectedPreview.amount))}, status ${selectedPreview.payment_status}.`)}`}
                        target="_blank"
                        rel="noreferrer"
                      >
                        Bagikan WhatsApp
                      </a>
                    )}
                    <button className="primary-button" type="button" onClick={printInvoice}><Printer size={16} /> Cetak / Simpan PDF</button>
                    <button className="secondary-button" type="button" onClick={() => setPreviewInvoiceId(null)}>Tutup</button>
                  </div>
                </div>
                <div className="invoice-print-content">
                  <div className="invoice-print-brand">
                    <img className="invoice-print-logo" src="/logo/rajawali-logo.png" alt="NEW RAJAWALI MOTOR" />
                    <div>
                      <strong>NEW RAJAWALI MOTOR</strong>
                      <span>INVOICE SERVIS</span>
                      <small>Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia</small>
                      <small>WhatsApp {CUSTOMER_SERVICE_DISPLAY_NUMBER}</small>
                    </div>
                  </div>
                  <div className="invoice-print-meta">
                    <div><span>Nomor invoice</span><strong>{selectedPreview.invoice_number}</strong></div>
                    <div><span>Tanggal terbit</span><strong>{new Date(selectedPreview.created_at).toLocaleDateString(locale)}</strong></div>
                    <div><span>Jatuh tempo</span><strong>{selectedPreview.due_at ? new Date(selectedPreview.due_at).toLocaleDateString(locale) : '—'}</strong></div>
                    <div><span>Booking</span><strong>{selectedPreviewBooking ? bookingDisplayCode(selectedPreviewBooking) : (selectedPreview.booking_id ?? '—')}</strong></div>
                  </div>
                  <div className="invoice-print-customer">
                    <span>Ditagihkan kepada</span>
                    <strong>{selectedPreview.customer_name_snapshot || selectedPreviewBooking?.name || 'Pelanggan'}</strong>
                    <span>{selectedPreview.customer_phone_snapshot || selectedPreviewBooking?.phone || ''}</span>
                    {selectedPreview.customer_address_snapshot && <span>{selectedPreview.customer_address_snapshot}</span>}
                    <span>{selectedPreview.vehicle_brand_snapshot || selectedPreviewBooking?.brand || ''} {selectedPreview.vehicle_model_snapshot || selectedPreviewBooking?.model || ''} · {selectedPreview.vehicle_plate_snapshot || selectedPreviewBooking?.plate || ''}</span>
                  </div>
                  <p>{selectedPreview.description}</p>
                  <table className="invoice-print-table">
                    <thead><tr><th>Rincian</th><th>Kategori</th><th>Satuan</th><th>Jumlah</th><th>Harga satuan</th><th>Total</th></tr></thead>
                    <tbody>{selectedPreviewItems.map((item) => (
                      <tr key={item.id}>
                        <td>{item.description}<small>{item.item_type}</small></td>
                        <td>{item.category || '—'}</td>
                        <td>{item.unit || '—'}</td>
                        <td>{Number(item.quantity).toLocaleString(locale)}</td>
                        <td>{money(Number(item.unit_price))}</td>
                        <td>{money(Number(item.line_total))}</td>
                      </tr>
                    ))}</tbody>
                  </table>
                  <div className="invoice-print-summary">
                    <div><span>Subtotal</span><strong>{money(printSubtotal)}</strong></div>
                    <div><span>Diskon</span><strong>-{money(printDiscount)}</strong></div>
                    <div><span>Pajak</span><strong>{money(printTax)}</strong></div>
                    <div><span>Total tagihan</span><strong>{money(Number(selectedPreview.amount))}</strong></div>
                    <div><span>Uang muka</span><strong>{money(Number(selectedPreview.deposit_amount))}</strong></div>
                    <div><span>Sudah dibayar</span><strong>{money(paidForInvoice(selectedPreview))}</strong></div>
                    <div className="grand"><span>Sisa tagihan</span><strong>{money(Math.max(0, Number(selectedPreview.amount) - paidForInvoice(selectedPreview)))}</strong></div>
                    <div><span>Status</span><strong>{selectedPreview.payment_status}</strong></div>
                  </div>
                  <div className="invoice-print-payments">
                    <strong>Riwayat pembayaran</strong>
                    {selectedPreviewPayments.length === 0 ? <span>Belum ada pembayaran tercatat.</span> : selectedPreviewPayments.map((payment) => (
                      <span key={payment.id}>
                        {new Date(payment.paid_at || payment.created_at).toLocaleDateString(locale)} · {payment.transaction_number ? `${payment.transaction_number} · ` : ''}{money(Number(payment.amount))} · {paymentMethods.find(([value]) => value === payment.payment_method)?.[1] ?? payment.payment_method}
                        {payment.reference ? ` · ${payment.reference}` : ''}
                        {payment.notes ? ` · ${payment.notes}` : ''}
                      </span>
                    ))}
                  </div>
                  <div className="print-signature"><span>Pelanggan</span><span>Hormat kami</span></div>
                  <p className="invoice-print-footer">
                    Terima kasih telah mempercayakan perawatan kendaraan kepada NEW RAJAWALI MOTOR. Hubungi kami via WhatsApp {CUSTOMER_SERVICE_DISPLAY_NUMBER} untuk bantuan pembayaran.
                  </p>
                </div>
              </section>
            )}

            {canManageInvoices && (
              <section className="admin-table-card" data-page="admin-payments">
                <div className="admin-table-heading"><h2>Catat pembayaran</h2><span>Tunai, transfer, QRIS, dan lainnya</span></div>
                <form className="admin-invoice-form" onSubmit={(event) => { void recordPayment(event) }}>
                  <div className="admin-invoice-amounts">
                    <label>Invoice
                      <select name="invoiceId" required defaultValue="">
                        <option value="" disabled>Pilih invoice yang belum lunas</option>
                        {adminInvoices.filter((invoice) => Number(invoice.amount) > paidForInvoice(invoice)).map((invoice) => (
                          <option key={invoice.id} value={invoice.id}>{invoice.invoice_number} · sisa {money(Number(invoice.amount) - paidForInvoice(invoice))}</option>
                        ))}
                      </select>
                    </label>
                    <label>Nominal diterima (Rp)<input name="paymentAmount" type="number" min="1" step="1" required /></label>
                    <label>Metode
                      <select name="recordPaymentMethod" required defaultValue="cash">
                        {paymentMethods.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                      </select>
                    </label>
                    <label>Referensi<input name="paymentReference" maxLength={160} placeholder="Nomor transaksi / catatan" /></label>
                    <label>Catatan pembayaran<input name="paymentNotes" maxLength={500} placeholder="Opsional" /></label>
                    <FileUploadField
                      label="Bukti transaksi untuk pelanggan (opsional, maks. 5 MB; JPG/PNG/PDF)"
                      name="paymentReceipt"
                      keepValue
                      accept="image/jpeg,image/png,application/pdf"
                      disabled={paymentBusy}
                      onPickerStart={startAdminFilePicker}
                      onPickerEnd={releaseAdminFilePicker}
                      onFileSelect={() => releaseAdminFilePicker()}
                    />
                  </div>
                  <button className="primary-button" type="submit" disabled={paymentBusy || !adminInvoices.some((invoice) => Number(invoice.amount) > paidForInvoice(invoice))}>
                    {paymentBusy ? 'Menyimpan pembayaran...' : 'Simpan pembayaran'}
                  </button>
                </form>
              </section>
            )}

            <section className="admin-table-card" data-page="admin-payments">
              <div className="admin-table-heading"><h2>Riwayat pembayaran</h2><span>{visiblePayments.length} transaksi</span></div>
              {visiblePayments.length === 0 ? <div className="admin-empty">Belum ada transaksi pembayaran di buku kas.</div> : (
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead><tr><th>Waktu</th><th>Invoice</th><th>Metode</th><th>Referensi</th><th>Status</th><th>Nominal</th><th>Aksi</th></tr></thead>
                    <tbody>{visiblePayments.map((payment) => (
                      <tr key={payment.id}>
                        <td>{new Date(payment.created_at).toLocaleString(locale)}</td>
                        <td>{adminInvoices.find((invoice) => invoice.id === payment.invoice_id)?.invoice_number ?? 'Invoice'}</td>
                        <td>{paymentMethods.find(([value]) => value === payment.payment_method)?.[1] ?? payment.payment_method}</td>
                        <td>{payment.reference || '—'}</td>
                        <td>{payment.status}</td>
                        <td>{money(Number(payment.amount))}</td>
                        <td>
                          {payment.receipt_object_path && (
                            <PaymentFileActions
                              fileName={payment.receipt_object_path.split('/').pop() || 'payment-receipt'}
                              contentType={contentTypeFromFileName(payment.receipt_object_path)}
                              language={language}
                              resolveUrl={async () => {
                                const receiptPath = payment.receipt_object_path
                                if (!receiptPath) throw new Error('Bukti transaksi tidak tersedia.')
                                const { data, error } = await supabase.storage
                                  .from('payment-proofs')
                                  .createSignedUrl(receiptPath, 60)
                                if (error) throw error
                                return data.signedUrl
                              }}
                            />
                          )}
                          {canVoidPayments && payment.provider === null && payment.status === 'pending' ? (
                            <button
                              className="secondary-button"
                              type="button"
                              disabled={confirmingPaymentId === payment.id}
                              onClick={() => { void confirmPayment(payment) }}
                            >
                              {confirmingPaymentId === payment.id ? 'Memeriksa...' : 'Konfirmasi diterima'}
                            </button>
                          ) : canVoidPayments && payment.provider === null && payment.status === 'paid' ? (
                            <button
                              className="icon-button"
                              type="button"
                              aria-label={`Hapus transaksi ${payment.id}`}
                              title="Hapus dari riwayat"
                              disabled={voidingPaymentId === payment.id}
                              onClick={() => { void voidPayment(payment) }}
                            >
                              <Trash2 size={16} />
                            </button>
                          ) : !payment.receipt_object_path ? '—' : null}
                        </td>
                      </tr>
                    ))}</tbody>
                  </table>
                </div>
              )}
            </section>

            <section className="admin-table-card" data-page="admin-payments">
              <div className="admin-table-heading">
                <h2>Bukti pembayaran customer</h2>
                <span>{paymentProofs.filter((proof) => proof.status === 'pending').length} menunggu verifikasi</span>
              </div>
              {paymentProofs.length === 0 ? <div className="admin-empty">Belum ada bukti pembayaran yang dikirim.</div> : (
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead><tr><th>Tanggal transaksi</th><th>Invoice / customer</th><th>Metode</th><th>Status</th><th>Nominal</th><th>Catatan</th><th>Aksi</th></tr></thead>
                    <tbody>{paymentProofs.map((proof) => {
                      const invoice = adminInvoices.find((item) => item.id === proof.invoice_id)
                      const booking = adminBookings.find((item) => item.id === invoice?.booking_id)
                      return (
                        <tr key={proof.id}>
                          <td>{new Date(proof.transaction_at).toLocaleString(locale)}</td>
                          <td>{invoice?.invoice_number ?? 'Invoice'} · {booking?.name ?? `Pelanggan ${proof.customer_id.slice(0, 8)}`}</td>
                          <td>{paymentMethods.find(([value]) => value === proof.payment_method)?.[1] ?? proof.payment_method}</td>
                          <td>{proof.status === 'verified' ? 'Terverifikasi' : proof.status === 'rejected' ? 'Ditolak' : 'Menunggu verifikasi'}</td>
                          <td>{money(Number(proof.amount))}</td>
                          <td>{proof.reviewer_note || proof.customer_note || '—'}</td>
                          <td>
                            <div className="admin-action-buttons">
                              <PaymentFileActions
                                fileName={proof.object_path.split('/').pop() || 'payment-proof'}
                                contentType={contentTypeFromFileName(proof.object_path)}
                                language={language}
                                resolveUrl={async () => {
                                  const { data, error } = await supabase.storage
                                    .from('payment-proofs')
                                    .createSignedUrl(proof.object_path, 60)
                                  if (error) throw error
                                  return data.signedUrl
                                }}
                              />
                              {proof.status === 'pending' && (
                                <>
                                  <button
                                    className="secondary-button"
                                    type="button"
                                    disabled={proofReviewBusyId === proof.id}
                                    onClick={() => { void reviewPaymentProof(proof, 'verified') }}
                                  >
                                    {proofReviewBusyId === proof.id ? 'Memproses...' : 'Setujui'}
                                  </button>
                                  <button
                                    className="secondary-button"
                                    type="button"
                                    disabled={proofReviewBusyId === proof.id}
                                    onClick={() => { void reviewPaymentProof(proof, 'rejected') }}
                                  >
                                    Tolak
                                  </button>
                                </>
                              )}
                            </div>
                          </td>
                        </tr>
                      )
                    })}</tbody>
                  </table>
                </div>
              )}
            </section>

            {['super_admin', 'owner', 'manager', 'admin'].includes(staffRole) && (
              <section className="admin-table-card" data-page="admin-expenses">
                <div className="admin-table-heading"><h2>Pengeluaran operasional</h2><span>{visibleExpenses.length} catatan</span></div>
                <form className="admin-invoice-form" onSubmit={(event) => { void recordExpense(event) }}>
                  <div className="admin-invoice-amounts">
                    <label>Kategori
                      <select name="expenseCategory" required defaultValue="">
                        <option value="" disabled>Pilih kategori</option>
                        {EXPENSE_CATEGORIES.map((category) => <option key={category} value={category}>{category}</option>)}
                      </select>
                    </label>
                    <label>Uraian<input name="expenseDescription" maxLength={500} required placeholder="Catatan pengeluaran" /></label>
                    <label>Nominal (Rp)<input name="expenseAmount" type="number" min="1" step="1" required /></label>
                    <label>Metode
                      <select name="expensePaymentMethod" required defaultValue="cash">
                        {paymentMethods.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                      </select>
                    </label>
                    <label>Tanggal<input name="incurredAt" type="date" /></label>
                    <label>Referensi<input name="expenseReference" maxLength={160} placeholder="Opsional" /></label>
                    <label>Pemasok
                      <select name="expenseSupplier" defaultValue="">
                        <option value="">Tanpa pemasok</option>
                        {suppliers.map((supplier) => <option key={supplier.id} value={supplier.id}>{supplier.name}</option>)}
                      </select>
                    </label>
                    <label>Penerima<input name="expenseRecipient" maxLength={160} placeholder="Nama penerima / toko" /></label>
                    <label>Status pembayaran
                      <select name="expensePaymentStatus" defaultValue="paid">
                        <option value="paid">Sudah dibayar</option>
                        <option value="unpaid">Belum dibayar</option>
                      </select>
                    </label>
                    <label>Catatan<input name="expenseNotes" maxLength={500} placeholder="Opsional" /></label>
                    <FileUploadField
                      label="Bukti pengeluaran (opsional, maks. 5 MB; JPG/PNG/PDF)"
                      name="expenseAttachment"
                      keepValue
                      accept="image/jpeg,image/png,application/pdf"
                      disabled={expenseBusy}
                      onPickerStart={startAdminFilePicker}
                      onPickerEnd={releaseAdminFilePicker}
                      onFileSelect={() => releaseAdminFilePicker()}
                    />
                  </div>
                  <button className="primary-button" type="submit" disabled={expenseBusy}>
                    {expenseBusy ? 'Menyimpan pengeluaran...' : 'Catat pengeluaran'}
                  </button>
                </form>
                {visibleExpenses.length > 0 && (
                  <div className="admin-table-wrap">
                    <table className="admin-table">
                      <thead><tr><th>Tanggal</th><th>Kode</th><th>Kategori</th><th>Uraian</th><th>Penerima</th><th>Metode</th><th>Status</th><th>Nominal</th><th>Aksi</th></tr></thead>
                      <tbody>{visibleExpenses.map((expense) => (
                        <tr key={expense.id}>
                          <td>{new Date(expense.incurred_at).toLocaleDateString(locale)}</td>
                          <td>{expense.transaction_number || '—'}</td>
                          <td>{expense.category}</td>
                          <td>{expense.description}{expense.notes ? <small>{expense.notes}</small> : null}</td>
                          <td>{expense.recipient_name || suppliers.find((supplier) => supplier.id === expense.supplier_id)?.name || '—'}</td>
                          <td>{paymentMethods.find(([value]) => value === expense.payment_method)?.[1] ?? expense.payment_method}</td>
                          <td>{expense.status === 'voided' ? `Void: ${expense.void_reason || ''}` : expense.payment_status === 'unpaid' ? 'Belum dibayar' : <>Lunas<small>{formatReportDate(toJakartaDay(expenseCashAt(expense)), locale)}</small></>}</td>
                          <td>{money(Number(expense.amount))}</td>
                          <td>
                            {expense.status !== 'voided' && expense.payment_status === 'unpaid' && ['super_admin', 'owner', 'manager', 'admin'].includes(staffRole) && (
                              <>
                                <select aria-label="Metode pelunasan" value={settleMethods[expense.id] || expense.payment_method} onChange={(event) => setSettleMethods((current) => ({ ...current, [expense.id]: event.target.value }))}>
                                  {paymentMethods.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                                </select>
                                <button type="button" className="secondary-button" disabled={settlingExpenseId === expense.id} onClick={() => { void settleExpense(expense) }}>{settlingExpenseId === expense.id ? 'Memproses...' : 'Lunasi'}</button>
                              </>
                            )}
                            {expense.status !== 'voided' && ['super_admin', 'owner', 'manager', 'admin'].includes(staffRole) && (
                              <button type="button" className="secondary-button" onClick={() => { void voidExpense(expense) }}>Void</button>
                            )}
                          </td>
                        </tr>
                      ))}</tbody>
                    </table>
                  </div>
                )}
              </section>
            )}

            {isFinanceStaffRole(staffRole) && (
              <ManualTransactionsPanel
                staffRole={staffRole}
                language={language}
                locale={locale}
                paymentMethods={paymentMethods.map(([value, label]) => [value, label])}
                incomeCategories={INCOME_CATEGORIES}
                expenseCategories={EXPENSE_CATEGORIES}
                transactions={manualTransactions}
                items={manualTransactionItems}
                payments={manualTransactionPayments}
                audit={manualTransactionAudit}
                instructions={paymentInstructions}
                onRefresh={() => { setAdminRefreshToken((current) => current + 1) }}
                onInstructionsChanged={reloadPaymentInstructions}
                onPickerStart={startAdminFilePicker}
                onPickerEnd={releaseAdminFilePicker}
              />
            )}

            <section className="admin-stats finance-stats admin-overview-stats" data-page="admin-inventory">
              <article className="tone-blue">
                <span className="admin-stat-icon"><Boxes size={18} /></span>
                <span className="admin-stat-label">Barang aktif</span>
                <strong>{inventoryItems.filter((item) => item.is_active).length}</strong>
              </article>
              <article className="tone-red">
                <span className="admin-stat-icon"><Clock size={18} /></span>
                <span className="admin-stat-label">Stok minimum / habis</span>
                <strong>{lowStockCount}</strong>
              </article>
              <article className="tone-green">
                <span className="admin-stat-icon"><Banknote size={18} /></span>
                <span className="admin-stat-label">Nilai stok berdasarkan biaya</span>
                <strong>{money(inventoryCostValue)}</strong>
              </article>
              <article className="tone-purple">
                <span className="admin-stat-icon"><Users size={18} /></span>
                <span className="admin-stat-label">Pemasok aktif</span>
                <strong>{suppliers.length}</strong>
              </article>
            </section>

            <section className="admin-table-card" id="admin-inventory" data-page="admin-inventory">
              <div className="admin-table-heading"><h2>Inventaris dan pergerakan stok</h2><span>{inventoryItems.length} barang</span></div>
              {canManageInventory && (
                <>
                  <form className="admin-invoice-form inventory-form" onSubmit={(event) => { void createInventoryItem(event) }}>
                    <h3>Tambah barang</h3>
                    <div className="admin-invoice-amounts">
                      <label>SKU<input name="inventorySku" maxLength={80} required placeholder="OLI-10W40-01" /></label>
                      <label>Nama barang<input name="inventoryName" maxLength={180} required placeholder="Oli mesin 10W-40" /></label>
                      <label>Kategori<input name="inventoryCategory" maxLength={100} required placeholder="Pelumas" /></label>
                      <label>Satuan<input name="inventoryUnit" maxLength={32} required placeholder="botol" /></label>
                      <label>Batas minimum<input name="reorderPoint" type="number" min="0" step="0.001" defaultValue="0" required /></label>
                      <label>Harga pokok (Rp)<input name="costPrice" type="number" min="0" step="1" defaultValue="0" required /></label>
                      <label>Harga jual (Rp)<input name="salePrice" type="number" min="0" step="1" defaultValue="0" required /></label>
                      <label>Pemasok
                        <select name="inventorySupplier" defaultValue="">
                          <option value="">Belum ditentukan</option>
                          {suppliers.map((supplier) => <option key={supplier.id} value={supplier.id}>{supplier.name}</option>)}
                        </select>
                      </label>
                    </div>
                    <button className="primary-button" type="submit" disabled={inventoryBusy}>
                      {inventoryBusy ? 'Menyimpan barang...' : 'Tambah ke katalog'}
                    </button>
                  </form>

                  <form className="admin-invoice-form inventory-form" onSubmit={(event) => { void createSupplier(event) }}>
                    <h3>Tambah pemasok</h3>
                    <div className="admin-invoice-amounts">
                      <label>Nama pemasok<input name="supplierName" maxLength={160} required /></label>
                      <label>Nomor telepon<input name="supplierPhone" maxLength={40} placeholder="Opsional" /></label>
                    </div>
                    <button className="secondary-button" type="submit" disabled={inventoryBusy}>
                      {inventoryBusy ? 'Menyimpan pemasok...' : 'Simpan pemasok'}
                    </button>
                  </form>

                  {inventoryItems.length > 0 && (
                    <form className="admin-invoice-form inventory-form" onSubmit={(event) => { void recordInventoryMovement(event) }}>
                      <h3>Catat pergerakan stok</h3>
                      <div className="admin-invoice-amounts">
                        <label>Barang
                          <select name="inventoryItemId" required defaultValue="">
                            <option value="" disabled>Pilih barang aktif</option>
                            {inventoryItems.filter((item) => item.is_active).map((item) => (
                              <option key={item.id} value={item.id}>{item.sku} · {item.name} · stok {Number(item.stock_on_hand).toLocaleString(locale)} {item.unit}</option>
                            ))}
                          </select>
                        </label>
                        <label>Jenis
                          <select name="movementType" required defaultValue="receipt">
                            <option value="receipt">Stok masuk</option>
                            <option value="consumption">Pemakaian</option>
                            <option value="return">Retur masuk</option>
                            <option value="adjustment">Penyesuaian (boleh +/-)</option>
                          </select>
                        </label>
                        <label>Jumlah
                          <input name="movementQuantity" type="number" step="0.001" required placeholder="Masukkan nilai negatif untuk penyesuaian turun" />
                        </label>
                        <label>Alasan<input name="movementReason" maxLength={300} required placeholder="Pembelian, pemakaian, koreksi stok..." /></label>
                        <label>Referensi<input name="movementReference" maxLength={160} placeholder="Nomor nota / pekerjaan" /></label>
                      </div>
                      <button className="primary-button" type="submit" disabled={inventoryBusy}>
                        {inventoryBusy ? 'Menyimpan pergerakan...' : 'Catat stok'}
                      </button>
                    </form>
                  )}
                </>
              )}
              {inventoryItems.length === 0 ? (
                <div className="admin-empty">Belum ada barang inventaris.</div>
              ) : (
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead><tr><th>SKU / Barang</th><th>Kategori</th><th>Stok</th><th>Minimum</th><th>Biaya / jual</th><th>Pemasok</th><th>Kondisi</th></tr></thead>
                    <tbody>{inventoryItems.map((item) => {
                      const lowStock = item.is_active && Number(item.stock_on_hand) <= Number(item.reorder_point)
                      return <tr key={item.id}>
                        <td><strong>{item.sku}</strong><small>{item.name}</small></td>
                        <td>{item.category}</td>
                        <td>{Number(item.stock_on_hand).toLocaleString(locale)} {item.unit}</td>
                        <td>{Number(item.reorder_point).toLocaleString(locale)} {item.unit}</td>
                        <td>{money(Number(item.cost_price))}<small>Jual {money(Number(item.sale_price))}</small></td>
                        <td>{suppliers.find((supplier) => supplier.id === item.supplier_id)?.name ?? '—'}</td>
                        <td><span className={`invoice-status ${lowStock ? '' : 'is-paid'}`}>{!item.is_active ? 'Nonaktif' : lowStock ? 'Stok rendah' : 'Tersedia'}</span></td>
                      </tr>
                    })}</tbody>
                  </table>
                </div>
              )}
            </section>

            {canManageInventory && (
              <section className="admin-table-card" data-page="admin-inventory">
                <div className="admin-table-heading"><h2>Mutasi stok terakhir</h2><span>{inventoryMovements.length} data</span></div>
                {inventoryMovements.length === 0 ? <div className="admin-empty">Belum ada pergerakan stok.</div> : (
                  <div className="admin-table-wrap">
                    <table className="admin-table">
                      <thead><tr><th>Waktu</th><th>Barang</th><th>Jenis</th><th>Perubahan</th><th>Saldo setelah</th><th>Alasan / referensi</th></tr></thead>
                      <tbody>{inventoryMovements.map((movement) => {
                        const item = inventoryItems.find((inventoryItem) => inventoryItem.id === movement.inventory_item_id)
                        return <tr key={movement.id}>
                          <td>{new Date(movement.created_at).toLocaleString(locale)}</td>
                          <td>{item?.name ?? 'Barang'}</td>
                          <td>{movement.movement_type}</td>
                          <td>{Number(movement.quantity_delta) > 0 ? '+' : ''}{Number(movement.quantity_delta).toLocaleString(locale)} {item?.unit ?? ''}</td>
                          <td>{Number(movement.stock_after).toLocaleString(locale)} {item?.unit ?? ''}</td>
                          <td>{movement.reason}<small>{movement.reference || '—'}</small></td>
                        </tr>
                      })}</tbody>
                    </table>
                  </div>
                )}
              </section>
            )}

            <section className="admin-table-card" id="admin-bookings" data-page="admin-bookings">
              <div className="admin-table-heading"><h2>Permintaan booking</h2><span>{adminBookings.length} data</span></div>
              {adminBookings.length === 0 ? (
                <div className="admin-empty">Belum ada booking yang diterima.</div>
              ) : (
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead><tr><th>Nomor</th><th>Pelanggan</th><th>Kendaraan</th><th>Jadwal</th><th>Status</th></tr></thead>
                    <tbody>
                      {adminBookings.map((booking) => (
                        <tr key={booking.id}>
                          <td><strong>{bookingDisplayCode(booking)}</strong><small>{booking.phone}</small></td>
                          <td>{booking.name}<small>{booking.service}</small></td>
                          <td>{booking.brand} {booking.model}<small>{booking.plate}</small></td>
                          <td>{new Date(booking.date).toLocaleDateString(locale, { day: 'numeric', month: 'short' })}<small>{booking.time}</small></td>
                          <td>
                            <select
                              className="status-select"
                              aria-label={`Status booking ${bookingDisplayCode(booking)}`}
                              value={booking.status}
                              onChange={(event) => { void updateBookingStatus(booking.id, event.target.value) }}
                            >
                              {bookingStatuses.map((status) => <option key={status}>{status}</option>)}
                            </select>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          </>
        )}
      </main>
    </div>
  ), language)
}

export default AdminApp
