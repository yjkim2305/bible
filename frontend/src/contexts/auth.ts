import { createContext, useContext } from 'react';
import type { UserResponse } from '../api/auth';

// 컨텍스트·훅은 Provider(.tsx)와 다른 파일에 둔다 — 한 파일에 컴포넌트와 함수를 같이 export 하면
// Vite fast refresh 가 그 파일을 통째로 다시 불러 상태가 날아간다(react-refresh/only-export-components).
export interface AuthState {
  user: UserResponse | null;
  isLoading: boolean;
  isAuthenticated: boolean;
  login: (accessToken: string, rememberMe: boolean) => Promise<void>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
}

export const AuthContext = createContext<AuthState | null>(null);
export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
