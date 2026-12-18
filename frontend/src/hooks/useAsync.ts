import { useCallback, useEffect, useState } from 'react';

export function useAsync<T>(load: () => Promise<T>, deps: unknown[]) {
  const [state, set] = useState<{ data?: T; error?: string; loading: boolean }>({ loading: true });
  const run = useCallback(() => {
    set((s) => ({ ...s, loading: true }));
    load().then((data) => set({ data, loading: false }), (e: Error) => set({ error: e.message, loading: false }));
  }, deps);
  useEffect(run, [run]);
  return { ...state, reload: run };
}
