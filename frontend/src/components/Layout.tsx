import { useState } from 'react';
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router';
import { useAuth } from '../contexts/auth';
import { roleLabel } from '../api/auth';
import { applyTheme, isDarkNow, loadTheme, saveTheme, type ThemeChoice } from '../utils/theme';
import { loadSidebarCollapsed, saveSidebarCollapsed } from '../utils/sidebar';

// 메뉴는 고정이다 — 서버에서 메뉴를 내려받지 않는다.
const items = [
  { id: 'bible', path: '/bible', label: '성경', icon: '📖' },
  { id: 'reading', path: '/bible/reading', label: '읽기표', icon: '📊' },
  { id: 'highlights', path: '/bible/highlights', label: '형광펜', icon: '🖍️' },
];

/**
 * '성경' 탭은 /bible/창/1 같은 본문 경로에서도 켜져야 하지만 읽기표·형광펜에서는 꺼져야 한다.
 * NavLink 의 end 로는 둘을 동시에 못 맞춰서 직접 판정한다.
 */
function isItemActive(path: string, pathname: string): boolean {
  if (path !== '/bible') return pathname === path;
  return pathname.startsWith('/bible') && !items.some(i => i.path !== '/bible' && i.path === pathname);
}

export default function Layout() {
  const { pathname } = useLocation();
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [theme, setTheme] = useState<ThemeChoice>(loadTheme);
  const [collapsed, setCollapsed] = useState<boolean>(loadSidebarCollapsed);

  /**
   * 지금 보이는 화면의 반대로 넘긴다. 'system' 에서 눌러도 기대대로 뒤집히도록
   * 기기 설정이 아니라 "지금 어두운가"를 기준으로 판단한다.
   */
  const toggleTheme = () => {
    const next: ThemeChoice = isDarkNow(theme) ? 'light' : 'dark';
    setTheme(next);
    saveTheme(next);
    applyTheme(next);
  };

  /** 접힘은 데스크톱 전용 표시 설정이라 서버에 저장하지 않고 기기에 남긴다. */
  const toggleSidebar = () => {
    const next = !collapsed;
    setCollapsed(next);
    saveSidebarCollapsed(next);
  };


  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <div className={`layout ${collapsed ? 'sidebar-collapsed' : ''}`}>
      <header className="mobile-header">
        <div className="mobile-brand">
          <span className="brand-icon-sm">📖</span>
          은혜<span className="accent">성경</span>
        </div>
        <div className="mobile-header-actions">
          <button className="theme-btn" onClick={toggleTheme}
            aria-label={isDarkNow(theme) ? '밝은 화면으로' : '어두운 화면으로'}>
            {isDarkNow(theme) ? '☀️' : '🌙'}
          </button>
          {/* 글씨로 노출 — 아이콘만 두면 폰에서 못 찾는다 */}
          <button className="logout-btn" onClick={handleLogout}>로그아웃</button>
        </div>
      </header>

      <aside className="sidebar">
        <div className="sidebar-brand">
          <div className="brand-icon">📖</div>
          <div className="brand-names">
            <div className="brand-text">은혜<span className="accent">성경</span></div>
            <div className="brand-tag">읽기·검색·통독</div>
          </div>
          {/* 접기 — 접으면 아이콘만 남는 레일이 된다(메뉴는 그대로 눌린다) */}
          <button
            className="sidebar-toggle"
            onClick={toggleSidebar}
            aria-expanded={!collapsed}
            aria-label={collapsed ? '메뉴 펼치기' : '메뉴 접기'}
            title={collapsed ? '메뉴 펼치기' : '메뉴 접기'}
          >
            <span aria-hidden="true">{collapsed ? '»' : '«'}</span>
          </button>
        </div>

        <nav className="sidebar-nav">
          <div className="nav-section-label">메뉴</div>
          {items.map(m => (
            <NavLink
              key={m.id}
              to={m.path}
              className={() => `nav-item ${isItemActive(m.path, pathname) ? 'active' : ''}`}
              title={collapsed ? m.label : undefined}
            >
              <span className="nav-icon">{m.icon ?? '•'}</span>
              <span className="nav-label">{m.label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="user-badge" title={collapsed ? `${user?.name ?? ''} · ${roleLabel(user?.role)}` : undefined}>
            <div className="user-avatar">{user?.name?.charAt(0).toUpperCase()}</div>
            <div className="user-info">
              <span className="user-name">{user?.name}</span>
              <span className="user-role">{roleLabel(user?.role)}</span>
            </div>
          </div>
          {/* 데스크톱에는 모바일 헤더가 없다 → 여기에도 테마 전환을 둔다 */}
          <button
            className="theme-full"
            onClick={toggleTheme}
            title={isDarkNow(theme) ? '밝은 화면' : '어두운 화면'}
          >
            <span aria-hidden="true">{isDarkNow(theme) ? '☀️' : '🌙'}</span>
            <span className="btn-label">{isDarkNow(theme) ? ' 밝은 화면' : ' 어두운 화면'}</span>
          </button>
          <button className="logout-full" onClick={handleLogout} title="로그아웃">
            <span aria-hidden="true">⎋</span>
            <span className="btn-label"> 로그아웃</span>
          </button>
        </div>
      </aside>

      <main className="main-content">
        <Outlet />
      </main>

      {/* 모바일 하단 탭바 — 메뉴 바로 접근(드로어 열고닫기 없음). 항목 많으면 가로 스크롤. */}
      <nav className="bottom-nav" aria-label="주요 메뉴">
        {items.map(m => (
          <NavLink
            key={m.id}
            to={m.path}
            className={() => `bottom-nav-item ${isItemActive(m.path, pathname) ? 'active' : ''}`}
          >
            <span className="bottom-nav-icon">{m.icon ?? '•'}</span>
            <span className="bottom-nav-label">{m.label}</span>
          </NavLink>
        ))}
      </nav>
    </div>
  );
}
