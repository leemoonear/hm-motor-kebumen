import { Wrench } from 'lucide-react'

/**
 * Wide animated service scenes (260x120 design space), mirroring the native
 * `ServiceCardVisual` in ServiceCardAnimations.kt: blue line art on the card
 * surface, one shared infinite motion clock, static frame under reduced
 * motion (animations are gated in mobile-app.css).
 */
export default function ServiceCardVisual({ serviceId, className = '' }: { serviceId: string; className?: string }) {
  const scene = scenes[serviceId]
  if (!scene) {
    return (
      <span className={`service-card-visual svcvis-fallback ${className}`} aria-hidden="true">
        <Wrench size={28} />
      </span>
    )
  }
  return (
    <svg className={`service-card-visual ${className}`} viewBox="0 0 260 120" fill="none" aria-hidden="true" role="presentation">
      {scene}
    </svg>
  )
}

const B = '#1677FF'
const RED = '#E00027'

const scenes: Record<string, React.ReactNode> = {
  'servis-mesin': (
    <>
      <rect className="svcvis-soft" x="62" y="22" width="122" height="76" rx="10" />
      <path className="svcvis-ink" d="M62 48h122M62 72h122" />
      {[92, 122, 152].map((x, i) => (
        <g key={x} className="svcvis-piston" style={{ animationDelay: `${i * 0.3}s` }}>
          <rect className="svcvis-blue" x={x - 9} y="34" width="18" height="12" rx="3" />
          <path className="svcvis-ink" d={`M${x} 46v22`} />
          <circle className="svcvis-bluefill" cx={x} cy="72" r="4" />
        </g>
      ))}
      <path className="svcvis-spark" d="M122 6l3 8 8 1-6 5 2 8-7-4-7 4 2-8-6-5 8-1z" fill={RED} stroke="none" />
      <g className="svcvis-gear">
        <circle className="svcvis-ink" cx="216" cy="60" r="17" strokeDasharray="5 4" strokeWidth="6" />
        <circle className="svcvis-ink" cx="216" cy="60" r="8" />
        <path className="svcvis-ink" d="M216 52v16M208 60h16" />
      </g>
      <path className="svcvis-ink" d="M52 98h156" opacity=".5" />
    </>
  ),
  'tune-up': (
    <>
      <path className="svcvis-gauge-track" d="M55 96a65 65 0 0 1 130 0" />
      <path className="svcvis-blue" d="M55 96a65 65 0 0 1 130 0" strokeDasharray="150 220" strokeWidth="8" />
      {[0, 1, 2, 3, 4, 5, 6, 7].map((i) => {
        const a = Math.PI - (i / 7) * Math.PI
        const x1 = 120 + 54 * Math.cos(a)
        const y1 = 96 - 54 * Math.sin(a)
        const x2 = 120 + 62 * Math.cos(a)
        const y2 = 96 - 62 * Math.sin(a)
        return <line key={i} className="svcvis-ink" x1={x1} y1={y1} x2={x2} y2={y2} strokeWidth="2.4" />
      })}
      <path className="svcvis-needle" d="M120 94L120 40" stroke={RED} strokeWidth="3.4" strokeLinecap="round" />
      <circle cx="120" cy="94" r="6" fill={B} stroke="none" />
      <text className="svcvis-text" x="120" y="114" textAnchor="middle">×1000 rpm</text>
    </>
  ),
  'ganti-oli': (
    <>
      <g className="svcvis-oil-bottle">
        <rect className="svcvis-blue" x="78" y="20" width="38" height="56" rx="10" fill={B} fillOpacity=".14" />
        <rect className="svcvis-blue" x="92" y="10" width="12" height="12" rx="3" fill={B} fillOpacity=".3" />
        <rect className="svcvis-ink" x="88" y="40" width="18" height="16" rx="3" />
        <path d="M97 43c2.4 3 3.4 4.4 3.4 6a3.4 3.4 0 1 1-6.8 0c0-1.6 1-3 3.4-6z" fill={B} stroke="none" />
      </g>
      <path className="svcvis-oil-stream" d="M114 66c8 10 16 18 26 26" stroke={B} strokeWidth="3.4" strokeLinecap="round" />
      {[0, 1, 2].map((i) => (
        <circle key={i} className="svcvis-oil-drop" cx={126 + i * 5} cy={76 + i * 4} r="2.6" fill={B} stroke="none" style={{ animationDelay: `${i * 0.55}s` }} />
      ))}
      <path className="svcvis-ink" d="M112 98h92l-9 13H121z" />
      <path d="M122 103h72" stroke={B} strokeWidth="3" strokeLinecap="round" />
    </>
  ),
  'rem-transmisi': (
    <>
      <g className="svcvis-disc">
        <circle className="svcvis-soft" cx="116" cy="62" r="36" />
        <circle className="svcvis-ink" cx="116" cy="62" r="27" strokeDasharray="4 5" />
        {[0, 60, 120, 180, 240, 300].map((deg) => {
          const a = (deg * Math.PI) / 180
          return <circle key={deg} cx={116 + 21 * Math.cos(a)} cy={62 + 21 * Math.sin(a)} r="3.4" fill={B} fillOpacity=".45" stroke="none" />
        })}
        <circle cx="116" cy="62" r="9" fill={B} stroke="none" />
      </g>
      <path d="M138 34a36 36 0 0 1 14 28" stroke={RED} strokeWidth="11" strokeLinecap="round" fill="none" />
      <circle cx="146" cy="42" r="2.6" fill="#fff" stroke="none" />
      <circle cx="152" cy="56" r="2.6" fill="#fff" stroke="none" />
      <path className="svcvis-sparkles" d="M168 30l4 8M180 42l8 3M172 52h10" stroke="#F59E0B" strokeWidth="2.6" strokeLinecap="round" />
      <path className="svcvis-ink" d="M180 98h44M188 62h36" opacity=".5" />
    </>
  ),
  kelistrikan: (
    <>
      <rect className="svcvis-soft" x="66" y="38" width="92" height="56" rx="10" />
      <path className="svcvis-ink" d="M82 38v-8M132 38v-8" />
      <text className="svcvis-text" x="82" y="62" textAnchor="middle" fontSize="15">+</text>
      <text className="svcvis-text" x="132" y="64" textAnchor="middle" fontSize="15">−</text>
      <path className="svcvis-bolt" d="M116 52l-11 16h7l-3 12 13-17h-8l4-11z" fill="#F59E0B" stroke="none" />
      {[0, 1, 2, 3].map((i) => (
        <rect key={i} className="svcvis-charge" x={76 + i * 12} y="84" width="8" height="5" rx="1.6" fill={B} stroke="none" style={{ animationDelay: `${i * 0.35}s` }} />
      ))}
      <g className="svcvis-plug">
        <rect className="svcvis-blue" x="176" y="58" width="22" height="16" rx="4" fill={B} fillOpacity=".16" />
        <path className="svcvis-blue" d="M176 63h-10M176 69h-10" strokeWidth="2.6" />
      </g>
      <path className="svcvis-ink" d="M158 66h-8" />
    </>
  ),
  'kaki-kaki': (
    <>
      <path className="svcvis-blue" d="M48 66c14-16 30-22 52-24l14-16c4-4 10-6 18-6h34c8 0 14 2 20 8l16 16c18 3 30 10 38 22" />
      <path className="svcvis-ink" d="M106 44l12-15c3-3 7-5 13-5h28c5 0 9 2 13 6l12 14" />
      <path className="svcvis-road" d="M24 100h212" strokeDasharray="16 12" />
      <path className="svcvis-ink" d="M148 100c6-10 16-10 22 0" />
      <g className="svcvis-strut">
        <path className="svcvis-ink" d="M186 74l-6 14 12 3-12 3 6 4" />
      </g>
      <circle className="svcvis-soft" cx="88" cy="88" r="14" />
      <circle className="svcvis-bluefill" cx="88" cy="88" r="4.4" />
      <g className="svcvis-wheel-lift">
        <circle className="svcvis-soft" cx="186" cy="88" r="14" />
        <path className="svcvis-ink" d="M186 78v20M176 88h20M179 81l14 14M193 81l-14 14" />
      </g>
    </>
  ),
  'ac-service': (
    <>
      <rect className="svcvis-soft" x="48" y="26" width="128" height="68" rx="14" />
      <circle className="svcvis-blue" cx="92" cy="60" r="22" />
      <g className="svcvis-fan">
        <path className="svcvis-blue" d="M92 60c-2-10 2-17 9-20 1 8-2 15-9 20z" fill={B} fillOpacity=".3" />
        <path className="svcvis-blue" d="M92 60c10-2 17 2 20 9-8 1-15-2-20-9z" fill={B} fillOpacity=".3" />
        <path className="svcvis-blue" d="M92 60c2 10-2 17-9 20-1-8 2-15 9-20z" fill={B} fillOpacity=".3" />
        <path className="svcvis-blue" d="M92 60c-10 2-17-2-20-9 8-1 15 2 20 9z" fill={B} fillOpacity=".3" />
      </g>
      <circle cx="92" cy="60" r="4" fill={B} stroke="none" />
      <path className="svcvis-ink" d="M130 38v44M144 38v44M158 38v44" opacity=".65" />
      <path className="svcvis-flow" d="M186 42c10-6 20 6 30 0s14-4 22-2" stroke={B} strokeDasharray="5 6" />
      <path className="svcvis-flow" d="M186 64c10-6 20 6 30 0s14-4 22-2" stroke={B} strokeDasharray="5 6" style={{ animationDelay: '.4s' }} />
      <path className="svcvis-flow" d="M186 86c10-6 20 6 30 0s14-4 22-2" stroke={B} strokeDasharray="5 6" style={{ animationDelay: '.8s' }} />
    </>
  ),
  'car-modification': (
    <>
      <defs>
        <linearGradient id="svcvis-shine" x1="0" y1="0" x2="1" y2="0">
          <stop offset="0" stopColor="#fff" stopOpacity="0" />
          <stop offset=".5" stopColor="#fff" stopOpacity=".35" />
          <stop offset="1" stopColor="#fff" stopOpacity="0" />
        </linearGradient>
        <clipPath id="svcvis-mod-clip">
          <path d="M38 78l10-18c2-4 6-6 12-7l18-18c4-3 9-5 15-5h44c6 0 11 2 15 6l16 17c20 2 34 6 42 12 6 4 9 8 9 13v10H196a14 14 0 0 1-12-7 14 14 0 0 0-12-7h-58a14 14 0 0 0-12 7 14 14 0 0 1-12 7H38z" />
        </clipPath>
      </defs>
      <ellipse className="svcvis-underglow" cx="128" cy="100" rx="76" ry="7" fill={B} fillOpacity=".25" stroke="none" />
      <path className="svcvis-blue" d="M38 78l10-18c2-4 6-6 12-7l18-18c4-3 9-5 15-5h44c6 0 11 2 15 6l16 17c20 2 34 6 42 12 6 4 9 8 9 13v10H196a14 14 0 0 1-12-7 14 14 0 0 0-12-7h-58a14 14 0 0 0-12 7 14 14 0 0 1-12 7H38z" fill={B} fillOpacity=".16" />
      <g clipPath="url(#svcvis-mod-clip)">
        <rect className="svcvis-carshine" x="-30" y="20" width="34" height="80" fill="url(#svcvis-shine)" transform="skewX(-18)" />
      </g>
      <path className="svcvis-ink" d="M86 52h34M128 52h34M96 34c10-2 24-2 34 0M146 36l13 16" opacity=".8" />
      <circle className="svcvis-headlight" cx="210" cy="70" r="4" fill="#59FFF3" stroke="none" />
      <circle className="svcvis-soft" cx="102" cy="88" r="13" />
      <circle className="svcvis-soft" cx="172" cy="88" r="13" />
      <circle cx="102" cy="88" r="4" fill={B} stroke="none" />
      <circle cx="172" cy="88" r="4" fill={B} stroke="none" />
    </>
  ),
  'body-repainting': (
    <>
      <rect className="svcvis-soft" x="54" y="28" width="152" height="60" rx="12" />
      <path className="svcvis-ink" d="M54 58h152M104 28v60" opacity=".55" />
      <path className="svcvis-blue" d="M66 78h36M116 78h36M164 78h30" opacity=".7" />
      <g className="svcvis-pad">
        <circle className="svcvis-bluefill" cx="118" cy="58" r="14" />
        <path className="svcvis-ink" d="M118 48v20M108 58h20" />
      </g>
      <path className="svcvis-sparkles" d="M86 38l3 7 7 1-5 4 1 7-6-3-6 3 1-7-5-4 7-1z" fill="#F59E0B" stroke="none" />
      <path className="svcvis-sparkles" style={{ animationDelay: '.7s' }} d="M176 42l2.4 5.6 6 .8-4.2 3.4 1 6-5.2-2.8-5.2 2.8 1-6-4.2-3.4 6-.8z" fill="#F59E0B" stroke="none" />
      <path className="svcvis-sparkles" style={{ animationDelay: '1.2s' }} d="M204 70l2 4.6 5 .6-3.6 2.8.8 5-4.2-2.2-4.2 2.2.8-5-3.6-2.8 5-.6z" fill="#F59E0B" stroke="none" />
      <circle className="svcvis-soft" cx="92" cy="94" r="11" />
      <circle className="svcvis-soft" cx="178" cy="94" r="11" />
    </>
  ),
}
