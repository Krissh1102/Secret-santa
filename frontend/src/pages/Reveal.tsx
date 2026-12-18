import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { AnimatePresence, motion } from 'framer-motion';
import { api } from '../services/api';
import { useAsync } from '../hooks/useAsync';
import { Alert, Badge, Button, Card, Highlight, Loading } from '../components/ui';
import { Countdown, Gift, Snowflake } from '../components/Decor';

export default function Reveal() {
  const { id = '' } = useParams();
  const { data: a, error, loading } = useAsync(() => api.myAssignment(id), [id]);
  const { data: g } = useAsync(() => api.group(id), [id]);
  const [open, setOpen] = useState(false);
  if (loading) return <Loading />;
  if (error || !a) return <div className="mx-auto max-w-xl space-y-6 py-10 text-center">
    <Gift size={200} locked className="mx-auto drift" /><h1 className="text-4xl">Still <Highlight tone="sun">wrapped</Highlight></h1>
    <p className="text-lg">{error === 'The draw has not happened yet' || !g || g.status !== 'DRAWN' ? 'The draw has not happened yet. Check back soon.' : error}</p>
    {g && <div className="flex flex-col items-center gap-3"><Badge tone={g.status === 'LOCKED' ? 'sky' : 'sun'}>{g.status === 'LOCKED' ? 'Participants locked. Draw imminent' : 'Waiting for the organizer'}</Badge><Countdown date={g.exchangeDate} /></div>}
    <Link to={`/groups/${id}`} className="underline">Back to group</Link></div>;
  const w = a.wishlist; const lists: [string, string[]][] = [['Gift ideas', w.giftIdeas], ['Categories', w.categories], ['Favourite colours', w.colors], ['Hobbies', [...a.profile.hobbies, ...w.hobbies]], ['Interests', a.profile.interests], ['Brands', w.brands]];
  return <div className="mx-auto max-w-3xl py-8 text-center">
    <AnimatePresence mode="wait">{!open ? <motion.div key="closed" exit={{ opacity: 0, scale: .8 }} className="space-y-6">
      <h1 className="text-4xl sm:text-5xl">Your Secret Santa <Highlight tone="pink">gift</Highlight></h1>
      <button aria-label="Open your gift" onClick={() => setOpen(true)} className="mx-auto block transition hover:scale-105 focus-visible:scale-105"><Gift size={260} className="drift" /></button>
      <Button tone="sun" onClick={() => setOpen(true)}>Tap to open</Button></motion.div>
      : <motion.div key="open" initial={{ opacity: 0, y: 30 }} animate={{ opacity: 1, y: 0 }} className="space-y-6 text-left">
        <div className="relative text-center"><Gift open size={180} className="mx-auto" />
          <p className="label mt-2">You are the Secret Santa for</p>
          <h1 aria-live="polite" className="mt-1 text-5xl sm:text-6xl"><Highlight tone="sun">{a.recipient.name}</Highlight></h1>
          <p className="mt-3 font-mono">{a.recipient.city}</p>
          <Snowflake className="drift absolute left-4 top-6" /><Snowflake className="drift absolute right-6 top-10" /></div>
        <div className="grid gap-4 sm:grid-cols-2"><Card className="bg-sun"><p className="label">Budget</p><p className="font-display text-3xl font-bold">{a.currency} {a.budget}</p></Card>
          <Card className="bg-sky text-white"><p className="label !text-white">Exchange date</p><p className="font-display text-3xl font-bold">{a.exchangeDate}</p><div className="mt-2"><Countdown date={a.exchangeDate} /></div></Card></div>
        <Card><h2 className="mb-3 text-2xl">Their wishlist</h2>
          {lists.filter(([, v]) => v.length).map(([k, v]) => <div key={k} className="mb-3"><p className="label">{k}</p><p>{v.join(', ')}</p></div>)}
          {w.avoid.length > 0 && <div className="mb-3 rounded-xl border-3 border-ink bg-pink/40 p-3"><p className="label">Please avoid</p><p>{w.avoid.join(', ')}</p></div>}
          {w.urls.length > 0 && <div className="mb-3"><p className="label">Links</p><ul>{w.urls.map((u) => <li key={u}><a className="break-all underline" href={u} target="_blank" rel="noopener noreferrer">{u}</a></li>)}</ul></div>}
          {w.notes && <div><p className="label">Notes</p><p>{w.notes}</p></div>}
          {!w.giftIdeas.length && !w.notes && <p className="text-muted">They have not added a wishlist yet. Their interests above may help.</p>}</Card>
        <p className="text-center font-mono text-xs text-muted">Assignment version {a.version}. If this changes, you will get a notification.</p>
      </motion.div>}</AnimatePresence></div>;
}
