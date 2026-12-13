import { fetchApi } from './client';
import type { UserResponse } from './auth';

export function getMe() {
  return fetchApi<UserResponse>('/users/me');
}
