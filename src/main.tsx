import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { Capacitor } from '@capacitor/core'
import './index.css'

const root = createRoot(document.getElementById('root')!)
const isNative = Capacitor.isNativePlatform()

root.render(
  <div className="app-startup" role="status" aria-live="polite">
    <header className="app-startup-header">
      <span className="brand-shine"><img src="/logo/rajawali-logo-dark-animated.svg" alt="NEW RAJAWALI MOTOR" /></span>
      <span>Menyiapkan aplikasi...</span>
    </header>
    <div className="app-startup-skeleton" aria-hidden="true">
      <i />
      <i />
      <i />
    </div>
  </div>,
)

const app = isNative
  ? Promise.all([import('./mobile-app.css'), import('./MobileApp.tsx')]).then(([, module]) => module)
  : import('./App.tsx')

void app.then(({ default: App }) => {
  root.render(
    <StrictMode>
      <App />
    </StrictMode>,
  )
}).catch((error: unknown) => {
  console.error('NEW RAJAWALI MOTOR gagal dimuat.', error)
  root.render(
    <div className="app-startup app-startup-error" role="alert">
      <strong>NEW RAJAWALI MOTOR belum dapat dibuka</strong>
      <span>Periksa koneksi, lalu muat ulang aplikasi.</span>
      <button type="button" onClick={() => window.location.reload()}>Muat ulang</button>
    </div>,
  )
})
