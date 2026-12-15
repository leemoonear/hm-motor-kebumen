import { useCallback, useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { ArrowRight, MessageCircle, RefreshCw, ShieldCheck, Trash2 } from 'lucide-react'
import {
  deleteSupportMessage,
  fetchSupportMessages,
  formatSupportTime,
  openSupportConversation,
  restoreSupportMessage,
  sendSupportMessage,
  type SupportConversation,
  type SupportMessage,
} from './lib/support-chat'

type Props = {
  userId: string
  t: (text: string) => string
  locale: string
  whatsapp: string
}

const pollIntervalMs = 7000

function CustomerSupportChat({ userId, t, locale, whatsapp }: Props) {
  const [conversation, setConversation] = useState<SupportConversation | null>(null)
  const [messages, setMessages] = useState<SupportMessage[]>([])
  const [input, setInput] = useState('')
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [confirmDeleteId, setConfirmDeleteId] = useState<number | null>(null)
  const [undoMessage, setUndoMessage] = useState<SupportMessage | null>(null)
  const undoTimerRef = useRef<number | null>(null)
  const threadRef = useRef<HTMLDivElement | null>(null)
  const mounted = useRef(true)
  // Parents recreate `t` on every render; routing it (and the conversation)
  // through refs keeps `load` stable so poll timers are not reset constantly.
  const translateRef = useRef(t)
  const conversationRef = useRef<SupportConversation | null>(null)
  const requestRef = useRef(0)
  const nearBottomRef = useRef(true)

  useEffect(() => { translateRef.current = t })

  const load = useCallback(async (quiet = false) => {
    const token = ++requestRef.current
    if (!quiet) setLoading(true)
    try {
      const activeConversation = conversationRef.current ?? await openSupportConversation(userId)
      const nextMessages = await fetchSupportMessages(activeConversation.id)
      if (!mounted.current || token !== requestRef.current) return
      conversationRef.current = activeConversation
      setConversation(activeConversation)
      setMessages(nextMessages)
      setError('')
    } catch (loadError) {
      if (!mounted.current || token !== requestRef.current) return
      setError(loadError instanceof Error ? loadError.message : translateRef.current('Chat admin tidak dapat dimuat.'))
    } finally {
      if (mounted.current && !quiet && token === requestRef.current) setLoading(false)
    }
  }, [userId])

  useEffect(() => {
    mounted.current = true
    conversationRef.current = null
    setConversation(null)
    setMessages([])
    nearBottomRef.current = true
    void load()
    return () => { mounted.current = false }
  }, [userId, load])

  useEffect(() => {
    const timer = window.setInterval(() => {
      if (document.visibilityState === 'hidden') return
      void load(true)
    }, pollIntervalMs)
    const onVisible = () => { if (document.visibilityState === 'visible') void load(true) }
    document.addEventListener('visibilitychange', onVisible)
    return () => {
      window.clearInterval(timer)
      document.removeEventListener('visibilitychange', onVisible)
    }
  }, [load])

  useEffect(() => {
    const thread = threadRef.current
    if (!thread) return
    const last = messages[messages.length - 1]
    // Only follow the thread when the reader is already at the bottom (or
    // just sent a message); polling must not yank them away from history.
    if (nearBottomRef.current || last?.sender_id === userId) thread.scrollTop = thread.scrollHeight
  }, [messages, loading, userId])

  const handleThreadScroll = () => {
    const thread = threadRef.current
    if (thread) nearBottomRef.current = thread.scrollHeight - thread.scrollTop - thread.clientHeight < 80
  }

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const body = input.trim()
    if (!body || busy || !conversation) return
    setBusy(true)
    setError('')
    try {
      const created = await sendSupportMessage(conversation.id, userId, body)
      nearBottomRef.current = true
      setMessages((current) => current.some((message) => message.id === created.id) ? current : [...current, created])
      setInput('')
      void load(true)
    } catch (sendError) {
      setError(sendError instanceof Error ? sendError.message : t('Pesan tidak dapat dikirim.'))
    } finally {
      setBusy(false)
    }
  }

  useEffect(() => () => {
    if (undoTimerRef.current !== null) window.clearTimeout(undoTimerRef.current)
  }, [])

  const handleDeleteMessage = async (message: SupportMessage) => {
    setConfirmDeleteId(null)
    setMessages((current) => current.filter((item) => item.id !== message.id))
    setUndoMessage(message)
    if (undoTimerRef.current !== null) window.clearTimeout(undoTimerRef.current)
    undoTimerRef.current = window.setTimeout(() => setUndoMessage(null), 30000)
    try {
      await deleteSupportMessage(message.id)
      void load(true)
    } catch (deleteError) {
      setUndoMessage(null)
      if (undoTimerRef.current !== null) window.clearTimeout(undoTimerRef.current)
      setError(deleteError instanceof Error ? deleteError.message : t('Pesan tidak dapat dihapus.'))
      void load(true)
    }
  }

  const handleUndoDelete = async () => {
    if (!undoMessage) return
    const message = undoMessage
    if (undoTimerRef.current !== null) window.clearTimeout(undoTimerRef.current)
    setUndoMessage(null)
    try {
      await restoreSupportMessage(message.id)
      await load(true)
    } catch (restoreError) {
      setError(restoreError instanceof Error ? restoreError.message : t('Pesan tidak dapat dipulihkan.'))
      await load(true)
    }
  }

  return (
    <div className="support-chat">
      <p className="mobile-chat-disclaimer">
        {t('Pesan Anda diteruskan ke admin NEW RAJAWALI MOTOR. Balasan masuk otomatis tanpa memuat ulang halaman.')}
      </p>

      <div className="mobile-chat-thread" ref={threadRef} onScroll={handleThreadScroll}>
        {loading ? (
          <p className="mobile-chat-notice" role="status">{t('Memuat percakapan...')}</p>
        ) : messages.length === 0 ? (
          <div className="mobile-chat-welcome">
            <ShieldCheck size={20} />
            <strong>{t('Mulai percakapan dengan admin')}</strong>
            <p>{t('Sampaikan pertanyaan tentang booking, pembayaran, atau kondisi kendaraan Anda.')}</p>
          </div>
        ) : messages.map((message, index) => {
          const fromCustomer = message.sender_id === userId
          const showLabel = index === 0 || (messages[index - 1].sender_id === userId) !== fromCustomer
          return (
            <div className={`mobile-chat-message ${fromCustomer ? 'user customer' : 'assistant staff'}`} key={message.id}>
              {showLabel && <small>{fromCustomer ? t('Anda') : t('ADMIN NEW RAJAWALI MOTOR')}</small>}
              <p>{message.body}</p>
              <time dateTime={message.created_at}>{formatSupportTime(message.created_at, locale)}</time>
              {fromCustomer && confirmDeleteId !== message.id && (
                <button type="button" className="support-message-delete" aria-label={t('Hapus pesan')} onClick={() => setConfirmDeleteId(message.id)}>
                  <Trash2 size={14} />
                </button>
              )}
              {fromCustomer && confirmDeleteId === message.id && (
                <span className="support-delete-confirm">
                  <small>{t('Hapus pesan ini?')}</small>
                  <button type="button" onClick={() => { void handleDeleteMessage(message) }}>{t('Hapus')}</button>
                  <button type="button" onClick={() => setConfirmDeleteId(null)}>{t('Batal')}</button>
                </span>
              )}
            </div>
          )
        })}
      </div>

      {error && <p className="mobile-error" role="alert">{error}</p>}
      {undoMessage && (
        <div className="support-undo-bar" role="status">
          <span>{t('Pesan dihapus.')}</span>
          <button type="button" onClick={() => { void handleUndoDelete() }}>{t('Urungkan')}</button>
        </div>
      )}

      <form className="mobile-chat-composer" onSubmit={submit}>
        <label htmlFor="customer-support-input">{t('Pesan ke admin')}</label>
        <textarea
          className="field-input"
          id="customer-support-input"
          value={input}
          onChange={(event) => setInput(event.target.value)}
          placeholder={t('Tulis pesan...')}
          maxLength={2000}
          rows={2}
          disabled={busy || loading || !conversation}
        />
        <div className="support-chat-actions">
          <button className="mobile-secondary-button" type="button" onClick={() => { void load() }} disabled={busy || loading}>
            <RefreshCw size={15} /> {t('Muat ulang')}
          </button>
          <button className="mobile-primary-button" type="submit" disabled={busy || loading || !input.trim() || !conversation}>
            {busy ? t('Mengirim...') : t('Kirim pesan')} <ArrowRight size={16} />
          </button>
        </div>
      </form>

      <div className="mobile-help-card">
        <MessageCircle size={18} />
        <div>
          <strong>{t('Butuh bantuan langsung?')}</strong>
          <small>{t('Hubungi admin NEW RAJAWALI MOTOR via WhatsApp.')}</small>
        </div>
        <a href={`https://wa.me/${whatsapp}`} target="_blank" rel="noreferrer" aria-label="Chat WhatsApp"><ArrowRight size={16} /></a>
      </div>
    </div>
  )
}

export default CustomerSupportChat
