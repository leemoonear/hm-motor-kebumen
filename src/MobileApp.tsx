import { useCallback, useEffect, useRef, useState } from 'react'
import type { FormEvent, ReactNode } from 'react'
import { App as CapacitorApp } from '@capacitor/app'
import { Browser } from '@capacitor/browser'
import { Capacitor } from '@capacitor/core'
import type { Session } from '@supabase/supabase-js'
import { AnimatePresence, MotionConfig, motion } from 'framer-motion'
import PaymentFileActions from './PaymentFileActions'
import CustomerSupportChat from './CustomerSupportChat'
import HeroAdBanner from './HeroAdBanner'
import ServiceCardVisual from './ServiceCardVisual'
import CalendarDialog from './CalendarDialog'
import {
  contentTypeFromFileName,
  PAYMENT_FILE_MAX_BYTES,
  paymentFileExtension,
  paymentUploadContentType,
} from './lib/payment-files'
import {
  ArrowLeft,
  ArrowRight,
  CalendarDays,
  CarFront,
  Check,
  CheckCircle2,
  ChevronRight,
  CircleCheck,
  CircleGauge,
  History,
  Disc3,
  Droplets,
  Home,
  Info,
  LogOut,
  Mail,
  MapPin,
  MessageCircle,
  Moon,
  Paintbrush,
  Printer,
  Search,
  Settings,
  ShieldCheck,
  Snowflake,
  Sparkles,
  Sun,
  UserRound,
  WalletCards,
  Wrench,
  Zap,
} from 'lucide-react'
import { supabase } from './lib/supabase'
import { APP_RELEASE } from './lib/app-release'
import { calculatePaidForInvoice } from './lib/payment'
import { CUSTOMER_SERVICE_WHATSAPP, WORKSHOP_ADDRESS, WORKSHOP_MAPS_URL } from './lib/contact'
import { FileUploadField } from './ui/Field'
import { uploadToBucket } from './lib/upload'
import { bookingDisplayCode, createBookingId, withServerBookingCode } from './lib/booking'
import { replyToFaq } from './lib/faq'
import { emptyPaymentSettings, paymentMethodColumns, type PaymentMethodRow, type PaymentSettings } from './lib/payment-settings'
import { readThemePreference, saveThemePreference } from './lib/theme'
import { localizeUiNode, readLanguagePreference, saveLanguagePreference, translateUi } from './lib/language'
import { findService, services, type ServiceDefinition, type ServicePart } from './lib/services'
import { printDocument } from './lib/print-document'
import {
  manualPaymentMethodLabels,
  paymentInstructionColumns,
  paymentStatusLabel,
  type PaymentInstruction,
} from './lib/manual-transactions'

type Screen = 'home' | 'service' | 'booking' | 'history' | 'account' | 'chat'
type AccountMode = 'login' | 'signup'
type AccountTab = 'profil' | 'pembayaran' | 'pengaturan'
type Booking = {
  id: string
  booking_code?: string | null
  name: string
  phone: string
  vehicleType: string
  brand: string
  model: string
  plate: string
  year: string
  service: string
  complaint: string
  date: string
  time: string
  status: string
}
type BookingForm = Omit<Booking, 'id' | 'status' | 'service'> & { service: string[] }
type Invoice = {
  id: string
  invoice_number: string
  description: string
  amount: number
  deposit_amount: number
  payment_status: string
  due_at: string | null
  booking_id?: string | null
  payment_method?: string | null
  created_at?: string
}

type InvoiceItem = {
  id: string
  invoice_id: string
  description: string
  quantity: number
  unit_price: number
  line_total: number
}

type InvoicePayment = {
  id: string
  invoice_id: string
  amount: number
  payment_method: string
  status: string
  provider?: string | null
  receipt_object_path: string | null
  created_at: string
}
type PaymentProof = {
  id: string
  invoice_id: string
  object_path: string
  amount: number
  payment_method: string
  transaction_at: string
  status: string
  customer_note: string | null
  reviewer_note: string | null
  created_at: string
}
type BillingProposalItem = {
  item_type: string
  description: string
  quantity: number
  unit_price: number
}
type BillingProposalAttachment = {
  path: string
  file_name: string
  content_type: string
}
type BillingProposal = {
  id: string
  booking_id: string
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
type ChatTurn = { role: 'user' | 'assistant'; content: string; at?: number }

type CustomerTransactionEntry = {
  key: string
  invoice?: Invoice
  proposal?: BillingProposal
  createdAt: string
}

const chatTimestamp = () => new Date().getTime()

const nativeOAuthRedirect = 'com.rajawalimotor.app://auth'
const customerScreenStorageKey = 'rajawalimotor-customer-screen'
const paymentProofDatabase = 'rajawali-motor-payment-drafts'
const paymentProofStore = 'files'

function isCustomerScreen(value: unknown): value is Screen {
  return value === 'home' || value === 'service' || value === 'booking' || value === 'history' || value === 'account' || value === 'chat'
}

function getInitialServiceDetail(): string {
  const historyService: unknown = window.history.state?.rajawaliService
  if (typeof historyService === 'string' && findService(historyService)) return historyService
  const stored = readStoredCustomerScreen('session')
  if (stored === 'service') {
    try {
      const id = window.sessionStorage.getItem('rajawalimotor-customer-service')
      if (findService(id)) return id as string
    } catch {
      /* ignore */
    }
  }
  return ''
}

function readStoredCustomerScreen(storageType: 'session' | 'local'): Screen | null {
  try {
    const storage = storageType === 'session' ? window.sessionStorage : window.localStorage
    const value = storage.getItem(customerScreenStorageKey)
    return isCustomerScreen(value) ? value : null
  } catch (error) {
    console.error(`Customer screen state could not be restored from ${storageType} storage.`, error)
    return null
  }
}

function persistCustomerScreen(screen: Screen): void {
  for (const storageType of ['session', 'local'] as const) {
    try {
      const storage = storageType === 'session' ? window.sessionStorage : window.localStorage
      storage.setItem(customerScreenStorageKey, screen)
    } catch (error) {
      console.error(`Customer screen state could not be saved to ${storageType} storage.`, error)
    }
  }
}

function getInitialCustomerScreen(): Screen {
  const historyScreen: unknown = window.history.state?.rajawaliScreen
  if (isCustomerScreen(historyScreen)) {
    if (historyScreen === 'service') return getInitialServiceDetail() ? 'service' : 'home'
    return historyScreen
  }

  const hashScreen = window.location.hash.slice(1)
  if (isCustomerScreen(hashScreen) && hashScreen !== 'service') return hashScreen

  const storedScreen = readStoredCustomerScreen('session') ?? readStoredCustomerScreen('local')
  if (storedScreen) {
    if (storedScreen === 'service') return getInitialServiceDetail() ? 'service' : 'home'
    return storedScreen
  }

  return 'home'
}

function openPaymentProofDatabase(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(paymentProofDatabase, 1)
    request.onupgradeneeded = () => {
      if (!request.result.objectStoreNames.contains(paymentProofStore)) {
        request.result.createObjectStore(paymentProofStore)
      }
    }
    request.onsuccess = () => resolve(request.result)
    request.onerror = () => reject(request.error ?? new Error('Penyimpanan draft bukti tidak tersedia.'))
  })
}

async function savePaymentProofDraft(key: string, file: File): Promise<void> {
  const database = await openPaymentProofDatabase()
  await new Promise<void>((resolve, reject) => {
    const transaction = database.transaction(paymentProofStore, 'readwrite')
    transaction.objectStore(paymentProofStore).put(file, key)
    transaction.oncomplete = () => resolve()
    transaction.onerror = () => reject(transaction.error ?? new Error('Draft bukti gagal disimpan.'))
    transaction.onabort = () => reject(transaction.error ?? new Error('Penyimpanan draft bukti dibatalkan.'))
  }).finally(() => database.close())
}

async function loadPaymentProofDraft(key: string): Promise<File | null> {
  const database = await openPaymentProofDatabase()
  return await new Promise<File | null>((resolve, reject) => {
    const transaction = database.transaction(paymentProofStore, 'readonly')
    const request = transaction.objectStore(paymentProofStore).get(key)
    request.onsuccess = () => resolve(request.result instanceof File ? request.result : null)
    request.onerror = () => reject(request.error ?? new Error('Draft bukti tidak dapat dibaca.'))
    transaction.oncomplete = () => database.close()
    transaction.onerror = () => {
      database.close()
      reject(transaction.error ?? new Error('Draft bukti tidak dapat dibaca.'))
    }
  })
}

async function removePaymentProofDraft(key: string): Promise<void> {
  const database = await openPaymentProofDatabase()
  await new Promise<void>((resolve, reject) => {
    const transaction = database.transaction(paymentProofStore, 'readwrite')
    transaction.objectStore(paymentProofStore).delete(key)
    transaction.oncomplete = () => resolve()
    transaction.onerror = () => reject(transaction.error ?? new Error('Draft bukti gagal dihapus.'))
    transaction.onabort = () => reject(transaction.error ?? new Error('Penghapusan draft bukti dibatalkan.'))
  }).finally(() => database.close())
}

type ServicePartKind = ServicePart

const serviceIconById: Record<string, typeof Wrench> = {
  'servis-mesin': Wrench,
  'ganti-oli': Droplets,
  'rem-transmisi': Disc3,
  'tune-up': Sparkles,
  kelistrikan: Zap,
  'kaki-kaki': CircleGauge,
  'ac-service': Snowflake,
  'car-modification': CarFront,
  'body-repainting': Paintbrush,
}

const vehicleTypes = ['Mobil', 'Mobil Niaga', 'Truk', 'Bus', 'Armada Perusahaan']
const bookingSlots = ['08:00', '09:30', '11:00', '13:00', '14:30', '16:00']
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
const customerPaymentMethodLabels: Record<string, string> = {
  bank_transfer: 'Transfer bank',
  qris: 'QRIS',
  midtrans: 'Pembayaran online Midtrans',
}
const localDate = (date: Date) => {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Jakarta',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(date)
  const part = (type: Intl.DateTimeFormatPartTypes) =>
    parts.find((item) => item.type === type)?.value ?? ''
  return `${part('year')}-${part('month')}-${part('day')}`
}
const today = localDate(new Date())
const calendarWeekdays = ['Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab', 'Min']
const blankBooking: BookingForm = {
  name: '',
  phone: '',
  vehicleType: '',
  brand: '',
  model: '',
  plate: '',
  year: '',
  service: [],
  complaint: '',
  date: today,
  time: '',
}

function MobileApp() {
  const [screen, setScreen] = useState<Screen>(getInitialCustomerScreen)
  const [topbarHidden, setTopbarHidden] = useState(false)
  const mobileScreenRef = useRef<HTMLElement | null>(null)
  const topbarLastPos = useRef(0)
  const topbarRaf = useRef<number | null>(null)
  const [serviceDetailId, setServiceDetailId] = useState<string>(getInitialServiceDetail)
  const [customerRefreshToken, setCustomerRefreshToken] = useState(0)
  const ptrIndicatorRef = useRef<HTMLDivElement | null>(null)
  const ptrStartYRef = useRef<number | null>(null)
  const ptrAtTopRef = useRef(false)
  const ptrDistanceRef = useRef(0)
  const ptrTimerRef = useRef<number | null>(null)
  const filePickerActive = useRef(false)
  const filePickerReleaseTimer = useRef<number | null>(null)

  const startFilePicker = useCallback(() => {
    if (filePickerReleaseTimer.current !== null) {
      window.clearTimeout(filePickerReleaseTimer.current)
      filePickerReleaseTimer.current = null
    }
    filePickerActive.current = true
  }, [])

  const releaseFilePickerGuard = useCallback(() => {
    if (filePickerReleaseTimer.current !== null) window.clearTimeout(filePickerReleaseTimer.current)
    filePickerReleaseTimer.current = window.setTimeout(() => {
      filePickerActive.current = false
      filePickerReleaseTimer.current = null
    }, 2500)
  }, [])

  const cancelFilePickerGuard = useCallback(() => {
    if (filePickerReleaseTimer.current !== null) {
      window.clearTimeout(filePickerReleaseTimer.current)
      filePickerReleaseTimer.current = null
    }
    filePickerActive.current = false
  }, [])
  const [theme, setTheme] = useState(() => readThemePreference('rajawalimotor-customer-theme'))
  const [language, setLanguage] = useState(() => readLanguagePreference('rajawalimotor-customer-language'))
  const t = (text: string) => translateUi(text, language)
  const locale = language === 'en' ? 'en-US' : 'id-ID'
  const [session, setSession] = useState<Session | null>(null)
  const [profileName, setProfileName] = useState('')
  const [profilePhone, setProfilePhone] = useState('')
  const [profileAvatarPath, setProfileAvatarPath] = useState('')
  const [profileAvatarUrl, setProfileAvatarUrl] = useState('')
  const [pendingProfileAvatar, setPendingProfileAvatar] = useState<File | null>(null)
  const [pendingProfileAvatarUrl, setPendingProfileAvatarUrl] = useState('')
  const [profileBusy, setProfileBusy] = useState(false)
  const [profileNotice, setProfileNotice] = useState('')
  const [authLoading, setAuthLoading] = useState(true)
  const [accountMode, setAccountMode] = useState<AccountMode>('login')
  const [accountEmail, setAccountEmail] = useState('')
  const [accountPassword, setAccountPassword] = useState('')
  const [accountBusy, setAccountBusy] = useState(false)
  const [accountError, setAccountError] = useState('')
  const [accountNotice, setAccountNotice] = useState('')
  const [accountDeleteBusy, setAccountDeleteBusy] = useState(false)
  const [confirmingAccountDelete, setConfirmingAccountDelete] = useState(false)
  const [bookings, setBookings] = useState<Booking[]>([])
  const [invoices, setInvoices] = useState<Invoice[]>([])
  const [invoiceItems, setInvoiceItems] = useState<InvoiceItem[]>([])
  const [invoicePayments, setInvoicePayments] = useState<InvoicePayment[]>([])
  const [paymentProofs, setPaymentProofs] = useState<PaymentProof[]>([])
  const [paymentSettings, setPaymentSettings] = useState<PaymentSettings>(emptyPaymentSettings)
  const [paymentSettingsError, setPaymentSettingsError] = useState('')
  const [paymentMethodsRows, setPaymentMethodsRows] = useState<PaymentMethodRow[]>([])
  const [paymentInstructions, setPaymentInstructions] = useState<PaymentInstruction[]>([])
  const [accountTab, setAccountTab] = useState<AccountTab>('profil')
  const [expandedTransactionKey, setExpandedTransactionKey] = useState('')
  const [paymentBusyInvoiceId, setPaymentBusyInvoiceId] = useState('')
  const [paymentActionNotice, setPaymentActionNotice] = useState('')
  const [billingProposals, setBillingProposals] = useState<BillingProposal[]>([])
  const [proposalBusyId, setProposalBusyId] = useState('')
  const [proposalNotice, setProposalNotice] = useState('')
  const [proposalError, setProposalError] = useState('')
  const [chatMessages, setChatMessages] = useState<ChatTurn[]>([])
  const [chatInput, setChatInput] = useState('')
  const [chatMode, setChatMode] = useState<'assistant' | 'admin'>('assistant')
  const chatThreadRef = useRef<HTMLDivElement | null>(null)
  const [booking, setBooking] = useState<BookingForm>({ ...blankBooking, service: [] })
  const [bookingDatePickerOpen, setBookingDatePickerOpen] = useState(false)
  const [bookingStep, setBookingStep] = useState(0)
  const [bookingBusy, setBookingBusy] = useState(false)
  const [bookingError, setBookingError] = useState('')
  const [submitted, setSubmitted] = useState<Booking | null>(null)
  const [statusCode, setStatusCode] = useState('')
  const [statusPhone, setStatusPhone] = useState('')
  const [statusPlate, setStatusPlate] = useState('')
  const [statusResult, setStatusResult] = useState<Booking | null>(null)
  const [statusBusy, setStatusBusy] = useState(false)
  const [statusError, setStatusError] = useState('')
  const [historyQuery, setHistoryQuery] = useState('')
  const [historyFilter, setHistoryFilter] = useState<'ALL' | 'ACTIVE' | 'COMPLETED' | 'CANCELLED'>('ALL')
  const maxBookingDate = (() => {
    const d = new Date(`${today}T00:00:00Z`)
    d.setUTCDate(d.getUTCDate() + 13)
    return d.toISOString().slice(0, 10)
  })()
  const bookingDateLabel = new Date(`${booking.date}T00:00:00Z`).toLocaleDateString(locale, {
    timeZone: 'UTC',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  })
  const nowJakartaTime = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Jakarta',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(new Date())
  const isSlotPast = (slot: string) => booking.date === today && slot <= nowJakartaTime
  const filteredBookings = bookings
    .filter((item) => {
      if (historyFilter === 'ACTIVE') return item.status !== 'Selesai' && item.status !== 'Dibatalkan'
      if (historyFilter === 'COMPLETED') return item.status === 'Selesai'
      if (historyFilter === 'CANCELLED') return item.status === 'Dibatalkan'
      return true
    })
    .filter((item) => {
      const query = historyQuery.trim().toLowerCase()
      if (!query) return true
      return [item.id, bookingDisplayCode(item), item.name, item.phone, item.plate, item.brand, item.model, item.service, item.status, item.date]
        .some((value) => value.toLowerCase().includes(query))
    })

  // Hide the floating topbar on scroll down (beyond 120px), show on scroll
  // up or near the top. Listens to the window scroll (narrow layout, where
  // the page scrolls) and to the .mobile-screen scroll (wide rail layout,
  // where that element scrolls internally) via the onScroll prop below.
  const handleTopbarScroll = useCallback((pos: number) => {
    if (topbarRaf.current !== null) return
    topbarRaf.current = window.requestAnimationFrame(() => {
      topbarRaf.current = null
      const delta = pos - topbarLastPos.current
      topbarLastPos.current = pos
      if (pos < 120) setTopbarHidden(false)
      else if (delta > 5) setTopbarHidden(true)
      else if (delta < -5) setTopbarHidden(false)
    })
  }, [])

  useEffect(() => {
    const onWindowScroll = () => handleTopbarScroll(Math.max(window.scrollY, mobileScreenRef.current?.scrollTop ?? 0))
    window.addEventListener('scroll', onWindowScroll, { passive: true })
    return () => {
      window.removeEventListener('scroll', onWindowScroll)
      if (topbarRaf.current !== null) window.cancelAnimationFrame(topbarRaf.current)
      topbarRaf.current = null
    }
  }, [handleTopbarScroll])

  // Pull-to-refresh on the .mobile-screen container (touches bubble to it in
  // both layouts). On narrow layouts the window scrolls rather than the
  // screen element, so effective scroll = max(screen, window). Only engages
  // when the touch starts at scrollTop 0 on both, so normal scrolling and
  // nested scrollers/form controls are never hijacked. The indicator is
  // driven via a ref (no re-render per touchmove).
  useEffect(() => {
    const el = mobileScreenRef.current
    if (!el) return
    const effectiveScrollTop = () => Math.max(el.scrollTop || 0, window.scrollY || document.documentElement.scrollTop || 0)
    const updateIndicator = (distance: number, active: boolean) => {
      const indicator = ptrIndicatorRef.current
      if (!indicator) return
      const opacity = active ? 1 : Math.min(1, Math.max(0, distance / 48))
      indicator.style.opacity = String(opacity)
      indicator.style.transform = `translate(-50%, ${active ? 0 : -10 + Math.min(18, distance * 0.35)}px)`
      indicator.classList.toggle('ptr-active', active || distance > 64)
    }
    const finishPull = (shouldTrigger: boolean) => {
      const distance = ptrDistanceRef.current
      ptrStartYRef.current = null
      ptrAtTopRef.current = false
      ptrDistanceRef.current = 0
      if (shouldTrigger && distance > 64) {
        setCustomerRefreshToken((current) => current + 1)
        updateIndicator(distance, true)
        if (ptrTimerRef.current !== null) window.clearTimeout(ptrTimerRef.current)
        ptrTimerRef.current = window.setTimeout(() => {
          ptrTimerRef.current = null
          updateIndicator(0, false)
        }, 800)
      } else {
        updateIndicator(0, false)
      }
    }
    const onTouchStart = (event: TouchEvent) => {
      const target = event.target as HTMLElement | null
      if (target?.closest('input, textarea, select, .mobile-chat-thread')) {
        ptrAtTopRef.current = false
        ptrStartYRef.current = null
        return
      }
      ptrAtTopRef.current = effectiveScrollTop() <= 0
      ptrStartYRef.current = ptrAtTopRef.current ? (event.touches[0]?.clientY ?? null) : null
      ptrDistanceRef.current = 0
    }
    const onTouchMove = (event: TouchEvent) => {
      if (!ptrAtTopRef.current || ptrStartYRef.current === null) return
      const dy = (event.touches[0]?.clientY ?? ptrStartYRef.current) - ptrStartYRef.current
      if (dy <= 0) {
        ptrDistanceRef.current = 0
        updateIndicator(0, false)
        return
      }
      const capped = Math.min(dy, 90)
      ptrDistanceRef.current = capped
      updateIndicator(capped, false)
      // Non-passive move listener: only swallow the gesture once clearly
      // pulling beyond a small threshold while still at the very top.
      if (dy > 8 && effectiveScrollTop() <= 0) event.preventDefault()
    }
    const onTouchEnd = () => finishPull(true)
    const onTouchCancel = () => finishPull(false)
    el.addEventListener('touchstart', onTouchStart, { passive: true })
    el.addEventListener('touchmove', onTouchMove, { passive: false })
    el.addEventListener('touchend', onTouchEnd, { passive: true })
    el.addEventListener('touchcancel', onTouchCancel, { passive: true })
    return () => {
      el.removeEventListener('touchstart', onTouchStart)
      el.removeEventListener('touchmove', onTouchMove)
      el.removeEventListener('touchend', onTouchEnd)
      el.removeEventListener('touchcancel', onTouchCancel)
    }
  }, [screen])

  // Restore the home scroll position saved when leaving home (see
  // changeScreen / openServiceDetail). AnimatePresence mode="wait" mounts
  // the home screen only after the exit finishes, so poll via rAF until
  // .mobile-home is in the (ref'd) screen element.
  useEffect(() => {
    if (screen !== 'home') return
    let saved: string | null = null
    try { saved = window.sessionStorage.getItem('rajawali-home-scroll') } catch { return }
    if (saved === null) return
    const target = Math.max(0, Number(saved) || 0)
    let frames = 0
    let raf = 0
    const restore = () => {
      const el = mobileScreenRef.current
      if (el?.querySelector('.mobile-home')) {
        el.scrollTop = target
        // Narrow layout scrolls the window; wide layout scrolls the element.
        if (el.scrollTop < target) window.scrollTo(0, target)
        try { window.sessionStorage.removeItem('rajawali-home-scroll') } catch { /* ignore */ }
        return
      }
      if (frames++ < 60) {
        raf = window.requestAnimationFrame(restore)
      } else {
        try { window.sessionStorage.removeItem('rajawali-home-scroll') } catch { /* ignore */ }
      }
    }
    raf = window.requestAnimationFrame(restore)
    return () => window.cancelAnimationFrame(raf)
  }, [screen])

  useEffect(() => {
    saveThemePreference('rajawalimotor-customer-theme', theme)
  }, [theme])

  useEffect(() => {
    saveLanguagePreference('rajawalimotor-customer-language', language)
    document.documentElement.lang = language
  }, [language])

  useEffect(() => {
    if (!pendingProfileAvatarUrl) return
    return () => URL.revokeObjectURL(pendingProfileAvatarUrl)
  }, [pendingProfileAvatarUrl])

  useEffect(() => {
    let active = true
    void (async () => {
      try {
        const { data, error } = await supabase
          .from('payment_settings')
          .select('id, bank_name, bank_account_number, bank_account_name, qris_image_url, instructions, enabled_methods, customer_service_whatsapp, updated_at')
          .eq('id', true)
          .maybeSingle()
        if (!active) return
        if (error) setPaymentSettingsError('Informasi pembayaran belum dapat dimuat.')
        else if (data) setPaymentSettings(data)
      } catch {
        if (active) setPaymentSettingsError('Informasi pembayaran belum dapat dimuat.')
      }
      try {
        const { data: methodsData, error: methodsError } = await supabase
          .from('payment_methods')
          .select(paymentMethodColumns)
          .eq('is_active', true)
          .order('sort_order', { ascending: true })
        if (active && !methodsError && methodsData) setPaymentMethodsRows(methodsData as PaymentMethodRow[])
      } catch { /* payment_methods may not be deployed yet; singleton fallback applies */ }
    })()
    return () => { active = false }
  }, [])

  useEffect(() => {
    let active = true
    const { data: { subscription } } = supabase.auth.onAuthStateChange((_event, nextSession) => {
      if (!active) return
      setSession(nextSession)
      setAuthLoading(false)
      if (!nextSession) {
        setBookings([])
        setBillingProposals([])
        setProposalNotice('')
        setProposalError('')
        setChatMessages([])
        setProfileName('')
        setProfilePhone('')
        setProfileAvatarPath('')
        setProfileAvatarUrl('')
        setPendingProfileAvatar(null)
        setPendingProfileAvatarUrl('')
      }
    })
    void supabase.auth.getSession().then(({ data, error }) => {
      if (!active) return
      if (error) setAccountError(error.message)
      setSession(data.session)
      setAuthLoading(false)
    }).catch((error: unknown) => {
      if (!active) return
      setAccountError(error instanceof Error ? error.message : 'Sesi akun tidak dapat dimuat.')
      setAuthLoading(false)
    })
    return () => {
      active = false
      subscription.unsubscribe()
    }
  }, [])

  useEffect(() => {
    if (!Capacitor.isNativePlatform()) return
    let active = true
    const handledCallbacks = new Set<string>()
    const finishOAuth = async (url: string) => {
      if (handledCallbacks.has(url)) return
      handledCallbacks.add(url)

      try {
        const callback = new URL(url)
        const providerError = callback.searchParams.get('error_description')
          ?? callback.searchParams.get('error')
        if (providerError) throw new Error(providerError)

        const code = callback.searchParams.get('code')
        if (!code) throw new Error('Google tidak mengembalikan kode login yang diperlukan.')

        const { error } = await supabase.auth.exchangeCodeForSession(code)
        if (error) throw error
      } catch (error) {
        setAccountError(error instanceof Error ? error.message : 'Login Google tidak berhasil.')
      } finally {
        try {
          await Browser.close()
        } catch (error) {
          console.error('Browser Google tidak dapat ditutup setelah callback.', error)
        }
      }
    }

    const listener = CapacitorApp.addListener('appUrlOpen', ({ url }) => {
      if (url.startsWith(nativeOAuthRedirect)) void finishOAuth(url)
    })
    void CapacitorApp.getLaunchUrl().then((launch) => {
      if (active && launch?.url?.startsWith(nativeOAuthRedirect)) void finishOAuth(launch.url)
    }).catch((error: unknown) => {
      if (active) setAccountError(error instanceof Error ? error.message : 'Callback login Google tidak dapat dibuka.')
    })
    return () => {
      active = false
      void listener.then((handle) => handle.remove())
    }
  }, [])

  useEffect(() => {
    const customerId = session?.user.id
    if (!customerId) return
    let active = true
    const refresh = async () => {
      const [bookingResult, invoiceResult, itemResult, paymentResult, proofResult, proposalResult, profileResult, instructionResult] = await Promise.all([
        // booking_code exists only after the master-fix migration; fall
        // back to the pre-migration column list so older databases still work.
        (async () => {
          const cols = 'id, name, phone, vehicle_type, brand, model, plate, year, service, complaint, date, time, status'
          const withCode = await supabase.from('bookings').select(`${cols}, booking_code`).order('created_at', { ascending: false })
          if (!withCode.error) return withCode
          return supabase.from('bookings').select(cols).order('created_at', { ascending: false })
        })(),
        supabase
          .from('invoices')
          .select('id, invoice_number, description, amount, deposit_amount, payment_status, due_at, booking_id, payment_method, created_at, snap_redirect_url')
          .order('created_at', { ascending: false }),
        supabase
          .from('invoice_items')
          .select('id, invoice_id, description, quantity, unit_price, line_total')
          .order('created_at'),
        supabase
          .from('invoice_payments')
          .select('id, invoice_id, amount, payment_method, status, provider, receipt_object_path, created_at')
          .order('created_at', { ascending: false }),
        supabase
          .from('payment_proofs')
          .select('id, invoice_id, object_path, amount, payment_method, transaction_at, status, customer_note, reviewer_note, created_at')
          .order('created_at', { ascending: false }),
        supabase
          .from('billing_proposals')
          .select('id, booking_id, description, items, amount, due_at, payment_method, payment_instructions, qris_image_url, status, customer_payment_status, payment_status, payment_amount, proof_object_path, attachments, admin_payment_status, transaction_at, customer_note, reviewer_note, invoice_id, created_at')
          .order('created_at', { ascending: false }),
        supabase
          .from('customer_profiles')
          .select('full_name, phone, avatar_path')
          .maybeSingle(),
        supabase
          .from('payment_instructions')
          .select(paymentInstructionColumns)
          .eq('is_active', true)
          .order('updated_at', { ascending: false }),
      ])
      if (!active) return
      if (bookingResult.error) setAccountError(bookingResult.error.message)
      else setBookings((bookingResult.data || []).map((item) => ({
        id: item.id,
        booking_code: (item as unknown as { booking_code?: string | null }).booking_code ?? null,
        name: item.name,
        phone: item.phone,
        vehicleType: item.vehicle_type,
        brand: item.brand,
        model: item.model,
        plate: item.plate,
        year: item.year || '',
        service: item.service,
        complaint: item.complaint,
        date: item.date,
        time: String(item.time).slice(0, 5),
        status: item.status,
      })))
      if (invoiceResult.error) setAccountError(invoiceResult.error.message)
      else setInvoices(invoiceResult.data || [])
      if (itemResult.error) setAccountError(itemResult.error.message)
      else setInvoiceItems(itemResult.data || [])
      if (paymentResult.error) setAccountError(paymentResult.error.message)
      else setInvoicePayments(paymentResult.data || [])
      if (proofResult.error) setAccountError(proofResult.error.message)
      else setPaymentProofs(proofResult.data || [])
      if (proposalResult.error) setProposalError(proposalResult.error.message)
      else setBillingProposals((proposalResult.data as BillingProposal[] | null) || [])
      // Tabel instruksi pembayaran mungkin belum diterapkan pada database lama;
      // abaikan error supaya aplikasi tetap berjalan (kartu menampilkan pesan tunggu).
      if (!instructionResult.error) {
        setPaymentInstructions((instructionResult.data as PaymentInstruction[] | null) || [])
      }
      if (profileResult.error) setAccountError(profileResult.error.message)
      else {
        setProfileName(profileResult.data?.full_name || '')
        setProfilePhone(profileResult.data?.phone || '')
        const path = profileResult.data?.avatar_path || ''
        setProfileAvatarPath(path)
        if (path) {
          const { data: avatar, error: avatarError } = await supabase.storage
            .from('profile-avatars')
            .createSignedUrl(path, 3600)
          if (!active) return
          if (avatarError) setAccountError(avatarError.message)
          else setProfileAvatarUrl(avatar.signedUrl)
        } else {
          setProfileAvatarUrl('')
        }
      }
    }
    void refresh()
    const channel = supabase
      .channel(`mobile-customer-bookings-${customerId}`)
      .on('postgres_changes', {
        event: '*',
        schema: 'public',
        table: 'bookings',
        filter: `customer_id=eq.${customerId}`,
      }, () => { void refresh() })
      .on('postgres_changes', {
        event: '*',
        schema: 'public',
        table: 'invoices',
        filter: `customer_id=eq.${customerId}`,
      }, () => { void refresh() })
      .on('postgres_changes', {
        event: '*',
        schema: 'public',
        table: 'invoice_payments',
      }, () => { void refresh() })
      .on('postgres_changes', {
        event: '*',
        schema: 'public',
        table: 'payment_proofs',
        filter: `customer_id=eq.${customerId}`,
      }, () => { void refresh() })
      // billing_proposals is not in the supabase_realtime publication, so a
      // postgres_changes binding would never fire; the 15s poll below is the
      // refresh mechanism for proposals.
      .subscribe()
    const proposalPoll = window.setInterval(() => {
      if (document.visibilityState !== 'visible') return
      void supabase
        .from('billing_proposals')
        .select('id, booking_id, description, items, amount, due_at, payment_method, payment_instructions, qris_image_url, status, customer_payment_status, payment_status, payment_amount, proof_object_path, attachments, admin_payment_status, transaction_at, customer_note, reviewer_note, invoice_id, created_at')
        .order('created_at', { ascending: false })
        .then(({ data, error }) => {
          if (!active) return
          if (error) setProposalError(error.message)
          else setBillingProposals((data as BillingProposal[] | null) || [])
        })
      // Instruksi pembayaran bisa diperbarui admin kapan saja; poll singkat
      // ini memastikan customer melihat instruksi terbaru tanpa reload.
      void supabase
        .from('payment_instructions')
        .select(paymentInstructionColumns)
        .eq('is_active', true)
        .order('updated_at', { ascending: false })
        .then(({ data, error }) => {
          if (!active || error) return
          setPaymentInstructions((data as PaymentInstruction[] | null) || [])
        })
    }, 15000)
    const handleVisibility = () => {
      if (document.visibilityState === 'visible') void refresh()
    }
    window.addEventListener('focus', handleVisibility)
    document.addEventListener('visibilitychange', handleVisibility)
    return () => {
      active = false
      window.clearInterval(proposalPoll)
      window.removeEventListener('focus', handleVisibility)
      document.removeEventListener('visibilitychange', handleVisibility)
      void supabase.removeChannel(channel)
    }
  }, [session?.user.id, customerRefreshToken])

  const signInWithGoogle = async () => {
    setAccountBusy(true)
    setAccountError('')
    try {
      const isNative = Capacitor.isNativePlatform()
      const { data, error } = await supabase.auth.signInWithOAuth({
        provider: 'google',
        options: {
          redirectTo: isNative ? nativeOAuthRedirect : new URL('/app.html', window.location.origin).toString(),
          skipBrowserRedirect: isNative,
        },
      })
      if (error) throw error
      if (isNative) {
        if (!data.url) throw new Error('Tautan login Google tidak berhasil dibuat.')
        await Browser.open({ url: data.url })
      }
    } catch (error) {
      setAccountError(error instanceof Error ? error.message : 'Login Google tidak berhasil.')
    } finally {
      setAccountBusy(false)
    }
  }

  const paidForInvoice = (invoice: Invoice) =>
    calculatePaidForInvoice(invoice, invoicePayments)

  const customerServiceWhatsapp = paymentSettings.customer_service_whatsapp || CUSTOMER_SERVICE_WHATSAPP

  const submitPaymentProof = async (
    invoiceId: string,
    amount: string,
    method: string,
    transactionAt: string,
    file: File,
    note: string,
    onProgress?: (percent: number) => void,
  ): Promise<boolean> => {
    if (!session) return false
    const parsedAmount = Number(amount)
    if (!Number.isSafeInteger(parsedAmount) || parsedAmount <= 0) {
      setAccountError('Masukkan nominal pembayaran dalam rupiah bulat.')
      return false
    }
    const contentType = paymentUploadContentType(file.type, file.name)
    const extension = contentType ? paymentFileExtension(contentType) : null
    if (!contentType || !extension || file.size > PAYMENT_FILE_MAX_BYTES) {
      setAccountError('Bukti harus JPG, PNG, atau PDF dan maksimal 5 MB.')
      return false
    }
    const transactionDate = new Date(transactionAt)
    if (!transactionAt || Number.isNaN(transactionDate.getTime()) || transactionDate > new Date()) {
      setAccountError('Pilih tanggal dan waktu transaksi yang valid.')
      return false
    }

    const proofId = crypto.randomUUID()
    const objectPath = `${session.user.id}/${proofId}.${extension}`
    setPaymentBusyInvoiceId(invoiceId)
    setPaymentActionNotice('')
    setAccountError('')
    try {
      await uploadToBucket('payment-proofs', objectPath, file, contentType, onProgress)

      const { error } = await supabase.rpc('submit_payment_proof', {
        p_proof_id: proofId,
        p_invoice_id: invoiceId,
        p_object_path: objectPath,
        p_amount: parsedAmount,
        p_payment_method: method,
        p_transaction_at: transactionDate.toISOString(),
        p_customer_note: note.trim() || null,
      })
      if (error) {
        const { error: cleanupError } = await supabase.storage.from('payment-proofs').remove([objectPath])
        if (cleanupError) console.error('Could not clean up an unsubmitted payment proof.', cleanupError)
        throw error
      }

      const { data: latestProofs, error: proofError } = await supabase
        .from('payment_proofs')
        .select('id, invoice_id, object_path, amount, payment_method, transaction_at, status, customer_note, reviewer_note, created_at')
        .order('created_at', { ascending: false })
      if (proofError) throw proofError
      setPaymentProofs(latestProofs || [])
      setPaymentActionNotice('Bukti pembayaran terkirim. Status menunggu verifikasi admin.')
      return true
    } catch (error) {
      setAccountError(error instanceof Error ? error.message : 'Bukti pembayaran gagal dikirim.')
      return false
    } finally {
      setPaymentBusyInvoiceId('')
    }
  }

  const refreshBillingProposals = async () => {
    const { data, error } = await supabase
      .from('billing_proposals')
      .select('id, booking_id, description, items, amount, due_at, payment_method, payment_instructions, qris_image_url, status, customer_payment_status, payment_status, payment_amount, proof_object_path, attachments, admin_payment_status, transaction_at, customer_note, reviewer_note, invoice_id, created_at')
      .order('created_at', { ascending: false })
    if (error) throw error
    setBillingProposals((data as BillingProposal[] | null) || [])
  }

  const respondToProposal = async (proposal: BillingProposal, decision: 'accepted' | 'declined') => {
    if (!session || proposalBusyId) return
    setProposalBusyId(proposal.id)
    setProposalError('')
    setProposalNotice('')
    try {
      const { error } = await supabase.rpc('respond_to_billing_proposal', {
        p_proposal_id: proposal.id,
        p_decision: decision,
      })
      if (error) throw error
      await refreshBillingProposals()
      setProposalNotice(decision === 'accepted'
        ? 'Penawaran disetujui. Silakan konfirmasi pembayaran saat sudah transfer.'
        : 'Penawaran ditolak.')
    } catch (error) {
      setProposalError(error instanceof Error ? error.message : 'Penawaran tidak dapat diproses.')
    } finally {
      setProposalBusyId('')
    }
  }

  const confirmProposalUnpaid = async (proposal: BillingProposal) => {
    if (!session || proposalBusyId) return
    setProposalBusyId(proposal.id)
    setProposalError('')
    setProposalNotice('')
    try {
      const { error } = await supabase.rpc('confirm_billing_proposal_unpaid', {
        p_proposal_id: proposal.id,
      })
      if (error) throw error
      await refreshBillingProposals()
      setProposalNotice('Admin akan menindaklanjuti status pembayaran penawaran ini.')
    } catch (error) {
      setProposalError(error instanceof Error ? error.message : 'Konfirmasi pembayaran tidak dapat dikirim.')
    } finally {
      setProposalBusyId('')
    }
  }

  const submitProposalProof = async (
    proposal: BillingProposal,
    amount: string,
    transactionAt: string,
    file: File,
    note: string,
    onProgress?: (percent: number) => void,
  ): Promise<boolean> => {
    if (!session) return false
    const parsedAmount = Number(amount)
    if (!Number.isSafeInteger(parsedAmount) || parsedAmount <= 0 || parsedAmount > Number(proposal.amount)) {
      setProposalError('Nominal pembayaran harus bulat dan tidak melebihi total penawaran.')
      return false
    }
    const contentType = paymentUploadContentType(file.type, file.name)
    const extension = contentType ? paymentFileExtension(contentType) : null
    if (!contentType || !extension || file.size > PAYMENT_FILE_MAX_BYTES) {
      setProposalError('Bukti harus JPG, PNG, atau PDF dan maksimal 5 MB.')
      return false
    }
    const transactionDate = new Date(transactionAt)
    if (!transactionAt || Number.isNaN(transactionDate.getTime()) || transactionDate > new Date()) {
      setProposalError('Pilih tanggal dan waktu transaksi yang valid.')
      return false
    }
    const proofId = crypto.randomUUID()
    const objectPath = `${session.user.id}/${proposal.id}/${proofId}.${extension}`
    setProposalBusyId(proposal.id)
    setProposalError('')
    setProposalNotice('')
    try {
      await uploadToBucket('payment-proofs', objectPath, file, contentType, onProgress)
      const { error } = await supabase.rpc('submit_billing_proposal_proof', {
        p_proposal_id: proposal.id,
        p_object_path: objectPath,
        p_amount: parsedAmount,
        p_transaction_at: transactionDate.toISOString(),
        p_customer_note: note.trim() || null,
      })
      if (error) {
        const { error: cleanupError } = await supabase.storage.from('payment-proofs').remove([objectPath])
        if (cleanupError) console.error('Could not clean up an unsubmitted proposal proof.', cleanupError)
        throw error
      }
      await refreshBillingProposals()
      setProposalNotice('Bukti pembayaran terkirim. Menunggu verifikasi admin.')
      return true
    } catch (error) {
      setProposalError(error instanceof Error ? error.message : 'Bukti pembayaran penawaran gagal dikirim.')
      return false
    } finally {
      setProposalBusyId('')
    }
  }

  const requestInvoicePayment = async (invoice: Invoice, method: string) => {
    if (!session || !method || paymentBusyInvoiceId) return
    const outstanding = Math.max(0, Number(invoice.amount) - paidForInvoice(invoice))
    if (outstanding <= 0) return
    setPaymentBusyInvoiceId(invoice.id)
    setPaymentActionNotice('')
    setAccountError('')
    try {
      if (method === 'midtrans') {
        const { data, error } = await supabase.functions.invoke('payment-create', {
          body: { invoice_id: invoice.id, payment_method: 'all' },
        })
        if (error) throw error
        if (typeof data?.redirect_url !== 'string') {
          throw new Error('Tautan pembayaran online tidak tersedia.')
        }
        if (Capacitor.isNativePlatform()) await Browser.open({ url: data.redirect_url })
        else window.location.assign(data.redirect_url)
        return
      }

      setAccountError('Silakan unggah bukti pembayaran untuk meminta verifikasi.')
    } catch (error) {
      setAccountError(error instanceof Error ? error.message : 'Pembayaran tidak dapat diproses.')
    } finally {
      setPaymentBusyInvoiceId('')
    }
  }

  // Cetak invoice dari aplikasi customer memakai dokumen yang sama dengan
  // admin. Instruksi yang tercetak hanya instruksi transaksi ini, bukan
  // metode pembayaran umum di beranda.
  const printCustomerInvoice = (invoice: Invoice, proposal: BillingProposal | undefined, booking: Booking | undefined) => {
    const invoiceLineItems = invoiceItems.filter((item) => item.invoice_id === invoice.id)
    const printableItems = invoiceLineItems.length
      ? invoiceLineItems.map((item) => ({
          description: item.description,
          type: 'service',
          category: '',
          unit: '',
          qty: Number(item.quantity),
          price: Number(item.unit_price),
          total: Number(item.line_total),
        }))
      : (proposal?.items ?? []).map((item) => ({
          description: item.description,
          type: item.item_type,
          category: '',
          unit: '',
          qty: Number(item.quantity),
          price: Number(item.unit_price),
          total: Math.round(Number(item.quantity) * Number(item.unit_price) * 100) / 100,
        }))
    const instruction = instructionFor({ invoiceId: invoice.id, proposalId: proposal?.id })
    printDocument('invoice', {
      number: invoice.invoice_number,
      date: invoice.created_at || new Date().toISOString(),
      dueDate: invoice.due_at,
      bookingCode: booking ? bookingDisplayCode(booking) : invoice.booking_id,
      customer: profileName.trim() || booking?.name || 'Pelanggan',
      phone: profilePhone.trim() || booking?.phone || '',
      address: '',
      vehicle: [booking?.brand, booking?.model, booking?.plate].filter(Boolean).join(' '),
      description: invoice.description,
      items: printableItems,
      amount: Number(invoice.amount),
      deposit: Number(invoice.deposit_amount),
      paidAmount: paidForInvoice(invoice),
      status: invoice.payment_status,
      payments: invoicePayments
        .filter((payment) => payment.invoice_id === invoice.id && payment.status === 'paid')
        .map((payment) => ({
          date: payment.created_at,
          number: payment.id.slice(0, 8).toUpperCase(),
          amount: Number(payment.amount),
          method: payment.payment_method,
          reference: payment.provider || '',
          notes: '',
        })),
      bank: instruction
        ? [instruction.provider_name, instruction.account_number, instruction.account_name ? `a.n. ${instruction.account_name}` : ''].filter(Boolean).join(' · ')
        : '',
      instructions: instruction?.notes || '',
      issuer: 'NEW RAJAWALI MOTOR',
    })
  }

  useEffect(() => {
    const thread = chatThreadRef.current
    if (thread) thread.scrollTop = thread.scrollHeight
  }, [chatMessages, screen])

  const sendChat = (content: string) => {
    const message = content.trim()
    if (!message) return

    const nextMessages: ChatTurn[] = [...chatMessages, { role: 'user', content: message, at: chatTimestamp() }]
    setChatInput('')
    const localReply: ChatTurn = { role: 'assistant', content: replyToFaq(message), at: chatTimestamp() }
    setChatMessages([...nextMessages, localReply].slice(-24))
  }

  const submitChat = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    sendChat(chatInput)
  }

  const saveHomeScroll = () => {
    try {
      const pos = Math.max(mobileScreenRef.current?.scrollTop ?? 0, window.scrollY || 0)
      window.sessionStorage.setItem('rajawali-home-scroll', String(pos))
    } catch { /* ignore */ }
  }

  const changeScreen = (nextScreen: Screen) => {
    if (screen === 'home' && nextScreen !== 'home') saveHomeScroll()
    setTopbarHidden(false)
    if (nextScreen !== 'booking') {
      setSubmitted(null)
      setBookingError('')
    }
    if (nextScreen !== 'service') {
      setServiceDetailId('')
      try { window.sessionStorage.removeItem('rajawalimotor-customer-service') } catch { /* ignore */ }
    }
    if (screen !== nextScreen) {
      window.history.pushState({ ...window.history.state, rajawaliScreen: nextScreen }, '', `#${nextScreen}`)
    }
    persistCustomerScreen(nextScreen)
    setScreen(nextScreen)
  }

  const openServiceDetail = (serviceId: string) => {
    if (!findService(serviceId)) return
    if (screen === 'home') saveHomeScroll()
    setTopbarHidden(false)
    setServiceDetailId(serviceId)
    try { window.sessionStorage.setItem('rajawalimotor-customer-service', serviceId) } catch { /* ignore */ }
    setSubmitted(null)
    if (screen !== 'service' || window.history.state?.rajawaliService !== serviceId) {
      window.history.pushState({ ...window.history.state, rajawaliScreen: 'service', rajawaliService: serviceId }, '', '#service')
    }
    persistCustomerScreen('service')
    setScreen('service')
  }

  const bookServiceFromDetail = (service: ServiceDefinition) => {
    setBooking((current) => ({
      ...current,
      service: current.service.includes(service.title) ? current.service : [...current.service, service.title],
    }))
    setServiceDetailId('')
    try { window.sessionStorage.removeItem('rajawalimotor-customer-service') } catch { /* ignore */ }
    setSubmitted(null)
    setBookingStep(0)
    window.history.pushState({ ...window.history.state, rajawaliScreen: 'booking' }, '', '#booking')
    persistCustomerScreen('booking')
    setScreen('booking')
  }

  useEffect(() => {
    if (!isCustomerScreen(window.history.state?.rajawaliScreen)) {
      window.history.replaceState({ ...window.history.state, rajawaliScreen: screen }, '', `#${screen}`)
    }
    persistCustomerScreen(screen)
    const handlePopState = (event: PopStateEvent) => {
      if (filePickerActive.current) {
        if (event.state?.rajawaliScreen !== screen) {
          window.history.pushState({ ...window.history.state, rajawaliScreen: screen }, '', `#${screen}`)
        }
        cancelFilePickerGuard()
        return
      }

      const nextScreen: unknown = event.state?.rajawaliScreen
      if (isCustomerScreen(nextScreen)) {
        if (nextScreen === 'service') {
          const nextService: unknown = event.state?.rajawaliService
          if (typeof nextService !== 'string' || !findService(nextService)) {
            persistCustomerScreen('home')
            setScreen('home')
            setServiceDetailId('')
            return
          }
          setServiceDetailId(nextService)
          try { window.sessionStorage.setItem('rajawalimotor-customer-service', nextService) } catch { /* ignore */ }
        } else {
          setServiceDetailId('')
          try { window.sessionStorage.removeItem('rajawalimotor-customer-service') } catch { /* ignore */ }
        }
        persistCustomerScreen(nextScreen)
        setScreen(nextScreen)
        setSubmitted(null)
        if (nextScreen !== 'booking') setBookingError('')
        return
      }
      const restoredScreen = getInitialCustomerScreen()
      persistCustomerScreen(restoredScreen)
      setScreen(restoredScreen)
    }
    const handleReturnFromPicker = () => {
      if (filePickerActive.current) releaseFilePickerGuard()
    }
    const handleVisibilityChange = () => {
      if (document.visibilityState === 'visible' && filePickerActive.current) {
        releaseFilePickerGuard()
      }
    }
    window.addEventListener('popstate', handlePopState)
    window.addEventListener('focus', handleReturnFromPicker)
    document.addEventListener('visibilitychange', handleVisibilityChange)
    return () => {
      window.removeEventListener('popstate', handlePopState)
      window.removeEventListener('focus', handleReturnFromPicker)
      document.removeEventListener('visibilitychange', handleVisibilityChange)
    }
  }, [screen, releaseFilePickerGuard, cancelFilePickerGuard])

  useEffect(() => () => {
    cancelFilePickerGuard()
  }, [cancelFilePickerGuard])

  // Deep links such as #history must also work when the hash changes in an
  // already-mounted tab (editing the URL or clicking an in-page #link).
  useEffect(() => {
    const handleHashChange = () => {
      if (filePickerActive.current) {
        const hashScreen = window.location.hash.slice(1)
        if (hashScreen !== screen) {
          window.history.pushState({ ...window.history.state, rajawaliScreen: screen }, '', `#${screen}`)
        }
        cancelFilePickerGuard()
        return
      }
      const hashScreen = window.location.hash.slice(1)
      if (!isCustomerScreen(hashScreen) || hashScreen === 'service') return
      persistCustomerScreen(hashScreen)
      setScreen(hashScreen)
      setSubmitted(null)
      if (hashScreen !== 'booking') setBookingError('')
    }
    window.addEventListener('hashchange', handleHashChange)
    return () => window.removeEventListener('hashchange', handleHashChange)
  }, [screen, cancelFilePickerGuard])

  const updateBooking = <K extends keyof BookingForm>(key: K, value: BookingForm[K]) => {
    setBooking((current) => ({ ...current, [key]: value }))
  }

  const continueBooking = () => {
    if (bookingStep === 0 && booking.service.length === 0) {
      setBookingError('Pilih setidaknya satu layanan untuk lanjut.')
      return
    }
    if (bookingStep === 1 && (!booking.vehicleType || !booking.brand.trim() || !booking.model.trim() || !booking.plate.trim())) {
      setBookingError('Lengkapi jenis, merek, model, dan nomor polisi kendaraan.')
      return
    }
    if (bookingStep === 2) {
      if (!booking.name.trim() || !booking.phone.trim() || !booking.complaint.trim() || !booking.date || !booking.time) {
        setBookingError('Lengkapi nama, WhatsApp, keluhan, tanggal, dan jam servis.')
        return
      }
      const digits = booking.phone.replace(/\D/g, '')
      if (digits.length < 8 || digits.length > 15) {
        setBookingError('Masukkan nomor WhatsApp yang valid (8-15 digit).')
        return
      }
      if (isSlotPast(booking.time)) {
        setBookingError('Waktu booking sudah lewat. Pilih tanggal atau jam yang akan datang.')
        return
      }
    }
    setBookingError('')
    setBookingStep((step) => Math.min(step + 1, 3))
  }

  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }, [screen, bookingStep, submitted])

  const submitBooking = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!booking.name.trim() || !booking.phone.trim() || !booking.complaint.trim() || !booking.date || !booking.time) {
      setBookingError('Lengkapi nama, WhatsApp, keluhan, tanggal, dan jam servis.')
      return
    }
    setBookingBusy(true)
    setBookingError('')
    const id = createBookingId()
    const newBooking: Booking = {
      ...booking,
      id,
      phone: booking.phone.trim(),
      plate: booking.plate.trim().toUpperCase(),
      service: booking.service.join(', '),
      status: 'Menunggu konfirmasi',
    }
    try {
      const { error } = await supabase.from('bookings').insert({
        id: newBooking.id,
        name: newBooking.name.trim(),
        phone: newBooking.phone,
        vehicle_type: newBooking.vehicleType,
        brand: newBooking.brand.trim(),
        model: newBooking.model.trim(),
        plate: newBooking.plate,
        year: newBooking.year || null,
        service: newBooking.service,
        complaint: newBooking.complaint.trim(),
        customer_id: session?.user.id || null,
        date: newBooking.date,
        time: `${newBooking.time}:00`,
        status: newBooking.status,
      })
      if (error) {
        setBookingError(error.code === '23505'
          ? 'Slot ini baru saja terisi. Pilih tanggal atau jam yang lain.'
          : `Booking belum berhasil disimpan: ${error.message}`)
        return
      }
      const savedBooking = await withServerBookingCode(newBooking, async (bookingId) => {
        const { data } = await supabase.rpc('search_booking', { p_query: bookingId })
        const row = Array.isArray(data) ? (data[0] as { booking_code?: string | null } | undefined) : undefined
        return row?.booking_code ?? null
      })
      setSubmitted(savedBooking)
      if (session) setBookings((current) => [savedBooking, ...current])
    } catch (error) {
      setBookingError(error instanceof Error
        ? `Booking belum berhasil disimpan: ${error.message}`
        : 'Booking belum berhasil disimpan. Periksa koneksi lalu coba lagi.')
    } finally {
      setBookingBusy(false)
    }
  }

  const lookupBooking = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setStatusBusy(true)
    setStatusError('')
    setStatusResult(null)
    const code = statusCode.trim().toUpperCase()
    const phone = statusPhone.trim()
    const plate = statusPlate.trim()
    if (!code && (!phone || !plate)) {
      setStatusError('Masukkan kode booking atau lengkapi nomor telepon dan plat kendaraan.')
      setStatusBusy(false)
      return
    }
    if (!code && !session) {
      setStatusError('Masuk ke akun pelanggan untuk mencari dengan nomor telepon dan plat, atau gunakan kode booking.')
      setStatusBusy(false)
      return
    }
    try {
      const result = code
        ? await supabase.rpc('search_booking', { p_query: code })
        : await supabase.rpc('search_booking_by_contact', { p_phone: phone, p_plate: plate })
      if (result.error) {
        setStatusError('Pencarian status booking gagal. Coba lagi.')
        return
      }
      const found = result.data?.[0]
      if (!found) {
        setStatusError('Booking tidak ditemukan. Periksa kembali kode atau pasangan nomor telepon dan plat.')
        return
      }
      setStatusResult({
        id: found.id,
        booking_code: (found as { booking_code?: string | null }).booking_code ?? null,
        name: '',
        phone: '',
        vehicleType: '',
        brand: found.brand,
        model: found.model,
        plate: '',
        year: '',
        service: '',
        complaint: '',
        date: found.booking_date,
        time: found.booking_time,
        status: found.status,
      })
    } catch {
      setStatusError('Pencarian status booking gagal. Periksa koneksi lalu coba lagi.')
    } finally {
      setStatusBusy(false)
    }
  }

  const submitAccount = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setAccountBusy(true)
    setAccountError('')
    setAccountNotice('')
    if (accountMode === 'signup') {
      const { error } = await supabase.auth.signUp({
        email: accountEmail.trim(),
        password: accountPassword,
      })
      if (error) setAccountError(error.message)
      else setAccountNotice('Akun dibuat. Cek email untuk verifikasi sebelum masuk.')
    } else {
      const { error } = await supabase.auth.signInWithPassword({
        email: accountEmail.trim(),
        password: accountPassword,
      })
      if (error) setAccountError(error.message)
      else {
        setAccountPassword('')
        setScreen('account')
      }
    }
    setAccountBusy(false)
  }

  const requestPasswordReset = async () => {
    const email = accountEmail.trim()
    if (!email) {
      setAccountError('Masukkan email akun terlebih dahulu.')
      return
    }
    setAccountBusy(true)
    setAccountError('')
    setAccountNotice('')
    const { error } = await supabase.auth.resetPasswordForEmail(email, {
      redirectTo: `${window.location.origin}/`,
    })
    if (error) setAccountError(error.message)
    else setAccountNotice('Tautan reset password telah dikirim. Periksa email Anda, lalu atur password baru.')
    setAccountBusy(false)
  }

  const signOut = async () => {
    const { error } = await supabase.auth.signOut()
    if (error) setAccountError(error.message)
    else {
      setAccountNotice('')
      setScreen('home')
    }
  }

  const requestAccountDeletion = async () => {
    if (accountDeleteBusy) return
    setAccountDeleteBusy(true)
    setAccountError('')
    setAccountNotice('')
    try {
      const { data, error } = await supabase.functions.invoke('account-deletion', {
        body: { action: 'request' },
      })
      if (error) throw error
      const status = (data as { status?: unknown } | null)?.status
      await supabase.auth.signOut()
      setConfirmingAccountDelete(false)
      setAccountNotice(
        status === 'completed'
          ? t('Akun Anda telah dihapus secara permanen.')
          : t('Permintaan penghapusan akun diterima. Profil Anda dianonimkan dan data transaksi yang wajib disimpan dipertahankan tanpa tautan akun. Proses selesai paling lambat 30 hari setelah verifikasi identitas.'),
      )
    } catch (error) {
      setAccountError(error instanceof Error ? error.message : t('Penghapusan akun tidak dapat diproses. Coba lagi atau hubungi WhatsApp CS.'))
    } finally {
      setAccountDeleteBusy(false)
    }
  }

    const saveCustomerProfile = async (event: FormEvent<HTMLFormElement>) => {
      event.preventDefault()
      if (!session) return
      setProfileBusy(true)
      setAccountError('')
      setProfileNotice('')
      const oldPath = profileAvatarPath
      let newPath: string | null = null
      let avatarUploaded = false
      let profileSaved = false
      try {
        if (pendingProfileAvatar) {
          const extensions: Record<string, string> = {
            'image/jpeg': 'jpg',
            'image/png': 'png',
            'image/webp': 'webp',
          }
          const extension = extensions[pendingProfileAvatar.type]
          if (!extension || pendingProfileAvatar.size > 2 * 1024 * 1024) {
            setAccountError('Pilih gambar JPG, PNG, atau WebP maksimal 2 MB.')
            return
          }
          newPath = `${session.user.id}/${crypto.randomUUID()}.${extension}`
          const { error: uploadError } = await supabase.storage
            .from('profile-avatars')
            .upload(newPath, pendingProfileAvatar, {
              contentType: pendingProfileAvatar.type,
              cacheControl: '3600',
            })
          if (uploadError) throw uploadError
          avatarUploaded = true
        }
        const { error } = await supabase.from('customer_profiles').upsert({
          user_id: session.user.id,
          full_name: profileName.trim(),
          phone: profilePhone.trim() || null,
          avatar_path: (newPath ?? profileAvatarPath) || null,
        }, { onConflict: 'user_id' })
        if (error) throw error
        profileSaved = true
        if (newPath) {
          setProfileAvatarPath(newPath)
          setPendingProfileAvatar(null)
          setPendingProfileAvatarUrl('')
          try {
            const { data: avatar, error: urlError } = await supabase.storage
              .from('profile-avatars')
              .createSignedUrl(newPath, 3600)
            if (urlError) throw urlError
            setProfileAvatarUrl(avatar.signedUrl)
            setProfileNotice('Profil dan foto berhasil diperbarui.')
          } catch (error) {
            console.error('Foto profil tersimpan, tetapi pratinjau gagal dimuat.', error)
            setProfileAvatarUrl('')
            setProfileNotice('Profil tersimpan, tetapi pratinjau foto belum dapat dimuat.')
          }
          if (oldPath) {
            try {
              const { error: removeError } = await supabase.storage.from('profile-avatars').remove([oldPath])
              if (removeError) throw removeError
            } catch (error) {
              console.error('Previous profile avatar could not be removed.', error)
              setAccountError('Foto baru tersimpan, tetapi foto lama belum dapat dihapus.')
            }
          }
        } else {
          setProfileNotice('Profil berhasil disimpan.')
        }
      } catch (error) {
        if (avatarUploaded && newPath && !profileSaved) {
          const { error: cleanupError } = await supabase.storage.from('profile-avatars').remove([newPath])
          if (cleanupError) console.warn('Avatar baru yang belum terhubung ke profil tidak dapat dihapus.', cleanupError)
        }
        if (profileSaved) {
          setProfileNotice('Profil tersimpan, tetapi pratinjau foto belum dapat dimuat.')
        } else {
          setAccountError(error instanceof Error ? error.message : 'Profil gagal disimpan.')
        }
      } finally {
        setProfileBusy(false)
      }
    }

    const selectCustomerAvatar = (file: File) => {
      releaseFilePickerGuard()
      if (!file || !session) return
      const extensions: Record<string, string> = {
        'image/jpeg': 'jpg',
        'image/png': 'png',
        'image/webp': 'webp',
      }
      const extension = extensions[file.type]
      if (!extension || file.size > 2 * 1024 * 1024) {
        setAccountError('Pilih gambar JPG, PNG, atau WebP maksimal 2 MB.')
        return
      }
      setAccountError('')
      setProfileNotice('')
      setPendingProfileAvatar(file)
      setPendingProfileAvatarUrl(URL.createObjectURL(file))
    }

    const removeCustomerAvatar = async () => {
      if (!session || !profileAvatarPath || profileBusy) return
      setProfileBusy(true)
      setAccountError('')
      setProfileNotice('')
      const oldPath = profileAvatarPath
      try {
        const { error: profileError } = await supabase.from('customer_profiles').upsert({
          user_id: session.user.id,
          full_name: profileName.trim(),
          phone: profilePhone.trim() || null,
          avatar_path: null,
        }, { onConflict: 'user_id' })
        if (profileError) throw profileError
        setProfileAvatarPath('')
        setProfileAvatarUrl('')
        try {
          const { error: removeError } = await supabase.storage.from('profile-avatars').remove([oldPath])
          if (removeError) throw removeError
          setProfileNotice('Foto profil berhasil dihapus.')
        } catch (error) {
          console.error('Profile avatar reference was cleared but its file could not be removed.', error)
          setAccountError('Foto profil dihapus dari akun, tetapi file lama belum dapat dihapus.')
        }
      } catch (error) {
        setAccountError(error instanceof Error ? error.message : 'Foto profil gagal dihapus.')
      } finally {
        setProfileBusy(false)
      }
    }

  const whatsappBooking = (item: Booking) => {
    const message = `Halo NEW RAJAWALI MOTOR, saya ingin konfirmasi booking ${bookingDisplayCode(item)} atas nama ${item.name}.`
    window.open(`https://wa.me/${customerServiceWhatsapp}?text=${encodeURIComponent(message)}`, '_blank', 'noopener,noreferrer')
  }

  const userName = profileName.trim() || session?.user.email?.split('@')[0]?.split(/[._-]/)[0] || 'Pelanggan'
  const detailService = findService(serviceDetailId)
  const accountTabOrder: AccountTab[] = ['profil', 'pembayaran', 'pengaturan']
  const changeAccountTab = (next: AccountTab) => {
    setTopbarHidden(false)
    setAccountTab(next)
  }
  const instructionFor = (target: { invoiceId?: string; proposalId?: string }) =>
    paymentInstructions.find((row) => row.is_active && (
      (target.invoiceId && row.invoice_id === target.invoiceId) ||
      (target.proposalId && row.proposal_id === target.proposalId)
    ))
  // Satu entri = satu transaksi. Penawaran yang sudah diterbitkan menjadi
  // invoice digabung ke kartu invoice yang sama, bukan dua kartu terpisah.
  const transactionEntries = (() => {
    const invoiceIds = new Set(invoices.map((invoice) => invoice.id))
    const proposalByInvoice = new Map<string, BillingProposal>()
    const standalone: BillingProposal[] = []
    for (const proposal of billingProposals) {
      if (proposal.invoice_id && invoiceIds.has(proposal.invoice_id)) proposalByInvoice.set(proposal.invoice_id, proposal)
      else standalone.push(proposal)
    }
    return [
      ...invoices.map((invoice): CustomerTransactionEntry => ({
        key: `invoice-${invoice.id}`,
        invoice,
        proposal: proposalByInvoice.get(invoice.id),
        createdAt: invoice.created_at || '',
      })),
      ...standalone.map((proposal): CustomerTransactionEntry => ({
        key: `proposal-${proposal.id}`,
        proposal,
        createdAt: proposal.created_at,
      })),
    ].sort((left, right) => String(right.createdAt).localeCompare(String(left.createdAt)))
  })()

  return localizeUiNode((
    <MotionConfig reducedMotion="user">
      <div className={`mobile-app theme-${theme}`}>
        <div className={topbarHidden ? 'mobile-app-content topbar-hidden' : 'mobile-app-content'}>
          <header className={topbarHidden ? 'mobile-topbar topbar-hidden' : 'mobile-topbar'}>
            <a className="mobile-brand" href="/app.html" aria-label={`NEW RAJAWALI MOTOR ${t('Beranda')}`}>
              <span className="mobile-brand-text">
                <span className="mobile-brand-mark"><img className="brand-logo-light" src="/logo/rajawali-logo-animated.svg" alt="" /><img className="brand-logo-dark" src="/logo/rajawali-logo-dark-animated.svg" alt="" /></span>
                <small className="mobile-brand-tagline">AUTOMOTIVE CARE</small>
              </span>
            </a>
            <button
              className="icon-button mobile-theme-toggle"
              type="button"
              aria-label={t(theme === 'dark' ? 'Beralih ke mode terang' : 'Beralih ke mode gelap')}
              aria-pressed={theme === 'light'}
              onClick={() => setTheme((current) => current === 'dark' ? 'light' : 'dark')}
            >
              {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
            </button>
            <a
              className="apk-header-button"
              href={APP_RELEASE.customerApkUrl}
              download
              aria-label={t('Download aplikasi mobile')}
              title={`${t('Download aplikasi mobile')} · v${APP_RELEASE.versionName}`}
            >
              <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor" aria-hidden="true">
                <path d="M17.6 9.48l1.84-3.18c.16-.31.04-.69-.26-.85-.29-.15-.65-.06-.83.22l-1.88 3.24c-1.4-.6-2.96-.94-4.6-.94s-3.2.34-4.6.94L5.4 5.67c-.19-.29-.58-.38-.87-.2-.28.18-.37.54-.22.83L6.15 9.48C3.3 11.06 1.28 13.95.9 17.4h22.2c-.38-3.45-2.4-6.34-5.5-7.92zM6.6 14.83c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1zm10.8 0c-.55 0-1-.45-1-1s.45-1 1-1 1 .45 1 1-.45 1-1 1z" />
              </svg>
              <span>DOWNLOAD</span>
            </a>
            <button
              className="avatar-button mobile-topbar-avatar"
              type="button"
              aria-label={t('Akun')}
              onClick={() => changeScreen('account')}
            >
              {profileAvatarUrl
                ? <img src={profileAvatarUrl} alt="" />
                : session
                  ? <span aria-hidden="true">{userName.trim().charAt(0).toUpperCase()}</span>
                  : <UserRound size={20} aria-hidden="true" />}
            </button>
          </header>

          <div ref={ptrIndicatorRef} className="ptr-indicator" aria-hidden="true">
            <span className="ptr-spinner" />
            <span>{language === 'en' ? 'Reloading…' : 'Memuat ulang…'}</span>
          </div>

          <AnimatePresence mode="wait" initial={false}>
            <motion.main
              className="mobile-screen"
              ref={mobileScreenRef}
              onScroll={(event) => handleTopbarScroll(event.currentTarget.scrollTop)}
              key={screen}
              style={{ transformOrigin: screen === 'service' ? 'left center' : 'center center', transformPerspective: 1200 }}
              initial={screen === 'service' ? { opacity: 0, rotateY: -14, x: 40 } : { opacity: 0, y: 12 }}
              animate={screen === 'service' ? { opacity: 1, rotateY: 0, x: 0, y: 0 } : { opacity: 1, y: 0 }}
              exit={screen === 'service' ? { opacity: 0, rotateY: 10, x: -24 } : { opacity: 0, y: -8 }}
              transition={screen === 'service' ? { type: 'tween', duration: .38, ease: [0.22, 1, 0.36, 1] } : { type: 'spring', stiffness: 280, damping: 28 }}
            >
              {screen === 'home' && (
                <section className="mobile-home">
                  <div className="mobile-greeting">
                    <div><span className="mobile-eyebrow">{t('BENGKEL ANDALAN ANDA')}</span><h1>{t('Halo,')} {userName}</h1><p>{t('Siap buat kendaraanmu kembali prima?')}</p></div>
                  </div>

                  <HeroAdBanner ads={services} onBook={() => changeScreen('booking')} onOpenAd={openServiceDetail} t={t} />

                  <div className="mobile-section-heading">
                    <div><span className="mobile-eyebrow">{t('PILIH KEBUTUHAN')}</span><h2>{t('Layanan populer')}</h2></div>
                  </div>
                  <div className="mobile-service-grid">
                    {services.map((service, index) => (
                        <motion.button
                          className="mobile-service-card"
                          key={service.id}
                          onClick={() => openServiceDetail(service.id)}
                          aria-label={`${t(service.title)} — ${t('Lihat detail layanan')}`}
                          whileTap={{ scale: .96 }}
                          initial={{ opacity: 0, y: 12 }}
                          animate={{ opacity: 1, y: 0 }}
                          transition={{ delay: Math.floor(index / 3) * .055, duration: .26 }}
                        >
                          <span className="service-visual"><ServiceCardVisual serviceId={service.id} /></span>
                          <strong>{t(service.title)}</strong><small>{t(service.note)}</small>
                        </motion.button>
                    ))}
                  </div>

                  <section className="native-info-card native-check-card" aria-label={t('Pengecekan mesin')}>
                    <span className="native-check-icon"><Wrench size={32} /></span>
                    <div className="native-check-copy">
                      <span className="native-check-eyebrow">{t('Pengecekan mesin')}</span>
                      <span className="native-check-title">{t('Diagnosa yang tepat, servis lebih terarah.')}</span>
                      <span className="native-check-sub">{t('Pilih Servis Mesin saat booking.')}</span>
                    </div>
                  </section>

                  <section className="native-info-card native-transparent-card">
                    <CircleCheck size={24} />
                    <div><strong>{t('Transparan dari awal.')}</strong><p>{t('Setiap pengerjaan dikonfirmasi sebelum dimulai.')}</p></div>
                  </section>

                  <section className="native-info-card" aria-labelledby="mobile-about-heading">
                    <div className="native-info-head"><Info size={24} /><strong id="mobile-about-heading">{t('Tentang NEW RAJAWALI MOTOR')}</strong></div>
                    <p>{t('NEW RAJAWALI MOTOR adalah bengkel mobil di Kebumen. Bengkel ini beralamat di Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia dan melayani kebutuhan servis kendaraan pelanggan.')}</p>
                  </section>

                  <section className="native-info-card" aria-labelledby="mobile-location-heading">
                    <div className="native-info-head"><MapPin size={24} /><strong id="mobile-location-heading">{t('Lokasi bengkel')}</strong></div>
                    <p>{WORKSHOP_ADDRESS}</p>
                    <a className="native-outline-button" href={WORKSHOP_MAPS_URL} target="_blank" rel="noreferrer">{t('Buka Google Maps')}</a>
                  </section>

                  <section className="native-info-card" aria-labelledby="mobile-whatsapp-heading">
                    <div className="native-info-head"><MessageCircle size={24} /><strong id="mobile-whatsapp-heading">{t('Butuh bantuan? Chat WhatsApp CS')}</strong></div>
                    <p>{t('Tanya tentang layanan atau jadwal servis langsung lewat WhatsApp customer service.')}</p>
                    <a className="native-outline-button" href={`https://wa.me/${CUSTOMER_SERVICE_WHATSAPP}?text=${encodeURIComponent('Halo NEW RAJAWALI MOTOR, saya ingin bertanya tentang layanan servis.')}`} target="_blank" rel="noreferrer">{t('Chat WhatsApp CS')}</a>
                  </section>

                  <section className="native-payment-card" aria-labelledby="mobile-payment-heading">
                    <div className="native-payment-head"><CircleCheck size={24} /><strong id="mobile-payment-heading">{t('Metode pembayaran')}</strong></div>
                    <PaymentSettingsView settings={paymentSettings} error={paymentSettingsError} language={language} methods={paymentMethodsRows} />
                    <p className="native-payment-foot">{t('Pembayaran diverifikasi admin. Invoice resmi tersedia setelah tagihan lunas.')}</p>
                  </section>

                  <div className="mobile-section-heading upcoming-heading">
                    <div><span className="mobile-eyebrow">{t('UPDATE TERBARU')}</span><h2>{t('Booking servis')}</h2></div>
                    <button className="subtle-link" onClick={() => changeScreen('history')}>{t('Lihat semua')} <ChevronRight size={16} /></button>
                  </div>
                  {bookings.length > 0 ? (
                  <BookingCard booking={bookings[0]} language={language} />
                  ) : (
                    <button className="empty-booking-card" onClick={() => changeScreen('booking')}>
                      <CircleCheck size={24} />
                      <span><strong>{t('Belum ada jadwal servis')}</strong><small>{t('Atur booking pertamamu sekarang')}</small></span>
                      <ArrowRight size={24} />
                    </button>
                  )}
                  <a className="native-help-link" href={`https://wa.me/${customerServiceWhatsapp}`} target="_blank" rel="noreferrer">
                    <UserRound size={24} /> {t('Butuh bantuan? Chat NEW RAJAWALI MOTOR')}
                  </a>
                </section>
              )}

              {screen === 'service' && detailService && (
                <section className="mobile-service-detail">
                  <div className="mobile-page-heading">
                    <button className="back-button" onClick={() => changeScreen('home')} aria-label={t('Kembali')}><ArrowLeft size={20} /></button>
                    <div><span className="mobile-eyebrow">{t('DETAIL LAYANAN')}</span><h1>{t(detailService.title)}</h1></div>
                  </div>

                  <motion.div className="service-detail-hero" initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }}>
                    <ServicePartArt kind={detailService.part} className="service-part-art service-detail-art" />
                    <div>
                      <span className="mobile-eyebrow">{t(detailService.note)}</span>
                      <h2>{t(detailService.title)}</h2>
                      <p>{t(detailService.longDescription)}</p>
                    </div>
                  </motion.div>

                  <div className="service-detail-section">
                    <h2>{t('Masalah yang ditangani')}</h2>
                    <ul className="service-detail-list">
                      {detailService.problems.map((item) => <li key={item}><CheckCircle2 size={15} /> {t(item)}</li>)}
                    </ul>
                  </div>

                  <div className="service-detail-section">
                    <h2>{t('Gejala umum')}</h2>
                    <ul className="service-detail-list symptom">
                      {detailService.symptoms.map((item) => <li key={item}><CircleGauge size={15} /> {t(item)}</li>)}
                    </ul>
                  </div>

                  <div className="service-detail-section">
                    <h2>{t('Manfaat')}</h2>
                    <ul className="service-detail-list">
                      {detailService.benefits.map((item) => <li key={item}><ShieldCheck size={15} /> {t(item)}</li>)}
                    </ul>
                  </div>

                  <div className="service-detail-section">
                    <h2>{t('Prosedur pengerjaan')}</h2>
                    <ol className="service-detail-steps">
                      {detailService.procedures.map((item, index) => (
                        <li key={item}><span>{String(index + 1).padStart(2, '0')}</span><p>{t(item)}</p></li>
                      ))}
                    </ol>
                  </div>

                  <p className="service-detail-note">{t('Estimasi durasi dan biaya dikonfirmasi admin sebelum pengerjaan dimulai.')}</p>

                  <div className="service-detail-actions">
                    <button className="mobile-primary-button full-width" type="button" onClick={() => bookServiceFromDetail(detailService)}>
                      {t('Booking layanan ini')} <ArrowRight size={17} />
                    </button>
                    <a className="mobile-secondary-button full-width" href={`https://wa.me/${customerServiceWhatsapp}?text=${encodeURIComponent(`Halo NEW RAJAWALI MOTOR, saya ingin bertanya tentang layanan ${detailService.title}.`)}`} target="_blank" rel="noreferrer">
                      <MessageCircle size={16} /> {t('Tanya admin')}
                    </a>
                  </div>
                </section>
              )}

              {screen === 'booking' && (
                <section className="booking-screen">
                  {submitted ? (
                    <motion.div className="booking-success-card" initial={{ opacity: 0 }} animate={{ opacity: 1 }}>
                      <span className="success-check"><CircleCheck size={56} /></span>
                      <span className="mobile-eyebrow">{t('BOOKING TERCATAT')}</span>
                      <h2>{t('Siap, kami tunggu!')}</h2>
                      <p>{t('Gunakan kode ini untuk melihat status booking.')}</p>
                      <strong className="mobile-booking-code">{bookingDisplayCode(submitted)}</strong>
                      <div className="success-detail">{new Date(`${submitted.date}T00:00:00Z`).toLocaleDateString(locale, { timeZone: 'UTC', day: 'numeric', month: 'long', year: 'numeric' })} · {submitted.time.slice(0, 5)} WIB</div>
                      <button className="mobile-primary-button full-width" onClick={() => whatsappBooking(submitted)}><UserRound size={18} /> {t('Konfirmasi via WhatsApp')}</button>
                      <button className="mobile-secondary-button full-width" onClick={() => changeScreen('history')}>{t('Lihat status booking')}</button>
                    </motion.div>
                  ) : (
                    <>
                      <div className="mobile-page-heading booking-heading">
                        <button type="button" className="booking-back-btn" onClick={() => bookingStep ? setBookingStep((step) => step - 1) : changeScreen('home')}>{t('Kembali')}</button>
                        <div><span className="mobile-eyebrow">BOOKING SERVIS</span><h1>{t('Atur kunjunganmu')}</h1></div>
                      </div>
                      <div className="booking-progress" aria-label={`Langkah ${bookingStep + 1} dari 4`}>
                        {[0, 1, 2, 3].map((step) => (
                          <span
                            className={bookingStep >= step ? 'progress-step active' : 'progress-step'}
                            aria-label={`Langkah ${step + 1}${bookingStep === step ? ', sedang dibuka' : bookingStep > step ? ', selesai' : ', belum dimulai'}`}
                            aria-current={bookingStep === step ? 'step' : undefined}
                            key={step}
                          />
                        ))}
                      </div>
                      <div className="booking-step-label"><span>{language === 'en' ? `STEP ${bookingStep + 1} OF 4` : `LANGKAH ${bookingStep + 1} DARI 4`}</span><strong>{t(['Pilih layanan', 'Data kendaraan', 'Jadwal & kontak', 'Ringkasan'][bookingStep])}</strong></div>
                      <form onSubmit={bookingStep === 3 ? submitBooking : (event) => { event.preventDefault(); continueBooking() }}>
                        <AnimatePresence mode="wait" initial={false}>
                          <motion.div
                            className="mobile-form-step"
                            key={bookingStep}
                            initial={{ opacity: 0, x: 18 }}
                            animate={{ opacity: 1, x: 0 }}
                            exit={{ opacity: 0, x: -12 }}
                            transition={{ type: 'spring', stiffness: 320, damping: 30 }}
                          >
                            {bookingStep === 0 && (
                              <div className="mobile-form-section">
                                <h2>{t('Apa yang perlu diservis?')}</h2>
                                <p>{t('Pilih satu atau beberapa layanan.')}</p>
                                <div className="booking-service-list">
                                  {services.map((service) => {
                                    const Icon = serviceIconById[service.id] ?? Wrench
                                    const selected = booking.service.includes(service.title)
                                    return (
                                      <motion.button type="button" className={selected ? 'booking-service selected' : 'booking-service'} aria-pressed={selected} key={service.id} onClick={() => { setBookingError(''); updateBooking('service', selected ? booking.service.filter((item) => item !== service.title) : [...booking.service, service.title]) }} whileTap={{ scale: .975 }}>
                                        <span className="service-icon-wrap"><Icon size={24} /></span><span><strong>{t(service.title)}</strong><small>{t(service.note)}</small></span>
                                        <i>{selected && <Check size={20} />}</i>
                                      </motion.button>
                                    )
                                  })}
                                </div>
                              </div>
                            )}
                            {bookingStep === 1 && (
                              <div className="mobile-form-section">
                                <h2>{t('Ceritakan kendaraanmu.')}</h2>
                                <p>{t('Supaya kami bisa menyiapkan teknisi yang tepat.')}</p>
                                <div className="mobile-field vehicle-picker no-label">
                                  <select aria-label={t('Jenis kendaraan')} className={booking.vehicleType ? '' : 'placeholder-shown'} value={booking.vehicleType} onChange={(event) => updateBooking('vehicleType', event.target.value)} required><option value="">{t('Pilih jenis kendaraan')}</option>{vehicleTypes.map((type) => <option key={type}>{t(type)}</option>)}</select>
                                  <span className="vehicle-picker-icon"><Wrench size={20} /></span>
                                </div>
                                <label className="mobile-field"><span>{t('Merek')}</span><input value={booking.brand} onChange={(event) => updateBooking('brand', event.target.value)} placeholder="Toyota" required /></label>
                                <label className="mobile-field"><span>{t('Model')}</span><input value={booking.model} onChange={(event) => updateBooking('model', event.target.value)} placeholder="Innova" required /></label>
                                <label className="mobile-field"><span>{t('Nomor polisi')}</span><input value={booking.plate} onChange={(event) => updateBooking('plate', event.target.value.toUpperCase())} placeholder="B 1234 XX" required /></label>
                                <label className="mobile-field"><span>{t('Tahun')} <small>({t('opsional')})</small></span><input inputMode="numeric" value={booking.year} onChange={(event) => updateBooking('year', event.target.value.replace(/\D/g, '').slice(0, 4))} placeholder="2022" /></label>
                              </div>
                            )}
                            {bookingStep === 2 && (
                              <div className="mobile-form-section">
                                <h2>{t('Pilih waktu yang nyaman.')}</h2>
                                <p>{t('Kami akan menghubungi untuk konfirmasi.')}</p>
                                <p className="booking-helper">{t('Jam yang sudah lewat tidak dapat dipilih. Ketersediaan slot dikonfirmasi saat booking dikirim.')}</p>
                                <label className="mobile-field"><span>{t('Nama lengkap')}</span><input autoComplete="name" value={booking.name} onChange={(event) => updateBooking('name', event.target.value)} placeholder={language === 'en' ? 'Your name' : 'Nama kamu'} required /></label>
                                <label className="mobile-field"><span>{t('Nomor WhatsApp')}</span><input autoComplete="tel" inputMode="tel" value={booking.phone} onChange={(event) => updateBooking('phone', event.target.value)} placeholder="08xx xxxx xxxx" required /></label>
                                <div className="mobile-field">
                                  <button type="button" className="booking-date-button" onClick={() => setBookingDatePickerOpen(true)} aria-label={t('Tanggal kunjungan')}>
                                    <CircleCheck size={24} /> <span>{bookingDateLabel}</span>
                                  </button>
                                </div>
                                {bookingDatePickerOpen && (
                                  <CalendarDialog
                                    value={booking.date}
                                    min={today}
                                    max={maxBookingDate}
                                    todayKey={today}
                                    weekdays={language === 'en' ? ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'] : calendarWeekdays}
                                    locale={locale}
                                    darkTheme={theme === 'dark'}
                                    onClose={() => setBookingDatePickerOpen(false)}
                                    onSelect={(key) => { updateBooking('date', key); setBookingDatePickerOpen(false) }}
                                  />
                                )}
                                <div className="mobile-field"><span>{t('Pilih jam')}</span><div className="time-slot-grid">{bookingSlots.map((slot) => <motion.button type="button" disabled={isSlotPast(slot)} className={booking.time === slot ? 'time-slot selected' : 'time-slot'} onClick={() => updateBooking('time', slot)} key={slot} whileTap={{ scale: .95 }}>{slot}</motion.button>)}</div></div>
                                <label className="mobile-field"><span>{t('Keluhan kendaraan')}</span><textarea rows={3} value={booking.complaint} onChange={(event) => updateBooking('complaint', event.target.value)} placeholder={t('Ceritakan keluhan yang dirasakan...')} required /></label>
                                {session && <p className="booking-account-note">✓ {t('Booking akan tersimpan di akun')} {session.user.email}</p>}
                                {!session && <button type="button" className="booking-account-note account-signin-link" onClick={() => changeScreen('account')}><UserRound size={18} /> {t('Masuk agar booking tersimpan di akunmu')}</button>}
                              </div>
                            )}
                            {bookingStep === 3 && (
                              <div className="mobile-form-section">
                                <h2>{t('Periksa detail booking')}</h2>
                                <p>{t('Pastikan informasi di bawah sudah benar sebelum dikirim.')}</p>
                                <div className="booking-summary-card">
                                  {([
                                    { label: 'Layanan', value: booking.service.map(t).join(', ') },
                                    { label: 'Kendaraan', value: [booking.vehicleType ? t(booking.vehicleType) : '', booking.brand.trim(), booking.model.trim()].filter(Boolean).join(' ') },
                                    { label: 'Nomor polisi', value: booking.plate.trim().toUpperCase() },
                                    { label: 'Tanggal', value: bookingDateLabel },
                                    { label: 'Jam', value: `${booking.time} WIB` },
                                    { label: 'Nama', value: booking.name.trim() },
                                    { label: 'WhatsApp', value: booking.phone.trim() },
                                    { label: 'Keluhan', value: booking.complaint.trim() },
                                    ...(session ? [{ label: 'Akun', value: session.user.email ?? '' }] : []),
                                  ]).map((row, rowIndex, rows) => (
                                    <span key={row.label} style={{ display: 'contents' }}>
                                      <span className="booking-summary-row"><span>{t(row.label)}</span><strong>{row.value}</strong></span>
                                      {(rowIndex === 0 || rowIndex === 2 || rowIndex === 6) && rowIndex < rows.length - 1 && <span className="booking-summary-divider" />}
                                    </span>
                                  ))}
                                  <button type="button" className="booking-summary-change" onClick={() => setBookingStep(0)}>{t('Ubah layanan')}</button>
                                </div>
                              </div>
                            )}
                          </motion.div>
                        </AnimatePresence>
                        {bookingError && <p className="mobile-error" role="alert">{bookingError}</p>}
                        <div className="booking-footer">
                          <div className="booking-footer-summary" aria-live="polite">
                            <strong>{booking.service.length} {language === 'en' ? 'services selected' : 'layanan dipilih'}</strong>
                          </div>
                          <button className="mobile-primary-button" type="submit" disabled={bookingBusy}>
                            {bookingBusy ? <><span className="booking-btn-spinner" aria-hidden="true" /> {t('Menyimpan...')}</> : bookingStep === 3 ? <>{t('Kirim booking')} <ArrowRight size={18} /></> : <>{t('Lanjut')} <ArrowRight size={18} /></>}
                          </button>
                        </div>
                      </form>
                    </>
                  )}
                </section>
              )}

              {screen === 'history' && (
                <section className="history-screen">
                  <div className="mobile-page-heading history-heading-top">
                    <div><span className="mobile-eyebrow">{t('PERJALANAN SERVIS')}</span><h1>{t('Status booking')}</h1></div>
                  </div>
                  <div className="status-search-card">
                    <strong>{t('Cari booking kamu')}</strong><p>{t('Gunakan kode booking atau lengkapi nomor telepon dan plat kendaraan.')}</p>
                    <form onSubmit={lookupBooking}>
                      <div className="mobile-field"><span>{t('Kode booking (opsional)')}</span><label className="status-code-input"><Search size={18} /><input value={statusCode} onChange={(event) => setStatusCode(event.target.value.toUpperCase())} placeholder="RJW-001" /></label></div>
                      <div className="mobile-field"><span>{t('Nomor telepon saat booking')}</span><input className="mobile-status-contact-input" value={statusPhone} onChange={(event) => setStatusPhone(event.target.value)} placeholder="0812 3456 7890" inputMode="tel" /></div>
                      <div className="mobile-field"><span>{t('Plat kendaraan')}</span><input className="mobile-status-contact-input" value={statusPlate} onChange={(event) => setStatusPlate(event.target.value.toUpperCase())} placeholder="B 1234 XX" /></div>
                      <button className="mobile-primary-button full-width" type="submit" disabled={statusBusy || (!statusCode.trim() && (!statusPhone.trim() || !statusPlate.trim()))}>{statusBusy ? t('Mencari...') : t('Cek status')}</button>
                    </form>
                    {statusError && <p className="mobile-error" role="alert">{statusError}</p>}
                    {statusResult && (
                      <div className="lookup-result">
                        <small>{bookingDisplayCode(statusResult)} · {statusResult.brand} {statusResult.model}</small>
                        <strong>{t(statusResult.status)}</strong>
                        <small>{new Date(`${statusResult.date}T00:00:00Z`).toLocaleDateString(locale, { timeZone: 'UTC', day: 'numeric', month: 'long', year: 'numeric' })} · {statusResult.time.slice(0, 5)} WIB</small>
                      </div>
                    )}
                  </div>
                  <div className="mobile-section-heading history-sub-heading"><div><span className="mobile-eyebrow">{t('AKUN SAYA')}</span><h2>{t('Riwayat servis')}</h2></div>{session && <span className="history-count">{bookings.length}</span>}</div>
                  {!session ? (
                    <div className="history-empty-state"><strong>{t('Simpan riwayatmu.')}</strong><p>{t('Masuk ke akun pelanggan untuk melihat booking dan statusnya di satu tempat.')}</p><button className="mobile-primary-button" onClick={() => changeScreen('account')}>{t('Masuk akun')}</button></div>
                  ) : (
                    <>
                      {bookings.length > 0 && (
                        <div className="history-filter-tools">
                          <label className="history-search-field"><Search size={18} /><input value={historyQuery} onChange={(event) => setHistoryQuery(event.target.value)} placeholder={t('Cari booking')} aria-label={t('Cari booking')} /></label>
                          <div className="history-filter-chips" role="group" aria-label={t('Filter riwayat booking')}>
                            {([['ALL', 'Semua'], ['ACTIVE', 'Aktif'], ['COMPLETED', 'Selesai'], ['CANCELLED', 'Dibatalkan']] as const).map(([value, label]) => (
                              <button type="button" key={value} aria-pressed={historyFilter === value} className={historyFilter === value ? 'history-filter-chip selected' : 'history-filter-chip'} onClick={() => setHistoryFilter(value)}>{t(label)}</button>
                            ))}
                          </div>
                        </div>
                      )}
                      {bookings.length === 0 ? (
                        <div className="history-empty-state"><strong>{t('Belum ada riwayat servis')}</strong><p>{t('Booking pertamamu akan muncul di halaman ini.')}</p><button className="mobile-primary-button" onClick={() => changeScreen('booking')}>{t('Buat booking')}</button></div>
                      ) : filteredBookings.length === 0 ? (
                        <div className="history-empty-state"><strong>{t('Tidak ada booking yang cocok')}</strong><p>{t('Ubah kata pencarian atau pilih filter lain.')}</p><button className="mobile-primary-button" onClick={() => { setHistoryQuery(''); setHistoryFilter('ALL') }}>{t('Hapus pencarian')}</button></div>
                      ) : (
                        <div className="booking-history-list">{filteredBookings.map((item, index) => <motion.div key={item.id} initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} transition={{ delay: index * .04 }}><BookingCard booking={item} language={language} /></motion.div>)}</div>
                      )}
                    </>
                  )}
                  {accountError && <p className="mobile-error" role="alert">{accountError}</p>}
                  <div className="history-footer-card"><Wrench size={24} /><div><strong>NEW RAJAWALI MOTOR · Kebumen</strong><small>{WORKSHOP_ADDRESS}</small></div><a href={WORKSHOP_MAPS_URL} target="_blank" rel="noreferrer">{t('Peta')}</a></div>
                </section>
              )}

              {screen === 'account' && (
                <section className="account-screen">
                  <div className="mobile-page-heading"><div><span className="mobile-eyebrow">{t('AKUN PELANGGAN')}</span><h1>{t('Akun saya')}</h1></div><span className="page-heading-icon"><UserRound size={20} /></span></div>
                  {!authLoading && !session && (
                    <label className="mobile-field mobile-account-language">
                      <span>{language === 'en' ? 'Language' : 'Bahasa'}</span>
                      <select
                        aria-label={t('Pilih bahasa')}
                        value={language}
                        onChange={(event) => setLanguage(event.target.value === 'en' ? 'en' : 'id')}
                      >
                        <option value="id">ID — Indonesia</option>
                        <option value="en">EN — English</option>
                      </select>
                    </label>
                  )}
                  {authLoading ? (
                    <div className="account-loading"><span className="loading-spinner" /> {t('Memeriksa akun...')}</div>
                  ) : session ? (
                    <>
                      <div className="account-segmented" role="tablist" aria-label={t('Navigasi akun')}>
                        {([
                          ['profil', 'Profil', UserRound],
                          ['pembayaran', 'Pembayaran', WalletCards],
                          ['pengaturan', 'Pengaturan', Settings],
                        ] as const).map(([tab, label, Icon]) => (
                          <button
                            key={tab}
                            type="button"
                            role="tab"
                            aria-selected={accountTab === tab}
                            className={accountTab === tab ? 'account-segment active' : 'account-segment'}
                            onClick={() => changeAccountTab(tab)}
                          >
                            {accountTab === tab && (
                              <motion.span
                                className="account-segment-indicator"
                                layoutId="account-segment-indicator"
                                transition={{ type: 'spring', stiffness: 420, damping: 34 }}
                              />
                            )}
                            <span className="account-segment-label"><Icon size={15} /> {t(label)}</span>
                          </button>
                        ))}
                      </div>
                      <motion.div
                        className="account-tab-panel"
                        key={accountTab}
                        role="tabpanel"
                        drag="x"
                        dragDirectionLock
                        dragConstraints={{ left: 0, right: 0 }}
                        dragElastic={0.12}
                        onDragEnd={(_event, info) => {
                          const index = accountTabOrder.indexOf(accountTab)
                          if (info.offset.x < -56 && index < accountTabOrder.length - 1) changeAccountTab(accountTabOrder[index + 1])
                          else if (info.offset.x > 56 && index > 0) changeAccountTab(accountTabOrder[index - 1])
                        }}
                        initial={{ opacity: 0, x: 10 }}
                        animate={{ opacity: 1, x: 0 }}
                        transition={{ duration: 0.18, ease: 'easeOut' }}
                        style={{ touchAction: 'pan-y' }}
                      >
                      {accountTab === 'profil' && (
                    <div className="signed-in-card">
                      <div className="profile-summary">
                        {pendingProfileAvatarUrl || profileAvatarUrl
                          ? <img className="signed-in-avatar-image" src={pendingProfileAvatarUrl || profileAvatarUrl} alt={t('Avatar profil pelanggan')} />
                          : <div className="signed-in-avatar">{profileName.trim().charAt(0).toUpperCase() || <UserRound size={26} />}</div>}
                        <div>
                          <span className="mobile-eyebrow">{t('MASUK SEBAGAI')}</span>
                          <h2>{profileName || session.user.email}</h2>
                          <small>{session.user.email}</small>
                        </div>
                      </div>
                      <form className="mobile-profile-form" onSubmit={saveCustomerProfile}>
                        <label>{t('Nama lengkap')}<input value={profileName} onChange={(event) => setProfileName(event.target.value)} maxLength={120} required /></label>
                        <label>{t('Nomor telepon')}<input value={profilePhone} onChange={(event) => setProfilePhone(event.target.value)} inputMode="tel" maxLength={30} /></label>
                        <FileUploadField
                          label={profileBusy ? t('Mengunggah avatar...') : t('Pilih avatar')}
                          accept="image/jpeg,image/png,image/webp"
                          busy={profileBusy}
                          disabled={profileBusy}
                          previewUrl={pendingProfileAvatarUrl || undefined}
                          onPickerStart={startFilePicker}
                          onPickerEnd={releaseFilePickerGuard}
                          onFileSelect={(file) => selectCustomerAvatar(file)}
                        />
                        {pendingProfileAvatar && (
                            <div className="mobile-profile-avatar-actions">
                            <small>{language === 'en' ? 'New photo selected' : 'Foto baru dipilih'}</small>
                            <button type="button" className="text-button" onClick={() => { setPendingProfileAvatar(null); setPendingProfileAvatarUrl('') }} disabled={profileBusy}>
                              {language === 'en' ? 'Cancel photo selection' : 'Batalkan pilihan foto'}
                            </button>
                          </div>
                        )}
                        {profileAvatarPath && !pendingProfileAvatar && (
                          <button type="button" className="text-button" onClick={() => { void removeCustomerAvatar() }} disabled={profileBusy}>
                            {language === 'en' ? 'Remove profile photo' : 'Hapus foto profil'}
                          </button>
                        )}
                        <button className="mobile-secondary-button full-width" type="submit" disabled={profileBusy}>
                          {profileBusy
                            ? (language === 'en' ? 'Saving...' : 'Menyimpan...')
                            : (pendingProfileAvatar
                              ? (language === 'en' ? 'Save profile and photo' : 'Simpan profil dan foto')
                              : t('Simpan profil'))}
                        </button>
                      </form>
                      {profileNotice && <p className="mobile-notice" role="status">{profileNotice}</p>}
                      <p>{t('Booking setelah login akan otomatis tersimpan di akun ini.')}</p>
                      <div className="account-stat-row"><span><CalendarDays size={17} /> {t('Booking tersimpan')}</span><strong>{bookings.length}</strong></div>
                      <button className="mobile-secondary-button full-width" onClick={() => changeScreen('history')}>{t('Lihat riwayat booking')} <ArrowRight size={16} /></button>
                    </div>
                  )}
                  {accountTab === 'pembayaran' && (
                    <div className="signed-in-card mobile-payment-tab">
                      <div className="mobile-invoice-section">
                        <div className="mobile-section-heading"><div><span className="mobile-eyebrow">{t('PEMBAYARAN')}</span><h2>{t('Tagihan & invoice')}</h2></div><WalletCards size={19} /></div>
                        <p className="mobile-payment-note">{t('Instruksi pembayaran hanya berlaku untuk transaksi yang bersangkutan.')}</p>
                        {paymentActionNotice && <p className="mobile-notice" role="status">{paymentActionNotice}</p>}
                        {proposalNotice && <p className="mobile-notice" role="status">{proposalNotice}</p>}
                        {proposalError && <p className="mobile-error" role="alert">{proposalError}</p>}
                        {accountError && <p className="mobile-error" role="alert">{accountError}</p>}
                        {transactionEntries.length ? transactionEntries.map((entry) => (
                          <CustomerTransactionCard
                            key={entry.key}
                            entry={entry}
                            booking={bookings.find((item) => item.id === (entry.invoice?.booking_id ?? entry.proposal?.booking_id))}
                            items={entry.invoice ? invoiceItems.filter((item) => item.invoice_id === entry.invoice?.id) : []}
                            payments={entry.invoice ? invoicePayments.filter((payment) => payment.invoice_id === entry.invoice?.id && payment.status !== 'voided') : []}
                            proofs={entry.invoice ? paymentProofs.filter((proof) => proof.invoice_id === entry.invoice?.id) : []}
                            instruction={instructionFor({ invoiceId: entry.invoice?.id, proposalId: entry.proposal?.id })}
                            language={language}
                            locale={locale}
                            busy={Boolean((entry.invoice && paymentBusyInvoiceId === entry.invoice.id) || (entry.proposal && proposalBusyId === entry.proposal.id))}
                            expanded={expandedTransactionKey === entry.key}
                            onToggleDetail={() => setExpandedTransactionKey((current) => current === entry.key ? '' : entry.key)}
                            onPayNow={() => setExpandedTransactionKey(entry.key)}
                            onRespondProposal={(decision) => { if (entry.proposal) void respondToProposal(entry.proposal, decision) }}
                            onConfirmUnpaid={() => { if (entry.proposal) void confirmProposalUnpaid(entry.proposal) }}
                            onSubmitProposalProof={(amount, transactionAt, file, note, onProgress) => entry.proposal
                              ? submitProposalProof(entry.proposal, amount, transactionAt, file, note, onProgress)
                              : Promise.resolve(false)}
                            onSubmitInvoiceProof={(method, amount, transactionAt, file, note, onProgress) => entry.invoice
                              ? submitPaymentProof(entry.invoice.id, amount, method, transactionAt, file, note, onProgress)
                              : Promise.resolve(false)}
                            onPayMidtrans={() => { if (entry.invoice) void requestInvoicePayment(entry.invoice, 'midtrans') }}
                            onPrint={() => { if (entry.invoice) printCustomerInvoice(entry.invoice, entry.proposal, bookings.find((item) => item.id === entry.invoice?.booking_id)) }}
                            onFilePickerStart={startFilePicker}
                            onFilePickerEnd={releaseFilePickerGuard}
                          />
                        )) : <p className="mobile-invoice-empty">{t('Tagihan servis akan muncul di sini setelah dibuat oleh bengkel.')}</p>}
                      </div>
                    </div>
                  )}
                  {accountTab === 'pengaturan' && (
                    <div className="signed-in-card mobile-settings-tab">
                      <label className="mobile-field mobile-account-language">
                        <span>{language === 'en' ? 'Language' : 'Bahasa'}</span>
                        <select
                          aria-label={t('Pilih bahasa')}
                          value={language}
                          onChange={(event) => setLanguage(event.target.value === 'en' ? 'en' : 'id')}
                        >
                          <option value="id">ID — Indonesia</option>
                          <option value="en">EN — English</option>
                        </select>
                      </label>
                      <div className="account-setting-row">
                        <span>{t('Tampilan')}</span>
                        <button type="button" className="mobile-secondary-button" onClick={() => setTheme((current) => current === 'dark' ? 'light' : 'dark')}>
                          {theme === 'dark' ? <Sun size={15} /> : <Moon size={15} />}
                          {t(theme === 'dark' ? 'Mode terang' : 'Mode gelap')}
                        </button>
                      </div>
                      <div className="account-setting-links">
                        <a href="/privacy.html">{t('Privacy Policy')}</a>
                        <a href="/privacy.html#penghapusan-akun">{t('Penghapusan Akun')}</a>
                      </div>
                      <button className="account-signout" onClick={() => { void signOut() }}><LogOut size={16} /> {t('Keluar dari akun')}</button>
                      <div className="mobile-account-delete-zone">
                        <strong>{t('Hapus akun')}</strong>
                        <p>{t('Menghapus akun bersifat permanen. Profil, kendaraan tersimpan, dan foto profil dihapus atau dianonimkan menjadi “Pengguna Terhapus”; riwayat booking, invoice, dan pembayaran yang wajib disimpan tetap dipertahankan tanpa tautan akun.')}</p>
                        <p><a href="/privacy.html">{t('Privacy Policy')}</a> · <a href="/privacy.html#penghapusan-akun">{t('Penghapusan Akun')}</a></p>
                        {!confirmingAccountDelete ? (
                          <button type="button" className="account-signout mobile-account-delete-button" onClick={() => setConfirmingAccountDelete(true)}>{t('Hapus akun')}</button>
                        ) : (
                          <div className="mobile-account-delete-actions">
                            <p>{t('Tindakan ini tidak dapat dibatalkan. Lanjutkan menghapus akun Anda?')}</p>
                            {accountError && <p className="mobile-error" role="alert">{accountError}</p>}
                            <button type="button" className="mobile-primary-button full-width mobile-account-delete-confirm" disabled={accountDeleteBusy} onClick={() => { void requestAccountDeletion() }}>
                              {accountDeleteBusy ? t('Memproses...') : t('Ya, hapus akun saya')}
                            </button>
                            <button type="button" className="text-button" disabled={accountDeleteBusy} onClick={() => setConfirmingAccountDelete(false)}>{t('Batal')}</button>
                          </div>
                        )}
                      </div>
                    </div>
                  )}
                  </motion.div>
                </>
                  ) : (
                    <div className="mobile-auth-card">
                      <div className="auth-icon"><UserRound size={24} /></div>
                      <h2>{t(accountMode === 'signup' ? 'Buat akun pelanggan' : 'Selamat datang kembali')}</h2>
                      <p>{t(accountMode === 'signup' ? 'Pantau booking servis dan statusnya kapan saja.' : 'Masuk untuk melihat riwayat booking servis kamu.')}</p>
                      <form onSubmit={submitAccount}>
                        <label className="mobile-field"><span>Email</span><div className="field-with-icon"><Mail size={17} /><input type="email" autoComplete="email" value={accountEmail} onChange={(event) => setAccountEmail(event.target.value)} placeholder="nama@email.com" required /></div></label>
                        <label className="mobile-field"><span>{t('Password')}</span><input type="password" autoComplete={accountMode === 'signup' ? 'new-password' : 'current-password'} minLength={8} value={accountPassword} onChange={(event) => setAccountPassword(event.target.value)} placeholder={t('Minimal 8 karakter')} required /></label>
                        {accountError && <p className="mobile-error" role="alert">{accountError}</p>}
                        {accountNotice && <p className="mobile-notice" role="status">{accountNotice}</p>}
                        <button className="mobile-primary-button full-width" type="submit" disabled={accountBusy}>{accountBusy ? t('Memproses...') : accountMode === 'signup' ? t('Buat akun') : t('Masuk')} <ArrowRight size={17} /></button>
                      </form>
                      {accountMode === 'login' && <button type="button" className="auth-forgot" disabled={accountBusy} onClick={() => { void requestPasswordReset() }}>{t('Lupa password?')}</button>}
                      {accountMode === 'login' && <button className="mobile-google-button" disabled={accountBusy} onClick={() => { void signInWithGoogle() }}><b>G</b> {t('Lanjutkan dengan Google')}</button>}
                      <button className="auth-switch" onClick={() => { setAccountMode(accountMode === 'login' ? 'signup' : 'login'); setAccountError(''); setAccountNotice('') }}>
                        {t(accountMode === 'signup' ? 'Sudah punya akun? Masuk' : 'Belum punya akun? Daftar')}
                      </button>
                      <div className="auth-security-note"><ShieldCheck size={15} /> {t('Data pelanggan terlindungi.')}</div>
                      <p className="mobile-privacy-note">{t('Dengan masuk atau membuat akun, Anda menyetujui')} <a href="/privacy.html">{t('Privacy Policy')}</a> {t('kami, termasuk ketentuan')} <a href="/privacy.html#penghapusan-akun">{t('Penghapusan Akun')}</a>.</p>
                    </div>
                  )}
                  <div className="mobile-help-card"><MessageCircle size={18} /><div><strong>{t('Perlu bantuan?')}</strong><small>{t('Hubungi tim NEW RAJAWALI MOTOR via WhatsApp.')}</small></div><a href={`https://wa.me/${customerServiceWhatsapp}`} target="_blank" rel="noreferrer" aria-label="Chat WhatsApp"><ArrowRight size={16} /></a></div>
                </section>
              )}

              {screen === 'chat' && (
                <section className="mobile-chat-screen">
                  {chatMode === 'admin' ? (
                    session ? (
                      <CustomerSupportChat userId={session.user.id} t={t} locale={locale} darkTheme={theme === 'dark'} onBack={() => setChatMode('assistant')} />
                    ) : (
                      <>
                        <div className="support-head-row">
                          <button type="button" className="chat-back-link" onClick={() => setChatMode('assistant')}>{t('Kembali')}</button>
                          <div><span className="mobile-eyebrow">{t('CHAT ADMIN')}</span><h1>{t('Bantuan langsung NEW RAJAWALI MOTOR')}</h1></div>
                        </div>
                        <div className="chat-guest-card">
                          <strong>{t('Masuk untuk chat langsung')}</strong>
                          <p>{t('Percakapan langsung dengan admin tersedia setelah masuk agar riwayat pesan tersimpan aman.')}</p>
                          <button type="button" className="mobile-primary-button full-width" onClick={() => changeScreen('account')}>{t('Masuk / buat akun')}</button>
                        </div>
                      </>
                    )
                  ) : (
                    <>
                      <div className="chat-faq-head">
                        <span className="mobile-eyebrow">{t('ASISTEN NEW RAJAWALI MOTOR')}</span>
                        <h1>{t('Ada yang bisa dibantu?')}</h1>
                        <p>{t('Tanyakan servis, booking, atau cara menggunakan aplikasi.')}</p>
                      </div>
                      <button type="button" className="native-outline-button" onClick={() => setChatMode('admin')}>{t('Chat langsung dengan admin')}</button>
                      {!session && (
                        <div className="chat-guest-card">
                          <strong>{t('FAQ siap menjawab tanpa login')}</strong>
                          <p>{t('Masuk untuk chat langsung dengan admin. WhatsApp juga tetap tersedia.')}</p>
                          <button type="button" className="mobile-primary-button full-width" onClick={() => changeScreen('account')}>{t('Masuk / buat akun')}</button>
                          <a className="native-outline-button" href={`https://wa.me/${customerServiceWhatsapp}`} target="_blank" rel="noreferrer">{t('Hubungi admin')}</a>
                        </div>
                      )}
                      <div className="mobile-chat-thread faq-thread" aria-live="polite" ref={chatThreadRef}>
                        {chatMessages.length === 0 ? (
                          <>
                            <div className="mobile-chat-message assistant">
                              <p>{t('Halo! Saya asisten NEW RAJAWALI MOTOR. Saya bisa membantu pertanyaan umum. Untuk harga, ketersediaan jadwal, atau status kendaraan yang spesifik, saya akan arahkan ke admin.')}</p>
                            </div>
                            <div className="faq-quick-prompts">
                              {['Servis apa saja yang tersedia?', 'Bagaimana cara membuat booking?', 'Metode pembayaran apa yang tersedia?'].map((prompt) => (
                                <button key={prompt} type="button" className="faq-quick-prompt" onClick={() => { sendChat(prompt) }}>{t(prompt)}</button>
                              ))}
                            </div>
                          </>
                        ) : chatMessages.map((message, index) => (
                          <div className={`mobile-chat-message ${message.role}`} key={`${index}-${message.role}`}>
                            <p>{message.content}</p>
                            {typeof message.at === 'number' && (
                              <time dateTime={new Date(message.at).toISOString()}>
                                {new Intl.DateTimeFormat(locale, { hour: '2-digit', minute: '2-digit' }).format(message.at)}
                              </time>
                            )}
                          </div>
                        ))}
                      </div>
                      <form className="chat-composer-row" onSubmit={submitChat}>
                        <textarea
                          id="mobile-chat-input"
                          aria-label={t('Tulis pesan')}
                          value={chatInput}
                          onChange={(event) => setChatInput(event.target.value)}
                          placeholder={t('Tulis pesan')}
                          maxLength={1000}
                          rows={1}
                        />
                        <button className="mobile-primary-button" type="submit" disabled={!chatInput.trim()}>{t('Kirim')}</button>
                      </form>
                      <div className="mobile-help-card"><MessageCircle size={18} /><div><strong>{t('Butuh bantuan langsung?')}</strong><small>{t('Hubungi admin NEW RAJAWALI MOTOR via WhatsApp.')}</small></div><a href={`https://wa.me/${customerServiceWhatsapp}`} target="_blank" rel="noreferrer" aria-label="Chat WhatsApp"><ArrowRight size={16} /></a></div>
                    </>
                  )}
                </section>
              )}
            </motion.main>
          </AnimatePresence>

          <nav className="mobile-tabbar" aria-label="Navigasi aplikasi">
            <TabButton label={t('Beranda')} active={screen === 'home' || screen === 'service'} onClick={() => changeScreen('home')}><Home size={20} /></TabButton>
            <TabButton label={t('Booking')} active={screen === 'booking'} onClick={() => changeScreen('booking')}><CircleCheck size={20} /></TabButton>
            <TabButton label={t('Riwayat')} active={screen === 'history'} onClick={() => changeScreen('history')}><History size={20} /></TabButton>
            <TabButton label={t('Chat')} active={screen === 'chat'} onClick={() => changeScreen('chat')}><MessageCircle size={20} /></TabButton>
            <TabButton label={t('Akun')} active={screen === 'account'} onClick={() => changeScreen('account')}><UserRound size={20} /></TabButton>
          </nav>
          <span className="mobile-safe-area" />
        </div>
      </div>
    </MotionConfig>
  ), language)
}

function CustomerTransactionCard({
  entry,
  booking,
  items,
  payments,
  proofs,
  instruction,
  language,
  locale,
  busy,
  expanded,
  onToggleDetail,
  onPayNow,
  onRespondProposal,
  onConfirmUnpaid,
  onSubmitProposalProof,
  onSubmitInvoiceProof,
  onPayMidtrans,
  onPrint,
  onFilePickerStart,
  onFilePickerEnd,
}: {
  entry: CustomerTransactionEntry
  booking: Booking | undefined
  items: InvoiceItem[]
  payments: InvoicePayment[]
  proofs: PaymentProof[]
  instruction: PaymentInstruction | undefined
  language: 'id' | 'en'
  locale: string
  busy: boolean
  expanded: boolean
  onToggleDetail: () => void
  onPayNow: () => void
  onRespondProposal: (decision: 'accepted' | 'declined') => void
  onConfirmUnpaid: () => void
  onSubmitProposalProof: (amount: string, transactionAt: string, file: File, note: string, onProgress?: (percent: number) => void) => Promise<boolean>
  onSubmitInvoiceProof: (method: string, amount: string, transactionAt: string, file: File, note: string, onProgress?: (percent: number) => void) => Promise<boolean>
  onPayMidtrans: () => void
  onPrint: () => void
  onFilePickerStart: () => void
  onFilePickerEnd: () => void
}) {
  const t = (text: string) => translateUi(text, language)
  const { invoice, proposal } = entry
  const [showProposalProof, setShowProposalProof] = useState(false)
  const formatRupiah = (value: number) => `Rp ${Number(value || 0).toLocaleString(locale)}`

  const total = invoice ? Number(invoice.amount) : Number(proposal?.amount ?? 0)
  const paid = invoice
    ? calculatePaidForInvoice(invoice, payments)
    : proposal
      ? (proposal.admin_payment_status === 'paid' || proposal.payment_status === 'verified'
          ? Number(proposal.amount)
          : 0)
      : 0
  const remaining = Math.max(0, total - paid)
  const overdue = remaining > 0
    && Boolean(invoice?.due_at ?? proposal?.due_at)
    && new Date((invoice?.due_at ?? proposal?.due_at) as string).getTime() < Date.now()
    && !(invoice && ['Dibatalkan', 'Gagal', 'Refund', 'Dibayar'].includes(invoice.payment_status))
  const statusText = overdue
    ? t('Jatuh tempo')
    : invoice
    ? invoice.payment_status
    : proposal?.status === 'sent'
      ? t('Menunggu persetujuan')
      : proposal?.status === 'accepted'
        ? paymentStatusLabel(proposal.payment_status, language)
        : proposal?.status === 'declined'
          ? t('Ditolak')
          : proposal?.status === 'invoiced'
            ? t('Invoice diterbitkan')
            : proposal?.status ?? ''
  const statusTone = invoice
    ? ['Dibatalkan', 'Gagal', 'Refund'].includes(invoice.payment_status)
      ? 'danger'
      : invoice.payment_status === 'Dibayar'
        ? 'success'
        : 'warning'
    : proposal?.status === 'declined'
      ? 'danger'
      : paid > 0 || proposal?.payment_status === 'verified'
        ? 'success'
        : 'warning'

  const instructionMethod = instruction?.method ?? proposal?.payment_method ?? ''
  const instructionLabel = instructionMethod === 'qris'
    ? 'QRIS'
    : instructionMethod === 'midtrans'
      ? t('Pembayaran online')
      : manualPaymentMethodLabels[instructionMethod] ?? instruction?.provider_name ?? ''
  const hasInstruction = Boolean(
    instruction ||
    proposal?.payment_instructions ||
    (proposal?.payment_method === 'qris' && proposal?.qris_image_url),
  )
  const pendingManual = payments.some((payment) => payment.provider == null && payment.status === 'pending')
  const hasPendingProof = proofs.some((proof) => proof.status === 'pending')
  const dueDate = invoice?.due_at ?? proposal?.due_at
  const description = invoice?.description ?? proposal?.description ?? ''
  const transactionNumber = invoice?.invoice_number
    ?? (proposal ? `PROP-${proposal.id.slice(0, 8).toUpperCase()}` : '')

  const displayItems = proposal?.items?.length
    ? proposal.items.map((item, index) => ({
        key: `proposal-${index}`,
        label: item.description,
        meta: `${Number(item.quantity).toLocaleString(locale)} × ${formatRupiah(item.unit_price)}`,
        amount: Number(item.quantity) * Number(item.unit_price),
      }))
    : items.map((item) => ({
        key: item.id,
        label: item.description,
        meta: `${Number(item.quantity).toLocaleString(locale)} × ${formatRupiah(item.unit_price)}`,
        amount: Number(item.line_total),
      }))

  const genericFileName = (path: string, label: string) => {
    const extension = paymentFileExtension(contentTypeFromFileName(path)) ?? 'pdf'
    return `${label}.${extension}`
  }

  const instructionBlock = (
    <div className="transaction-instruction">
      <strong>{t('Instruksi pembayaran')}</strong>
      {hasInstruction ? (
        <>
          {instructionLabel && <span className="transaction-instruction-method">{instructionLabel}</span>}
          {instruction?.provider_name && <small>{instruction.provider_name}</small>}
          {instruction?.account_number && <b className="transaction-account-number">{instruction.account_number}</b>}
          {instruction?.account_name && <small>{t('Atas nama')} {instruction.account_name}</small>}
          {instruction?.amount != null && <small>{t('Nominal')}: {formatRupiah(Number(instruction.amount))}</small>}
          {instruction?.notes && <small>{instruction.notes}</small>}
          {instruction?.attachment_path && (
            <PaymentFileActions
              fileName={genericFileName(instruction.attachment_path, language === 'en' ? 'Payment instruction' : 'Instruksi pembayaran')}
              contentType={contentTypeFromFileName(instruction.attachment_path)}
              language={language}
              resolveUrl={async () => {
                const { data, error } = await supabase.storage
                  .from('payment-instruction-attachments')
                  .createSignedUrl(instruction.attachment_path as string, 60)
                if (error) throw error
                return data.signedUrl
              }}
            />
          )}
          {!instruction && proposal?.payment_instructions && <small>{proposal.payment_instructions}</small>}
          {!instruction && proposal?.payment_method === 'qris' && proposal.qris_image_url && (
            <img className="mobile-proposal-qris" src={proposal.qris_image_url} alt={t('QRIS pembayaran')} />
          )}
        </>
      ) : (
        <small className="transaction-waiting">{t('Menunggu instruksi pembayaran dari admin.')}</small>
      )}
    </div>
  )

  return (
    <article className="transaction-card">
      <header className="transaction-card-head">
        <div className="transaction-card-title">
          <span className="mobile-eyebrow">{invoice ? t('INVOICE SERVIS') : t('PENAWARAN SERVIS')}</span>
          <strong>{transactionNumber}</strong>
          <small>{description}</small>
        </div>
        <span className={`transaction-status ${statusTone}`}>{statusText}</span>
      </header>

      <div className="transaction-vehicle">
        <CarFront size={15} aria-hidden="true" />
        <span>
          {booking
            ? [booking.brand, booking.model].filter(Boolean).join(' ') || t('Kendaraan')
            : t('Kendaraan belum tercatat')}
        </span>
        {booking?.plate && <b>{booking.plate}</b>}
      </div>

      <div className="transaction-amounts">
        <div><span>{t('Total tagihan')}</span><strong>{formatRupiah(total)}</strong></div>
        <div><span>{t('Sudah dibayar')}</span><strong>{formatRupiah(paid)}</strong></div>
        <div className={remaining > 0 ? 'transaction-remaining due' : 'transaction-remaining'}>
          <span>{t('Sisa tagihan')}</span><strong>{formatRupiah(remaining)}</strong>
        </div>
      </div>

      <div className="transaction-meta-row">
        {dueDate && <span>{t('Jatuh tempo')}: {new Date(dueDate).toLocaleDateString(locale)}</span>}
        {booking && <span>{booking.service}</span>}
      </div>

      <div className="transaction-actions">
        <button type="button" className="mobile-secondary-button" onClick={onToggleDetail}>
          {expanded ? t('Tutup detail') : t('Detail')}
        </button>
        {remaining > 0 && (
          <button type="button" className="mobile-primary-button" onClick={onPayNow}>
            {t('Bayar sekarang')}
          </button>
        )}
        {invoice && (
          <button type="button" className="mobile-secondary-button" onClick={onPrint}>
            <Printer size={14} /> {t('Cetak / PDF')}
          </button>
        )}
      </div>

      {expanded && (
        <div className="transaction-detail">
          {displayItems.length > 0 && (
            <div className="transaction-items">
              <strong>{t('Rincian tagihan')}</strong>
              {displayItems.map((item) => (
                <div className="transaction-item" key={item.key}>
                  <span><small>{item.label}</small><em>{item.meta}</em></span>
                  <strong>{formatRupiah(item.amount)}</strong>
                </div>
              ))}
            </div>
          )}

          {instructionBlock}

          {invoice && remaining > 0 && (
            <div className="transaction-payment-zone">
              {instructionMethod === 'midtrans' ? (
                <button type="button" className="mobile-primary-button full-width" disabled={busy} onClick={onPayMidtrans}>
                  {busy ? t('Memproses pembayaran...') : t('Bayar aman via Midtrans')}
                  <ArrowRight size={16} />
                </button>
              ) : hasInstruction && instructionMethod ? (
                pendingManual ? (
                  <small>{t('Pembayaran manual sedang menunggu verifikasi admin.')}</small>
                ) : instructionMethod === 'bank_transfer' || instructionMethod === 'qris' ? (
                  <PaymentProofForm
                    key={`${invoice.id}-${instructionMethod}`}
                    invoiceId={invoice.id}
                    outstanding={remaining}
                    method={instructionMethod}
                    language={language}
                    busy={busy}
                    hasPendingProof={hasPendingProof}
                    onFilePickerStart={onFilePickerStart}
                    onFilePickerEnd={onFilePickerEnd}
                    onSubmit={(amount, transactionAt, file, note, onProgress) =>
                      onSubmitInvoiceProof(instructionMethod, amount, transactionAt, file, note, onProgress)}
                  />
                ) : (
                  <small>{t('Ikuti instruksi pembayaran dari admin. Hubungi admin bila perlu bantuan.')}</small>
                )
              ) : null}
            </div>
          )}

          {proposal && !invoice && (
            <>
              {proposal.status === 'sent' && (
                <>
                  <small>{t('Periksa rincian dan instruksi pembayaran sebelum menyetujui.')}</small>
                  <div className="mobile-proposal-actions">
                    <button type="button" className="mobile-secondary-button" disabled={busy} onClick={() => onRespondProposal('declined')}>{t('Tolak')}</button>
                    <button type="button" className="mobile-primary-button" disabled={busy} onClick={() => onRespondProposal('accepted')}>{t('Setujui penawaran')}</button>
                  </div>
                </>
              )}
              {proposal.status === 'accepted' && (
                <>
                  {proposal.admin_payment_status !== 'unconfirmed' ? (
                    <small>{t('Status pembayaran sudah dikonfirmasi admin:')} {paymentStatusLabel(proposal.payment_status, language)}.</small>
                  ) : proposal.payment_status === 'pending' ? (
                    <small>{t('Bukti sudah dikirim. Admin akan memeriksa sebelum invoice diterbitkan.')}</small>
                  ) : proposal.payment_status === 'verified' ? (
                    <small>{t('Pembayaran telah diverifikasi. Invoice resmi akan diterbitkan admin.')}</small>
                  ) : (
                    <>
                      {proposal.customer_payment_status !== 'unpaid' && (
                        <button type="button" className="mobile-secondary-button full-width" disabled={busy} onClick={onConfirmUnpaid}>{t('Konfirmasi belum dibayar')}</button>
                      )}
                      <button type="button" className="mobile-secondary-button full-width" disabled={busy} onClick={() => setShowProposalProof((value) => !value)}>
                        {showProposalProof ? t('Tutup kirim bukti') : t('Konfirmasi sudah dibayar · kirim bukti')}
                      </button>
                      {showProposalProof && (
                        <PaymentProofForm
                          invoiceId={proposal.id}
                          outstanding={Number(proposal.amount)}
                          method={proposal.payment_method}
                          language={language}
                          busy={busy}
                          hasPendingProof={proposal.payment_status === 'pending'}
                          onFilePickerStart={onFilePickerStart}
                          onFilePickerEnd={onFilePickerEnd}
                          onSubmit={onSubmitProposalProof}
                        />
                      )}
                    </>
                  )}
                </>
              )}
              {proposal.reviewer_note && <p className="mobile-error" role="status">{t('Catatan admin:')} {proposal.reviewer_note}</p>}
              {proposal.customer_note && <small>{t('Catatan Anda:')} {proposal.customer_note}</small>}
              {proposal.proof_object_path && (
                <PaymentFileActions
                  fileName={genericFileName(proposal.proof_object_path, language === 'en' ? 'Payment proof' : 'Bukti pembayaran')}
                  contentType={contentTypeFromFileName(proposal.proof_object_path)}
                  language={language}
                  resolveUrl={async () => {
                    const { data, error } = await supabase.storage
                      .from('payment-proofs')
                      .createSignedUrl(proposal.proof_object_path as string, 60)
                    if (error) throw error
                    return data.signedUrl
                  }}
                />
              )}
              {(proposal.attachments || []).map((attachment) => (
                <div className="mobile-proposal-attachment" key={attachment.path}>
                  <PaymentFileActions
                    fileName={genericFileName(attachment.path, language === 'en' ? 'Attachment' : 'Lampiran')}
                    contentType={attachment.content_type}
                    language={language}
                    resolveUrl={async () => {
                      const { data, error } = await supabase.storage
                        .from('billing-attachments')
                        .createSignedUrl(attachment.path, 60)
                      if (error) throw error
                      return data.signedUrl
                    }}
                  />
                </div>
              ))}
            </>
          )}

          {invoice && payments.length > 0 && (
            <div className="mobile-invoice-detail">
              <strong>{t('Riwayat pembayaran')}</strong>
              {payments.map((payment) => (
                <div className="mobile-invoice-proof" key={payment.id}>
                  <small>{new Date(payment.created_at).toLocaleDateString(locale)} · {formatRupiah(Number(payment.amount))} · {manualPaymentMethodLabels[payment.payment_method] ?? payment.payment_method} · {paymentStatusLabel(payment.status, language)}</small>
                  {payment.receipt_object_path && (
                    <PaymentFileActions
                      fileName={genericFileName(payment.receipt_object_path, language === 'en' ? 'Payment receipt' : 'Bukti pembayaran')}
                      contentType={contentTypeFromFileName(payment.receipt_object_path)}
                      language={language}
                      resolveUrl={async () => {
                        const { data, error } = await supabase.storage
                          .from('payment-proofs')
                          .createSignedUrl(payment.receipt_object_path as string, 60)
                        if (error) throw error
                        return data.signedUrl
                      }}
                    />
                  )}
                </div>
              ))}
            </div>
          )}

          {invoice && proofs.filter((proof) => proof.status !== 'verified').length > 0 && (
            <div className="mobile-invoice-detail">
              <strong>{t('Bukti pembayaran')}</strong>
              {proofs.filter((proof) => proof.status !== 'verified').map((proof) => (
                <div className="mobile-invoice-proof" key={proof.id}>
                  <small>
                    {new Date(proof.transaction_at).toLocaleString(locale)} · {formatRupiah(Number(proof.amount))} · {customerPaymentMethodLabels[proof.payment_method] ?? proof.payment_method} · {paymentStatusLabel(proof.status, language)}
                    {proof.reviewer_note ? ` · ${t('Catatan admin:')} ${proof.reviewer_note}` : ''}
                  </small>
                  <PaymentFileActions
                    fileName={genericFileName(proof.object_path, language === 'en' ? 'Payment proof' : 'Bukti pembayaran')}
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
                </div>
              ))}
            </div>
          )}
        </div>
      )}
    </article>
  )
}

function PaymentProofForm({
  invoiceId,
  outstanding,
  method,
  language,
  busy,
  hasPendingProof,
  onFilePickerStart,
  onFilePickerEnd,
  onSubmit,
}: {
  invoiceId: string
  outstanding: number
  method: string
  language: 'id' | 'en'
  busy: boolean
  hasPendingProof: boolean
  onFilePickerStart: () => void
  onFilePickerEnd: () => void
  onSubmit: (amount: string, transactionAt: string, file: File, note: string, onProgress?: (percent: number) => void) => Promise<boolean>
}) {
  const draftKey = `invoice:${invoiceId}`
  const [amount, setAmount] = useState(() => {
    try {
      const saved = JSON.parse(sessionStorage.getItem(`rajawalimotor-proof-fields-${invoiceId}`) || 'null') as { amount?: string } | null
      return saved?.amount ?? String(Math.round(outstanding))
    } catch {
      return String(Math.round(outstanding))
    }
  })
  const [transactionAt, setTransactionAt] = useState(() => {
    try {
      const saved = JSON.parse(sessionStorage.getItem(`rajawalimotor-proof-fields-${invoiceId}`) || 'null') as { transactionAt?: string } | null
      if (saved?.transactionAt) return saved.transactionAt
    } catch {
      return new Date(Date.now() - new Date().getTimezoneOffset() * 60_000).toISOString().slice(0, 16)
    }
    const now = new Date(Date.now() - new Date().getTimezoneOffset() * 60_000)
    return now.toISOString().slice(0, 16)
  })
  const [note, setNote] = useState(() => {
    try {
      const saved = JSON.parse(sessionStorage.getItem(`rajawalimotor-proof-fields-${invoiceId}`) || 'null') as { note?: string } | null
      return saved?.note ?? ''
    } catch {
      return ''
    }
  })
  const [file, setFile] = useState<File | null>(null)
  const [previewUrl, setPreviewUrl] = useState('')
  const [fileDraftError, setFileDraftError] = useState('')
  const [uploadProgress, setUploadProgress] = useState<number | null>(null)
  const fileInputRef = useRef<HTMLInputElement>(null)

  useEffect(() => () => {
    if (previewUrl) URL.revokeObjectURL(previewUrl)
  }, [previewUrl])

  useEffect(() => {
    try {
      sessionStorage.setItem(`rajawalimotor-proof-fields-${invoiceId}`, JSON.stringify({ amount, transactionAt, note }))
    } catch (error) {
      console.error('Payment form draft could not be saved.', error)
    }
  }, [amount, invoiceId, note, transactionAt])

  useEffect(() => {
    let active = true
    void loadPaymentProofDraft(draftKey).then((savedFile) => {
      if (!active || !savedFile) return
      setFile(savedFile)
      setPreviewUrl(savedFile.type.startsWith('image/') ? URL.createObjectURL(savedFile) : '')
    }).catch((error: unknown) => {
      if (active) setFileDraftError(error instanceof Error ? error.message : 'Draft bukti tidak dapat dipulihkan.')
    })
    return () => { active = false }
  }, [draftKey])

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!file) {
      setFileDraftError(language === 'en' ? 'Choose a proof file before submitting.' : 'Pilih file bukti sebelum mengirim.')
      return
    }
    setUploadProgress(0)
    let submitted = false
    try {
      submitted = await onSubmit(amount, transactionAt, file, note, setUploadProgress)
    } finally {
      setUploadProgress(null)
    }
    if (file && submitted) {
      try {
        await removePaymentProofDraft(draftKey)
        sessionStorage.removeItem(`rajawalimotor-proof-fields-${invoiceId}`)
        setFile(null)
        setNote('')
        setPreviewUrl('')
        if (fileInputRef.current) fileInputRef.current.value = ''
      } catch (error) {
        setFileDraftError(error instanceof Error ? error.message : 'Draft bukti terkirim tetapi gagal dibersihkan.')
      }
    }
  }

  if (hasPendingProof) {
    return localizeUiNode(<small>Bukti sudah dikirim dan sedang menunggu verifikasi admin.</small>, language)
  }

  return localizeUiNode((
    <form className="mobile-payment-proof-form" onSubmit={(event) => { void submit(event) }}>
      <label>Nominal yang dibayar (Rp)
        <input type="number" inputMode="numeric" min="1" max={Math.round(outstanding)} step="1" value={amount} onChange={(event) => setAmount(event.target.value)} required />
      </label>
      <label>Tanggal dan waktu transaksi
        <input type="datetime-local" value={transactionAt} onChange={(event) => setTransactionAt(event.target.value)} required />
      </label>
      <FileUploadField
        label="Foto atau PDF bukti (maks. 5 MB)"
        accept="image/jpeg,image/png,application/pdf"
        busy={busy}
        disabled={busy}
        hideFileName
        previewUrl={previewUrl || undefined}
        progress={uploadProgress}
        onPickerStart={onFilePickerStart}
        onPickerEnd={onFilePickerEnd}
        onFileSelect={(selectedFile) => {
          onFilePickerEnd()
          setFileDraftError('')
          setFile(selectedFile)
          const selectedType = paymentUploadContentType(selectedFile.type, selectedFile.name) ?? selectedFile.type
          setPreviewUrl(selectedType.startsWith('image/') ? URL.createObjectURL(selectedFile) : '')
          void savePaymentProofDraft(draftKey, selectedFile).catch((error: unknown) => {
            setFileDraftError(error instanceof Error ? error.message : 'Draft bukti tidak dapat disimpan.')
          })
        }}
      />
      {file && (
        <button
          type="button"
          className="mobile-secondary-button"
          onClick={() => {
            setFile(null)
            setPreviewUrl('')
            setFileDraftError('')
            if (fileInputRef.current) fileInputRef.current.value = ''
            void removePaymentProofDraft(draftKey).catch((error: unknown) => {
              setFileDraftError(error instanceof Error ? error.message : 'Draft bukti tidak dapat dihapus.')
            })
          }}
        >
          Hapus file bukti
        </button>
      )}
      {fileDraftError && <p className="mobile-error" role="alert">{fileDraftError}</p>}
      <label>Catatan (opsional)
        <input maxLength={500} value={note} onChange={(event) => setNote(event.target.value)} placeholder="Contoh: transfer dari rekening atas nama..." />
      </label>
      <small>{customerPaymentMethodLabels[method] ?? method}. Status baru menjadi lunas setelah admin memeriksa bukti dan menerima dana.</small>
      <button className="mobile-secondary-button full-width" type="submit" disabled={busy || !file}>
        {busy ? 'Mengirim bukti...' : 'Kirim Bukti Pembayaran'}
      </button>
    </form>
  ), language)
}

function PaymentSettingsView({ settings, error, language, methods }: { settings: PaymentSettings; error: string; language: 'id' | 'en'; methods?: PaymentMethodRow[] }) {
  if (methods && methods.length > 0) {
    return localizeUiNode((
      <div className="mobile-payment-details">
        {methods.map((row) => (
          <div className="mobile-payment-bank" key={row.id}>
            <strong>{row.label}</strong>
            {row.bank_name && <small>{row.bank_name}</small>}
            {row.account_number && <b>{row.account_number}</b>}
            {row.account_name && <small>Atas nama {row.account_name}</small>}
            {row.image_url && <img src={row.image_url} alt={row.label} loading="lazy" />}
            {row.instructions && <small>{row.instructions}</small>}
          </div>
        ))}
        {/* Info umum dari pengaturan tetap tampil bila belum ada di baris metode. */}
        {!methods.some((row) => row.kind === 'bank_transfer' && row.account_number) && settings.enabled_methods.includes('bank_transfer') && settings.bank_account_number && (
          <div className="mobile-payment-bank">
            <strong>{settings.bank_name}</strong>
            <b>{settings.bank_account_number}</b>
            <small>Atas nama {settings.bank_account_name}</small>
          </div>
        )}
        {!methods.some((row) => row.kind === 'qris' && row.image_url) && settings.enabled_methods.includes('qris') && settings.qris_image_url && (
          <div className="mobile-payment-qris">
            <strong>QRIS</strong>
            <img src={settings.qris_image_url} alt="QRIS pembayaran NEW RAJAWALI MOTOR" loading="lazy" />
            <PaymentFileActions
              fileName="QRIS pembayaran"
              contentType="image/jpeg"
              language={language}
              resolveUrl={() => settings.qris_image_url}
            />
          </div>
        )}
      </div>
    ), language)
  }
  if (error) return localizeUiNode(<p className="mobile-payment-note" role="alert">{error}</p>, language)

  const hasBank = settings.enabled_methods.includes('bank_transfer') && Boolean(settings.bank_account_number)
  const hasQris = settings.enabled_methods.includes('qris') && Boolean(settings.qris_image_url)
  const hasMidtrans = settings.enabled_methods.includes('midtrans')
  if (!hasBank && !hasQris && !hasMidtrans) {
    return localizeUiNode(
      <p className="mobile-payment-note">Belum ada metode pembayaran yang dipublikasikan. Hubungi admin untuk informasi.</p>,
      language,
    )
  }

  return localizeUiNode((
    <div className="mobile-payment-details">
      {hasBank && (
        <div className="mobile-payment-bank">
          <strong>{settings.bank_name}</strong>
          <b>{settings.bank_account_number}</b>
          <small>Atas nama {settings.bank_account_name}</small>
        </div>
      )}
      {hasQris && (
        <div className="mobile-payment-qris">
          <strong>QRIS</strong>
          <img src={settings.qris_image_url} alt="QRIS pembayaran NEW RAJAWALI MOTOR" loading="lazy" />
          <PaymentFileActions
            fileName="QRIS pembayaran"
            contentType="image/jpeg"
            language={language}
            resolveUrl={() => settings.qris_image_url}
          />
        </div>
      )}
      {hasMidtrans && (
        <div className="mobile-payment-bank">
          <strong>Pembayaran online</strong>
          <small>Pilih metode yang tersedia di halaman pembayaran aman Midtrans.</small>
        </div>
      )}
      {settings.instructions && <p className="mobile-payment-note">{settings.instructions}</p>}
    </div>
  ), language)
}

function TabButton({ label, active, onClick, children }: { label: string; active: boolean; onClick: () => void; children: ReactNode }) {
  return (
    <motion.button
      className={active ? 'mobile-tab active' : 'mobile-tab'}
      onClick={onClick}
      aria-current={active ? 'page' : undefined}
      whileTap={{ scale: .94 }}
      transition={{ type: 'spring', stiffness: 520, damping: 22 }}
    >
      <span className="mobile-tab-icon">{children}</span>
      <small>{label}</small>
    </motion.button>
  )
}

function OilPourAnimation({ className = '' }: { className?: string }) {
  return (
    <svg className={`oil-pour ${className}`} viewBox="0 0 48 48" fill="none" aria-hidden="true">
      <circle className="part-halo" cx="24" cy="24" r="22" />
      <g className="oil-bottle">
        <path d="M16 5h9v4l3 4v10H13V13l3-4z" fill="#1677FF" stroke="#0B3D91" strokeWidth="1.6" strokeLinejoin="round" />
        <rect x="15" y="2.5" width="11" height="4" rx="1.5" fill="#258BFF" stroke="#0B3D91" strokeWidth="1.4" />
        <path d="M16 17h10" stroke="#FFFFFF" strokeWidth="1.6" strokeLinecap="round" />
      </g>
      <path className="oil-stream" d="M27 14c2 5 2 8 1 12" stroke="#1677FF" strokeWidth="2.4" strokeLinecap="round" />
      <ellipse className="oil-drop" cx="28" cy="29" rx="2.6" ry="3.6" fill="#1677FF" />
      <path className="oil-pan" d="M9 38h30l-3.5 6h-23z" fill="#1C1C1C" stroke="#1677FF" strokeWidth="1.8" strokeLinejoin="round" />
      <path d="M15 40.5h18" stroke="#258BFF" strokeWidth="1.6" strokeLinecap="round" opacity=".8" />
    </svg>
  )
}

function ServicePartArt({ kind, className }: { kind: ServicePartKind; className: string }) {
  if (kind === 'oil-filter') return <OilPourAnimation className={`${className} svc-part-oil-filter`} />
  const illustrations: Record<ServicePartKind, ReactNode> = {
    piston: (
      <>
        <path className="part-shell" d="M16 8h16v5h-2v13a6 6 0 0 1-12 0V13h-2z" />
        <path className="part-accent" d="M18 17h12M18 21h12M18 25h12" />
        <path className="part-metal" d="M20 31v5l4 4 4-4v-5M20 11h8" />
        <path className="part-accent-fill" d="M20 5h8v3h-8z" />
      </>
    ),
    'oil-filter': (
      <>
        <path className="part-shell" d="M15 13h18l3 5v15l-3 5H15l-3-5V18z" />
        <path className="part-metal" d="M18 13V9h12v4" />
        <path className="part-accent" d="M16 21h16M16 25h16M16 29h16M16 33h16" />
        <path className="part-accent-fill" d="M37 9c0 3-4 5-4 8a4 4 0 0 0 8 0c0-3-4-5-4-8z" />
      </>
    ),
    'brake-disc': (
      <>
        <circle className="part-shell" cx="23" cy="24" r="16" />
        <circle className="part-metal" cx="23" cy="24" r="6" />
        <circle className="part-accent" cx="23" cy="24" r="11" strokeDasharray="2 4" />
        <circle className="part-accent-fill" cx="23" cy="12" r="1.5" />
        <circle className="part-accent-fill" cx="33" cy="18" r="1.5" />
        <circle className="part-accent-fill" cx="33" cy="30" r="1.5" />
        <circle className="part-accent-fill" cx="23" cy="36" r="1.5" />
        <circle className="part-accent-fill" cx="13" cy="30" r="1.5" />
        <circle className="part-accent-fill" cx="13" cy="18" r="1.5" />
      </>
    ),
    'spark-plug': (
      <>
        <path className="part-shell" d="M18 7h12v5h-2v5l4 4v6l-4 3v7h-8v-7l-4-3v-6l4-4v-5h-2z" />
        <path className="part-metal" d="M18 13h12M17 20h14M17 24h14M19 29h10" />
        <path className="part-accent" d="M21 34v5l3 3 3-3v-5" />
        <path className="part-accent-fill" d="M21 5h6v2h-6z" />
      </>
    ),
    battery: (
      <>
        <rect className="part-shell" x="11" y="14" width="27" height="27" rx="4" />
        <path className="part-metal" d="M17 14v-4h7v4M28 14v-4h7v4M16 20h7M29 20h6" />
        <path className="part-accent-fill" d="m25 21-7 11h6l-1 6 9-12h-6l2-5z" />
      </>
    ),
    shock: (
      <>
        <circle className="part-metal" cx="24" cy="7" r="4" />
        <circle className="part-metal" cx="24" cy="41" r="4" />
        <path className="part-metal" d="M24 11v27" />
        <path className="part-accent" d="m17 13 14 4-14 4 14 4-14 4 14 4-7 3" />
        <path className="part-shell" d="M20 12h8v3h-8zM20 34h8v4h-8z" />
      </>
    ),
    ac: (
      <>
        <circle className="part-shell" cx="24" cy="24" r="15" />
        <path className="part-metal" d="M24 13v22M14.5 18.5l19 11M33.5 18.5l-19 11" />
        <circle className="part-accent-fill" cx="24" cy="24" r="2.5" />
      </>
    ),
    modification: (
      <>
        <path className="part-shell" d="M10 32l3-10c.6-2 2-3 4-3h14c2 0 3.4 1 4 3l3 10v8H10z" />
        <path className="part-metal" d="M14 27h20M18 40h12" />
        <circle className="part-accent-fill" cx="16" cy="34" r="2" />
        <circle className="part-accent-fill" cx="32" cy="34" r="2" />
      </>
    ),
    paint: (
      <>
        <rect className="part-shell" x="13" y="12" width="16" height="24" rx="3" />
        <path className="part-metal" d="M29 17h7l5 4v5H29M18 22h6M18 28h6M18 36h12" />
        <circle className="part-accent-fill" cx="42" cy="16" r="1.5" />
        <circle className="part-accent-fill" cx="44" cy="21" r="1.5" />
        <circle className="part-accent-fill" cx="42" cy="26" r="1.5" />
      </>
    ),
  }

  return (
    <svg className={`${className} svc-part-${kind}`} viewBox="0 0 48 48" fill="none" aria-hidden="true">
      <circle className="part-halo" cx="24" cy="24" r="22" />
      <g strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round">{illustrations[kind]}</g>
    </svg>
  )
}

function bookingStatusVariant(status: string): 'success' | 'warning' | 'danger' | 'info' {
  const normalized = status.toLowerCase()
  if (['batal', 'ditolak', 'declined', 'failed', 'void'].some((key) => normalized.includes(key))) return 'danger'
  if (['tunggu', 'pending', 'belum dibayar', 'unpaid'].some((key) => normalized.includes(key))) return 'warning'
  if (['selesai', 'dibayar', 'lunas', 'paid', 'approved'].some((key) => normalized.includes(key))) return 'success'
  return 'info'
}

function BookingCard({ booking, language }: { booking: Booking; language: 'id' | 'en' }) {
  const statusIndex = bookingStatuses.indexOf(booking.status)
  const locale = language === 'en' ? 'en-US' : 'id-ID'
  return localizeUiNode((
    <article className="booking-card">
      <div className="booking-card-top"><Wrench size={24} /><span className={`booking-status-badge variant-${bookingStatusVariant(booking.status)}`}>{translateUi(booking.status, language)}</span></div>
      <strong>{booking.brand} {booking.model}</strong>
      <small>{booking.plate} <span>·</span> {booking.service}</small>
      <div className="booking-card-bottom"><span>{new Date(`${booking.date}T00:00:00`).toLocaleDateString(locale, { day: 'numeric', month: 'short' })}</span><span>{booking.time.slice(0, 5)}</span><span className="booking-card-code">{bookingDisplayCode(booking)}</span></div>
      <div className="booking-timeline" aria-label={`Tahap status ${Math.max(1, statusIndex + 1)} dari ${bookingStatuses.length}`}>
        <i className="timeline-active" style={{ width: `${Math.min(100, Math.max(12, ((statusIndex + 1) / bookingStatuses.length) * 100))}%` }} />
      </div>
    </article>
  ), language)
}

export default MobileApp
