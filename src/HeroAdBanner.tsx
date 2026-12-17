import { useEffect, useState } from 'react'
import { AnimatePresence, motion } from 'framer-motion'
import { ArrowRight } from 'lucide-react'
import ServiceCardVisual from './ServiceCardVisual'

type HeroAd = { id: string; title: string; note: string }

/**
 * Home billboard mirroring native HeroAdBanner.kt: the car plays first
 * (5s), then one slide per advertised service (3.5s), dots to jump.
 * Autoplay pauses on hover/focus, hidden tab, and reduced motion.
 */
export default function HeroAdBanner({
  ads,
  onBook,
  onOpenAd,
  t,
}: {
  ads: readonly HeroAd[]
  onBook: () => void
  onOpenAd: (id: string) => void
  t: (text: string) => string
}) {
  const slideCount = ads.length + 1
  const [slide, setSlide] = useState(0)
  const [paused, setPaused] = useState(false)
  const [reducedMotion] = useState(
    () => typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches,
  )

  useEffect(() => {
    if (reducedMotion || paused) return
    const dwell = slide === 0 ? 5000 : 3500
    const id = window.setTimeout(() => {
      if (!document.hidden) setSlide((current) => (current + 1) % slideCount)
    }, dwell)
    return () => window.clearTimeout(id)
  }, [slide, paused, reducedMotion, slideCount])

  const ad = slide > 0 ? ads[slide - 1] : undefined

  return (
    <div
      className="hero-ad-card"
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
      onFocus={() => setPaused(true)}
      onBlur={() => setPaused(false)}
    >
      <WorkshopBackdrop />
      <div className="hero-ad-stage">
        <AnimatePresence initial={false}>
          <motion.div
            key={slide}
            className="hero-ad-slide-wrap"
            initial={{ x: '33%', opacity: 0 }}
            animate={{ x: 0, opacity: 1 }}
            exit={{ x: '-33%', opacity: 0 }}
            transition={{ duration: 0.45, ease: [0.4, 0, 0.2, 1] }}
          >
            {ad ? (
              <button type="button" className="hero-ad-slide" onClick={() => onOpenAd(ad.id)} aria-label={`${t(ad.title)} — ${t('Lihat layanan')}`}>
                <span className="hero-ad-copy">
                  <span className="hero-ad-pill hero-reveal" style={{ animationDelay: '.05s' }}>{t('LAYANAN POPULER')}</span>
                  <span className="hero-ad-title hero-reveal" style={{ animationDelay: '.2s' }}>{t(ad.title)}</span>
                  <span className="hero-ad-speedline hero-reveal-x" style={{ animationDelay: '.4s' }} />
                  <span className="hero-ad-note hero-reveal" style={{ animationDelay: '.5s' }}>{t(ad.note)}</span>
                  <span className="hero-ad-cta hero-reveal" style={{ animationDelay: '.65s' }}>{t('Lihat layanan ›')}</span>
                </span>
                <span className="hero-ad-visual">
                  <ServiceCardVisual serviceId={ad.id} />
                </span>
              </button>
            ) : (
              <CarSlide t={t} />
            )}
          </motion.div>
        </AnimatePresence>
      </div>
      <div className="hero-ad-bottom">
        <div className="hero-ad-bottom-left">
          <p>{t('Rawat kendaraan, jalan lebih tenang.')}</p>
          <button type="button" className="hero-ad-book" onClick={onBook}>
            {t('Booking servis')} <ArrowRight size={13} />
          </button>
        </div>
        <div className="hero-ad-dots" role="tablist" aria-label={t('Slider iklan')}>
          {Array.from({ length: slideCount }, (_, index) => (
            <button
              key={index}
              type="button"
              role="tab"
              aria-selected={index === slide}
              aria-label={`${t('Slide')} ${index + 1}`}
              className="hero-ad-dot-btn"
              onClick={() => setSlide(index)}
            >
              <span className={index === slide ? 'hero-ad-dot active' : 'hero-ad-dot'} />
            </button>
          ))}
        </div>
      </div>
    </div>
  )
}

function CarSlide({ t }: { t: (text: string) => string }) {
  return (
    <div className="hero-car-slide">
      <div className="hero-car-drive">
        <div className="hero-car-bob">
          <HeroCarSvg />
        </div>
      </div>
      <div className="hero-car-copy">
        <span className="hero-ad-pill hero-car-pill hero-reveal" style={{ animationDelay: '.95s' }}>{t('SIAP MELAYANI')}</span>
        <span className="hero-car-title hero-reveal" style={{ animationDelay: '1.1s' }}>{t('Selamat datang di Rajawali Motor')}</span>
        <span className="hero-car-speedline hero-reveal-x" style={{ animationDelay: '1.3s' }} />
      </div>
    </div>
  )
}

/** Red lacquer side-profile car (340x135 design space) with spinning alloy wheels. */
function HeroCarSvg() {
  const body =
    'M18 92l4-22q2-10 16-13l40-7 34-22q6-8 20-8h64q16 0 28 12l24 18 44 8q26 5 36 18l4 16q1 8-6 11l-8 3h-40a26 26 0 0 0-52 0H114a26 26 0 0 0-52 0H24q-8 0-6-14z'
  return (
    <svg className="hero-car-svg" viewBox="0 0 340 135" fill="none" aria-hidden="true" role="presentation">
      <defs>
        <linearGradient id="hero-car-paint" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#FF5A68" />
          <stop offset=".45" stopColor="#F2132A" />
          <stop offset=".75" stopColor="#EE0015" />
          <stop offset="1" stopColor="#7A000D" />
        </linearGradient>
        <linearGradient id="hero-car-glass" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#557089" />
          <stop offset=".6" stopColor="#1B2733" />
          <stop offset="1" stopColor="#0B1118" />
        </linearGradient>
        <linearGradient id="hero-car-beam" x1="0" y1="0" x2="1" y2="0">
          <stop offset="0" stopColor="#FFF3D0" stopOpacity=".55" />
          <stop offset="1" stopColor="#FFF3D0" stopOpacity="0" />
        </linearGradient>
        <linearGradient id="hero-car-rim" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#E6E9ED" />
          <stop offset="1" stopColor="#7D838B" />
        </linearGradient>
        <linearGradient id="hero-car-shine" x1="0" y1="0" x2="1" y2="0">
          <stop offset="0" stopColor="#fff" stopOpacity="0" />
          <stop offset=".5" stopColor="#fff" stopOpacity=".3" />
          <stop offset="1" stopColor="#fff" stopOpacity="0" />
        </linearGradient>
        <clipPath id="hero-car-clip">
          <path d={body} />
        </clipPath>
      </defs>
      <ellipse cx="172" cy="122" rx="150" ry="7" fill="#000" opacity=".45" />
      <polygon points="324,72 340,64 340,84" fill="url(#hero-car-beam)" />
      <circle cx="88" cy="104" r="25" fill="#07090C" />
      <circle cx="252" cy="104" r="25" fill="#07090C" />
      <path d={body} fill="url(#hero-car-paint)" stroke="#FF8A94" strokeWidth="1.4" />
      <path d="M110 50l22-22q4-4 12-4h48q10 0 17 7l19 19z" fill="url(#hero-car-glass)" stroke="#A8B8C8" strokeWidth="1.2" />
      <path d="M152 25v24M188 25l14 24" stroke="#D7E3EE" strokeWidth="1.6" opacity=".8" />
      <path d="M28 80h292" stroke="#0050A8" strokeWidth="5" opacity=".85" />
      <path d="M140 52v44M196 54v42M84 60h36M204 62h26" stroke="#7A000D" strokeWidth="1.6" opacity=".55" />
      <path d="M316 68q8 4 8 10l-10 2q-2-8 2-12z" fill="#FFE9A8" />
      <path d="M20 68h10l-2 9H21z" fill="#FF3355" />
      <g clipPath="url(#hero-car-clip)">
        <rect className="hero-car-shine-rect" x="-40" y="10" width="36" height="110" fill="url(#hero-car-shine)" transform="skewX(-18)" />
      </g>
      <HeroWheel cx={88} cy={104} />
      <HeroWheel cx={252} cy={104} />
    </svg>
  )
}

function HeroWheel({ cx, cy }: { cx: number; cy: number }) {
  return (
    <g>
      <circle cx={cx} cy={cy} r="20" fill="#14161A" stroke="#3A3F46" strokeWidth="2" />
      <g className="hero-wheel-spin">
        <circle cx={cx} cy={cy} r="12" fill="none" stroke="url(#hero-car-rim)" strokeWidth="4" />
        {[0, 72, 144, 216, 288].map((deg) => {
          const a = (deg * Math.PI) / 180
          return <line key={deg} x1={cx} y1={cy} x2={cx + 11 * Math.cos(a)} y2={cy + 11 * Math.sin(a)} stroke="#C9CED4" strokeWidth="2.6" strokeLinecap="round" />
        })}
      </g>
      <path d={`M${cx + 6} ${cy - 11}a12.4 12.4 0 0 1 9 8`} stroke="#EE0015" strokeWidth="3.6" fill="none" strokeLinecap="round" />
      <circle cx={cx} cy={cy} r="3.6" fill="#258BFF" />
    </g>
  )
}

/** Animated workshop scene behind the hero slides (drawWorkshopBackdrop). */
export function WorkshopBackdrop() {
  return (
    <svg className="hero-backdrop-svg" viewBox="0 0 520 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true" role="presentation">
      <defs>
        <linearGradient id="hero-wall" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#0C1424" />
          <stop offset="1" stopColor="#1E2538" />
        </linearGradient>
        <radialGradient id="hero-glow-blue">
          <stop offset="0" stopColor="#0050A8" stopOpacity=".65" />
          <stop offset="1" stopColor="#0050A8" stopOpacity="0" />
        </radialGradient>
        <radialGradient id="hero-glow-red">
          <stop offset="0" stopColor="#EE0015" stopOpacity=".6" />
          <stop offset="1" stopColor="#EE0015" stopOpacity="0" />
        </radialGradient>
        <linearGradient id="hero-door" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#3A414A" />
          <stop offset="1" stopColor="#242930" />
        </linearGradient>
        <linearGradient id="hero-board" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#4A3B2F" />
          <stop offset="1" stopColor="#2E241C" />
        </linearGradient>
        <linearGradient id="hero-floor" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#3B4048" />
          <stop offset="1" stopColor="#101216" />
        </linearGradient>
        <linearGradient id="hero-scrim-bottom" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#000" stopOpacity="0" />
          <stop offset="1" stopColor="#000" stopOpacity=".85" />
        </linearGradient>
        <linearGradient id="hero-scrim-left" x1="0" y1="0" x2="1" y2="0">
          <stop offset="0" stopColor="#000" stopOpacity=".85" />
          <stop offset="1" stopColor="#000" stopOpacity="0" />
        </linearGradient>
        <radialGradient id="hero-vignette">
          <stop offset=".55" stopColor="#000" stopOpacity="0" />
          <stop offset="1" stopColor="#000" stopOpacity=".55" />
        </radialGradient>
        <pattern id="hero-stripes" width="14" height="8" patternUnits="userSpaceOnUse">
          <rect width="5" height="8" fill="#000" opacity=".16" />
          <rect x="10" width="1.5" height="8" fill="#fff" opacity=".05" />
        </pattern>
      </defs>
      <rect width="520" height="200" fill="url(#hero-wall)" />
      <rect width="520" height="200" fill="url(#hero-stripes)" />
      <ellipse cx="0" cy="34" rx="190" ry="120" fill="url(#hero-glow-blue)" />
      <ellipse cx="520" cy="34" rx="180" ry="115" fill="url(#hero-glow-red)" />
      {/* roller door */}
      <rect x="140" y="28" width="240" height="122" fill="url(#hero-door)" stroke="#15181D" strokeWidth="2" />
      {[44, 58, 72, 86, 100, 114, 128].map((y) => (
        <line key={y} x1="140" y1={y} x2="380" y2={y} stroke="#000" strokeOpacity=".3" strokeWidth="2" />
      ))}
      <rect x="140" y="28" width="120" height="7" fill="#EE0015" opacity=".9" />
      <rect x="260" y="28" width="120" height="7" fill="#0050A8" opacity=".9" />
      {/* tool board */}
      <rect x="12" y="36" width="62" height="46" rx="3" fill="url(#hero-board)" />
      <path d="M24 44v26M34 44v18M44 44v28M56 44v20" stroke="#C9CED4" strokeWidth="2.4" strokeLinecap="round" />
      <rect x="50" y="44" width="9" height="5" rx="2" fill="#EE0015" />
      {/* tyre stack */}
      <ellipse cx="478" cy="136" rx="27" ry="8" fill="#07080A" stroke="#2A2D33" strokeWidth="2" />
      <ellipse cx="478" cy="126" rx="27" ry="8" fill="#14161A" stroke="#2A2D33" strokeWidth="2" />
      <ellipse cx="478" cy="116" rx="27" ry="8" fill="#1C1F24" stroke="#2A2D33" strokeWidth="2" />
      {/* floor */}
      <rect y="150" width="520" height="50" fill="url(#hero-floor)" />
      <path d="M140 150L60 200M380 150l80 50" stroke="#fff" strokeOpacity=".08" strokeWidth="2" />
      <rect x="182" y="170" width="176" height="3" fill="#E6C84A" opacity=".3" />
      <ellipse cx="300" cy="166" rx="34" ry="5" fill="#000" opacity=".4" />
      {/* lamps */}
      <g className="hero-lamp hero-lamp-blue">
        <line x1="156" y1="0" x2="156" y2="14" stroke="#8B9098" strokeWidth="2" />
        <polygon points="146,14 166,14 161,22 151,22" fill="#2E8BFF" />
        <circle cx="156" cy="24" r="15" fill="#2E8BFF" opacity=".35" />
        <polygon points="151,22 161,22 182,120 130,120" fill="#2E8BFF" opacity=".07" />
      </g>
      <g className="hero-lamp hero-lamp-red">
        <line x1="364" y1="0" x2="364" y2="14" stroke="#8B9098" strokeWidth="2" />
        <polygon points="354,14 374,14 369,22 359,22" fill="#FF2A3D" />
        <circle cx="364" cy="24" r="15" fill="#FF2A3D" opacity=".35" />
        <polygon points="359,22 369,22 390,120 338,120" fill="#FF2A3D" opacity=".07" />
      </g>
      {/* speed streaks */}
      <line className="hero-streak" x1="-70" y1="62" x2="-10" y2="62" stroke="#EE0015" strokeWidth="2" opacity=".5" />
      <line className="hero-streak" style={{ animationDelay: '1.3s' }} x1="-70" y1="104" x2="-16" y2="104" stroke="#2E8BFF" strokeWidth="2" opacity=".45" />
      <line className="hero-streak" style={{ animationDelay: '2.6s' }} x1="-70" y1="132" x2="-22" y2="132" stroke="#fff" strokeWidth="1.6" opacity=".3" />
      {/* dust motes */}
      {[
        [90, 70], [180, 52], [250, 84], [320, 60], [410, 78], [140, 108], [300, 116], [452, 96],
      ].map(([cx, cy], i) => (
        <circle key={i} className="hero-dust" style={{ animationDelay: `${i * 0.45}s` }} cx={cx} cy={cy} r="1.6" fill="#fff" />
      ))}
      {/* readability scrims + vignette */}
      <rect y="118" width="520" height="82" fill="url(#hero-scrim-bottom)" />
      <rect width="338" height="200" fill="url(#hero-scrim-left)" />
      <rect width="520" height="200" fill="url(#hero-vignette)" />
    </svg>
  )
}
