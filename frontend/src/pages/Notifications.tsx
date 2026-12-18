import { Link } from 'react-router-dom';
import { api } from '../services/api';
import { useAsync } from '../hooks/useAsync';
import { Alert, Badge, Card, Highlight, Loading } from '../components/ui';

export default function Notifications() {
  const { data, error, loading, reload } = useAsync(api.notifications, []);
  return <div className="mx-auto max-w-2xl space-y-5 py-6"><h1 className="text-4xl"><Highlight tone="sky">Notifications</Highlight></h1>
    {error && <Alert>{error}</Alert>}{loading && <Loading />}
    {data?.items.length === 0 && <Card>Nothing yet.</Card>}
    {data?.items.map((n) => <Card key={n.id} className={n.read ? 'opacity-70' : ''}>
      <div className="flex items-center justify-between gap-2"><Badge tone={n.type === 'REASSIGNED' ? 'pink' : 'mint'}>{n.type === 'REASSIGNED' ? 'Changed' : 'Draw'}</Badge>
        <span className="font-mono text-xs">{new Date(n.createdAt).toLocaleString()}</span></div>
      <p className="mt-3">{n.message}</p>
      <div className="mt-3 flex gap-4"><Link className="font-bold underline" onClick={() => !n.read && api.markRead(n.id)} to={`/groups/${n.groupId}/reveal`}>Open gift</Link>
        {!n.read && <button className="underline" onClick={() => api.markRead(n.id).then(reload)}>Mark as read</button>}</div></Card>)}</div>;
}
