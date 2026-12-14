const BASE_URL = '/api';

export interface ApiErrorResponse {
  code: string;
  message: string;
  details?: Record<string, string>;
  timestamp?: string;
}

export class ApiError extends Error {
  readonly code: string;
  readonly status: number;
  readonly details?: Record<string, string>;

  constructor(status: number, response: ApiErrorResponse) {
    super(response.message);
    this.name = 'ApiError';
    this.code = response.code;
    this.status = status;
    this.details = response.details;
  }

  get userMessage(): string {
    if (this.details) {
      return Object.values(this.details).join(', ');
    }
    return this.message;
  }
}

/*
 * 인증은 서버 세션 쿠키(HttpOnly)다. JS 는 세션 토큰을 보지도 저장하지도 않는다 —
 * localStorage 에 토큰이 없으니 XSS 가 있어도 세션을 들고 나갈 수 없다.
 *
 * 쿠키 인증이라 CSRF 방어가 필요하다. 서버가 내려주는 XSRF-TOKEN 쿠키(JS 로 읽을 수 있음)를
 * 변경 요청마다 X-XSRF-TOKEN 헤더로 돌려보낸다. 다른 사이트는 이 쿠키를 읽을 수 없어 헤더를 못 만든다.
 */
const CSRF_COOKIE = 'XSRF-TOKEN';
const CSRF_HEADER = 'X-XSRF-TOKEN';
const SAFE_METHODS = new Set(['GET', 'HEAD', 'OPTIONS']);

function readCookie(name: string): string | null {
  const hit = document.cookie.split('; ').find(c => c.startsWith(`${name}=`));
  return hit ? decodeURIComponent(hit.slice(name.length + 1)) : null;
}

let csrfPromise: Promise<void> | null = null;

/** XSRF-TOKEN 쿠키가 없으면 한 번 받아온다(동시 요청은 하나의 호출을 공유). */
function ensureCsrfCookie(force = false): Promise<void> {
  if (!force && readCookie(CSRF_COOKIE)) return Promise.resolve();
  if (!csrfPromise) {
    csrfPromise = fetch(`${BASE_URL}/auth/csrf`, { credentials: 'same-origin' })
      .then(() => undefined)
      .finally(() => { csrfPromise = null; });
  }
  return csrfPromise;
}

/** 로그인·가입·재설정 화면에서는 401 이 "세션 만료"가 아니라 그 요청의 실패다. */
const PUBLIC_PATHS = ['/login', '/signup', '/reset-password'];

export async function fetchApi<T>(path: string, init?: RequestInit, _csrfRetried = false): Promise<T> {
  const method = (init?.method ?? 'GET').toUpperCase();
  const unsafe = !SAFE_METHODS.has(method);
  if (unsafe) await ensureCsrfCookie();

  const csrf = unsafe ? readCookie(CSRF_COOKIE) : null;
  const res = await fetch(`${BASE_URL}${path}`, {
    ...init,
    credentials: 'same-origin',
    headers: {
      'Content-Type': 'application/json',
      ...(csrf ? { [CSRF_HEADER]: csrf } : {}),
      ...init?.headers,
    },
  });

  // CSRF 토큰이 낡았을 수 있다(서버 재시작 등) → 새로 받아 한 번만 재시도.
  if (res.status === 403 && unsafe && !_csrfRetried) {
    await ensureCsrfCookie(true);
    return fetchApi<T>(path, init, true);
  }

  // /auth/* 의 401 은 그 요청의 실패(비밀번호 오류 등), /users/me 의 401 은 "아직 로그인 전" —
  // 둘 다 화면이 알아서 처리한다. 그 밖의 401 은 세션 만료 → 로그인 화면으로.
  const isAuthProbe = path.startsWith('/auth/') || path === '/users/me';
  if (res.status === 401 && !isAuthProbe) {
    if (!PUBLIC_PATHS.includes(window.location.pathname)) {
      window.location.href = '/login';
    }
    throw new ApiError(401, { code: 'UNAUTHORIZED', message: '로그인이 필요합니다.' });
  }

  if (!res.ok) {
    let errorResponse: ApiErrorResponse;
    try {
      errorResponse = await res.json();
    } catch {
      errorResponse = {
        code: 'UNKNOWN_ERROR',
        message: `서버 오류가 발생했습니다. (${res.status})`,
      };
    }
    throw new ApiError(res.status, errorResponse);
  }

  const text = await res.text();
  if (!text) return undefined as T;
  return JSON.parse(text) as T;
}

export function getErrorMessage(error: unknown): string {
  if (error instanceof ApiError) {
    return error.userMessage;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return '알 수 없는 오류가 발생했습니다.';
}
