import { auth } from './auth';
import type * as T from '../types';

const base = (import.meta.env.VITE_API_URL ?? '').replace(/\/$/, '');

export class ApiError extends Error { constructor(public status: number, message: string) { super(message); } }

async function call<R>(method: string, path: string, body?: unknown): Promise<R> {
  const token = await auth.token();
  if (!token) throw new ApiError(401, 'Please sign in again');
  const res = await fetch(base + path, {
    method,
    headers: { Authorization: `Bearer ${token}`, ...(body ? { 'Content-Type': 'application/json' } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  });
  if (res.status === 204) return undefined as R;
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new ApiError(res.status, data.message ?? 'Something went wrong');
  return data as R;
}
const g = (id: string) => `/api/groups/${encodeURIComponent(id)}`;

export const api = {
  groups: () => call<T.Page<T.GroupSummary>>('GET', '/api/groups?limit=50'),
  group: (id: string) => call<T.Group>('GET', g(id)),
  createGroup: (b: object) => call<{ groupId: string; inviteCode: string }>('POST', '/api/groups', b),
  join: (id: string, code: string, name: string, city: string) => call<void>('POST', `${g(id)}/join`, { code, name, city }),
  invite: (id: string) => call<{ groupId: string; inviteCode: string }>('POST', `${g(id)}/invite`),
  removeParticipant: (id: string, user: string) => call<void>('DELETE', `${g(id)}/participants/${encodeURIComponent(user)}`),
  saveProfile: (id: string, p: T.Profile) => call<void>('PUT', `${g(id)}/profile`, p),
  saveWishlist: (id: string, w: T.Wishlist) => call<void>('PUT', `${g(id)}/wishlist`, w),
  myWishlist: (id: string) => call<T.Wishlist>('GET', `${g(id)}/wishlist/me`),
  exclusions: (id: string) => call<T.ExclusionRule[]>('GET', `${g(id)}/exclusions`),
  addExclusion: (id: string, giverId: string, recipientId: string) => call<T.ExclusionRule>('POST', `${g(id)}/exclusions`, { giverId, recipientId }),
  removeExclusion: (id: string, rule: string) => call<void>('DELETE', `${g(id)}/exclusions/${encodeURIComponent(rule)}`),
  lock: (id: string, locked: boolean) => call<void>('POST', `${g(id)}/lock`, { locked }),
  draw: (id: string) => call<void>('POST', `${g(id)}/draw`),
  myAssignment: (id: string) => call<T.Assignment>('GET', `${g(id)}/my-assignment`),
  dropout: (id: string, user: string, version: number) => call<{ version: number }>('POST', `${g(id)}/participants/${encodeURIComponent(user)}/dropout`, { expectedVersion: version }),
  notifications: () => call<T.Page<T.Notification>>('GET', '/api/notifications?limit=50'),
  markRead: (id: string) => call<void>('PATCH', `/api/notifications/${encodeURIComponent(id)}/read`),
};
