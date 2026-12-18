import { useState, type FormEvent, type ReactNode } from 'react';
import { Link, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { auth } from '../services/auth';
import { useAuth } from '../context/AuthContext';
import { Alert, Button, Card, Field } from '../components/ui';

function Shell({ title, children }: { title: string; children: ReactNode }) {
  return <div className="mx-auto max-w-md py-10"><Card rotate={-1}><h1 className="mb-5 text-3xl">{title}</h1>{children}</Card></div>;
}
function useForm(action: () => Promise<void>) {
  const [error, setError] = useState(''); const [busy, setBusy] = useState(false);
  const submit = async (e: FormEvent) => { e.preventDefault(); setError(''); setBusy(true);
    try { await action(); } catch (x) { setError((x as Error).message); } finally { setBusy(false); } };
  return { error, busy, submit };
}

export function Login() {
  const [email, setEmail] = useState(''); const [password, setPassword] = useState('');
  const { refresh } = useAuth(); const nav = useNavigate();
  const from = (useLocation().state as { from?: string } | null)?.from ?? '/dashboard';
  const { error, busy, submit } = useForm(async () => {
    try { await auth.signIn(email, password); await refresh(); nav(from, { replace: true }); }
    catch (e) { if ((e as { code?: string }).code === 'UserNotConfirmedException') nav(`/verify?email=${encodeURIComponent(email)}`); else throw e; }
  });
  return <Shell title="Welcome back"><form onSubmit={submit} className="space-y-4">
    <Field label="Email" type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />
    <Field label="Password" type="password" required autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />
    {error && <Alert>{error}</Alert>}
    <Button disabled={busy} className="w-full">Log in</Button>
    <p className="text-sm"><Link className="underline" to="/forgot">Forgot password?</Link> · <Link className="underline" to="/signup">Create account</Link></p>
  </form></Shell>;
}

export function Signup() {
  const [f, setF] = useState({ name: '', email: '', password: '' }); const nav = useNavigate();
  const { error, busy, submit } = useForm(async () => { await auth.signUp(f.email, f.password, f.name); nav(`/verify?email=${encodeURIComponent(f.email)}`); });
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) => setF({ ...f, [k]: e.target.value });
  return <Shell title="Join the workshop"><form onSubmit={submit} className="space-y-4">
    <Field label="Name" required autoComplete="name" value={f.name} onChange={set('name')} />
    <Field label="Email" type="email" required autoComplete="email" value={f.email} onChange={set('email')} />
    <Field label="Password" type="password" required minLength={10} autoComplete="new-password" hint="At least 10 characters with upper, lower case and a number." value={f.password} onChange={set('password')} />
    {error && <Alert>{error}</Alert>}
    <Button disabled={busy} tone="pink" className="w-full">Sign up</Button>
  </form></Shell>;
}

export function Verify() {
  const [params] = useSearchParams(); const email = params.get('email') ?? '';
  const [code, setCode] = useState(''); const [sent, setSent] = useState(false); const nav = useNavigate();
  const { error, busy, submit } = useForm(async () => { await auth.confirm(email, code); nav('/login'); });
  return <Shell title="Check your email"><form onSubmit={submit} className="space-y-4">
    <p>We sent a code to <b>{email}</b>.</p>
    <Field label="Verification code" required inputMode="numeric" autoComplete="one-time-code" value={code} onChange={(e) => setCode(e.target.value)} />
    {error && <Alert>{error}</Alert>}{sent && <Alert tone="mint">A new code is on its way.</Alert>}
    <Button disabled={busy} className="w-full">Verify</Button>
    <button type="button" className="text-sm underline" onClick={() => auth.resend(email).then(() => setSent(true))}>Resend code</button>
  </form></Shell>;
}

export function Forgot() {
  const [email, setEmail] = useState(''); const [code, setCode] = useState(''); const [password, setPassword] = useState('');
  const [stage, setStage] = useState<'ask' | 'reset'>('ask'); const nav = useNavigate();
  const { error, busy, submit } = useForm(async () => {
    if (stage === 'ask') { await auth.forgot(email); setStage('reset'); } else { await auth.reset(email, code, password); nav('/login'); }
  });
  return <Shell title="Reset password"><form onSubmit={submit} className="space-y-4">
    <Field label="Email" type="email" required value={email} disabled={stage === 'reset'} onChange={(e) => setEmail(e.target.value)} />
    {stage === 'reset' && <>
      <Field label="Code from email" required value={code} onChange={(e) => setCode(e.target.value)} />
      <Field label="New password" type="password" required minLength={10} autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} /></>}
    {error && <Alert>{error}</Alert>}
    <Button disabled={busy} className="w-full">{stage === 'ask' ? 'Send code' : 'Set new password'}</Button>
  </form></Shell>;
}
