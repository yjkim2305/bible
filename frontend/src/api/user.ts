import { fetchApi } from './client';
import type { UserResponse } from './auth';

export function getMe() {
  return fetchApi<UserResponse>('/users/me');
}

/** 성공하면 이 기기만 로그인 유지, 다른 기기는 로그아웃된다. */
export function changePassword(currentPassword: string, newPassword: string) {
  return fetchApi<void>('/users/me/password', {
    method: 'PUT',
    body: JSON.stringify({ currentPassword, newPassword }),
  });
}
