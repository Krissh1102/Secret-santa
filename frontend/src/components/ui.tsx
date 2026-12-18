import { Link } from 'react-router-dom';
import type { ButtonHTMLAttributes, ReactNode, InputHTMLAttributes } from 'react';

const tone = { sun: 'bg-sun', pink: 'bg-pink', sky: 'bg-sky text-white', mint: 'bg-mint', grape: 'bg-grape', white: 'bg-white' };
export type Tone = keyof typeof tone;

export function Button({ tone: t = 'sun', className = '', ...p }: ButtonHTMLAttributes<HTMLButtonElement> & { tone?: Tone }) {
  return <button {...p} className={`btn ${tone[t]} ${className}`} />;
}
export function LinkButton({ to, tone: t = 'sun', children, className = '' }: { to: string; tone?: Tone; children: ReactNode; className?: string }) {
  return <Link to={to} className={`btn ${tone[t]} ${className}`}>{children}</Link>;
}
export function Card({ children, rotate = 0, className = '' }: { children: ReactNode; rotate?: number; className?: string }) {
  return <div className={`card ${className}`} style={{ transform: rotate ? `rotate(${rotate}deg)` : undefined }}>{children}</div>;
}
export function Badge({ tone: t = 'sun', children }: { tone?: Tone; children: ReactNode }) {
  return <span className={`badge ${tone[t]}`}>{children}</span>;
}
export function Field({ label, hint, ...p }: InputHTMLAttributes<HTMLInputElement> & { label: string; hint?: string }) {
  return <label className="block space-y-1.5"><span className="label">{label}</span><input {...p} className="field" />{hint && <span className="block text-sm text-muted">{hint}</span>}</label>;
}
export function Area({ label, ...p }: React.TextareaHTMLAttributes<HTMLTextAreaElement> & { label: string }) {
  return <label className="block space-y-1.5"><span className="label">{label}</span><textarea rows={3} {...p} className="field" /></label>;
}
export function Alert({ children, tone: t = 'pink' }: { children: ReactNode; tone?: Tone }) {
  return <div role="alert" className={`rounded-xl border-3 border-ink p-3 font-medium shadow-hard4 ${tone[t]}`}>{children}</div>;
}
export function Loading() { return <p className="label animate-pulse p-8 text-center">Wrapping things up…</p>; }
export function Highlight({ children, tone: t = 'sun' }: { children: ReactNode; tone?: Tone }) {
  return <span className={`hl ${tone[t]}`}>{children}</span>;
}
/** Comma or newline separated text <-> string[] */
export const toList = (s: string) => s.split(/[\n,]/).map((x) => x.trim()).filter(Boolean);
export const fromList = (l: string[]) => l.join(', ');
