import { useEffect, type CSSProperties } from 'react'

/**
 * Confirmation dialog mirroring the native inverted AlertDialog:
 * dark app -> light dialog, light app -> dark dialog; radius 24,
 * no border, dim 0.35. Dismiss blocked while busy.
 */
export default function InvertedConfirmDialog({
  title,
  body,
  confirmLabel,
  dismissLabel,
  danger = false,
  busy = false,
  darkTheme,
  onConfirm,
  onDismiss,
}: {
  title: string
  body: string
  confirmLabel: string
  dismissLabel: string
  danger?: boolean
  busy?: boolean
  darkTheme: boolean
  onConfirm: () => void
  onDismiss: () => void
}) {
  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape' && !busy) onDismiss()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [busy, onDismiss])

  const vars = {
    '--dlg-panel': darkTheme ? '#FFFFFF' : '#141414',
    '--dlg-ink': darkTheme ? '#111111' : '#FFFFFF',
    '--dlg-muted': darkTheme ? '#6B7280' : '#A3A3A3',
    '--dlg-accent': darkTheme ? '#C40023' : '#E00027',
    '--dlg-deep': darkTheme ? '#111111' : '#FFFFFF',
    '--dlg-danger': darkTheme ? '#DC2626' : '#FF6B6B',
  } as CSSProperties

  return (
    <div className="cal-dialog-backdrop" style={vars} onClick={() => { if (!busy) onDismiss() }}>
      <div
        className="confirm-dialog-card"
        role="alertdialog"
        aria-modal="true"
        aria-label={title}
        onClick={(event) => event.stopPropagation()}
      >
        <strong className="confirm-dialog-title">{title}</strong>
        <p className="confirm-dialog-body">{body}</p>
        <div className="confirm-dialog-actions">
          <button type="button" className="confirm-dialog-btn" disabled={busy} onClick={onDismiss}>
            {dismissLabel}
          </button>
          <button
            type="button"
            className={danger ? 'confirm-dialog-btn danger' : 'confirm-dialog-btn'}
            disabled={busy}
            onClick={onConfirm}
          >
            {busy ? <span className="confirm-dialog-spinner" aria-hidden="true" /> : confirmLabel}
          </button>
        </div>
      </div>
    </div>
  )
}
