import { useState, useEffect, type ReactNode } from 'react';
import { AuthContext } from './auth';
import type { UserResponse } from '../api/auth';
import { logout as logoutApi } from '../api/auth';
import { getMe } from '../api/user';
import { setAccessToken, clearAccessToken } from '../api/client';


export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  const fetchUser = async () => {
    try {
      const me = await getMe();
      setUser(me);
    } catch {
      setUser(null);
    }
  };

  useEffect(() => {
    // getMe 가 401이면 client 의 인터셉터가 refresh 쿠키로 자동 복구를 시도한다.
    // → 저장된 access 토큰이 없어도 자동로그인 쿠키만 있으면 세션이 살아난다.
    // setState 는 비동기 콜백 안에서만 부른다(effect 본문에서 동기 호출하면 연쇄 렌더 — react-hooks/set-state-in-effect).
    getMe()
      .then(setUser, () => setUser(null))
      .finally(() => setIsLoading(false));
  }, []);

  const login = async (accessToken: string, rememberMe: boolean) => {
    setAccessToken(accessToken, rememberMe);
    await fetchUser();
  };

  const logout = async () => {
    try {
      await logoutApi();
    } catch {
      // 쿠키 만료 호출 실패해도 클라이언트 상태는 정리한다.
    }
    clearAccessToken();
    setUser(null);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        isLoading,
        isAuthenticated: !!user,
        login,
        logout,
        refreshUser: fetchUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
