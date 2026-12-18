import { useState, type FormEvent } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../services/api';
import { Alert, Area, Button, Card, Field, Highlight } from '../components/ui';

const today = () => new Date().toISOString().slice(0, 10);
const CURRENCIES = ['INR', 'USD', 'EUR', 'GBP', 'AUD', 'CAD', 'SGD', 'AED'];

export function CreateGroup() {
  const [f, setF] = useState({ name: '', description: '', budget: '1000', currency: 'INR', exchangeDate: '2026-12-24', registrationDeadline: '2026-12-20', location: '', organizerName: '', organizerCity: '' });
  const [error, setError] = useState(''); const [busy, setBusy] = useState(false); const nav = useNavigate();
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement | HTMLSelectElement>) => setF({ ...f, [k]: e.target.value });
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setError(''); setBusy(true);
    try {
      const made = await api.createGroup({ ...f, budget: Number(f.budget) });
      nav(`/groups/${made.groupId}`, { state: { inviteCode: made.inviteCode } });
    } catch (x) { setError((x as Error).message); setBusy(false); }
  };
  return <div className="mx-auto max-w-2xl py-8"><Card><h1 className="mb-6 text-4xl">Start a <Highlight tone="sun">Secret Santa</Highlight></h1>
    <form onSubmit={submit} className="grid gap-5 sm:grid-cols-2">
      <div className="sm:col-span-2"><Field label="Group name" required maxLength={80} value={f.name} onChange={set('name')} /></div>
      <div className="sm:col-span-2"><Area label="Description" maxLength={500} value={f.description} onChange={set('description')} /></div>
      <Field label="Spending budget" type="number" min={1} required value={f.budget} onChange={set('budget')} />
      <label className="block space-y-1.5"><span className="label">Currency</span><select className="field" value={f.currency} onChange={set('currency')}>{CURRENCIES.map((c) => <option key={c}>{c}</option>)}</select></label>
      <Field label="Registration deadline" type="date" min={today()} required value={f.registrationDeadline} onChange={set('registrationDeadline')} />
      <Field label="Exchange date" type="date" min={f.registrationDeadline} required value={f.exchangeDate} onChange={set('exchangeDate')} />
      <div className="sm:col-span-2"><Field label="Location (optional)" maxLength={120} value={f.location} onChange={set('location')} /></div>
      <Field label="Your name in this group" required maxLength={60} value={f.organizerName} onChange={set('organizerName')} />
      <Field label="Your city" required maxLength={60} value={f.organizerCity} onChange={set('organizerCity')} />
      {error && <div className="sm:col-span-2"><Alert>{error}</Alert></div>}
      <div className="sm:col-span-2"><Button disabled={busy} className="w-full text-lg">Create group and get invite link</Button></div>
    </form></Card></div>;
}

export function JoinGroup() {
  const [params] = useSearchParams();
  const [code, setCode] = useState(params.get('code') ?? ''); const [name, setName] = useState(''); const [city, setCity] = useState('');
  const [error, setError] = useState(''); const [busy, setBusy] = useState(false); const nav = useNavigate();
  const submit = async (e: FormEvent) => {
    e.preventDefault(); setError(''); setBusy(true);
    const groupId = code.trim().split('.')[0];
    try { await api.join(groupId, code.trim(), name, city); nav(`/groups/${groupId}`); }
    catch (x) { setError((x as Error).message === 'Not found' ? 'That code is not valid. Ask the organizer for a fresh link.' : (x as Error).message); setBusy(false); }
  };
  return <div className="mx-auto max-w-md py-8"><Card rotate={1}><h1 className="mb-5 text-3xl">Join a <Highlight tone="pink">group</Highlight></h1>
    <form onSubmit={submit} className="space-y-4">
      <Field label="Invite code" required value={code} onChange={(e) => setCode(e.target.value)} />
      <Field label="Your name" required maxLength={60} value={name} onChange={(e) => setName(e.target.value)} />
      <Field label="Your city" required maxLength={60} value={city} onChange={(e) => setCity(e.target.value)} />
      {error && <Alert>{error}</Alert>}<Button disabled={busy} tone="pink" className="w-full">Join</Button>
    </form></Card></div>;
}
