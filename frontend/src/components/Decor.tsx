import { motion, useReducedMotion } from 'framer-motion';

const C = { sun: '#FFD23F', pink: '#FF6F91', sky: '#5B8DEF', mint: '#8CE071', grape: '#B98EFF', ink: '#141414' };

export function Star({ size = 40, color = C.sun, className = '' }: { size?: number; color?: string; className?: string }) {
  return <svg aria-hidden className={className} width={size} height={size} viewBox="0 0 50 50"><path d="M25 3l6 15 16 1-12 10 4 16-14-9-14 9 4-16L3 19l16-1z" fill={color} stroke={C.ink} strokeWidth="3" strokeLinejoin="round" /></svg>;
}
export function Ring({ size = 44, color = C.sky, className = '' }: { size?: number; color?: string; className?: string }) {
  return <svg aria-hidden className={className} width={size} height={size} viewBox="0 0 50 50"><circle cx="25" cy="25" r="18" fill="none" stroke={C.ink} strokeWidth="11" /><circle cx="25" cy="25" r="18" fill="none" stroke={color} strokeWidth="5" /></svg>;
}
export function Square({ size = 36, color = C.mint, className = '' }: { size?: number; color?: string; className?: string }) {
  return <svg aria-hidden className={className} width={size} height={size} viewBox="0 0 40 40"><rect x="4" y="4" width="32" height="32" rx="5" fill={color} stroke={C.ink} strokeWidth="3.5" /></svg>;
}
export function Snowflake({ size = 28, className = '' }: { size?: number; className?: string }) {
  return <svg aria-hidden className={className} width={size} height={size} viewBox="0 0 32 32" fill="none" stroke={C.ink} strokeWidth="3" strokeLinecap="round"><path d="M16 3v26M4.7 9.5l22.6 13M4.7 22.5l22.6-13M11 5l5 4 5-4M11 27l5-4 5 4" /></svg>;
}
export function Tree({ size = 90, className = '' }: { size?: number; className?: string }) {
  return <svg aria-hidden className={className} width={size} height={size * 1.2} viewBox="0 0 80 96"><rect x="33" y="76" width="14" height="16" fill={C.pink} stroke={C.ink} strokeWidth="3.5" /><path d="M40 6L62 36H50L68 62H12L30 36H18z" fill={C.mint} stroke={C.ink} strokeWidth="3.5" strokeLinejoin="round" /><path d="M40 62v14" stroke={C.ink} strokeWidth="3.5" /><circle cx="34" cy="46" r="4" fill={C.sun} stroke={C.ink} strokeWidth="2.5" /><circle cx="48" cy="54" r="4" fill={C.pink} stroke={C.ink} strokeWidth="2.5" /><path d="M40 0l2 5h5l-4 3 2 5-5-3-5 3 2-5-4-3h5z" fill={C.sun} stroke={C.ink} strokeWidth="2" /></svg>;
}
export function Ornament({ color = C.pink, className = '' }: { color?: string; className?: string }) {
  return <svg aria-hidden className={className} width="46" height="90" viewBox="0 0 46 90"><path d="M23 0v36" stroke={C.ink} strokeWidth="3" /><rect x="17" y="32" width="12" height="8" fill={C.sun} stroke={C.ink} strokeWidth="3" /><circle cx="23" cy="62" r="22" fill={color} stroke={C.ink} strokeWidth="3.5" /><path d="M10 58q13 10 26 0" fill="none" stroke={C.ink} strokeWidth="3" /></svg>;
}
export function Santa({ size = 120, className = '' }: { size?: number; className?: string }) {
  return <svg aria-hidden className={className} width={size} height={size} viewBox="0 0 100 100"><path d="M18 40C18 8 64 0 82 30L88 20c4-4 8 2 4 8l-6 6" fill={C.pink} stroke={C.ink} strokeWidth="4" strokeLinejoin="round" /><circle cx="90" cy="22" r="7" fill="#fff" stroke={C.ink} strokeWidth="3.5" /><rect x="12" y="34" width="76" height="14" rx="7" fill="#fff" stroke={C.ink} strokeWidth="4" /><circle cx="50" cy="60" r="28" fill="#FFE2C4" stroke={C.ink} strokeWidth="4" /><path d="M22 62q-4 30 28 34 32-4 28-34-8 14-28 12-20 2-28-12z" fill="#fff" stroke={C.ink} strokeWidth="4" strokeLinejoin="round" /><circle cx="40" cy="56" r="3.5" fill={C.ink} /><circle cx="60" cy="56" r="3.5" fill={C.ink} /><circle cx="50" cy="66" r="5" fill={C.pink} stroke={C.ink} strokeWidth="2.5" /></svg>;
}

/** Gift box. When open the lid lifts and a star pops out. */
export function Gift({ size = 160, color = C.pink, open = false, locked = false, className = '' }:
  { size?: number; color?: string; open?: boolean; locked?: boolean; className?: string }) {
  const reduce = useReducedMotion();
  const t = reduce ? { duration: 0 } : { type: 'spring' as const, stiffness: 140, damping: 11 };
  return (
    <svg role="img" aria-label={open ? 'Opened gift' : locked ? 'Locked gift' : 'Gift'} className={className} width={size} height={size} viewBox="0 0 120 120" overflow="visible">
      <rect x="14" y="52" width="92" height="62" rx="8" fill={color} stroke={C.ink} strokeWidth="5" />
      <rect x="52" y="52" width="16" height="62" fill={C.sun} stroke={C.ink} strokeWidth="4" />
      {open && <motion.g initial={{ y: 20, opacity: 0, scale: .3 }} animate={{ y: -34, opacity: 1, scale: 1 }} transition={t}>
        <path d="M60 18l8 18 19 2-14 13 4 19-17-10-17 10 4-19-14-13 19-2z" fill={C.sun} stroke={C.ink} strokeWidth="4" strokeLinejoin="round" /></motion.g>}
      <motion.g animate={open ? { y: -46, rotate: -18, x: -16 } : { y: 0, rotate: 0, x: 0 }} transition={t} style={{ originX: '20px', originY: '52px' }}>
        <rect x="8" y="34" width="104" height="22" rx="7" fill={color} stroke={C.ink} strokeWidth="5" />
        <rect x="52" y="34" width="16" height="22" fill={C.sun} stroke={C.ink} strokeWidth="4" />
        <path d="M60 34C40 6 20 20 60 34C100 20 80 6 60 34z" fill={C.sun} stroke={C.ink} strokeWidth="4" strokeLinejoin="round" />
      </motion.g>
      {locked && <g><rect x="44" y="70" width="32" height="26" rx="5" fill="#fff" stroke={C.ink} strokeWidth="4" /><path d="M50 70V62a10 10 0 0120 0v8" fill="none" stroke={C.ink} strokeWidth="4" /><circle cx="60" cy="83" r="3.5" fill={C.ink} /></g>}
    </svg>
  );
}

/** Light snowfall behind the page. Hidden by reduced-motion CSS. */
export function Snow() {
  const flakes = Array.from({ length: 14 }, (_, i) => ({ left: `${(i * 73) % 100}%`, dur: 9 + (i * 7) % 8, delay: -(i * 3) % 12, size: 14 + (i * 5) % 14 }));
  return <div aria-hidden className="pointer-events-none fixed inset-0 overflow-hidden opacity-40">
    {flakes.map((f, i) => <span key={i} className="flake" style={{ left: f.left, animationDuration: `${f.dur}s`, animationDelay: `${f.delay}s` }}><Snowflake size={f.size} /></span>)}
  </div>;
}

export function Countdown({ date }: { date: string }) {
  const days = Math.ceil((new Date(date + 'T00:00:00').getTime() - Date.now()) / 86_400_000);
  const color = days <= 7 ? 'bg-pink' : 'bg-sun';
  return <span className={`badge ${color}`}>{days > 0 ? `${days} day${days === 1 ? '' : 's'} to go` : days === 0 ? 'Today!' : 'Exchanged'}</span>;
}
