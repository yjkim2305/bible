import { fetchApi } from './client';
import type { InvitePurpose, Role } from './auth';

export interface AdminUser {
  id: string;
  loginId: string;
  name: string;
  cohort: string | null;
  role: Role;
  createdDate: string;
  locked: boolean;
}

export type InviteStatus = 'ACTIVE' | 'USED_UP' | 'EXPIRED' | 'REVOKED';

export interface Invite {
  id: number;
  purpose: InvitePurpose;
  memo: string | null;
  targetName: string | null;
  maxUses: number;
  usedCount: number;
  expiresAt: string | null; // null = 무제한
  createdAt: string;
  status: InviteStatus;
}

/** 발급 직후에만 받는 코드 원문 — 서버는 해시만 가져 다시 보여줄 수 없다. */
export interface IssuedLink {
  id: number;
  purpose: InvitePurpose;
  code: string;
  expiresAt: string | null; // null = 무제한
}

export function linkUrl(link: IssuedLink): string {
  const path = link.purpose === 'SIGNUP' ? '/signup' : '/reset-password';
  return `${window.location.origin}${path}#${link.code}`;
}

export const getUsers = () => fetchApi<AdminUser[]>('/admin/users');

export const changeRole = (id: string, role: Role) =>
  fetchApi<AdminUser>(`/admin/users/${id}/role`, { method: 'PUT', body: JSON.stringify({ role }) });

export const createResetLink = (id: string) =>
  fetchApi<IssuedLink>(`/admin/users/${id}/reset-link`, { method: 'POST' });

export const logoutAll = (id: string) =>
  fetchApi<void>(`/admin/users/${id}/logout-all`, { method: 'POST' });

export const getInvites = () => fetchApi<Invite[]>('/admin/invites');

/** validDays 를 null 로 보내면 무제한. */
export const createInvite = (data: { memo?: string; maxUses: number; validDays: number | null }) =>
  fetchApi<IssuedLink>('/admin/invites', { method: 'POST', body: JSON.stringify(data) });

export const revokeInvite = (id: number) => fetchApi<void>(`/admin/invites/${id}`, { method: 'DELETE' });
