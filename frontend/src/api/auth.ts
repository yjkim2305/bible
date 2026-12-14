import { fetchApi } from './client';

export type Role = 'ADMIN' | 'RESPONSIBLE' | 'MEMBER';

// 서버 CredentialPolicy 와 같은 규칙 — 화면에서 먼저 안내만 하고, 최종 판정은 서버가 한다.
export const LOGIN_ID_PATTERN = '^[a-z][a-z0-9._\\-]{3,19}$';
export const LOGIN_ID_HINT = '영문 소문자로 시작, 영문 소문자·숫자·. _ - 로 4~20자';
export const PASSWORD_MIN = 10;
export const PASSWORD_HINT = `${PASSWORD_MIN}자 이상. 흔한 비밀번호·아이디가 들어간 비밀번호는 안 돼요.`;

export function roleLabel(role: Role | null | undefined): string {
  if (role === 'ADMIN') return '관리자';
  if (role === 'RESPONSIBLE') return '책임자';
  return '회원';
}

export interface UserResponse {
  id: string;   // 외부 노출용 publicId(UUID)
  loginId: string;
  name: string;
  cohort: string | null;
  role: Role;
  createdDate: string;
}

export interface LoginRequest {
  loginId: string;
  password: string;
  rememberMe: boolean;
}

/** 성공하면 서버가 세션 쿠키를 심는다. 응답은 로그인한 회원 정보. */
export function login(data: LoginRequest) {
  return fetchApi<UserResponse>('/auth/login', { method: 'POST', body: JSON.stringify(data) });
}

export function logout() {
  return fetchApi<void>('/auth/logout', { method: 'POST' });
}

export type InvitePurpose = 'SIGNUP' | 'PASSWORD_RESET';

export interface InviteInfo {
  purpose: InvitePurpose;
  loginId: string | null; // 재설정 링크일 때 대상 아이디
  name: string | null;
  expiresAt: string | null; // null = 무제한
}

export function inspectInvite(code: string) {
  return fetchApi<InviteInfo>(`/auth/invites/${encodeURIComponent(code)}`);
}

export interface SignupRequest {
  code: string;
  loginId: string;
  password: string;
  name: string;
}

export function signup(data: SignupRequest) {
  return fetchApi<UserResponse>('/auth/signup', { method: 'POST', body: JSON.stringify(data) });
}

export function resetPassword(code: string, password: string) {
  return fetchApi<void>('/auth/password-reset', { method: 'POST', body: JSON.stringify({ code, password }) });
}

/**
 * 링크의 코드는 URL 해시(#)에 담는다 — 해시는 서버로 전송되지 않아 접속 로그·Referer 에 남지 않는다.
 * 읽기(readCodeFromHash, 순수)와 지우기(clearCodeFromUrl, effect 에서)를 나눈다 —
 * StrictMode 는 useState 초기화 함수를 두 번 부르므로 읽으면서 지우면 두 번째 호출이 빈 값을 얻는다.
 */
export function readCodeFromHash(): string {
  return window.location.hash.replace(/^#/, '').trim();
}

/** 주소창에서 코드를 지운다(화면 공유·스크린샷·방문 기록으로 새지 않게). */
export function clearCodeFromUrl(): void {
  if (window.location.hash) {
    window.history.replaceState(window.history.state, '', window.location.pathname + window.location.search);
  }
}
