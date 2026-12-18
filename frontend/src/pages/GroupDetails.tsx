import { useEffect, useState } from 'react';
import { useLocation, useParams, Link } from 'react-router-dom';
import { Copy, Gift as GiftIcon, Lock, Trash2, UserMinus } from 'lucide-react';
import { api } from '../services/api';
import { useAsync } from '../hooks/useAsync';
import { Alert, Area, Badge, Button, Card, Field, Highlight, Loading, fromList, toList } from '../components/ui';
import { Countdown } from '../components/Decor';
import type { ExclusionRule, Group, Wishlist } from '../types';

export default function GroupDetails() {
  const { id = '' } = useParams();
  const invite = (useLocation().state as { inviteCode?: string } | null)?.inviteCode;
  const { data: g, error, loading, reload } = useAsync(() => api.group(id), [id]);
  if (loading && !g) return <Loading />;
  if (error || !g) return <div className="py-8"><Alert>{error ?? 'Not found'}</Alert></div>;
  return <div className="space-y-8 py-6">
    <header className="flex flex-wrap items-start justify-between gap-4">
      <div><h1 className="text-4xl sm:text-5xl">{g.name}</h1><p className="mt-2 max-w-xl text-muted">{g.description}</p>
        <p className="mt-3 font-mono text-sm">{g.currency} {g.budget} · exchange {g.exchangeDate}{g.location && ` · ${g.location}`}</p></div>
      <div className="flex flex-col items-end gap-2"><Badge tone={g.status === 'DRAWN' ? 'mint' : g.status === 'LOCKED' ? 'sky' : 'sun'}>{g.status === 'DRAWN' ? 'Draw done' : g.status === 'LOCKED' ? 'Locked' : 'Open'}</Badge><Countdown date={g.exchangeDate} /></div>
    </header>

    {g.status === 'DRAWN' && g.participating && <Card className="flex flex-wrap items-center justify-between gap-4 bg-mint"><div><h2 className="text-2xl">Your gift is ready</h2><p>Only you can see who you got.</p></div>
      <Link to={`/groups/${id}/reveal`} className="btn bg-white"><GiftIcon size={18} /> Open it</Link></Card>}
    {g.status !== 'DRAWN' && g.participating && <Card className="flex flex-wrap items-center justify-between gap-4 bg-sun"><div><h2 className="text-2xl">Your gift is locked</h2>
      <p>{g.status === 'OPEN' ? 'The organizer has not drawn yet.' : 'Participation is locked. The draw is coming.'}</p></div><Lock size={32} /></Card>}

    {g.organizer && <Organizer g={g} invite={invite} reload={reload} />}
    <div className="grid gap-8 lg:grid-cols-2">
      <People g={g} reload={reload} />
      {g.participating && g.status !== 'DRAWN' ? <MyDetails g={g} reload={reload} /> : g.participating && <MyDetails g={g} reload={reload} />}
    </div>
  </div>;
}

function People({ g, reload }: { g: Group; reload: () => void }) {
  const [error, setError] = useState('');
  const act = (fn: () => Promise<unknown>) => fn().then(reload, (e: Error) => setError(e.message));
  return <Card><h2 className="mb-4 text-2xl">Participants <span className="font-mono text-base">({g.participants.length})</span></h2>
    {error && <Alert>{error}</Alert>}
    <ul className="divide-y-2 divide-ink/20">{g.participants.map((p) => <li key={p.userId} className="flex items-center justify-between gap-3 py-3">
      <div><p className="font-bold">{p.name} {p.organizer && <Badge tone="grape">Organizer</Badge>}</p><p className="text-sm text-muted">{p.city}</p></div>
      <div className="flex items-center gap-2"><Badge tone={p.wishlistComplete ? 'mint' : 'white'}>{p.wishlistComplete ? 'Wishlist done' : 'No wishlist'}</Badge>
        {g.organizer && !p.organizer && g.status === 'OPEN' && <button aria-label={`Remove ${p.name}`} className="btn bg-white !p-1.5" onClick={() => confirm(`Remove ${p.name}?`) && act(() => api.removeParticipant(g.groupId, p.userId))}><Trash2 size={16} /></button>}
        {g.organizer && !p.organizer && g.status === 'DRAWN' && <button aria-label={`${p.name} dropped out`} title="Mark as dropped out" className="btn bg-pink !p-1.5"
          onClick={() => confirm(`Mark ${p.name} as dropped out? Assignments are repaired with the fewest changes.`) && act(() => api.dropout(g.groupId, p.userId, g.assignmentVersion))}><UserMinus size={16} /></button>}
      </div></li>)}</ul>
    {g.organizer && g.status === 'DRAWN' && <p className="mt-4 text-sm text-muted">Dropouts re-match with minimal changes. Only people whose recipient changed are told, privately.</p>}
  </Card>;
}

function MyDetails({ g, reload }: { g: Group; reload: () => void }) {
  const { data: wl } = useAsync(() => api.myWishlist(g.groupId), [g.groupId]);
  const [p, setP] = useState({ name: g.myProfile?.name ?? '', city: g.myProfile?.city ?? '', imageUrl: g.myProfile?.imageUrl ?? '', interests: fromList(g.myProfile?.interests ?? []), hobbies: fromList(g.myProfile?.hobbies ?? []) });
  const [w, setW] = useState({ giftIdeas: '', categories: '', colors: '', hobbies: '', brands: '', avoid: '', urls: '', notes: '' });
  const [msg, setMsg] = useState(''); const [error, setError] = useState('');
  useEffect(() => { if (wl) setW({ giftIdeas: fromList(wl.giftIdeas), categories: fromList(wl.categories), colors: fromList(wl.colors), hobbies: fromList(wl.hobbies), brands: fromList(wl.brands), avoid: fromList(wl.avoid), urls: wl.urls.join('\n'), notes: wl.notes }); }, [wl]);
  const save = async () => {
    setMsg(''); setError('');
    try {
      await api.saveProfile(g.groupId, { ...p, interests: toList(p.interests), hobbies: toList(p.hobbies) });
      const wish: Wishlist = { giftIdeas: toList(w.giftIdeas), categories: toList(w.categories), colors: toList(w.colors), hobbies: toList(w.hobbies), brands: toList(w.brands), avoid: toList(w.avoid), urls: w.urls.split('\n').map((x) => x.trim()).filter(Boolean), notes: w.notes };
      await api.saveWishlist(g.groupId, wish); setMsg('Saved. Only you and your Santa can read your wishlist.'); reload();
    } catch (x) { setError((x as Error).message); }
  };
  const s = (k: keyof typeof p) => (e: React.ChangeEvent<HTMLInputElement>) => setP({ ...p, [k]: e.target.value });
  const t = (k: keyof typeof w) => (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => setW({ ...w, [k]: e.target.value });
  return <Card rotate={.4}><h2 className="mb-1 text-2xl">My profile and <Highlight tone="pink">wishlist</Highlight></h2>
    <p className="mb-4 text-sm text-muted">Separate items with commas.</p>
    <div className="grid gap-4 sm:grid-cols-2">
      <Field label="Name" value={p.name} onChange={s('name')} /><Field label="City" value={p.city} onChange={s('city')} />
      <div className="sm:col-span-2"><Field label="Profile image link (optional, https)" value={p.imageUrl} onChange={s('imageUrl')} /></div>
      <Field label="Interests" value={p.interests} onChange={s('interests')} /><Field label="Hobbies" value={p.hobbies} onChange={s('hobbies')} />
      <div className="sm:col-span-2"><Area label="Gift ideas" value={w.giftIdeas} onChange={t('giftIdeas')} /></div>
      <Field label="Preferred categories" value={w.categories} onChange={t('categories')} /><Field label="Favourite colours" value={w.colors} onChange={t('colors')} />
      <Field label="Preferred brands (optional)" value={w.brands} onChange={t('brands')} /><Field label="Things I do not want" value={w.avoid} onChange={t('avoid')} />
      <div className="sm:col-span-2"><Area label="Wishlist links (one per line, https)" value={w.urls} onChange={t('urls')} /></div>
      <div className="sm:col-span-2"><Area label="Notes" value={w.notes} onChange={t('notes')} /></div>
    </div>
    <div className="mt-4 space-y-3">{error && <Alert>{error}</Alert>}{msg && <Alert tone="mint">{msg}</Alert>}<Button tone="pink" onClick={save}>Save</Button></div></Card>;
}

function Organizer({ g, invite, reload }: { g: Group; invite?: string; reload: () => void }) {
  const [code, setCode] = useState(invite ?? ''); const [error, setError] = useState(''); const [copied, setCopied] = useState(false);
  const { data: rules, reload: reloadRules } = useAsync(() => api.exclusions(g.groupId), [g.groupId, g.status]);
  const [giver, setGiver] = useState(''); const [recipient, setRecipient] = useState('');
  const name = (id: string) => g.participants.find((p) => p.userId === id)?.name ?? 'Former participant';
  const run = (fn: () => Promise<unknown>) => { setError(''); return fn().then(() => { reload(); reloadRules(); }, (e: Error) => setError(e.message)); };
  const link = code ? `${location.origin}/join?code=${encodeURIComponent(code)}` : '';
  return <Card className="space-y-6 bg-grape/30"><h2 className="text-2xl">Organizer tools</h2>
    {error && <Alert>{error}</Alert>}
    {g.status === 'OPEN' && <div className="space-y-2"><p className="label">Invite link</p>
      {link ? <div className="flex gap-2"><input readOnly aria-label="Invite link" className="field" value={link} onFocus={(e) => e.target.select()} />
        <Button tone="white" aria-label="Copy" onClick={() => navigator.clipboard.writeText(link).then(() => setCopied(true))}><Copy size={18} />{copied ? 'Copied' : ''}</Button></div>
        : <p className="text-sm">For security only a hash of the code is stored, so it can be shown once. Generate a new one to share; older links stop working.</p>}
      <Button tone="white" onClick={() => run(async () => setCode((await api.invite(g.groupId)).inviteCode))}>{link ? 'Rotate code' : 'Generate invite link'}</Button></div>}

    {g.status !== 'DRAWN' && <div className="space-y-3"><p className="label">Exclusion rules (directed)</p>
      <ul className="space-y-2">{(rules ?? []).map((r: ExclusionRule) => <li key={r.ruleId} className="flex items-center justify-between rounded-xl border-3 border-ink bg-white px-3 py-2">
        <span><b>{name(r.giverId)}</b> cannot draw <b>{name(r.recipientId)}</b></span>
        <button aria-label="Remove rule" onClick={() => run(() => api.removeExclusion(g.groupId, r.ruleId))}><Trash2 size={16} /></button></li>)}</ul>
      <div className="flex flex-wrap items-end gap-2">
        <label className="space-y-1"><span className="label block">Giver</span><select className="field" value={giver} onChange={(e) => setGiver(e.target.value)}><option value="">Choose</option>{g.participants.map((p) => <option key={p.userId} value={p.userId}>{p.name}</option>)}</select></label>
        <label className="space-y-1"><span className="label block">Cannot draw</span><select className="field" value={recipient} onChange={(e) => setRecipient(e.target.value)}><option value="">Choose</option>{g.participants.map((p) => <option key={p.userId} value={p.userId}>{p.name}</option>)}</select></label>
        <Button tone="white" disabled={!giver || !recipient} onClick={() => run(() => api.addExclusion(g.groupId, giver, recipient).then(() => { setGiver(''); setRecipient(''); }))}>Add rule</Button></div></div>}

    <div className="flex flex-wrap gap-3">
      {g.status === 'OPEN' && <Button tone="sky" onClick={() => run(() => api.lock(g.groupId, true))}><Lock size={18} /> Lock participants</Button>}
      {g.status === 'LOCKED' && <><Button tone="white" onClick={() => run(() => api.lock(g.groupId, false))}>Unlock</Button>
        <Button tone="mint" onClick={() => confirm('Run the draw? Nobody, including you, will be able to see the full list.') && run(() => api.draw(g.groupId))}>Start the draw</Button></>}
    </div>
  </Card>;
}
