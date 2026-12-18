import { Link, Navigate, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { Bell, LogOut } from 'lucide-react';
import { Gift, Snow } from '../components/Decor';
import { useAuth } from '../context/AuthContext';

export default function AppLayout({ guarded }: { guarded: boolean }) {
  const { signedIn, signOut } = useAuth();
  const nav = useNavigate();
  return (
    <div className="relative min-h-screen overflow-x-hidden">
      <Snow />
      <header className="relative z-10 mx-auto flex max-w-6xl items-center justify-between px-4 py-4">
        <Link to="/" className="flex items-center gap-2 font-display text-xl font-bold"><Gift size={40} /> Secret Santa, <span className="hl bg-sun">Sorted</span></Link>
        <nav className="flex items-center gap-3">
          {signedIn ? <>
            <Link to="/dashboard" className="font-bold underline decoration-4 decoration-sun underline-offset-4">Dashboard</Link>
            <Link to="/notifications" aria-label="Notifications" className="btn bg-white !p-2"><Bell size={20} /></Link>
            <button aria-label="Log out" className="btn bg-white !p-2" onClick={() => { signOut(); nav('/'); }}><LogOut size={20} /></button>
          </> : <>
            <Link to="/login" className="font-bold">Log in</Link>
            <Link to="/signup" className="btn bg-pink !py-2">Sign up</Link>
          </>}
        </nav>
      </header>
      <main className="relative z-10 mx-auto max-w-6xl px-4 pb-24">{guarded && signedIn === false ? <Redirect /> : <Outlet />}</main>
    </div>
  );
}
function Redirect() {
  const loc = useLocation();
  return <Navigate to="/login" replace state={{ from: loc.pathname + loc.search }} />;
}
