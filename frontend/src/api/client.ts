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

const ACCESS_TOKEN_KEY = 'accessToken';

/**
 * access 토큰 저장. persistent=true(자동로그인) → localStorage(브라우저 재시작에도 유지),
 * false(세션 한정) → sessionStorage(탭 닫으면 사라짐). 둘 다 정리 후 한 곳에만 저장.
 */
export function setAccessToken(token: string, persistent: boolean): void {
  clearAccessToken();
  (persistent ? localStorage : sessionStorage).setItem(ACCESS_TOKEN_KEY, token);
}

export function getAccessToken(): string | null {
  return localStorage.getItem(ACCESS_TOKEN_KEY) ?? sessionStorage.getItem(ACCESS_TOKEN_KEY);
}

export function clearAccessToken(): void {
  localStorage.removeItem(ACCESS_TOKEN_KEY);
  sessionStorage.removeItem(ACCESS_TOKEN_KEY);
}

function getAuthHeaders(): Record<string, string> {
  const token = getAccessToken();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

// 동시에 여러 요청이 401이 나도 refresh 호출은 한 번만. 진행 중 Promise 를 공유한다.
let refreshPromise: Promise<string | null> | null = null;

/**
 * HttpOnly refresh 쿠키로 새 access 토큰을 받아온다(자동로그인 핵심).
 * 성공 시 쿠키가 유효 = 자동로그인 사용자 → access 토큰을 localStorage 에 영구 저장.
 * 실패(쿠키 없음/만료)면 null.
 */
function refreshAccessToken(): Promise<string | null> {
  if (!refreshPromise) {
    refreshPromise = (async () => {
      try {
        const res = await fetch(`${BASE_URL}/auth/refresh`, {
          method: 'POST',
          credentials: 'include',
        });
        if (!res.ok) return null;
        const data = (await res.json()) as { accessToken: string };
        setAccessToken(data.accessToken, true);
        return data.accessToken;
      } catch {
        return null;
      } finally {
        refreshPromise = null;
      }
    })();
  }
  return refreshPromise;
}

export async function fetchApi<T>(path: string, init?: RequestInit, _retried = false): Promise<T> {
  const hadToken = !!getAccessToken();
  const res = await fetch(`${BASE_URL}${path}`, {
    ...init,
    credentials: 'include', // refresh 쿠키 송수신
    headers: {
      'Content-Type': 'application/json',
      ...getAuthHeaders(),
      ...init?.headers,
    },
  });

  // /auth/* (login·refresh·logout) 의 401 은 "세션 만료"가 아니라 요청 자체의 실패(비번 오류 등).
  // → refresh 인터셉터를 건너뛰고 아래 일반 에러 파싱으로 떨어뜨려 서버의 실제 메시지를 그대로 노출한다.
  const isAuthEndpoint = path.startsWith('/auth/');

  if (res.status === 401 && !isAuthEndpoint) {
    if (!_retried) {
      // access 토큰 만료 추정 → refresh 1회 시도 후 원요청 재시도(사용자 모르게).
      const newToken = await refreshAccessToken();
      if (newToken) {
        return fetchApi<T>(path, init, true);
      }
    }
    clearAccessToken();
    // 로그인 상태였다가 refresh 실패한 경우에만 로그인 화면으로. 최초 진입(미로그인)은 라우트 가드가 처리.
    if (hadToken && window.location.pathname !== '/login') {
      window.location.href = '/login';
    }
    throw new ApiError(401, { code: 'UNAUTHORIZED', message: '인증이 만료되었습니다. 다시 로그인해주세요.' });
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
