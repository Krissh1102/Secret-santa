import { Link } from 'react-router-dom';
import { api } from '../services/api';
import { useAsync } from '../hooks/useAsync';
import { Alert, Badge, Card, Highlight, Loading, LinkButton, type Tone } from '../components/ui';
import { Countdown } from '../components/Decor';
import type { GroupSummary } from '../types';

const statusTone: Record<string, Tone> = { OPEN: 'sun', LOCKED: 'sky', DRAWN: 'mint' };
const statusText: Record<string, string> = {
  OPEN: 'Taking people',
  LOCKED: 'Locked in',
  DRAWN: 'Names drawn',
};
const tilt = [-0.6, 0.4, -0.2];

function pickUpcoming(items: GroupSummary[]) {
  const today = new Date(new Date().toDateString());
  return items
    .filter((g) => new Date(g.exchangeDate) >= today)
    .sort((a, b) => a.exchangeDate.localeCompare(b.exchangeDate))[0];
}

export default function Dashboard() {
  const { data, error, loading } = useAsync(api.groups, []);
  const items = data?.items ?? [];
  const created = items.filter((g) => g.organizer);
  const joined = items.filter((g) => !g.organizer);
  const upcoming = pickUpcoming(items);

  return (
    <div className="space-y-10 py-6">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="label mb-1">
            {items.length ? `${items.length} on the go` : 'Nothing yet'}
          </p>
          <h1 className="text-4xl sm:text-5xl">
            Your <Highlight tone="grape">groups</Highlight>
          </h1>
        </div>
        <div className="flex gap-3">
          <LinkButton to="/groups/new" tone="sun">
            <span className="font-mono text-lg leading-none">+</span> New group
          </LinkButton>
          <LinkButton to="/join" tone="white">
            Got a code? <span aria-hidden>→</span>
          </LinkButton>
        </div>
      </header>

      {error && <Alert>{error}</Alert>}
      {loading && <Loading />}

      {upcoming && (
        <Card
          rotate={0.4}
          className="flex flex-wrap items-center justify-between gap-4 bg-sky text-white"
        >
          <div>
            <span className="mb-2 inline-block rotate-[-2deg] border-2 border-black bg-sun px-2 py-0.5 font-mono text-xs font-bold uppercase tracking-wider text-black">
              Up next
            </span>
            <p className="font-display text-3xl font-bold leading-tight">{upcoming.name}</p>
            <p className="mt-1 font-mono text-sm opacity-90">{upcoming.exchangeDate}</p>
          </div>
          <Countdown date={upcoming.exchangeDate} />
        </Card>
      )}

      {!loading && !error && items.length === 0 && (
        <Card className="border-dashed text-center">
          <p className="font-display text-2xl font-bold">It's quiet in here.</p>
          <p className="mt-1">Start a group, or paste in the code a friend sent you.</p>
        </Card>
      )}

      <Section title="You're running" groups={created} offset={0} />
      <Section title="You're in" groups={joined} offset={1} />
    </div>
  );
}

function Section({
  title,
  groups,
  offset,
}: {
  title: string;
  groups: GroupSummary[];
  offset: number;
}) {
  if (!groups.length) return null;
  return (
    <section>
      <h2 className="mb-5 flex items-baseline gap-3 text-2xl">
        {title}
        <span className="font-mono text-base opacity-50">{groups.length}</span>
      </h2>
      <div className="grid gap-6 md:grid-cols-2">
        {groups.map((g, i) => (
          <GroupCard key={g.groupId} g={g} rotate={tilt[(i + offset) % tilt.length]} />
        ))}
      </div>
    </section>
  );
}

function GroupCard({ g, rotate }: { g: GroupSummary; rotate: number }) {
  const needsWishlist = !g.myWishlistComplete && g.status !== 'DRAWN';
  return (
    <Link to={`/groups/${g.groupId}`} className="group block">
      <Card rotate={rotate} className="transition hover:-translate-y-1 hover:shadow-hard9">
        <div className="flex items-start justify-between gap-3">
          <h3 className="text-2xl leading-tight">{g.name}</h3>
          <Badge tone={statusTone[g.status]}>{statusText[g.status]}</Badge>
        </div>

        <p className="mt-2 font-mono text-sm">
          {g.currency} {g.budget} <span className="opacity-40">/</span> {g.exchangeDate}
        </p>

        <div className="mt-4">
          <div className="mb-1.5 flex justify-between text-sm">
            <span>{g.participantCount} {g.participantCount === 1 ? 'person' : 'people'}</span>
            <span className="font-mono">
              {g.wishlistsComplete}/{g.participantCount} wishlists
            </span>
          </div>
          <div className="flex gap-1">
            {Array.from({ length: g.participantCount }, (_, n) => (
              <span
                key={n}
                className={`h-2.5 flex-1 border-2 border-black ${
                  n < g.wishlistsComplete ? 'bg-mint' : 'bg-white'
                }`}
              />
            ))}
          </div>
        </div>

        <div className="mt-4 flex items-center justify-between gap-3 border-t-2 border-dashed border-black/30 pt-3">
          <Countdown date={g.exchangeDate} />
          {needsWishlist ? (
            <span className="font-bold text-pink">Your wishlist's empty →</span>
          ) : (
            <span className="font-mono text-sm opacity-0 transition group-hover:opacity-60">
              open →
            </span>
          )}
        </div>
      </Card>
    </Link>
  );
}
