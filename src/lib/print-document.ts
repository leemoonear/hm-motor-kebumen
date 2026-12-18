import { renderDocument } from '../../shared/print/document.js'
import fontUrl from '../../android/app/src/main/res/raw/manrope.ttf?url'

const HOST_ID = 'rajawali-print-root'

/** Cetak dokumen bersama (format sama dengan Android), terisolasi dari CSS aplikasi. */
export async function printDocument(kind: 'invoice' | 'finance', data: Record<string, unknown>) {
  document.getElementById(HOST_ID)?.remove()
  document.getElementById(`${HOST_ID}-style`)?.remove()

  const absolute = (path: string) => new URL(path, window.location.href).href
  const doc = renderDocument(kind, {
    ...data,
    fontUrl: absolute(fontUrl),
    logoUrl: absolute('/logo/rajawali-logo.png'),
  })

  // Light DOM (bukan shadow DOM) agar hasil cetak sama di Chrome, Firefox, dan Safari.
  // Saat print, hanya host ini yang ditampilkan; CSS aplikasi lain disembunyikan.
  const style = document.createElement('style')
  style.id = `${HOST_ID}-style`
  style.textContent = `${doc.pageCss}
#${HOST_ID}{display:none}
@media print{
  html,body{height:auto!important;min-height:0!important;margin:0!important;padding:0!important;background:#fff!important;overflow:visible!important}
  body>*:not(#${HOST_ID}){display:none!important}
  #${HOST_ID}{display:block!important}
}`
  const host = document.createElement('div')
  host.id = HOST_ID
  host.innerHTML = `<style>${doc.css}</style>${doc.body}`
  document.head.append(style)
  document.body.append(host)

  // Tunggu logo & font supaya PDF tidak tercetak dengan font cadangan,
  // tetapi jangan pernah menggantung lebih dari 1,5 detik.
  await Promise.race([
    Promise.all([
      document.fonts.load("400 12px 'RajawaliDoc'"),
      document.fonts.load("800 12px 'RajawaliDoc'"),
      ...[...host.querySelectorAll('img')].map((image) => image.decode()),
    ]),
    new Promise((resolve) => window.setTimeout(resolve, 1500)),
  ]).catch(() => undefined)

  window.addEventListener('afterprint', () => {
    host.remove()
    style.remove()
  }, { once: true })
  window.print()
}
