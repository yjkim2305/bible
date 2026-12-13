import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router';
import { login as loginApi, getRoster } from '../api/auth';
import { getErrorMessage } from '../api/client';
import { useAuth } from '../contexts/auth';

function BrandMark() {
  return (
    <div style={{
      width: 46, height: 46, borderRadius: 14,
      background: 'linear-gradient(135deg, #F08A4B, #F4B860)',
      display: 'grid', placeItems: 'center',
      boxShadow: '0 6px 20px rgba(216, 122, 58, 0.28)',
      fontSize: 24, flexShrink: 0,
    }}>
      ⛪
    </div>
  );
}

function Illustration() {
  return (
    <svg viewBox="0 0 400 400" style={{ width: '85%', maxWidth: 420 }} fill="none">
      <defs>
        <linearGradient id="g1" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor="#FFF7EC"/><stop offset="1" stopColor="#FBE7C6"/></linearGradient>
        <linearGradient id="g2" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stopColor="#F4B860"/><stop offset="1" stopColor="#F08A4B"/></linearGradient>
      </defs>
      <ellipse cx="200" cy="360" rx="150" ry="12" fill="#EAD9BE" opacity="0.5"/>
      <rect x="120" y="170" width="160" height="170" rx="8" fill="url(#g1)" stroke="#EAD9BE" strokeWidth="2"/>
      <path d="M110 170 L200 90 L290 170 Z" fill="url(#g2)"/>
      <rect x="192" y="60" width="16" height="46" rx="3" fill="#D87A3A"/>
      <rect x="178" y="74" width="44" height="16" rx="3" fill="#D87A3A"/>
      <rect x="170" y="250" width="60" height="90" rx="6" fill="#E8875F"/>
      <circle cx="218" cy="298" r="3" fill="#FACB6A"/>
      <rect x="140" y="200" width="36" height="36" rx="4" fill="#DCEFE2" stroke="#86C5A3" strokeWidth="2"/>
      <rect x="224" y="200" width="36" height="36" rx="4" fill="#DCEFE2" stroke="#86C5A3" strokeWidth="2"/>
      <circle cx="70" cy="80" r="22" fill="#F4C84B" opacity="0.9"/>
      <circle cx="70" cy="80" r="32" fill="#F4C84B" opacity="0.22"/>
    </svg>
  );
}

type Mode = 'member' | 'admin';

export default function LoginPage() {
  const [mode, setMode] = useState<Mode>('member');
  const [name, setName] = useState('');
  const [cohort, setCohort] = useState('');
  const [password, setPassword] = useState('');
  const [rememberMe, setRememberMe] = useState(true);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();

  const isAdmin = mode === 'admin';

  // 로그인 드롭다운용 로스터(공개). 소속 선택 → 해당 소속 회원 이름 목록.
  const { data: roster } = useQuery({ queryKey: ['roster'], queryFn: getRoster, staleTime: 5 * 60 * 1000 });
  const names = roster?.find(g => g.cohort === cohort)?.names ?? [];

  const switchMode = (next: Mode) => {
    setMode(next);
    setError('');
    if (next === 'member') setPassword(''); // 일반 회원은 비밀번호 미전송
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      // 회원은 이름+소속, 관리자는 이름+비밀번호 전송
      const res = await loginApi({
        name,
        cohort: isAdmin ? undefined : cohort,
        password: isAdmin ? password : undefined,
        rememberMe,
      });
      await login(res.accessToken, rememberMe);
      navigate('/');
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-visual">
        <div className="auth-visual-top">
          <BrandMark />
          <div>
            <div style={{ fontSize: 20, fontWeight: 700, letterSpacing: -0.4, color: 'var(--ink-900)' }}>
              은혜<span style={{ color: 'var(--brand-500)' }}>포인트</span>
            </div>
            <div className="brand-tag">출석·나눔 포인트</div>
          </div>
        </div>
        <div className="auth-visual-art">
          <Illustration />
        </div>
        <div className="auth-visual-foot">
          출석하고 나눔하며 은혜를 포인트로
        </div>
      </div>

      <div className="auth-panel">
        <div className="auth-form-wrap">
          <div className="auth-tabs" role="tablist" aria-label="로그인 유형">
            <button type="button" role="tab" aria-selected={!isAdmin}
              className={`auth-tab ${!isAdmin ? 'active' : ''}`}
              onClick={() => switchMode('member')}>
              일반 회원
            </button>
            <button type="button" role="tab" aria-selected={isAdmin}
              className={`auth-tab ${isAdmin ? 'active' : ''}`}
              onClick={() => switchMode('admin')}>
              관리자
            </button>
          </div>

          <div className="auth-form-title">
            {isAdmin ? '관리자 로그인' : '은혜포인트에 오신 걸 환영해요'}
          </div>
          <div className="auth-form-sub">
            {isAdmin
              ? '이름과 비밀번호를 입력하세요.'
              : '소속·이름을 목록에서 고르거나 직접 입력해 시작하세요.'}
          </div>

          {error && <div className="auth-error">{error}</div>}

          <form onSubmit={handleSubmit} className="auth-form-stack">
            {isAdmin ? (
              <div className="form-group">
                <label htmlFor="name">이름</label>
                <input id="name" type="text" value={name} onChange={e => setName(e.target.value)}
                  placeholder="관리자 이름" autoComplete="name" required />
              </div>
            ) : (
              <>
                <div className="form-group">
                  <label htmlFor="cohort">소속</label>
                  {/* 콤보박스: 목록에서 선택하거나 직접 입력 가능 */}
                  <input id="cohort" list="cohort-list" type="text" value={cohort}
                    onChange={e => setCohort(e.target.value)}
                    placeholder="소속 선택 또는 입력 (예: 43남)" autoComplete="off" required />
                  <datalist id="cohort-list">
                    {(roster ?? []).map(g => <option key={g.cohort} value={g.cohort} />)}
                  </datalist>
                </div>
                <div className="form-group">
                  <label htmlFor="name">이름</label>
                  <input id="name" list="name-list" type="text" value={name}
                    onChange={e => setName(e.target.value)}
                    placeholder="이름 선택 또는 입력" autoComplete="off" required />
                  <datalist id="name-list">
                    {names.map(n => <option key={n} value={n} />)}
                  </datalist>
                </div>
              </>
            )}
            {isAdmin && (
              <div className="form-group">
                <label htmlFor="password">비밀번호</label>
                <input id="password" type="password" value={password} onChange={e => setPassword(e.target.value)}
                  placeholder="관리자 비밀번호" autoComplete="current-password" required />
              </div>
            )}
            <label className="auth-remember">
              <input type="checkbox" checked={rememberMe} onChange={e => setRememberMe(e.target.checked)} />
              <span>자동로그인 <span className="muted">(이 기기에서 30일간 로그인 유지)</span></span>
            </label>
            <button type="submit" className="btn btn-primary btn-block btn-lg" disabled={loading}>
              {loading ? '입장 중...' : isAdmin ? '관리자 로그인' : '시작하기'}
            </button>
          </form>

          <div className="auth-footer-link">
            {isAdmin
              ? '일반 회원이면 위에서 ‘일반 회원’ 탭을 선택하세요'
              : '등록된 회원만 로그인할 수 있어요 · 이름과 소속을 확인하세요'}
          </div>
        </div>
      </div>
    </div>
  );
}
