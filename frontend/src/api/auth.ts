import { fetchApi } from './client';

export type Role = 'ADMIN' | 'RESPONSIBLE' | 'MEMBER';

// 소속(엑셀 기관.3) 선택지 — 회원 로그인 키(이름+소속).
export const COHORTS = [
  '43남', '44남', '45남', '46남', '47남', '48남', '49남',
  '50남', '51남', '52남', '53남', '54남', '특활', '편집', '행사',
] as const;

export function roleLabel(role: Role | null | undefined): string {
  if (role === 'ADMIN') return '관리자';
  if (role === 'RESPONSIBLE') return '책임자';
  return '회원';
}

// 로그인 드롭다운용 로스터(소속별 회원 이름). 공개 엔드포인트.
export interface RosterGroup {
  cohort: string;
  names: string[];
}

export function getRoster() {
  return fetchApi<RosterGroup[]>('/auth/roster');
}

export interface LoginRequest {
  name: string;
  cohort?: string;   // 회원 로그인 시 소속(기관.3). 관리자는 비움.
  password?: string; // 관리자 로그인 시에만
  rememberMe?: boolean; // 자동로그인 체크 시 true → refresh 쿠키(30일) 발급
}

export interface UserResponse {
  id: string;   // 외부 노출용 publicId(UUID)
  name: string;
  cohort: string | null;   // 소속(기관.3). 관리자는 null.
  role: Role;
  createdDate: string;
}

export interface LoginResponse {
  accessToken: string;
  user: UserResponse;
}

export function login(data: LoginRequest) {
  return fetchApi<LoginResponse>('/auth/login', {
    method: 'POST',
    body: JSON.stringify(data),
  });
}

// 서버의 refresh 쿠키를 만료시킨다.
export function logout() {
  return fetchApi<void>('/auth/logout', { method: 'POST' });
}
