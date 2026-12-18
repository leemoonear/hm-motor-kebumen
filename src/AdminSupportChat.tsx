import { useCallback, useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { MessageCircle, RefreshCw, Send, Trash2 } from 'lucide-react'
import {
  deleteSupportMessage,
  fetchSupportConversations,
  fetchSupportMessages,
  formatSupportTime,
  restoreSupportMessage,
  sendSupportMessage,
  type SupportConversation,
  type SupportMessage,
} from './lib/support-chat'

type Props = {
  staffId: string
  t: (text: string) => string
  locale: string
  onWaitingCountChange?: (count: number) => void
}

const conversationPollMs = 8000
const messagePollMs = 5000

function AdminSupportChat({ staffId, t, locale, onWaitingCountChange }: Props) {
  const [conversations, setConversations] = useState<SupportConversation[]>([])
  const [selectedId, setSelectedId] = useState('')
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
  // See CustomerSupportChat: keep `t` in a ref so poll timers stay stable.
  const translateRef = useRef(t)
  const conversationsRequestRef = useRef(0)
  const messagesRequestRef = useRef(0)
  const nearBottomRef = useRef(true)
  // Keep the callback in a ref: the parent passes a state setter today, but
  // this keeps polling effects stable for any callback identity.
  const waitingCountRef = useRef(onWaitingCountChange)

  useEffect(() => { translateRef.current = t })
  useEffect(() => { waitingCountRef.current = onWaitingCountChange })

  const selected = conversations.find((conversation) => conversation.id === selectedId) ?? null

  const loadConversations = useCallback(async (quiet = false) => {
    const token = ++conversationsRequestRef.current
    if (!quiet) setLoading(true)
    try {
      const next = await fetchSupportConversations()
      if (!mounted.current || token !== conversationsRequestRef.current) return
      setConversations(next)
      waitingCountRef.current?.(next.filter((conversation) => conversation.last_message_sender_id === conversation.customer_id).length)
      // Keep the current selection only while it still exists in the list.
      setSelectedId((current) => next.some((conversation) => conversation.id === current) ? current : next[0]?.id || '')
      setError('')
    } catch (loadError) {
      if (!mounted.current || token !== conversationsRequestRef.current) return
      setError(loadError instanceof Error ? loadError.message : translateRef.current('Daftar chat tidak dapat dimuat.'))
    } finally {
      if (mounted.current && !quiet && token === conversationsRequestRef.current) setLoading(false)
    }
  }, [])

  useEffect(() => {
    mounted.current = true
    void loadConversations()
    return () => { mounted.current = false }
  }, [loadConversations])

  useEffect(() => {
    const timer = window.setInterval(() => {
      if (document.visibilityState === 'hidden') return
      void loadConversations(true)
    }, conversationPollMs)
    const onVisible = () => { if (document.visibilityState === 'visible') void loadConversations(true) }
    document.addEventListener('visibilitychange', onVisible)
    return () => {
      window.clearInterval(timer)
      document.removeEventListener('visibilitychange', onVisible)
    }
  }, [loadConversations])

  const loadMessages = useCallback(async (conversationId: string, quiet = false) => {
    const token = ++messagesRequestRef.current
    if (!conversationId) { setMessages([]); return }
    try {
      const next = await fetchSupportMessages(conversationId)
      if (!mounted.current || token !== messagesRequestRef.current) return
      setMessages(next)
      setError('')
    } catch (loadError) {
      if (!mounted.current || quiet || token !== messagesRequestRef.current) return
      setError(loadError instanceof Error ? loadError.message : translateRef.current('Pesan chat tidak dapat dimuat.'))
    }
  }, [])

  useEffect(() => {
    nearBottomRef.current = true
    if (!selectedId) { setMessages([]); return }
    void loadMessages(selectedId)
    const timer = window.setInterval(() => {
      if (document.visibilityState === 'hidden') return
      void loadMessages(selectedId, true)
    }, messagePollMs)
    return () => window.clearInterval(timer)
  }, [selectedId, loadMessages])

  useEffect(() => {
    const thread = threadRef.current
    if (!thread) return
    const last = messages[messages.length - 1]
    if (nearBottomRef.current || last?.sender_id === staffId) thread.scrollTop = thread.scrollHeight
  }, [messages, staffId])

  const handleThreadScroll = () => {
    const thread = threadRef.current
    if (thread) nearBottomRef.current = thread.scrollHeight - thread.scrollTop - thread.clientHeight < 80
  }

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const body = input.trim()
    if (!body || !selectedId || busy) return
    setBusy(true)
    setError('')
    try {
      const created = await sendSupportMessage(selectedId, staffId, body)
      nearBottomRef.current = true
      setMessages((current) => current.some((message) => message.id === created.id) ? current : [...current, created])
      setInput('')
      void loadConversations(true)
    } catch (sendError) {
      setError(sendError instanceof Error ? sendError.message : t('Balasan tidak dapat dikirim.'))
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
      void loadMessages(selectedId, true)
      void loadConversations(true)
    } catch (deleteError) {
      setUndoMessage(null)
      if (undoTimerRef.current !== null) window.clearTimeout(undoTimerRef.current)
      setError(deleteError instanceof Error ? deleteError.message : t('Pesan tidak dapat dihapus.'))
      void loadMessages(selectedId, true)
    }
  }

  const handleUndoDelete = async () => {
    if (!undoMessage) return
    const message = undoMessage
    if (undoTimerRef.current !== null) window.clearTimeout(undoTimerRef.current)
    setUndoMessage(null)
    try {
      await restoreSupportMessage(message.id)
      await loadMessages(selectedId, true)
      void loadConversations(true)
    } catch (restoreError) {
      setError(restoreError instanceof Error ? restoreError.message : t('Pesan tidak dapat dipulihkan.'))
      await loadMessages(selectedId, true)
    }
  }

  return (
    <section className="admin-table-card admin-support" id="admin-support-chat">
      <div className="admin-support-heading">
        <div>
          <div className="section-label">{t('CHAT PELANGGAN')}</div>
          <h2>{t('Percakapan dukungan')}</h2>
          <p>{t('Balas pesan pelanggan dari portal web dan aplikasi. Pesan baru dimuat otomatis.')}</p>
        </div>
        <button type="button" className="secondary-button" onClick={() => { void loadConversations(); void loadMessages(selectedId) }} disabled={loading}>
          <RefreshCw size={15} /> {t('Segarkan')}
        </button>
      </div>

      {error && <div className="admin-error" role="alert">{error}</div>}

      <div className="admin-support-layout">
        <div className="admin-support-list" aria-label={t('Daftar percakapan')}>
          {loading ? (
            <p className="admin-support-empty">{t('Memuat percakapan...')}</p>
          ) : conversations.length === 0 ? (
            <p className="admin-support-empty">{t('Belum ada percakapan pelanggan.')}</p>
          ) : conversations.map((conversation) => {
            const needsReply = conversation.last_message_sender_id === conversation.customer_id
            return (
              <button
                type="button"
                aria-current={conversation.id === selectedId || undefined}
                className={conversation.id === selectedId ? 'active' : ''}
                key={conversation.id}
                onClick={() => setSelectedId(conversation.id)}
              >
                <MessageCircle size={16} />
                <span>
                  <strong>{t('Pelanggan')} · {conversation.customer_id.slice(0, 8)}</strong>
                  <small>{formatSupportTime(conversation.last_message_at, locale)}</small>
                </span>
                {needsReply && <i>{t('Baru')}</i>}
              </button>
            )
          })}
        </div>

        <div className="admin-support-thread-wrap">
          {!selected ? (
            <p className="admin-support-empty">{t('Pilih percakapan untuk membalas.')}</p>
          ) : (
            <>
              <div className="admin-support-thread" ref={threadRef} onScroll={handleThreadScroll}>
                {messages.length === 0 ? (
                  <p className="admin-support-empty">{t('Belum ada pesan pada percakapan ini.')}</p>
                ) : messages.map((message, index) => {
                  const fromStaff = message.sender_id !== selected.customer_id
                  const showLabel = index === 0 || (messages[index - 1].sender_id !== selected.customer_id) !== fromStaff
                  return (
                    <div className={`admin-support-message ${fromStaff ? 'staff' : 'customer'}`} key={message.id}>
                      {showLabel && <small>{fromStaff ? t('Admin NEW RAJAWALI MOTOR') : `${t('Pelanggan')} · ${selected.customer_id.slice(0, 8)}`}</small>}
                      <p>{message.body}</p>
                      <time dateTime={message.created_at}>{formatSupportTime(message.created_at, locale)}</time>
                      {confirmDeleteId !== message.id && (
                        <button type="button" className="support-message-delete" aria-label={t('Hapus pesan')} onClick={() => setConfirmDeleteId(message.id)}>
                          <Trash2 size={14} />
                        </button>
                      )}
                      {confirmDeleteId === message.id && (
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
              {undoMessage && (
                <div className="support-undo-bar" role="status">
                  <span>{t('Pesan dihapus.')}</span>
                  <button type="button" onClick={() => { void handleUndoDelete() }}>{t('Urungkan')}</button>
                </div>
              )}
              <form className="admin-support-composer" onSubmit={submit}>
                <label htmlFor="admin-support-input">{t('Balas pelanggan')}</label>
                <textarea
                  className="field-input"
                  id="admin-support-input"
                  value={input}
                  onChange={(event) => setInput(event.target.value)}
                  placeholder={t('Tulis balasan...')}
                  maxLength={2000}
                  rows={2}
                  disabled={busy}
                />
                <button type="submit" className="primary-button" disabled={busy || !input.trim()}>
                  {busy ? t('Mengirim...') : t('Kirim balasan')} <Send size={15} />
                </button>
              </form>
            </>
          )}
        </div>
      </div>
    </section>
  )
}

export default AdminSupportChat
