import { useEffect, useState, type CSSProperties } from 'react'
import { ChevronLeft, ChevronRight } from 'lucide-react'

/**
 * Month calendar dialog mirroring RajawaliMotorCalendarDialog.kt:
 * inverted theme (dark app -> light dialog, light app -> dark dialog),
 * radius 24, max-width 380, dim 0.35, red selected day, today ring,
 * "Batal" footer. Dates are YYYY-MM-DD keys (UTC-safe comparisons).
 */
export default function CalendarDialog({
  value,
  min,
  max,
  todayKey,
  weekdays,
  locale,
  darkTheme,
  onSelect,
  onClose,
}: {
  value: string
  min: string
  max: string
  todayKey: string
  weekdays: string[]
  locale: string
  darkTheme: boolean
  onSelect: (key: string) => void
  onClose: () => void
}) {
  const initial = parseKey(value >= min ? value : min)
  const [month, setMonth] = useState(() => new Date(initial.getUTCFullYear(), initial.getUTCMonth(), 1))

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  const monthKey = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
  const minMonth = monthKey(parseKey(min))
  const maxMonth = monthKey(parseKey(max))
  const currentMonth = monthKey(month)
  const canPrev = currentMonth > minMonth
  const canNext = currentMonth < maxMonth

  const firstOffset = (new Date(month.getFullYear(), month.getMonth(), 1).getDay() + 6) % 7
  const cells = Array.from({ length: 42 }, (_, index) => {
    const d = new Date(month.getFullYear(), month.getMonth(), index - firstOffset + 1)
    return d
  })

  const monthTitle = month.toLocaleDateString(locale, { month: 'long', year: 'numeric' })
  const title = monthTitle.charAt(0).toUpperCase() + monthTitle.slice(1)

  const vars = {
    '--dlg-panel': darkTheme ? '#FFFFFF' : '#141414',
    '--dlg-ink': darkTheme ? '#111111' : '#FFFFFF',
    '--dlg-muted': darkTheme ? '#6B7280' : '#A3A3A3',
    '--dlg-accent': darkTheme ? '#C40023' : '#E00027',
    '--dlg-deep': darkTheme ? '#111111' : '#FFFFFF',
  } as CSSProperties

  return (
    <div className="cal-dialog-backdrop" style={vars} onClick={onClose}>
      <div
        className="cal-dialog-card"
        role="dialog"
        aria-modal="true"
        aria-label={title}
        onClick={(event) => event.stopPropagation()}
      >
        <div className="cal-dialog-head">
          <div className="cal-dialog-title">
            <span>PILIH TANGGAL</span>
            <strong>{title}</strong>
          </div>
          <button
            type="button"
            className="cal-dialog-nav"
            aria-label="Bulan sebelumnya"
            disabled={!canPrev}
            onClick={() => setMonth((m) => new Date(m.getFullYear(), m.getMonth() - 1, 1))}
          >
            <ChevronLeft size={20} />
          </button>
          <button
            type="button"
            className="cal-dialog-nav"
            aria-label="Bulan berikutnya"
            disabled={!canNext}
            onClick={() => setMonth((m) => new Date(m.getFullYear(), m.getMonth() + 1, 1))}
          >
            <ChevronRight size={20} />
          </button>
        </div>
        <div className="cal-dialog-weekdays" aria-hidden="true">
          {weekdays.map((day) => (
            <span key={day}>{day}</span>
          ))}
        </div>
        <div className="cal-dialog-grid">
          {cells.map((date) => {
            const key = keyOf(date)
            const disabled = key < min || key > max
            const selected = key === value
            const isToday = key === todayKey
            return (
              <button
                key={key}
                type="button"
                className={[
                  'cal-dialog-day',
                  selected && 'selected',
                  isToday && !selected && 'today',
                ].filter(Boolean).join(' ')}
                disabled={disabled}
                aria-pressed={selected}
                aria-label={date.toLocaleDateString(locale, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}
                onClick={() => onSelect(key)}
              >
                {date.getDate()}
              </button>
            )
          })}
        </div>
        <div className="cal-dialog-foot">
          <button type="button" className="cal-dialog-cancel" onClick={onClose}>
            Batal
          </button>
        </div>
      </div>
    </div>
  )
}

function parseKey(key: string): Date {
  const [y, m, d] = key.split('-').map(Number)
  return new Date(y, (m ?? 1) - 1, d ?? 1)
}

function keyOf(date: Date): string {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}
