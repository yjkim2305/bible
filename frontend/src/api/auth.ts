import { ApiError, fromAuthError, fromPostgrestError } from './client';
import { supabase, loginIdToEmail, setRememberMe } from '../lib/supabase';
import { getMe } from './user';

export type Role = 'ADMIN' | 'RESPONSIBLE' | 'MEMBER';

// DB(private.check_login_id / check_password)와 같은 규칙.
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
  id: string;   // Supabase Auth 사용자 id(UUID)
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

/**
 * Supabase Auth 로 로그인. 아이디는 '<id>@users.invalid' 이메일로 바꿔 보낸다.
 * "로그인 유지"면 localStorage, 아니면 sessionStorage(브라우저를 닫으면 끝)에 세션을 둔다.
 */
export async function login(data: LoginRequest): Promise<UserResponse> {
  setRememberMe(data.rememberMe);
  const { error } = await supabase.auth.signInWithPassword({
    email: loginIdToEmail(data.loginId),
    password: data.password,
  });
  if (error) throw fromAuthError(error);
  return getMe();
}

export async function logout(): Promise<void> {
  // 이 기기 세션만 끝낸다. 실패해도 저장된 토큰은 지운다.
  const { error } = await supabase.auth.signOut({ scope: 'local' });
  if (error) throw fromAuthError(error);
}

export type InvitePurpose = 'SIGNUP' | 'PASSWORD_RESET';

export interface InviteInfo {
  purpose: InvitePurpose;
  loginId: string | null; // 재설정 링크일 때 대상 아이디
  name: string | null;
  expiresAt: string | null; // null = 무제한
}

export async function inspectInvite(code: string): Promise<InviteInfo> {
  const { data, error } = await supabase.rpc('inspect_invite', { code });
  if (error) throw fromPostgrestError(error);
  return data as InviteInfo;
}

export interface SignupRequest {
  code: string;
  loginId: string;
  password: string;
  name: string;
}

/**
 * 1) DB 함수로 먼저 검사(초대 코드·아이디·이름) — 실패 이유를 정확히 보여주기 위해.
 * 2) Supabase Auth 가입. 최종 관문은 DB 트리거(초대 코드 검사·소모)다.
 * 가입하면 Auth 가 바로 로그인시키지만, 화면 흐름(가입 → 로그인 화면)을 지키려고 이 기기 세션은 닫는다.
 */
export async function signup(data: SignupRequest): Promise<{ loginId: string }> {
  const loginId = data.loginId.trim().toLowerCase();
  const name = data.name.trim();
  const pre = await supabase.rpc('check_signup', { code: data.code, login_id: loginId, name });
  if (pre.error) throw fromPostgrestError(pre.error);
  checkPasswordLocally(data.password, loginId);

  const { error } = await supabase.auth.signUp({
    email: loginIdToEmail(loginId),
    password: data.password,
    options: { data: { login_id: loginId, name, invite_code: data.code } },
  });
  if (error) throw fromAuthError(error);
  await supabase.auth.signOut({ scope: 'local' });
  return { loginId };
}

export async function resetPassword(code: string, password: string): Promise<void> {
  const { error } = await supabase.rpc('reset_password_with_code', { code, new_password: password });
  if (error) throw fromPostgrestError(error);
}

const COMMON_PASSWORDS = new Set([
  '1234567890', '0123456789', '12345678910', '1q2w3e4r5t', '1q2w3e4r5t6y', 'qwertyuiop',
  'qwerty1234', 'asdfghjkl;', 'password12', 'password123', 'password1!', 'iloveyou12',
  'abcd123456', 'abc1234567', 'a123456789', 'qwer123456', 'zxcvbnm123', '1qaz2wsx3edc',
  '11111111111', '0000000000', '1111111111', 'aaaaaaaaaa', 'passw0rd12', 'admin12345',
  'admin1234!', 'jesus12345', 'jesuschrist', 'hallelujah', 'gracegrace', 'bible12345',
]);

/**
 * 가입 때 비밀번호 규칙(DB 의 private.check_password 와 같음).
 * 가입은 비밀번호가 해시된 뒤 DB 에 닿아 DB 가 직접 못 보므로 여기서 본다.
 * (재설정·변경은 DB 함수가 직접 검사한다. 서버 쪽 최소선은 Auth 설정의 최소 10자.)
 */
export function checkPasswordLocally(password: string, loginId: string): void {
  const weak = (message: string) => new ApiError(400, { code: 'WEAK_PASSWORD', message });
  if (password.length < PASSWORD_MIN) throw weak(`비밀번호는 ${PASSWORD_MIN}자 이상이어야 해요.`);
  if (password.length > 64 || new TextEncoder().encode(password).length > 72) {
    throw weak('비밀번호가 너무 길어요(최대 64자, 한글은 24자).');
  }
  const lower = password.toLowerCase();
  if (loginId && lower.includes(loginId)) throw weak('비밀번호에 아이디를 넣을 수 없어요.');
  if (COMMON_PASSWORDS.has(lower) || new Set(password).size < 4) {
    throw weak('너무 흔하거나 단순한 비밀번호예요. 다른 비밀번호를 써 주세요.');
  }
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
