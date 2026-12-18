import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { auth } from '../services/auth';

const Ctx = createContext<{ signedIn: boolean | null; refresh: () => Promise<void>; signOut: () => void }>(
  { signedIn: null, refresh: async () => {}, signOut: () => {} });

export function AuthProvider({ children }: { children: ReactNode }) {
  const [signedIn, setSignedIn] = useState<boolean | null>(null);
  const refresh = async () => setSignedIn((await auth.token()) !== null);
  useEffect(() => { void refresh(); }, []);
  return <Ctx.Provider value={{ signedIn, refresh, signOut: () => { auth.signOut(); setSignedIn(false); } }}>{children}</Ctx.Provider>;
}
export const useAuth = () => useContext(Ctx);
