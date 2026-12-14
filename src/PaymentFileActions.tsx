import { useEffect, useState } from 'react'
import { Download, ExternalLink, Eye, RotateCcw, X, ZoomIn, ZoomOut } from 'lucide-react'
import './payment-file-actions.css'

type PaymentFileActionsProps = {
  fileName: string
  contentType: string
  language: 'id' | 'en'
  resolveUrl: () => Promise<string> | string
}

type PaymentFile = {
  fileName: string
  contentType: string
  url: string
}

const labels = {
  id: {
    view: 'Buka / lihat',
    save: 'Simpan',
    zoomIn: 'Perbesar',
    zoomOut: 'Perkecil',
    resetZoom: 'Atur ulang zoom',
    close: 'Tutup',
    openPdf: 'Buka PDF di tab baru',
    openError: 'File tidak dapat dibuka.',
    saveError: 'File tidak dapat disimpan. Coba buka file lalu gunakan opsi simpan dari penampil.',
    saveFailed: 'File gagal diunduh.',
  },
  en: {
    view: 'Open / view',
    save: 'Save',
    zoomIn: 'Zoom in',
    zoomOut: 'Zoom out',
    resetZoom: 'Reset zoom',
    close: 'Close',
    openPdf: 'Open PDF in new tab',
    openError: 'The file could not be opened.',
    saveError: 'The file could not be saved. Open it and use the viewer’s save option.',
    saveFailed: 'The file could not be downloaded.',
  },
} as const

function extensionFromMimeType(contentType: string): string | null {
  switch (contentType.split(';', 1)[0].trim().toLowerCase()) {
    case 'image/jpeg': return 'jpg'
    case 'image/png': return 'png'
    case 'image/webp': return 'webp'
    case 'application/pdf': return 'pdf'
    default: return null
  }
}

function fileNameForDownload(fileName: string, contentType: string): string {
  const extension = extensionFromMimeType(contentType)
  if (!extension) return fileName
  const baseName = fileName.replace(/\.[^.]+$/, '')
  return `${baseName}.${extension}`
}

export default function PaymentFileActions({
  fileName,
  contentType,
  language,
  resolveUrl,
}: PaymentFileActionsProps) {
  const text = labels[language]
  const [file, setFile] = useState<PaymentFile | null>(null)
  const [zoom, setZoom] = useState(1)
  const [busy, setBusy] = useState<'open' | 'save' | null>(null)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!file) return
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setFile(null)
    }
    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.body.style.overflow = previousOverflow
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [file])

  const openFile = async () => {
    setBusy('open')
    setError('')
    try {
      const url = await resolveUrl()
      if (!url) throw new Error(text.openError)
      setZoom(1)
      setFile({ fileName, contentType, url })
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : text.openError)
    } finally {
      setBusy(null)
    }
  }

  const saveFile = async () => {
    setBusy('save')
    setError('')
    try {
      const url = await resolveUrl()
      if (!url) throw new Error(text.saveError)
      const response = await fetch(url)
      if (!response.ok) throw new Error(text.saveError)
      const blob = await response.blob()
      if (blob.size === 0) throw new Error(text.saveError)
      const objectUrl = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = objectUrl
      link.download = fileNameForDownload(fileName, blob.type || contentType)
      document.body.appendChild(link)
      link.click()
      link.remove()
      window.setTimeout(() => URL.revokeObjectURL(objectUrl), 1000)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : text.saveFailed)
    } finally {
      setBusy(null)
    }
  }

  const isImage = contentType.startsWith('image/')

  return (
    <div className="payment-file-actions">
      <button type="button" className="payment-file-action" onClick={() => { void openFile() }} disabled={busy !== null}>
        <Eye size={16} aria-hidden="true" />
        {busy === 'open' ? (language === 'id' ? 'Membuka...' : 'Opening...') : text.view}
      </button>
      <button type="button" className="payment-file-action" onClick={() => { void saveFile() }} disabled={busy !== null}>
        <Download size={16} aria-hidden="true" />
        {busy === 'save' ? (language === 'id' ? 'Menyimpan...' : 'Saving...') : text.save}
      </button>
      {error && <small className="payment-file-error" role="alert">{error}</small>}

      {file && (
        <div
          className="payment-file-backdrop"
          role="presentation"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) setFile(null)
          }}
        >
          <section className="payment-file-dialog" role="dialog" aria-modal="true" aria-label={file.fileName}>
            <header className="payment-file-toolbar">
              <strong title={file.fileName}>{file.fileName}</strong>
              <div className="payment-file-toolbar-actions">
                {isImage ? (
                  <>
                    <button type="button" aria-label={text.zoomOut} title={text.zoomOut} onClick={() => setZoom((current) => Math.max(1, current - 0.25))} disabled={zoom <= 1}>
                      <ZoomOut size={18} />
                    </button>
                    <span aria-live="polite">{Math.round(zoom * 100)}%</span>
                    <button type="button" aria-label={text.zoomIn} title={text.zoomIn} onClick={() => setZoom((current) => Math.min(4, current + 0.25))} disabled={zoom >= 4}>
                      <ZoomIn size={18} />
                    </button>
                    <button type="button" aria-label={text.resetZoom} title={text.resetZoom} onClick={() => setZoom(1)}>
                      <RotateCcw size={17} />
                    </button>
                  </>
                ) : (
                  <a href={file.url} target="_blank" rel="noopener noreferrer">
                    <ExternalLink size={17} />
                    {text.openPdf}
                  </a>
                )}
                <button type="button" aria-label={text.close} title={text.close} onClick={() => setFile(null)}>
                  <X size={20} />
                </button>
              </div>
            </header>
            {isImage ? (
              <div className="payment-file-image-viewport">
                <img
                  src={file.url}
                  alt={file.fileName}
                  draggable={false}
                  style={{ transform: `scale(${zoom})` }}
                />
              </div>
            ) : (
              <iframe className="payment-file-pdf" title={file.fileName} src={file.url} />
            )}
            <footer className="payment-file-footer">
              <button type="button" className="payment-file-action" onClick={() => { void saveFile() }} disabled={busy !== null}>
                <Download size={16} aria-hidden="true" />
                {busy === 'save' ? (language === 'id' ? 'Menyimpan...' : 'Saving...') : text.save}
              </button>
              {error && <small className="payment-file-error" role="alert">{error}</small>}
            </footer>
          </section>
        </div>
      )}
    </div>
  )
}
