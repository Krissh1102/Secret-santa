import { motion } from 'framer-motion';
import { Gift, Ornament, Ring, Santa, Square, Star, Tree } from '../components/Decor';
import { Card, Highlight, LinkButton } from '../components/ui';

const steps = [
  ['Create', 'Set a budget and an exchange date, then share a private invite link.', 'bg-sun'],
  ['Join', 'Friends from every city join and add what they would love.', 'bg-pink'],
  ['Draw', 'Add exclusions, lock the group, draw. Nobody sees the full list, not even you.', 'bg-sky text-white'],
  ['Reveal', 'Everyone opens their own gift to find their person.', 'bg-mint'],
] as const;

const promises = [
  ['Hidden', 'Only you and your Santa can read your wishlist. The organizer can\'t.', 'bg-pink'],
  ['Fair', 'Excluded pairs are respected. If a draw can\'t work, we say so instead of faking one.', 'bg-sun'],
  ['Flake-proof', 'Someone bails? We re-match with the fewest changes and only tell the people affected.', 'bg-mint'],
  ['Locked down', 'Assignments sit in separate private records. No endpoint returns the whole list.', 'bg-grape'],
] as const;

export default function Landing() {
  return (
    <>
      <section className="relative grid items-center gap-8 py-10 md:grid-cols-[1.3fr_1fr] md:py-20">
        <Star className="drift absolute -top-2 left-[44%] hidden md:block" />
        <Ring className="drift absolute bottom-0 left-4" color="#8CE071" />
        <Square className="drift absolute right-10 top-0" color="#B98EFF" />

        <div className="relative">
          
          <h1 className="mt-5 text-5xl leading-[1.05] sm:text-7xl">
            Christmas is better when it's a <Highlight tone="pink">surprise.</Highlight>
          </h1>
      
          <div className="mt-8 flex flex-wrap gap-4">
            <LinkButton to="/signup" tone="sun" className="text-lg">Start a Secret Santa</LinkButton>
            <LinkButton to="/join" tone="white" className="text-lg">I have a code</LinkButton>
          </div>
        </div>

        <div className="relative mx-auto flex h-80 w-80 items-center justify-center">
          <Ornament className="drift absolute left-2 top-0" />
          <Ornament className="drift absolute right-4 top-0" color="#5B8DEF" />
          <motion.div
            initial={{ scale: 0.6, rotate: -12 }}
            animate={{ scale: 1, rotate: -4 }}
            transition={{ type: 'spring', stiffness: 120 }}
          >
            <Gift size={230} />
          </motion.div>
          <Santa className="absolute -bottom-6 -left-6 rotate-6" size={110} />
          <Tree className="absolute -bottom-4 -right-6" size={84} />
        </div>
      </section>

      <section aria-labelledby="how" className="py-12">
        <h2 id="how" className="text-4xl">
          How it <Highlight tone="sky">works</Highlight>
        </h2>
        <ol className="mt-10 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {steps.map(([title, body, color], i) => (
            <li
              key={title}
              className={`relative ${i % 2 ? 'lg:translate-y-6' : ''}`}
            >
              <div className={`card h-full ${color}`}>
                <span className="font-mono text-xs font-bold uppercase tracking-wider opacity-70">
                  Step {i + 1} of {steps.length}
                </span>
                <h3 className="mt-2 text-3xl">{title}</h3>
                <p className="mt-2">{body}</p>
              </div>
              {i < steps.length - 1 && (
                <span
                  aria-hidden
                  className="absolute -right-5 top-1/2 hidden -translate-y-1/2 font-mono text-2xl font-bold lg:block"
                >
                  →
                </span>
              )}
            </li>
          ))}
        </ol>
      </section>

      <section aria-labelledby="why" className="py-16">
        <h2 id="why" className="text-4xl">
          Why <Highlight tone="mint">Sorted?</Highlight>
        </h2>
        <ul className="mt-8 space-y-5">
          {promises.map(([tag, text, color], i) => (
            <li
              key={tag}
              className={`flex flex-col gap-3 sm:flex-row sm:items-center sm:gap-6 ${
                i % 2 ? 'sm:ml-12' : 'sm:mr-12'
              }`}
            >
              <span
                className={`inline-block w-fit shrink-0 border-3 border-ink px-3 py-1.5 font-display text-xl font-bold shadow-hard ${color}`}
                style={{ transform: `rotate(${i % 2 ? 1 : -1.5}deg)` }}
              >
                {tag}
              </span>
              <p className="text-lg text-muted">{text}</p>
            </li>
          ))}
        </ul>
      </section>

      <section className="py-12">
        <Card className="relative flex flex-col items-start gap-5 overflow-hidden bg-sun sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 className="text-3xl sm:text-4xl">Got a group chat that never decides anything?</h2>
            <p className="mt-2">This takes about two minutes.</p>
          </div>
          <div className="flex items-end gap-1">
            <LinkButton to="/signup" tone="white">Create your group</LinkButton>
            <Santa className="hidden rotate-6 sm:block" size={72} />
          </div>
        </Card>
      </section>

      <footer className="border-t-3 border-ink pt-6 font-mono text-sm">
        Secret Santa, Sorted. Built for Winter Hacks.
      </footer>
    </>
  );
}