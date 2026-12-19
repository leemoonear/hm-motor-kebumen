import { renderDocument } from '../../shared/print/document.js'
import fontUrl from '../../android/app/src/main/res/raw/manrope.ttf?url'

const HOST_ID = 'rajawali-print-root'

// Muat font lebih awal supaya sudah siap saat dialog cetak dibuka.
if (typeof document !== 'undefined') {
  void document.fonts?.load("400 12px 'RajawaliDoc'")
  void document.fonts?.load("800 12px 'RajawaliDoc'")
}

/**
 * Cetak dokumen bersama (format sama dengan Android).
 * Sengaja sinkron: window.print() harus dipanggil di dalam gesture pengguna,
 * karena browser HP memblokir cetak setelah await/promise.
 */
export function printDocument(kind: 'invoice' | 'finance' | 'receipt', data: Record<string, unknown>) {
  document.getElementById(HOST_ID)?.remove()
  document.getElementById(`${HOST_ID}-style`)?.remove()

  const absolute = (path: string) => new URL(path, window.location.href).href
  const doc = renderDocument(kind, {
    ...data,
    fontUrl: absolute(fontUrl),
    logoUrl: absolute('/logo/rajawali-logo.png'),
  })

  // Semua aturan dokumen dibatasi @media print: tidak bisa mengubah tampilan
  // aplikasi di layar, bahkan bila pembersihan setelah cetak terlambat.
  const style = document.createElement('style')
  style.id = `${HOST_ID}-style`
  style.textContent = `#${HOST_ID}{display:none}
@media print {
  ${doc.pageCss}
  ${doc.css}
  html,body{height:auto!important;min-height:0!important;margin:0!important;padding:0!important;background:#fff!important;overflow:visible!important}
  body>*:not(#${HOST_ID}){display:none!important}
  #${HOST_ID}{display:block!important}
}`
  const host = document.createElement('div')
  host.id = HOST_ID
  host.innerHTML = doc.body
  document.head.append(style)
  document.body.append(host)

  window.addEventListener('afterprint', () => {
    host.remove()
    style.remove()
  }, { once: true })
  window.print()
}
