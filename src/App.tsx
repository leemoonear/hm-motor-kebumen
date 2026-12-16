import { useCallback, useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { AnimatePresence, MotionConfig, motion } from 'framer-motion'
import PaymentFileActions from './PaymentFileActions'
import { supabase } from './lib/supabase'
import { APP_RELEASE } from './lib/app-release'
import { CUSTOMER_SERVICE_DISPLAY_NUMBER, CUSTOMER_SERVICE_WHATSAPP } from './lib/contact'
import { bookingDisplayCode, createBookingId, withServerBookingCode } from './lib/booking'
import { calculatePaidForInvoice } from './lib/payment'
import { createPaymentContactLink, emptyPaymentSettings, paymentMethodColumns, type PaymentMethodRow, type PaymentSettings } from './lib/payment-settings'
import { FileUploadField } from './ui/Field'
import { findService, services, type ServicePart } from './lib/services'
import {
  ArrowRight,
  CalendarDays,
  Car,
  CarFront,
  Check,
  ChevronRight,
  CircleGauge,
  Clock3,
  Disc3,
  Droplet,
  Menu,
  MapPin,
  MessageCircle,
  Paintbrush,
  Phone,
  Search,
  ShieldCheck,
  Snowflake,
  Smartphone,
  Sun,
  Wrench,
  X,
  Zap,
} from 'lucide-react'
import type { LucideIcon } from 'lucide-react'

const servicePartIcons: Record<ServicePart, LucideIcon> = {
  piston: Wrench,
  'spark-plug': CircleGauge,
  'oil-filter': Droplet,
  'brake-disc': Disc3,
  battery: Zap,
  shock: Car,
  ac: Snowflake,
  modification: CarFront,
  paint: Paintbrush,
}

function OilPourAnimation({ size = 48, className = '' }: { size?: number; className?: string }) {
  return (
    <svg className={`oil-pour ${className}`} width={size} height={size} viewBox="0 0 48 48" fill="none" aria-hidden="true">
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

function ServiceIcon({ part, size = 22 }: { part: ServicePart; size?: number }) {
  const Icon = servicePartIcons[part]
  // Gentle per-service loop on cards and the detail hero; the root
  // MotionConfig reducedMotion="user" disables this under reduced motion.
  const motionProps =
    part === 'brake-disc' || part === 'ac'
      ? { animate: { rotate: 360 }, transition: { duration: part === 'ac' ? 7 : 2.4, repeat: Infinity, ease: 'linear' as const } }
      : part === 'battery' || part === 'spark-plug'
        ? { animate: { scale: [1, 1.15, 1] }, transition: { duration: 1.4, repeat: Infinity, ease: 'easeInOut' as const } }
        : part === 'shock'
          ? { animate: { scaleY: [1, 0.82, 1] }, transition: { duration: 1.4, repeat: Infinity, ease: 'easeInOut' as const } }
          : part === 'modification' || part === 'paint'
            ? { animate: { rotate: [-3, 3, -3] }, transition: { duration: 2.2, repeat: Infinity, ease: 'easeInOut' as const } }
            : { animate: { y: [0, -3, 0] }, transition: { duration: part === 'piston' ? 1 : 1.8, repeat: Infinity, ease: 'easeInOut' as const } }
  return (
    <motion.span style={{ display: 'inline-flex' }} {...motionProps}>
      {part === 'oil-filter' ? <OilPourAnimation size={size} /> : <Icon size={size} />}
    </motion.span>
  )
}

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
  createdAt: string
}

type CustomerVehicle = {
  id: string
  plate: string
  vehicleType: string
  brand: string
  model: string
  year: number | null
}

type CustomerInvoice = {
  id: string
  invoice_number: string
  description: string
  amount: number
  deposit_amount: number
  payment_status: string
  due_at: string | null
}

type CustomerInvoiceItem = {
  id: string
  invoice_id: string
  description: string
  quantity: number
  unit_price: number
  line_total: number
}

type CustomerInvoicePayment = {
  id: string
  invoice_id: string
  amount: number
  payment_method: string
  status: string
  created_at: string
}

const formatRupiah = (value: number) => `Rp ${value.toLocaleString('id-ID')}`

const bookingSlots = ['08:00', '09:30', '11:00', '13:00', '14:30', '16:00']
const faqs = [
  { question: 'Kendaraan apa saja yang bisa diservis?', answer: 'Kami melayani mobil pribadi, mobil niaga, truk ringan maupun berat, bus, dan kendaraan armada perusahaan.' },
  { question: 'Apakah saya perlu booking sebelum datang?', answer: 'Booking membantu kami menyiapkan slot dan mekanik. Anda tetap bisa menghubungi kami untuk menanyakan ketersediaan hari ini.' },
  { question: 'Bagaimana cara mengetahui status servis?', answer: 'Gunakan kode booking unik yang diterima setelah pemesanan. Untuk kode booking lama, lihat riwayat akun atau hubungi layanan pelanggan.' },
]
const bookingDateChoices = Array.from({ length: 14 }, (_, offset) => {
  const date = new Date()
  date.setHours(12, 0, 0, 0)
  date.setDate(date.getDate() + offset)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return {
    value: `${year}-${month}-${day}`,
    label: date.toLocaleDateString('id-ID', { weekday: 'short', day: 'numeric', month: 'short' }),
  }
})
const currentYear = new Date().getFullYear()

type PublicOverlay = 'booking' | 'status' | 'account' | 'service'
type LandingPage = 'beranda' | 'layanan' | 'tentang' | 'pembayaran' | 'galeri' | 'faq' | 'kontak'

function getPublicOverlayFromHistory(): PublicOverlay | null {
  const overlay: unknown = window.history.state?.rajawaliOverlay
  return overlay === 'booking' || overlay === 'status' || overlay === 'account' || overlay === 'service' ? overlay : null
}

function getServiceFromHistory(): string {
  const id: unknown = window.history.state?.rajawaliService
  return typeof id === 'string' && findService(id) ? id : ''
}

const landingOverlayStorageKey = 'rajawalimotor-landing-overlay'

function getStoredLandingOverlay(): { overlay: PublicOverlay | null; serviceId: string; selectedServices: string[] } {
  try {
    const raw = window.sessionStorage.getItem(landingOverlayStorageKey)
    if (!raw) return { overlay: null, serviceId: '', selectedServices: [] }
    const parsed = JSON.parse(raw) as { overlay?: unknown; serviceId?: unknown; selectedServices?: unknown }
    const overlay = parsed.overlay === 'booking' || parsed.overlay === 'status' || parsed.overlay === 'account' || parsed.overlay === 'service'
      ? parsed.overlay
      : null
    const serviceId = typeof parsed.serviceId === 'string' && findService(parsed.serviceId) ? parsed.serviceId : ''
    const selectedServices = Array.isArray(parsed.selectedServices)
      ? parsed.selectedServices.filter((item): item is string => typeof item === 'string' && services.some((service) => service.title === item))
      : []
    return { overlay, serviceId, selectedServices }
  } catch {
    return { overlay: null, serviceId: '', selectedServices: [] }
  }
}

function App() {
  const [menuOpen, setMenuOpen] = useState(false)
  const [headerHidden, setHeaderHidden] = useState(false)
  const headerLastScrollY = useRef(0)
  const headerRaf = useRef<number | null>(null)
  const [landingPage, setLandingPage] = useState<LandingPage>(() => {
    const hash = window.location.hash.replace('#', '')
    return hash === 'layanan' || hash === 'tentang' || hash === 'pembayaran' || hash === 'galeri' || hash === 'faq' || hash === 'kontak' ? hash : 'beranda'
  })
  const initialOverlay = getPublicOverlayFromHistory()
  const storedOverlay = getStoredLandingOverlay()
  const effectiveInitialOverlay = initialOverlay ?? storedOverlay.overlay
  const [serviceDetailId, setServiceDetailId] = useState<string>(() =>
    effectiveInitialOverlay === 'service' ? (getServiceFromHistory() || storedOverlay.serviceId) : '',
  )
  const [bookingOpen, setBookingOpen] = useState(effectiveInitialOverlay === 'booking')
  const [statusOpen, setStatusOpen] = useState(effectiveInitialOverlay === 'status')
  const [statusQuery, setStatusQuery] = useState('')
  const [statusPhone, setStatusPhone] = useState('')
  const [statusPlate, setStatusPlate] = useState('')
  const [statusResult, setStatusResult] = useState<Booking | null>(null)
  const [statusError, setStatusError] = useState('')

  const [submitted, setSubmitted] = useState<Booking | null>(null)
  const [bookings, setBookings] = useState<Booking[]>(() => {
    try {
      return JSON.parse(localStorage.getItem('rajawali-motor-bookings') || '[]') as Booking[]
    } catch {
      return []
    }
  })
  const [selectedServices, setSelectedServices] = useState<string[]>(storedOverlay.selectedServices)
  const [toast, setToast] = useState('')
  const [darkMode, setDarkMode] = useState(true)
  const [openFaq, setOpenFaq] = useState<number | null>(0)
  const [accountOpen, setAccountOpen] = useState(effectiveInitialOverlay === 'account')
  const [accountMode, setAccountMode] = useState<'login' | 'signup' | 'reset' | 'update'>('login')
  const [accountEmail, setAccountEmail] = useState('')
  const [accountPassword, setAccountPassword] = useState('')
  const [accountNotice, setAccountNotice] = useState('')
  const [accountError, setAccountError] = useState('')
  const [accountBusy, setAccountBusy] = useState(false)
  const [accountDeleteBusy, setAccountDeleteBusy] = useState(false)
  const [confirmingAccountDelete, setConfirmingAccountDelete] = useState(false)
  const [customerEmail, setCustomerEmail] = useState('')
  const [customerId, setCustomerId] = useState('')
  const [customerName, setCustomerName] = useState('')
  const [customerPhone, setCustomerPhone] = useState('')
  const [customerAvatarPath, setCustomerAvatarPath] = useState('')
  const [customerAvatarUrl, setCustomerAvatarUrl] = useState('')
  const [pendingCustomerAvatar, setPendingCustomerAvatar] = useState<File | null>(null)
  const [pendingCustomerAvatarUrl, setPendingCustomerAvatarUrl] = useState('')
  const filePickerActive = useRef(false)
  const filePickerReleaseTimer = useRef<number | null>(null)
  const consumedLayananSearch = useRef<string | null>(null)
  const serviceDetailCloseRef = useRef<HTMLButtonElement | null>(null)
  const serviceDetailReturnFocusRef = useRef<HTMLElement | null>(null)

  // Hide the fixed floating header on scroll down (beyond 160px), show on
  // scroll up or near the top. Never hide while the mobile menu is open.
  useEffect(() => {
    let pendingDelta = 0
    const onScroll = () => {
      if (headerRaf.current !== null) return
      headerRaf.current = window.requestAnimationFrame(() => {
        headerRaf.current = null
        const y = window.scrollY
        // Accumulate per-frame movement: a slow drag moves only a few px per
        // frame, so a per-frame threshold would never trigger hide/show.
        pendingDelta += y - headerLastScrollY.current
        headerLastScrollY.current = y
        if (menuOpen || y < 140) {
          pendingDelta = 0
          setHeaderHidden(false)
          return
        }
        if (pendingDelta > 24) {
          pendingDelta = 0
          setHeaderHidden(true)
        } else if (pendingDelta < -24) {
          pendingDelta = 0
          setHeaderHidden(false)
        }
      })
    }
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => {
      window.removeEventListener('scroll', onScroll)
      if (headerRaf.current !== null) window.cancelAnimationFrame(headerRaf.current)
      headerRaf.current = null
    }
  }, [menuOpen])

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
  const [profileBusy, setProfileBusy] = useState(false)
  const [customerVehicles, setCustomerVehicles] = useState<CustomerVehicle[]>([])
  const [customerInvoices, setCustomerInvoices] = useState<CustomerInvoice[]>([])
  const [customerInvoiceItems, setCustomerInvoiceItems] = useState<CustomerInvoiceItem[]>([])
  const [customerInvoicePayments, setCustomerInvoicePayments] = useState<CustomerInvoicePayment[]>([])
  const [customerBookings, setCustomerBookings] = useState<Booking[]>([])
  const [paymentSettings, setPaymentSettings] = useState<PaymentSettings>(emptyPaymentSettings)
  const [paymentSettingsError, setPaymentSettingsError] = useState('')
  const [paymentMethodsRows, setPaymentMethodsRows] = useState<PaymentMethodRow[]>([])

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
        if (active && !methodsError && methodsData) {
          setPaymentMethodsRows(methodsData as PaymentMethodRow[])
        }
      } catch { /* payment_methods table may not be deployed yet; singleton fallback applies */ }
    })()
    return () => { active = false }
  }, [])

  const customerServiceWhatsapp = paymentSettings.customer_service_whatsapp || CUSTOMER_SERVICE_WHATSAPP
  const customerServiceDisplayNumber = customerServiceWhatsapp.startsWith('62')
    ? `0${customerServiceWhatsapp.slice(2)}`
    : customerServiceWhatsapp || CUSTOMER_SERVICE_DISPLAY_NUMBER

  useEffect(() => {
    if (window.location.hash === '#admin') {
      window.location.replace('/admin.html')
    }
  }, [])

  useEffect(() => {
    const selectFromQuery = () => {
      if (filePickerActive.current) return
      const search = window.location.search
      // Re-applying the same ?layanan= value on every popstate would reopen
      // the booking form after the user closed it with Back.
      if (consumedLayananSearch.current === search) return
      consumedLayananSearch.current = search
      const ids = new URLSearchParams(search).getAll('layanan')
      const matches = [...new Set(ids.flatMap((id) => {
        const service = services.find((item) => item.id === id)
        return service ? [service.title] : []
      }))]
      if (matches.length) {
        setSelectedServices(matches)
        setBookingOpen(true)
      }
    }
    selectFromQuery()
    window.addEventListener('popstate', selectFromQuery)
    return () => window.removeEventListener('popstate', selectFromQuery)
  }, [])

  useEffect(() => {
    if (!serviceDetailId) return
    const frame = window.requestAnimationFrame(() => serviceDetailCloseRef.current?.focus())
    return () => window.cancelAnimationFrame(frame)
  }, [serviceDetailId])

  useEffect(() => {
    if (!toast) return
    const timer = window.setTimeout(() => setToast(''), 3200)
    return () => window.clearTimeout(timer)
  }, [toast])

  useEffect(() => {
    const overlay: PublicOverlay | null = bookingOpen
      ? 'booking'
      : statusOpen
        ? 'status'
        : accountOpen
          ? 'account'
          : serviceDetailId
            ? 'service'
            : null
    try {
      window.sessionStorage.setItem(
        landingOverlayStorageKey,
        JSON.stringify({ overlay, serviceId: serviceDetailId, selectedServices }),
      )
    } catch { /* ignore */ }
  }, [bookingOpen, statusOpen, accountOpen, serviceDetailId, selectedServices])

  useEffect(() => () => {
    cancelFilePickerGuard()
  }, [cancelFilePickerGuard])

  useEffect(() => {
    const overlayOpen = bookingOpen || statusOpen || accountOpen || menuOpen || Boolean(serviceDetailId)
    if (!overlayOpen) return
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    const handleEscape = (event: KeyboardEvent) => {
      if (event.key !== 'Escape') return
      setBookingOpen(false)
      setStatusOpen(false)
      setAccountOpen(false)
      setMenuOpen(false)
      setServiceDetailId('')
      if (window.history.state?.rajawaliOverlay) {
        window.history.replaceState({}, '', window.location.href)
      }
    }
    const handlePopState = () => {
      if (filePickerActive.current) {
        const activeOverlay: PublicOverlay | null = bookingOpen
          ? 'booking'
          : statusOpen
            ? 'status'
            : accountOpen
              ? 'account'
              : serviceDetailId
                ? 'service'
                : null
        if (activeOverlay && window.history.state?.rajawaliOverlay !== activeOverlay) {
          window.history.pushState(
            {
              ...window.history.state,
              rajawaliOverlay: activeOverlay,
              ...(activeOverlay === 'service' ? { rajawaliService: serviceDetailId } : {}),
            },
            '',
            window.location.href
          )
        }
        cancelFilePickerGuard()
        return
      }

      const activeOverlay = getPublicOverlayFromHistory()
      if (activeOverlay === 'service') {
        setServiceDetailId(getServiceFromHistory())
        setBookingOpen(false)
        setStatusOpen(false)
        setAccountOpen(false)
        setMenuOpen(false)
        return
      }
      if (activeOverlay) {
        setServiceDetailId('')
        setBookingOpen(activeOverlay === 'booking')
        setStatusOpen(activeOverlay === 'status')
        setAccountOpen(activeOverlay === 'account')
        return
      }
      setBookingOpen(false)
      setStatusOpen(false)
      setAccountOpen(false)
      setMenuOpen(false)
      setServiceDetailId('')
    }
    const handleWindowFocus = () => {
      if (filePickerActive.current) releaseFilePickerGuard()
    }
    const handleVisibilityChange = () => {
      if (document.visibilityState === 'visible' && filePickerActive.current) {
        releaseFilePickerGuard()
      }
    }
    window.addEventListener('keydown', handleEscape)
    window.addEventListener('popstate', handlePopState)
    window.addEventListener('focus', handleWindowFocus)
    document.addEventListener('visibilitychange', handleVisibilityChange)
    return () => {
      document.body.style.overflow = previousOverflow
      window.removeEventListener('keydown', handleEscape)
      window.removeEventListener('popstate', handlePopState)
      window.removeEventListener('focus', handleWindowFocus)
      document.removeEventListener('visibilitychange', handleVisibilityChange)
    }
  }, [bookingOpen, statusOpen, accountOpen, menuOpen, serviceDetailId, releaseFilePickerGuard, cancelFilePickerGuard])

  useEffect(() => {
    const { data: subscription } = supabase.auth.onAuthStateChange((event, session) => {
      setCustomerEmail(session?.user.email || '')
      setCustomerId(session?.user.id || '')
      if (event === 'PASSWORD_RECOVERY') {
        setAccountMode('update')
        setAccountOpen(true)
      }
      if (!session) {
        setCustomerBookings([])
        setCustomerVehicles([])
        setCustomerInvoices([])
        setCustomerInvoiceItems([])
        setCustomerInvoicePayments([])
        setCustomerName('')
        setCustomerPhone('')
      }
      if (session) {
        window.setTimeout(() => {
          void loadCustomerBookings()
        }, 0)
      }
    })
    return () => subscription.subscription.unsubscribe()
  }, [])

  useEffect(() => {
    if (!customerId) return
    const channel = supabase
      .channel(`customer-bookings-${customerId}`)
      .on('postgres_changes', {
        event: '*',
        schema: 'public',
        table: 'bookings',
        filter: `customer_id=eq.${customerId}`,
      }, () => { void loadCustomerBookings() })
      .subscribe()
    return () => { void supabase.removeChannel(channel) }
  }, [customerId])

  const openBooking = () => {
    if (!window.history.state?.rajawaliOverlay) {
      window.history.pushState({ ...window.history.state, rajawaliOverlay: 'booking' }, '')
    }
    setBookingOpen(true)
    setSubmitted(null)
    setMenuOpen(false)
  }

  const openServiceDetail = (serviceId: string) => {
    if (!findService(serviceId)) return
    serviceDetailReturnFocusRef.current = document.activeElement instanceof HTMLElement ? document.activeElement : null
    setServiceDetailId(serviceId)
    setBookingOpen(false)
    setStatusOpen(false)
    setAccountOpen(false)
    setMenuOpen(false)
    window.history.pushState({ ...window.history.state, rajawaliOverlay: 'service', rajawaliService: serviceId }, '')
  }

  const closeServiceDetail = () => {
    setServiceDetailId('')
    if (window.history.state?.rajawaliOverlay === 'service') {
      window.history.replaceState({}, '', window.location.href)
    }
    serviceDetailReturnFocusRef.current?.focus()
  }

  const bookServiceFromDetail = (serviceId: string) => {
    const service = findService(serviceId)
    if (!service) return
    const next = selectedServices.includes(service.title) ? selectedServices : [...selectedServices, service.title]
    setSelectedServices(next)
    syncSelectedServicesInUrl(next)
    setServiceDetailId('')
    setSubmitted(null)
    setMenuOpen(false)
    setBookingOpen(true)
    window.history.replaceState({}, '', window.location.href)
    window.history.pushState({ rajawaliOverlay: 'booking' }, '')
    setToast(`Layanan ${service.title} dipilih`)
  }

  const syncSelectedServicesInUrl = (names: string[]) => {
    const ids = [...new Set(names.flatMap((name) => {
      const service = services.find((item) => item.title === name)
      return service ? [service.id] : []
    }))]
    const url = new URL(window.location.href)
    url.searchParams.delete('layanan')
    ids.forEach((id) => url.searchParams.append('layanan', id))
    consumedLayananSearch.current = url.search
    // Preserve history.state so toggling a service inside the booking modal
    // does not wipe the rajawaliOverlay marker for that modal.
    window.history.replaceState(window.history.state, '', url)
  }

  async function loadCustomerBookings() {
    const { data: sessionData } = await supabase.auth.getSession()
    if (!sessionData.session) return
    const [bookingsResult, profileResult, vehiclesResult, invoicesResult, itemsResult, paymentsResult] = await Promise.all([
      supabase.from('bookings').select('*').order('created_at', { ascending: false }),
      supabase.from('customer_profiles').select('full_name, phone, avatar_path').maybeSingle(),
      supabase.from('vehicles').select('id, plate, vehicle_type, brand, model, year').order('created_at', { ascending: false }),
      supabase.from('invoices').select('id, invoice_number, description, amount, deposit_amount, payment_status, due_at, snap_redirect_url, payment_method').order('created_at', { ascending: false }),
      supabase.from('invoice_items').select('id, invoice_id, description, quantity, unit_price, line_total').order('created_at'),
      supabase.from('invoice_payments').select('id, invoice_id, amount, payment_method, status, created_at').order('created_at', { ascending: false }),
    ])
    const { data, error } = bookingsResult
    if (error) {
      setAccountError(error.message)
      return
    }
    setCustomerBookings((data || []).map((item) => ({
      id: item.id,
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
      booking_code: item.booking_code ?? null,
      createdAt: item.created_at,
    })))
    if (profileResult.error) setAccountError(profileResult.error.message)
    else {
      setCustomerName(profileResult.data?.full_name || '')
      setCustomerPhone(profileResult.data?.phone || '')
      const avatarPath = profileResult.data?.avatar_path || ''
      setCustomerAvatarPath(avatarPath)
      if (avatarPath) {
        const { data: avatar, error: avatarError } = await supabase.storage
          .from('profile-avatars')
          .createSignedUrl(avatarPath, 3600)
        if (avatarError) setAccountError(avatarError.message)
        else setCustomerAvatarUrl(avatar.signedUrl)
      } else {
        setCustomerAvatarUrl('')
      }
    }
    if (vehiclesResult.error) setAccountError(vehiclesResult.error.message)
    else setCustomerVehicles((vehiclesResult.data || []).map((item) => ({
      id: item.id,
      plate: item.plate,
      vehicleType: item.vehicle_type,
      brand: item.brand,
      model: item.model,
      year: item.year,
    })))
    if (invoicesResult.error) setAccountError(invoicesResult.error.message)
    else setCustomerInvoices(invoicesResult.data || [])
    if (itemsResult.error) setAccountError(itemsResult.error.message)
    else setCustomerInvoiceItems(itemsResult.data || [])
    if (paymentsResult.error) setAccountError(paymentsResult.error.message)
    else setCustomerInvoicePayments(paymentsResult.data || [])
  }

  const paidForInvoice = (invoice: CustomerInvoice) =>
    calculatePaidForInvoice(invoice, customerInvoicePayments)

  const saveCustomerProfile = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!customerId || profileBusy) return
    setProfileBusy(true)
    setAccountError('')
    setAccountNotice('')
    const oldPath = customerAvatarPath
    let newPath: string | null = null
    let avatarUploaded = false
    try {
      if (pendingCustomerAvatar) {
        const extensions: Record<string, string> = {
          'image/jpeg': 'jpg',
          'image/png': 'png',
          'image/webp': 'webp',
        }
        const extension = extensions[pendingCustomerAvatar.type]
        if (!extension || pendingCustomerAvatar.size > 2 * 1024 * 1024) {
          setAccountError('Pilih gambar JPG, PNG, atau WebP maksimal 2 MB.')
          return
        }
        newPath = `${customerId}/${crypto.randomUUID()}.${extension}`
        const { error: uploadError } = await supabase.storage
          .from('profile-avatars')
          .upload(newPath, pendingCustomerAvatar, {
            contentType: pendingCustomerAvatar.type,
            cacheControl: '3600',
          })
        if (uploadError) throw uploadError
        avatarUploaded = true
      }
      const { error } = await supabase.from('customer_profiles').upsert({
        user_id: customerId,
        full_name: customerName.trim(),
        phone: customerPhone.trim() || null,
        avatar_path: (newPath ?? customerAvatarPath) || null,
      }, { onConflict: 'user_id' })
      if (error) throw error
      if (newPath) {
        setCustomerAvatarPath(newPath)
        const { data: avatar, error: avatarError } = await supabase.storage
          .from('profile-avatars')
          .createSignedUrl(newPath, 3600)
        if (avatarError) {
          setAccountNotice('Profil tersimpan. Pratinjau foto baru belum dapat dimuat.')
        } else {
          setCustomerAvatarUrl(avatar.signedUrl)
          setAccountNotice('Profil dan foto berhasil diperbarui.')
        }
        if (oldPath) {
          const { error: cleanupError } = await supabase.storage.from('profile-avatars').remove([oldPath])
          if (cleanupError) console.warn('Foto profil lama belum dapat dihapus.', cleanupError)
        }
      } else {
        setAccountNotice('Profil berhasil disimpan.')
      }
      setPendingCustomerAvatar(null)
      setPendingCustomerAvatarUrl('')
    } catch (error) {
      if (avatarUploaded && newPath) {
        await supabase.storage.from('profile-avatars').remove([newPath])
      }
      setAccountError(error instanceof Error ? error.message : 'Profil gagal disimpan.')
    } finally {
      setProfileBusy(false)
    }
  }

  const uploadCustomerAvatar = async (file: File) => {
    releaseFilePickerGuard()
    if (!file || !customerId) return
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
    setPendingCustomerAvatar(file)
    setPendingCustomerAvatarUrl(URL.createObjectURL(file))
    setAccountNotice('Pratinjau avatar siap. Tekan Simpan profil untuk menyimpan.')
  }

  const removeCustomerAvatar = async () => {
    if (!customerId || profileBusy) return
    setProfileBusy(true)
    setAccountError('')
    setAccountNotice('')
    const oldPath = customerAvatarPath
    try {
      const { error } = await supabase.from('customer_profiles').upsert({
        user_id: customerId,
        full_name: customerName.trim(),
        phone: customerPhone.trim() || null,
        avatar_path: null,
      }, { onConflict: 'user_id' })
      if (error) throw error
      setCustomerAvatarPath('')
      setCustomerAvatarUrl('')
      setPendingCustomerAvatar(null)
      setPendingCustomerAvatarUrl('')
      if (oldPath) {
        const { error: cleanupError } = await supabase.storage.from('profile-avatars').remove([oldPath])
        if (cleanupError) throw cleanupError
      }
      setAccountNotice('Foto profil berhasil dihapus.')
    } catch (error) {
      setAccountError(error instanceof Error ? error.message : 'Foto profil gagal dihapus.')
    } finally {
      setProfileBusy(false)
    }
  }

  const addCustomerVehicle = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!customerId) return
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const { error } = await supabase.from('vehicles').insert({
      owner_id: customerId,
      plate: String(form.get('plate')).toUpperCase(),
      vehicle_type: String(form.get('vehicleType')),
      brand: String(form.get('brand')),
      model: String(form.get('model')),
      year: form.get('year') ? Number(form.get('year')) : null,
    })
    if (error) {
      setAccountError(error.message)
      return
    }
    formElement.reset()
    await loadCustomerBookings()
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
      setCustomerEmail('')
      setConfirmingAccountDelete(false)
      setAccountNotice(
        status === 'completed'
          ? 'Akun Anda telah dihapus secara permanen.'
          : 'Permintaan penghapusan akun diterima. Profil Anda dianonimkan dan data transaksi yang wajib disimpan dipertahankan tanpa tautan akun. Proses selesai paling lambat 30 hari setelah verifikasi identitas.',
      )
    } catch (error) {
      setAccountError(error instanceof Error ? error.message : 'Penghapusan akun tidak dapat diproses. Coba lagi atau hubungi WhatsApp CS.')
    } finally {
      setAccountDeleteBusy(false)
    }
  }

  const submitAccount = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setAccountBusy(true)
    setAccountError('')
    setAccountNotice('')
    if (accountMode === 'update') {
      const { error } = await supabase.auth.updateUser({ password: accountPassword })
      if (error) setAccountError(error.message)
      else {
        setAccountNotice('Password berhasil diperbarui.')
        setAccountMode('login')
        setAccountPassword('')
      }
    } else if (accountMode === 'signup') {
      const { error } = await supabase.auth.signUp({ email: accountEmail, password: accountPassword })
      if (error) setAccountError(error.message)
      else setAccountNotice('Cek email Anda untuk verifikasi akun sebelum masuk.')
    } else if (accountMode === 'reset') {
      const { error } = await supabase.auth.resetPasswordForEmail(accountEmail, { redirectTo: window.location.origin })
      if (error) setAccountError(error.message)
      else setAccountNotice('Jika email terdaftar, tautan pemulihan akan segera dikirim.')
    } else {
      const { data, error } = await supabase.auth.signInWithPassword({ email: accountEmail, password: accountPassword })
      if (error) setAccountError(error.message)
      else {
        setCustomerEmail(data.user?.email || accountEmail)
        await loadCustomerBookings()
      }
    }
    setAccountBusy(false)
  }

  const signInWithGoogle = async () => {
    setAccountError('')
    const { error } = await supabase.auth.signInWithOAuth({
      provider: 'google',
      options: { redirectTo: `${window.location.origin}/` },
    })
    if (error) setAccountError(error.message)
  }

  const submitBooking = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (selectedServices.length === 0) {
      setToast('Pilih minimal satu layanan untuk melanjutkan')
      return
    }
    const form = new FormData(event.currentTarget)
    const id = createBookingId()
    const booking: Booking = {
      id,
      name: String(form.get('name')),
      phone: String(form.get('phone')),
      vehicleType: String(form.get('vehicleType')),
      brand: String(form.get('brand')),
      model: String(form.get('model')),
      plate: String(form.get('plate')).toUpperCase(),
      year: String(form.get('year') || ''),
      service: form.getAll('service').map(String).join(', '),
      complaint: String(form.get('complaint')),
      date: String(form.get('date')),
      time: String(form.get('time')),
      status: 'Menunggu konfirmasi',
      createdAt: new Date().toISOString(),
    }
    const { data: sessionData } = await supabase.auth.getSession()

    const { error } = await supabase.from('bookings').insert({
      id: booking.id,
      name: booking.name,
      phone: booking.phone,
      vehicle_type: booking.vehicleType,
      brand: booking.brand,
      model: booking.model,
      plate: booking.plate,
      year: booking.year || null,
      service: booking.service,
      complaint: booking.complaint,
      customer_id: sessionData.session?.user.id || null,
      date: booking.date,
      time: `${booking.time}:00`,
      status: booking.status,
    })

    if (error) {
      if (error.code === '23505') {
        alert('Waktu tersebut sudah dibooking. Silakan pilih tanggal atau jam lain.')
        return
      }
      alert(`Booking gagal disimpan: ${error.message}`)
      return
    }

    const savedBooking = await withServerBookingCode(booking, async (bookingId) => {
      const { data } = await supabase.rpc('search_booking', { p_query: bookingId })
      const row = Array.isArray(data) ? (data[0] as { booking_code?: string | null } | undefined) : undefined
      return row?.booking_code ?? null
    })
    const next = [savedBooking, ...bookings]
    localStorage.setItem('rajawali-motor-bookings', JSON.stringify(next))
    setBookings(next)
    setSubmitted(savedBooking)
    if (sessionData.session) setCustomerBookings((current) => [savedBooking, ...current])
  }

  const findStatus = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const query = statusQuery.trim().toUpperCase()
    const phone = statusPhone.trim()
    const plate = statusPlate.trim()
    setStatusError('')
    setStatusResult(null)
    if (!query && (!phone || !plate)) {
      setStatusError('Masukkan kode booking atau lengkapi nomor telepon dan plat kendaraan.')
      return
    }
    if (!query && !customerId) {
      setStatusError('Masuk ke akun pelanggan untuk mencari dengan nomor telepon dan plat, atau gunakan kode booking.')
      return
    }

    const result = query
      ? await supabase.rpc('search_booking', { p_query: query })
      : await supabase.rpc('search_booking_by_contact', { p_phone: phone, p_plate: plate })
    const { data, error } = result
    if (error) {
      setStatusError(error.message)
      return
    }

    const found = data?.[0]
    setStatusResult(found ? {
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
      createdAt: '',
    } : null)
  }

  const copyMessage = (booking: Booking) => {
    const message = `Halo NEW RAJAWALI MOTOR, saya ingin konfirmasi booking ${bookingDisplayCode(booking)} atas nama ${booking.name}.`
    const url = `https://wa.me/${customerServiceWhatsapp}?text=${encodeURIComponent(message)}`
    window.open(url, '_blank', 'noopener,noreferrer')
  }

  // Landing is paged (no long scroll): each nav item shows one page of
  // sections and scrolls back to the top.
  const goPage = (page: LandingPage) => {
    setLandingPage(page)
    setMenuOpen(false)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  return (
    <MotionConfig reducedMotion="user">
    <div className={`app ${darkMode ? 'theme-dark' : 'theme-light'}`}>
      <header className={headerHidden && !menuOpen ? 'header header-hidden' : 'header'}>
        <a className="brand" href="#" aria-label="NEW RAJAWALI MOTOR beranda" onClick={(event) => { event.preventDefault(); goPage('beranda') }}>
          <span className="brand-lockup brand-lockup-light">
            <span className="brand-mark"><img className="brand-logo-light" src="/logo/rajawali-logo-animated.svg" alt="" /><img className="brand-logo-dark" src="/logo/rajawali-logo-dark-animated.svg" alt="" /></span>
            <small className="brand-tagline">AUTOMOTIVE CARE</small>
          </span>
        </a>
        <nav className={menuOpen ? 'nav nav-open' : 'nav'} aria-label="Navigasi utama">
          <button className={landingPage === 'beranda' ? 'active' : undefined} aria-current={landingPage === 'beranda' ? 'page' : undefined} onClick={() => goPage('beranda')}>Beranda</button>
          <button className={landingPage === 'layanan' ? 'active' : undefined} aria-current={landingPage === 'layanan' ? 'page' : undefined} onClick={() => goPage('layanan')}>Layanan</button>
          <button className={landingPage === 'tentang' ? 'active' : undefined} aria-current={landingPage === 'tentang' ? 'page' : undefined} onClick={() => goPage('tentang')}>Tentang</button>
          <button className={landingPage === 'pembayaran' ? 'active' : undefined} aria-current={landingPage === 'pembayaran' ? 'page' : undefined} onClick={() => goPage('pembayaran')}>Pembayaran</button>
          <button className={landingPage === 'galeri' ? 'active' : undefined} aria-current={landingPage === 'galeri' ? 'page' : undefined} onClick={() => goPage('galeri')}>Galeri</button>
          <button className={landingPage === 'faq' ? 'active' : undefined} aria-current={landingPage === 'faq' ? 'page' : undefined} onClick={() => goPage('faq')}>FAQ</button>
          <button onClick={() => {
            window.history.pushState({ ...window.history.state, rajawaliOverlay: 'status' }, '')
            setStatusOpen(true)
          }}>Cek Booking</button>
          <button className={landingPage === 'kontak' ? 'active' : undefined} aria-current={landingPage === 'kontak' ? 'page' : undefined} onClick={() => goPage('kontak')}>Kontak</button>
        </nav>
        <button className="theme-toggle" onClick={() => setDarkMode(!darkMode)} aria-label={`Aktifkan tema ${darkMode ? 'terang' : 'gelap'}`}>
          <Sun size={18} />
        </button>
        <button
          className="account-trigger"
          aria-label={customerEmail ? 'Akun saya' : undefined}
          onClick={() => {
            window.history.pushState({ ...window.history.state, rajawaliOverlay: 'account' }, '')
            setAccountOpen(true)
            setAccountError('')
            setAccountNotice('')
          }}
        >
          {customerEmail ? (
            customerAvatarUrl
              ? <img className="account-trigger-avatar" src={customerAvatarUrl} alt="" />
              : <span className="account-trigger-initial" aria-hidden="true">{customerName.trim().charAt(0).toUpperCase() || customerEmail.charAt(0).toUpperCase()}</span>
          ) : 'Masuk'}
        </button>
        <button className="header-cta" onClick={openBooking}>
          Booking Sekarang <ArrowRight size={17} />
        </button>
        <button className="menu-button" onClick={() => setMenuOpen(!menuOpen)} aria-label="Menu">
          {menuOpen ? <X /> : <Menu />}
        </button>
      </header>

      <main data-landing-page={landingPage}>
        <section className="hero" id="beranda" data-page="beranda">
          <div className="hero-image" />
          <div className="hero-overlay" />
          <motion.div className="hero-content" initial={{ opacity: 0, y: 22 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: .7, ease: 'easeOut' }}>
            <div className="eyebrow"><span /> Bengkel profesional · Kebumen</div>
            <h1>Lebih dari sekadar <em>bengkel.</em><br />Partner perjalanan Anda.</h1>
            <p>
              Perawatan presisi untuk mobil, truk, bus, dan armada niaga. Diagnosa jujur,
              teknisi berpengalaman, dan pengerjaan yang bisa Anda percaya.
            </p>
            <div className="hero-actions">
              <button className="primary-button" onClick={openBooking}>
                <CalendarDays size={18} /> Booking Sekarang
              </button>
              <a className="secondary-button" href={`https://wa.me/${customerServiceWhatsapp}`} target="_blank" rel="noreferrer">
                <MessageCircle size={18} /> Hubungi Kami
              </a>
              <a className="secondary-button" href={APP_RELEASE.customerApkUrl} download>
                <Smartphone size={18} /> Unduh Aplikasi Android
              </a>
            </div>
          </motion.div>
          <div className="hero-proof">
            <div><strong>10<span>+</span></strong><span>Tahun pengalaman</span></div>
            <div><strong>5</strong><span>Kategori kendaraan</span></div>
            <div><strong>Jujur</strong><span>Transparansi biaya</span></div>
          </div>
        </section>

        <section className="trust-bar" data-page="beranda">
          <span><ShieldCheck size={18} /> Mekanik berpengalaman</span>
          <span><Zap size={18} /> Diagnosa akurat</span>
          <span><CircleGauge size={18} /> Peralatan profesional</span>
          <span><Clock3 size={18} /> Pelayanan tepat waktu</span>
        </section>

        <section className="section" id="aplikasi" data-page="beranda">
          <div className="section-heading">
            <div><div className="section-label">Aplikasi Android</div><h2>NEW RAJAWALI MOTOR di <em>genggaman Anda.</em></h2></div>
          </div>
          <p className="section-intro">
            Unduh aplikasi customer untuk booking servis, melihat status, tagihan, dan invoice
            langsung dari HP. Versi {APP_RELEASE.versionName} (build {APP_RELEASE.versionCode}) ·
            diperbarui {APP_RELEASE.updatedAt}. Setelah file terunduh, izinkan pemasangan dari
            browser bila diminta Android — pembaruan berikutnya bisa dipasang langsung di atas
            versi sebelumnya tanpa menghapus data aplikasi.
          </p>
          <a className="primary-button" href={APP_RELEASE.customerApkUrl} download>
            <Smartphone size={18} /> Unduh Aplikasi Customer (Android)
          </a>
        </section>

        <section className="vehicle-banner" data-page="layanan">
          <div className="vehicle-copy">
            <div className="section-label light">Melayani berbagai kebutuhan</div>
            <h2>Satu bengkel untuk berbagai <em>jenis kendaraan.</em></h2>
          </div>
          <div className="vehicle-types">
            {['Mobil', 'Truk', 'Bus', 'Niaga', 'Armada'].map((type) => (
              <div key={type}><strong>{type}</strong><span>Perawatan & perbaikan</span></div>
            ))}
          </div>
        </section>

        <section className="section services-section" id="layanan" data-page="layanan">
          <div className="section-heading">
            <div>
              <div className="section-label">Layanan kami</div>
              <h2>Solusi lengkap untuk <em>kendaraan Anda.</em></h2>
            </div>
            <button className="outline-button" onClick={openBooking}>Lihat jadwal <ArrowRight size={17} /></button>
          </div>
          <div className="service-grid">
            {services.map((service, index) => (
              <motion.article
                className={`service-card ${selectedServices.includes(service.title) ? 'service-selected' : ''}`}
                key={service.id}
                onClick={() => openServiceDetail(service.id)}
                onKeyDown={(event) => {
                  if (event.key !== 'Enter' && event.key !== ' ') return
                  event.preventDefault()
                  openServiceDetail(service.id)
                }}
                role="button"
                tabIndex={0}
                aria-label={`${service.title} — lihat detail layanan`}
                initial={{ opacity: 0, y: 18 }}
                whileInView={{ opacity: 1, y: 0 }}
                viewport={{ once: true, amount: .2 }}
                transition={{ duration: .45, delay: index * .06 }}
                whileHover={{ y: -5, rotateX: 1 }}
              >
                <div className="service-number">{String(index + 1).padStart(2, '0')}</div>
                <div className="service-icon"><ServiceIcon part={service.part} /></div>
                <h3>{service.title}</h3>
                <p>{service.description}</p>
                <span className="service-card-arrow" aria-hidden="true"><ArrowRight size={18} /></span>
              </motion.article>
            ))}
          </div>
        </section>

        <section className="section" id="tentang" data-page="tentang">
          <div className="about-grid">
            <div className="about-image">
              <img
                src="https://images.unsplash.com/photo-1487754180451-c456f719a1fc?auto=format&fit=crop&w=1200&q=85"
                alt="Mekanik NEW RAJAWALI MOTOR sedang memperbaiki kendaraan"
              />
              <div className="experience-card"><strong>Profesional</strong><span>Setiap pekerjaan</span></div>
            </div>
            <div className="about-copy">
              <div className="section-label">Dibangun di atas kepercayaan</div>
              <h2>Partner perawatan kendaraan yang <em>dapat dipercaya.</em></h2>
              <p>
                NEW RAJAWALI MOTOR hadir sebagai bengkel umum yang melayani kendaraan pribadi, niaga,
                armada perusahaan, truk ringan dan berat, serta bus. Kami mengutamakan
                pemeriksaan menyeluruh, komunikasi yang jelas, dan hasil kerja yang rapi.
              </p>
              <ul className="check-list">
                <li><Check size={17} /> Mekanik berpengalaman dan handal</li>
                <li><Check size={17} /> Pemeriksaan dan diagnosa menyeluruh</li>
                <li><Check size={17} /> Fleksibel untuk kendaraan pribadi maupun armada</li>
              </ul>
              <button className="text-button" onClick={openBooking}>Mulai booking <ChevronRight size={17} /></button>
            </div>
          </div>
        </section>

        <section className="section payment-section" id="pembayaran" data-page="pembayaran">
          <div className="section-heading">
            <div><div className="section-label">Pembayaran langsung</div><h2>Bayar melalui <em>rekening atau QRIS.</em></h2></div>
            <p className="section-intro">Admin NEW RAJAWALI MOTOR mengatur informasi pembayaran. Invoice resmi tersedia setelah pembayaran lunas.</p>
          </div>
          {paymentSettingsError && paymentMethodsRows.length === 0 && <p className="payment-method-note" role="alert">{paymentSettingsError}</p>}
          {paymentMethodsRows.length > 0 ? (
            <div className="payment-details-grid">
              {paymentMethodsRows.map((row) => (
                <article className="payment-method-card" key={row.id}>
                  <span>{row.label}</span>
                  {row.bank_name && <strong>{row.bank_name}</strong>}
                  {row.account_number && <p className="payment-account-number">{row.account_number}</p>}
                  {row.account_name && <small>Atas nama {row.account_name}</small>}
                  {row.image_url && <img src={row.image_url} alt={row.label} loading="lazy" />}
                  {row.instructions && <small>{row.instructions}</small>}
                </article>
              ))}
            </div>
          ) : !paymentSettingsError && paymentSettings.enabled_methods.length === 0 ? (
            <p className="payment-method-note">Admin belum memasukkan rekening atau QRIS. Silakan hubungi NEW RAJAWALI MOTOR untuk informasi pembayaran.</p>
          ) : (
            <div className="payment-details-grid">
              {paymentSettings.enabled_methods.includes('bank_transfer') && paymentSettings.bank_account_number && (
                <article className="payment-method-card">
                  <span>TRANSFER BANK</span>
                  <strong>{paymentSettings.bank_name}</strong>
                  <p className="payment-account-number">{paymentSettings.bank_account_number}</p>
                  <small>Atas nama {paymentSettings.bank_account_name}</small>
                </article>
              )}
              {paymentSettings.enabled_methods.includes('qris') && paymentSettings.qris_image_url && (
                <article className="payment-method-card payment-qris-card">
                  <span>QRIS</span>
                  <img src={paymentSettings.qris_image_url} alt="QRIS pembayaran NEW RAJAWALI MOTOR" loading="lazy" />
                  <PaymentFileActions
                    fileName="QRIS pembayaran"
                    contentType="image/jpeg"
                    language="id"
                    resolveUrl={() => paymentSettings.qris_image_url}
                  />
                </article>
              )}
              {paymentSettings.enabled_methods.includes('midtrans') && (
                <article className="payment-method-card">
                  <span>PEMBAYARAN ONLINE</span>
                  <strong>Midtrans</strong>
                  <small>Pilih metode aman saat melanjutkan checkout.</small>
                </article>
              )}
            </div>
          )}
          {paymentMethodsRows.length === 0 && paymentSettings.instructions && (
            <p className="payment-method-note">{paymentSettings.instructions}</p>
          )}
          <div>
            <a className="payment-account-button" href={`https://wa.me/${customerServiceWhatsapp}`} target="_blank" rel="noreferrer">
              Tanya admin soal pembayaran <ArrowRight size={17} />
            </a>
          </div>
        </section>

        <section className="section process-section" data-page="tentang">
          <div className="section-heading">
            <div><div className="section-label">Alur servis yang jelas</div><h2>Dari datang sampai <em>siap jalan.</em></h2></div>
            <p className="section-intro">Anda selalu tahu apa yang kami kerjakan dan mengapa.</p>
          </div>
          <div className="process-grid">
            {[
              ['01', 'Dengar keluhan', 'Ceritakan gejala kendaraan dan kebutuhan Anda.'],
              ['02', 'Periksa & diagnosa', 'Teknisi memeriksa menyeluruh, lalu menjelaskan temuan.'],
              ['03', 'Setujui estimasi', 'Pengerjaan dimulai setelah lingkup dan biaya disepakati.'],
              ['04', 'Uji & serah terima', 'Kendaraan diuji, hasil dijelaskan, lalu siap digunakan.'],
            ].map(([number, title, description]) => (
              <motion.article className="process-step" key={number} initial={{ opacity: 0, y: 16 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true, amount: .25 }} transition={{ duration: .45, delay: Number(number) * .06 }}>
                <span>{number}</span><div className="process-line" /><h3>{title}</h3><p>{description}</p>
              </motion.article>
            ))}
          </div>
        </section>

        <section className="section gallery-section" data-page="galeri">
          <div className="section-heading">
            <div><div className="section-label">Detail yang kami perhatikan</div><h2>Kerja rapi. <em>Hasil terasa.</em></h2></div>
            <span className="gallery-note"><ShieldCheck size={17} /> Pemeriksaan teliti, sebelum dan sesudah</span>
          </div>
          <div className="gallery-grid">
            <motion.article className="gallery-card gallery-wide" initial={{ opacity: 0, scale: .98 }} whileInView={{ opacity: 1, scale: 1 }} viewport={{ once: true }} transition={{ duration: .5 }}>
              <img loading="lazy" src="https://images.unsplash.com/photo-1486262715619-67b85e0b08d3?auto=format&fit=crop&w=1200&q=80" alt="Pemeriksaan mesin kendaraan di bengkel" />
              <span className="gallery-tag">INSPEKSI MENYELURUH</span><strong>Temukan sumber masalah, bukan sekadar gejalanya.</strong>
            </motion.article>
            <motion.article className="gallery-card" initial={{ opacity: 0, scale: .98 }} whileInView={{ opacity: 1, scale: 1 }} viewport={{ once: true }} transition={{ duration: .5, delay: .08 }}>
              <img loading="lazy" src="https://images.unsplash.com/photo-1487754180451-c456f719a1fc?auto=format&fit=crop&w=900&q=80" alt="Teknisi melakukan perawatan kendaraan" />
              <span className="gallery-tag">PERAWATAN BERKALA</span><strong>Jaga performa kendaraan tetap prima.</strong>
            </motion.article>
            <motion.article className="gallery-card gallery-accent" initial={{ opacity: 0, scale: .98 }} whileInView={{ opacity: 1, scale: 1 }} viewport={{ once: true }} transition={{ duration: .5, delay: .16 }}>
              <span className="gallery-tag">KOMITMEN NEW RAJAWALI MOTOR</span><strong>“Dijelaskan dulu. Dikerjakan dengan sungguh-sungguh.”</strong>
              <span className="gallery-sign">Standar pelayanan kami</span>
            </motion.article>
          </div>
        </section>

        <section className="section faq-section" data-page="faq">
          <div className="faq-intro"><div className="section-label">Ada pertanyaan?</div><h2>Jawaban sebelum <em>Anda berangkat.</em></h2><p>Belum menemukan yang dicari? Tim kami siap membantu melalui WhatsApp.</p><a className="text-button" href={`https://wa.me/${customerServiceWhatsapp}`} target="_blank" rel="noreferrer">Tanya tim kami <ArrowRight size={16} /></a></div>
          <div className="faq-list">
            {faqs.map((item, index) => (
              <article className={`faq-item ${openFaq === index ? 'faq-open' : ''}`} key={item.question}>
                <button aria-expanded={openFaq === index} onClick={() => setOpenFaq(openFaq === index ? null : index)}><span>{item.question}</span><ChevronRight size={18} /></button>
                {openFaq === index && <p>{item.answer}</p>}
              </article>
            ))}
          </div>
        </section>

        <section className="section contact-section" id="kontak" data-page="kontak">
          <div className="contact-card">
            <div>
              <div className="section-label">Lokasi & kontak</div>
              <h2>Temukan kami di Kebumen.</h2>
            </div>
            <div className="contact-details">
              <a href="https://www.google.com/maps/search/?api=1&query=-7.665361,109.661494" target="_blank" rel="noreferrer">
                <span className="contact-icon"><MapPin size={20} /></span>
                <span><small>Alamat</small>Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia</span>
              </a>
              <a href={`https://wa.me/${customerServiceWhatsapp}`} target="_blank" rel="noreferrer">
                <span className="contact-icon"><Phone size={20} /></span>
                <span><small>Customer Service</small>{customerServiceDisplayNumber}</span>
              </a>
              <div>
                <span className="contact-icon"><Clock3 size={20} /></span>
                <span><small>Jam operasional</small>Senin – Sabtu, 08.00 – 17.00</span>
              </div>
            </div>
            <div className="location-map">
              <iframe title="Peta lokasi NEW RAJAWALI MOTOR di Kebumen" loading="lazy" referrerPolicy="no-referrer-when-downgrade" src="https://maps.google.com/maps?q=-7.665361,109.661494&t=&z=16&ie=UTF8&iwloc=&output=embed" />
            </div>
          </div>
        </section>
      </main>

      <footer>
        <a className="brand brand-footer" href="#"><span className="brand-mark"><img className="brand-logo-light" src="/logo/rajawali-logo-animated.svg" alt="" /><img className="brand-logo-dark" src="/logo/rajawali-logo-dark-animated.svg" alt="" /></span></a>
        <p>Profesional dalam Perawatan, Terpercaya dalam Pelayanan.</p>
        <p>Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia · WhatsApp {customerServiceDisplayNumber}</p>
        <p><a href="/privacy.html">Privacy Policy</a> · <a href="/privacy.html#penghapusan-akun">Penghapusan Akun</a></p>
        <span>© {currentYear} NEW RAJAWALI MOTOR</span>
      </footer>

      <a className="floating-whatsapp" href={`https://wa.me/${customerServiceWhatsapp}?text=Halo%20NEW%20RAJAWALI%20MOTOR%2C%20saya%20ingin%20bertanya%20tentang%20layanan%20servis.`} target="_blank" rel="noreferrer" aria-label="Chat WhatsApp">
        <MessageCircle size={24} />
      </a>

      {(() => {
        const service = findService(serviceDetailId)
        return (
          <AnimatePresence>
            {service && (
              <motion.div
                key={service.id}
                className="service-detail-backdrop"
                role="presentation"
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
                exit={{ opacity: 0 }}
                transition={{ duration: .25 }}
                onMouseDown={(event) => {
                  if (event.target === event.currentTarget) closeServiceDetail()
                }}
              >
            <motion.article
              className="service-detail-page"
              role="dialog"
              aria-modal="true"
              aria-label={`Detail layanan ${service.title}`}
              style={{ transformPerspective: 1000, transformOrigin: 'left center' }}
              initial={{ opacity: 0, rotateY: -16, x: 36, transformOrigin: 'left center' }}
              animate={{ opacity: 1, rotateY: 0, x: 0 }}
              exit={{ opacity: 0, rotateY: 10, x: -24 }}
              transition={{ duration: .38, ease: [0.22, 1, 0.36, 1] }}
              onKeyDown={(event) => {
                if (event.key !== 'Tab') return
                const focusable = Array.from(event.currentTarget.querySelectorAll<HTMLElement>('button, a[href], [tabindex]:not([tabindex="-1"])'))
                  .filter((element) => !element.hasAttribute('disabled'))
                if (focusable.length === 0) return
                const first = focusable[0]
                const last = focusable[focusable.length - 1]
                if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus() }
                else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus() }
              }}
            >
              <button ref={serviceDetailCloseRef} className="modal-close service-detail-close" onClick={closeServiceDetail} aria-label="Tutup detail layanan"><X /></button>
              <header className="service-detail-hero">
                <div className="section-label">Layanan NEW RAJAWALI MOTOR</div>
                <h1>{service.title}</h1>
                <p>{service.longDescription}</p>
                <span className="service-detail-art" aria-hidden="true"><ServiceIcon part={service.part} size={54} /></span>
              </header>
              <div className="service-detail-grid">
                <section>
                  <h2>Masalah yang ditangani</h2>
                  <ul>{service.problems.map((item) => <li key={item}><Check size={16} /> {item}</li>)}</ul>
                </section>
                <section>
                  <h2>Gejala umum</h2>
                  <ul className="symptom">{service.symptoms.map((item) => <li key={item}><CircleGauge size={16} /> {item}</li>)}</ul>
                </section>
                <section>
                  <h2>Manfaat</h2>
                  <ul>{service.benefits.map((item) => <li key={item}><ShieldCheck size={16} /> {item}</li>)}</ul>
                </section>
                <section>
                  <h2>Prosedur pengerjaan</h2>
                  <ol className="service-detail-steps">{service.procedures.map((item, index) => <li key={item}><span>{String(index + 1).padStart(2, '0')}</span><p>{item}</p></li>)}</ol>
                </section>
              </div>
              <p className="service-detail-note">Estimasi durasi dan biaya dikonfirmasi admin sebelum pengerjaan dimulai.</p>
              <div className="service-detail-footer">
                <button className="primary-button" onClick={() => bookServiceFromDetail(service.id)}>Booking layanan ini <ArrowRight size={17} /></button>
                <a className="secondary-button" href={`https://wa.me/${customerServiceWhatsapp}?text=${encodeURIComponent(`Halo NEW RAJAWALI MOTOR, saya ingin bertanya tentang layanan ${service.title}.`)}`} target="_blank" rel="noreferrer">
                  <MessageCircle size={17} /> Tanya admin
                </a>
              </div>
            </motion.article>
              </motion.div>
            )}
          </AnimatePresence>
        )
      })()}

      {bookingOpen && (
        <div className="modal-backdrop" role="presentation" onMouseDown={(event) => {
          if (event.target !== event.currentTarget) return
          setBookingOpen(false)
          if (window.history.state?.rajawaliOverlay) window.history.replaceState({}, '', window.location.href)
        }}>
          <div className="booking-modal" role="dialog" aria-modal="true" aria-label="Form booking servis">
            <button className="modal-close" onClick={() => {
              setBookingOpen(false)
              if (window.history.state?.rajawaliOverlay) window.history.replaceState({}, '', window.location.href)
            }} aria-label="Tutup"><X /></button>
            {!submitted ? (
              <>
                <div className="modal-heading">
                  <div className="section-label">Booking servis</div>
                  <h2>Atur jadwal perawatan.</h2>
                  <p>Isi data kendaraan dan pilih waktu kunjungan Anda.</p>
                </div>
                <form className="booking-form" onSubmit={submitBooking}>
                  <div className="form-row">
                    <label>Nama pelanggan<input name="name" required placeholder="Nama lengkap" /></label>
                    <label>Nomor WhatsApp<input name="phone" required inputMode="tel" pattern="[0-9 +]{10,15}" placeholder="08xx xxxx xxxx" /></label>
                  </div>
                  <div className="form-row">
                    <label>Jenis kendaraan<select name="vehicleType" required defaultValue=""><option value="" disabled>Pilih jenis</option><option>Mobil</option><option>Mobil Niaga</option><option>Truk</option><option>Bus</option><option>Armada Perusahaan</option></select></label>
                    <label>Merek kendaraan<input name="brand" required placeholder="Contoh: Toyota" /></label>
                  </div>
                  <div className="form-row three">
                    <label>Model<input name="model" required placeholder="Innova" /></label>
                    <label>Nomor polisi<input name="plate" required placeholder="B 1234 XX" /></label>
                    <label>Tahun <span>(opsional)</span><input name="year" inputMode="numeric" placeholder="2022" /></label>
                  </div>
                  <fieldset className="service-picker-label" aria-required="true">
                    <legend>Jenis layanan</legend>
                    <span className="field-hint">Pilih satu atau beberapa layanan</span>
                    <div className="service-options">
                      {services.map(({ id, title }) => (
                        <label className={selectedServices.includes(title) ? 'service-option selected' : 'service-option'} key={id}>
                          <input type="checkbox" name="service" value={title} checked={selectedServices.includes(title)} onChange={(event) => {
                            const selected = event.target.checked
                              ? [...selectedServices, title]
                              : selectedServices.filter((name) => name !== title)
                            setSelectedServices(selected)
                            syncSelectedServicesInUrl(selected)
                          }} />
                          <span>{title}</span>
                          {selectedServices.includes(title) && <Check size={15} />}
                        </label>
                      ))}
                    </div>
                  </fieldset>
                  <label>Keluhan atau kerusakan<textarea name="complaint" required rows={3} placeholder="Ceritakan kondisi kendaraan Anda..." /></label>
                  <div className="form-row">
                    <label>Tanggal<select name="date" required defaultValue=""><option value="" disabled>Pilih tanggal</option>{bookingDateChoices.map(({ value, label }) => <option value={value} key={value}>{label}</option>)}</select></label>
                    <label>Jam<select name="time" required defaultValue=""><option value="" disabled>Pilih jam</option>{bookingSlots.map((slot) => <option key={slot}>{slot}</option>)}</select></label>
                  </div>
                  <button className="primary-button submit-button" type="submit">Kirim Booking <ArrowRight size={18} /></button>
                </form>
              </>
            ) : (
              <div className="success-state">
                <span className="success-icon"><Check size={32} /></span>
                <div className="section-label">Booking diterima</div>
                <h2>Permintaan Anda telah tercatat.</h2>
                <p>Nomor booking Anda:</p>
                <strong className="booking-code">{bookingDisplayCode(submitted)}</strong>
                <div className="booking-summary">
                  <span><CalendarDays size={16} /> {new Date(submitted.date).toLocaleDateString('id-ID', { day: 'numeric', month: 'long', year: 'numeric' })}</span>
                  <span><Clock3 size={16} /> {submitted.time} WIB</span>
                </div>
                <button className="primary-button" onClick={() => copyMessage(submitted)}><MessageCircle size={18} /> Konfirmasi via WhatsApp</button>
                <button className="text-button success-close" onClick={() => {
                  setBookingOpen(false)
                  if (window.history.state?.rajawaliOverlay) window.history.replaceState({}, '', window.location.href)
                }}>Selesai</button>
              </div>
            )}
          </div>
        </div>
      )}

      {statusOpen && (
        <div className="modal-backdrop" role="presentation" onMouseDown={(event) => {
          if (event.target !== event.currentTarget) return
          setStatusOpen(false)
          if (window.history.state?.rajawaliOverlay) window.history.replaceState({}, '', window.location.href)
        }}>
          <div className="status-modal" role="dialog" aria-modal="true" aria-label="Cek status booking">
            <button className="modal-close" onClick={() => {
              setStatusOpen(false)
              if (window.history.state?.rajawaliOverlay) window.history.replaceState({}, '', window.location.href)
            }} aria-label="Tutup"><X /></button>
            <div className="section-label">Status servis</div>
            <h2>Cek booking Anda.</h2>
            <form className="status-form" onSubmit={findStatus}>
              <div className="status-input"><Search size={18} /><input value={statusQuery} onChange={(event) => setStatusQuery(event.target.value)} placeholder="Kode booking (opsional)" /></div>
              <span className="status-lookup-hint">Atau cari dengan pasangan data berikut:</span>
              <input className="status-contact-input" value={statusPhone} onChange={(event) => setStatusPhone(event.target.value)} placeholder="Nomor telepon saat booking" inputMode="tel" />
              <input className="status-contact-input" value={statusPlate} onChange={(event) => setStatusPlate(event.target.value.toUpperCase())} placeholder="Plat kendaraan" />
              <button className="primary-button" type="submit">Cari</button>
            </form>
            {statusResult ? (
              <div className="status-result">
                <span>Status terkini</span>
                <strong>{statusResult.status}</strong>
                <p>{bookingDisplayCode(statusResult)} • {statusResult.brand} {statusResult.model}</p>
              </div>
            ) : statusError ? (
              <p className="status-empty">{statusError}</p>
            ) : statusQuery && <p className="status-empty">Belum ada booking yang cocok dengan pencarian Anda.</p>}
          </div>
        </div>
      )}

      {accountOpen && (
        <div className="modal-backdrop" role="presentation" onMouseDown={(event) => {
          if (event.target !== event.currentTarget) return
          setAccountOpen(false)
          if (window.history.state?.rajawaliOverlay) window.history.replaceState({}, '', window.location.href)
        }}>
          <div className="account-modal" role="dialog" aria-modal="true" aria-label="Portal pelanggan NEW RAJAWALI MOTOR">
            <button className="modal-close" onClick={() => {
              setAccountOpen(false)
              if (window.history.state?.rajawaliOverlay) window.history.replaceState({}, '', window.location.href)
            }} aria-label="Tutup"><X /></button>
            {customerEmail ? (
              <>
                <div className="section-label">Portal pelanggan</div>
                <h2>Selamat datang kembali.</h2>
                <p className="account-email">{customerEmail}</p>
                {accountNotice && <p className="account-notice" role="status">{accountNotice}</p>}
                <form className="profile-form" onSubmit={saveCustomerProfile}>
                  <strong>Profil Anda</strong>
                  <div className="customer-profile-avatar">
                    {pendingCustomerAvatarUrl
                      ? <img src={pendingCustomerAvatarUrl} alt="Pratinjau avatar profil pelanggan" />
                      : customerAvatarUrl
                      ? <img src={customerAvatarUrl} alt="Avatar profil pelanggan" />
                      : <span aria-hidden="true">{customerName.trim().charAt(0).toUpperCase() || 'U'}</span>}
                    <FileUploadField
                      label={profileBusy ? 'Memproses...' : 'Ganti avatar'}
                      accept="image/jpeg,image/png,image/webp"
                      busy={profileBusy}
                      disabled={profileBusy}
                      previewUrl={pendingCustomerAvatarUrl || undefined}
                      onPickerStart={startFilePicker}
                      onPickerEnd={releaseFilePickerGuard}
                      onFileSelect={(file) => { void uploadCustomerAvatar(file) }}
                    />
                    {(customerAvatarPath || pendingCustomerAvatarUrl) && (
                      <button type="button" className="profile-avatar-remove" onClick={() => { void removeCustomerAvatar() }} disabled={profileBusy}>
                        Hapus avatar
                      </button>
                    )}
                  </div>
                  <div className="profile-fields">
                    <input aria-label="Nama lengkap" value={customerName} onChange={(event) => setCustomerName(event.target.value)} placeholder="Nama lengkap" required />
                    <input aria-label="Nomor WhatsApp" value={customerPhone} onChange={(event) => setCustomerPhone(event.target.value)} placeholder="Nomor WhatsApp" inputMode="tel" />
                  </div>
                  {accountError && <p className="account-error" role="alert">{accountError}</p>}
                  <button className="profile-save" type="submit" disabled={profileBusy}>
                    {profileBusy ? 'Menyimpan...' : 'Simpan profil'}
                  </button>
                </form>
                <div className="account-section-title"><strong>Kendaraan saya</strong></div>
                <div className="customer-vehicles">{customerVehicles.map((vehicle) => (
                  <article key={vehicle.id}><span className="vehicle-avatar"><Wrench size={16} /></span><div><strong>{vehicle.brand} {vehicle.model}</strong><small>{vehicle.plate} · {vehicle.vehicleType}{vehicle.year ? ` · ${vehicle.year}` : ''}</small></div></article>
                ))}</div>
                <form className="vehicle-form" onSubmit={addCustomerVehicle}>
                  <input name="plate" required placeholder="Nomor polisi" aria-label="Nomor polisi" />
                  <input name="brand" required placeholder="Merek" aria-label="Merek kendaraan" />
                  <input name="model" required placeholder="Model" aria-label="Model kendaraan" />
                  <select name="vehicleType" required defaultValue=""><option value="" disabled>Jenis</option><option>Mobil</option><option>Mobil Niaga</option><option>Truk</option><option>Bus</option><option>Armada</option></select>
                  <input name="year" type="number" min="1900" max="2100" placeholder="Tahun" aria-label="Tahun kendaraan" />
                  <button type="submit">Tambah kendaraan <ArrowRight size={15} /></button>
                </form>
                <div className="account-section-title"><strong>Booking servis</strong><button className="text-button" onClick={loadCustomerBookings}>Perbarui</button></div>
                {accountError && <p className="account-error">{accountError}</p>}
                {customerBookings.length ? <div className="customer-bookings">{customerBookings.map((booking) => (
                  <article key={booking.id}><div><strong>{booking.brand} {booking.model}</strong><small>{booking.plate} · {booking.service}</small></div><span className="booking-status">{booking.status}</span><small>{new Date(booking.date).toLocaleDateString('id-ID', { day: 'numeric', month: 'short' })} · {booking.time}</small></article>
                ))}</div> : <div className="account-empty">Belum ada booking terhubung ke akun ini. Booking berikutnya akan otomatis muncul di sini.</div>}
                <div className="account-section-title"><strong>Tagihan & invoice</strong></div>
                <div className="customer-payment-panel">
                  <strong>Informasi pembayaran dari admin</strong>
                  {paymentSettingsError && <small role="alert">{paymentSettingsError}</small>}
                  {!paymentSettingsError && paymentSettings.enabled_methods.length === 0 && (
                    <small>Admin belum memasukkan rekening atau QRIS.</small>
                  )}
                  {paymentSettings.enabled_methods.includes('bank_transfer') && paymentSettings.bank_account_number && (
                    <div className="customer-payment-bank">
                      <b>{paymentSettings.bank_name}</b>
                      <span>{paymentSettings.bank_account_number}</span>
                      <small>Atas nama {paymentSettings.bank_account_name}</small>
                    </div>
                  )}
                  {paymentSettings.enabled_methods.includes('qris') && paymentSettings.qris_image_url && (
                    <>
                      <img className="customer-payment-qris" src={paymentSettings.qris_image_url} alt="QRIS pembayaran NEW RAJAWALI MOTOR" />
                      <PaymentFileActions
                        fileName="QRIS pembayaran"
                        contentType="image/jpeg"
                        language="id"
                        resolveUrl={() => paymentSettings.qris_image_url}
                      />
                    </>
                  )}
                  {paymentSettings.enabled_methods.includes('midtrans') && (
                    <small>Pembayaran online tersedia melalui checkout Midtrans.</small>
                  )}
                  {paymentSettings.instructions && <small>{paymentSettings.instructions}</small>}
                  <small>Admin akan memverifikasi pembayaran dan mencatatnya di aplikasi admin. Invoice resmi muncul setelah lunas.</small>
                </div>
                {customerInvoices.length ? <div className="customer-bookings">{customerInvoices.map((invoice) => (
                  <article key={invoice.id}>
                    <div>
                      <strong>{invoice.payment_status === 'Dibayar' ? invoice.invoice_number : 'Tagihan servis'}</strong>
                      <small>{invoice.description}</small>
                      <small>Total {formatRupiah(Number(invoice.amount))} · Terbayar {formatRupiah(paidForInvoice(invoice))}</small>
                      <small>Sisa tagihan {formatRupiah(Math.max(0, Number(invoice.amount) - paidForInvoice(invoice)))}</small>
                    </div>
                    <span className="booking-status">{invoice.payment_status}</span>
                    {invoice.due_at && <small>Jatuh tempo {new Date(invoice.due_at).toLocaleDateString('id-ID')}</small>}
                    {invoice.payment_status === 'Dibayar' && customerInvoiceItems.filter((item) => item.invoice_id === invoice.id).length > 0 && (
                      <div className="customer-invoice-details">
                        <strong>Rincian invoice</strong>
                        {customerInvoiceItems.filter((item) => item.invoice_id === invoice.id).map((item) => (
                          <small key={item.id}>{item.description} · {Number(item.quantity).toLocaleString('id-ID')} × {formatRupiah(Number(item.unit_price))} = {formatRupiah(Number(item.line_total))}</small>
                        ))}
                      </div>
                    )}
                    {customerInvoicePayments.some((payment) => payment.invoice_id === invoice.id) && (
                      <div className="customer-invoice-details">
                        <strong>Riwayat pembayaran</strong>
                        {customerInvoicePayments.filter((payment) => payment.invoice_id === invoice.id).map((payment) => (
                          <small key={payment.id}>{new Date(payment.created_at).toLocaleDateString('id-ID')} · {formatRupiah(Number(payment.amount))} · {payment.payment_method} · {payment.status}</small>
                        ))}
                      </div>
                    )}
                    {Number(invoice.amount) > paidForInvoice(invoice) && (
                      <>
                      <a
                        className="text-button"
                        href={createPaymentContactLink(
                          customerServiceWhatsapp,
                          invoice.invoice_number,
                          invoice.description,
                          Math.max(0, Number(invoice.amount) - paidForInvoice(invoice)),
                        )}
                        target="_blank"
                        rel="noreferrer"
                      >
                        Sudah bayar? Hubungi admin untuk verifikasi <ArrowRight size={16} />
                      </a>
                      </>
                    )}
                  </article>
                ))}</div> : <div className="account-empty">Tagihan servis akan tampil di sini setelah dibuat oleh bengkel. Invoice resmi tersedia setelah lunas.</div>}
                <button className="primary-button account-booking" onClick={() => { setAccountOpen(false); openBooking() }}>Booking servis <ArrowRight size={17} /></button>
                <button className="account-logout" onClick={async () => { await supabase.auth.signOut(); setCustomerEmail('') }}>Keluar dari akun</button>
                <div className="account-delete-zone">
                  <strong>Hapus akun</strong>
                  <p>Menghapus akun bersifat permanen. Profil, kendaraan tersimpan, dan foto profil dihapus atau dianonimkan menjadi “Pengguna Terhapus”; riwayat booking, invoice, dan pembayaran yang wajib disimpan tetap dipertahankan tanpa tautan akun. Baca <a href="/privacy.html#penghapusan-akun">Privacy Policy — Penghapusan Akun</a>.</p>
                  {!confirmingAccountDelete ? (
                    <button type="button" className="account-logout" onClick={() => setConfirmingAccountDelete(true)}>Hapus akun</button>
                  ) : (
                    <div className="account-delete-confirm-actions">
                      <p>Tindakan ini tidak dapat dibatalkan. Lanjutkan menghapus akun Anda?</p>
                      <button type="button" className="primary-button account-delete-confirm" disabled={accountDeleteBusy} onClick={() => { void requestAccountDeletion() }}>
                        {accountDeleteBusy ? 'Memproses...' : 'Ya, hapus akun saya'}
                      </button>
                      <button type="button" className="text-button" disabled={accountDeleteBusy} onClick={() => setConfirmingAccountDelete(false)}>Batal</button>
                    </div>
                  )}
                </div>
              </>
            ) : (
              <>
                <div className="section-label">{accountMode === 'signup' ? 'Buat akun pelanggan' : accountMode === 'reset' || accountMode === 'update' ? 'Pemulihan akun' : 'Portal pelanggan'}</div>
                <h2>{accountMode === 'signup' ? 'Mulai lebih praktis.' : accountMode === 'reset' ? 'Atur ulang password.' : accountMode === 'update' ? 'Buat password baru.' : 'Servis Anda, selalu terpantau.'}</h2>
                <p>{accountMode === 'update' ? 'Pilih password baru untuk akun Anda.' : 'Masuk untuk melihat booking servis Anda dengan aman.'}</p>
                <form className="account-form" onSubmit={submitAccount}>
                  {accountMode !== 'update' && <label>Email<input type="email" autoComplete="email" value={accountEmail} onChange={(event) => setAccountEmail(event.target.value)} required placeholder="nama@email.com" /></label>}
                  {accountMode !== 'reset' && <label>{accountMode === 'update' ? 'Password baru' : 'Password'}<input type="password" autoComplete={accountMode === 'signup' || accountMode === 'update' ? 'new-password' : 'current-password'} minLength={8} value={accountPassword} onChange={(event) => setAccountPassword(event.target.value)} required placeholder="Minimal 8 karakter" /></label>}
                  {accountError && <p className="account-error" role="alert">{accountError}</p>}
                  {accountNotice && <p className="account-notice" role="status">{accountNotice}</p>}
                  <button className="primary-button" type="submit" disabled={accountBusy}>{accountBusy ? 'Memproses...' : accountMode === 'signup' ? 'Daftar dengan email' : accountMode === 'reset' ? 'Kirim tautan reset' : accountMode === 'update' ? 'Simpan password baru' : 'Masuk'} <ArrowRight size={17} /></button>
                </form>
                {accountMode === 'login' && <button className="google-button" onClick={signInWithGoogle}>Lanjutkan dengan Google</button>}
                <div className="account-links">
                  {accountMode !== 'login' && <button onClick={() => { setAccountMode('login'); setAccountNotice('') }}>Kembali ke masuk</button>}
                  {accountMode === 'login' && <><button onClick={() => { setAccountMode('signup'); setAccountError('') }}>Buat akun</button><button onClick={() => { setAccountMode('reset'); setAccountError('') }}>Lupa password?</button></>}
                </div>
                <p className="account-privacy-note">Dengan masuk atau membuat akun, Anda menyetujui <a href="/privacy.html">Privacy Policy</a> kami, termasuk ketentuan <a href="/privacy.html#penghapusan-akun">Penghapusan Akun</a>.</p>
              </>
            )}
          </div>
        </div>
      )}
      {toast && <div className="selection-toast" role="status"><Check size={17} />{toast}</div>}
    </div>
    </MotionConfig>
  )
}

export default App
