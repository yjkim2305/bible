import { createBrowserRouter, Navigate } from 'react-router';
import Layout from '../components/Layout';
import ProtectedRoute from '../components/ProtectedRoute';
import LoginPage from '../pages/LoginPage';
import BiblePage from '../pages/BiblePage';
import BibleReadingChartPage from '../pages/BibleReadingChartPage';
import BibleHighlightsPage from '../pages/BibleHighlightsPage';

export const router = createBrowserRouter([
  { path: '/login', element: <LoginPage /> },
  {
    element: (
      <ProtectedRoute>
        <Layout />
      </ProtectedRoute>
    ),
    children: [
      { path: '/', element: <Navigate to="/bible" replace /> },
      // 성경 읽기 — 권/장은 URL 에 두어 공유·새로고침에도 같은 곳이 열린다.
      // 검색은 ?q= 로 붙는다(/bible?q=사랑).
      { path: '/bible', element: <BiblePage /> },
      // /bible/reading·/bible/highlights 는 한 조각이라 /bible/:book/:chapter(두 조각)와 겹치지 않는다.
      { path: '/bible/reading', element: <BibleReadingChartPage /> },
      { path: '/bible/highlights', element: <BibleHighlightsPage /> },
      { path: '/bible/:book/:chapter', element: <BiblePage /> },
      { path: '*', element: <Navigate to="/bible" replace /> },
    ],
  },
]);
