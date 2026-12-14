import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { RouterProvider } from 'react-router';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from './contexts/AuthContext';
import { DialogProvider } from './contexts/DialogContext';
import { router } from './routes';
import { applyTheme, loadTheme } from './utils/theme';
import './index.css';

// 첫 그림 전에 테마를 붙인다 — render 뒤로 미루면 다크 사용자가 흰 화면을 한 번 보고 깜빡인다.
applyTheme(loadTheme());

// 예전 JWT 방식이 남긴 토큰 정리 — 지금은 HttpOnly 세션 쿠키만 쓴다.
localStorage.removeItem('accessToken');
sessionStorage.removeItem('accessToken');

const queryClient = new QueryClient();

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <DialogProvider>
          <RouterProvider router={router} />
        </DialogProvider>
      </AuthProvider>
    </QueryClientProvider>
  </StrictMode>,
);
