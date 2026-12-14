# 은혜성경 (bible)

성경 읽기·검색·통독 앱. **서버 없이** GitHub Pages(정적 화면) + Supabase(DB·로그인)로 돈다.

```
frontend/              Vite + React 19 — GitHub Pages 로 배포
  public/bible/        성경 본문(66권 JSON + books.json). 검색·절 참조도 브라우저에서 처리
  src/lib/bible/       본문 읽기·검색·절 참조 파서
  src/lib/personal.ts  읽기표·형광펜·통독 계획(Supabase 테이블)
  src/lib/supabase.ts  Supabase 클라이언트
supabase/
  migrations/          테이블·RLS·가입 트리거·관리 함수(SQL 한 파일)
  config.jsonc         로컬 Supabase(`npx supabase start`) 설정
.github/workflows/pages.yml   main 에 push → 빌드 → GitHub Pages
backend/, docker-compose.yml  예전 Spring 서버 버전(Supabase 전환 확인 뒤 정리 예정)
```

## 처음 설정(한 번)

1. **Supabase 프로젝트 만들기** — supabase.com → New project(무료).
2. **스키마 넣기** — 프로젝트 → SQL Editor 에 `supabase/migrations/20261214000000_init.sql` 전체를 붙여 실행.
   (CLI 를 쓰면 `npx supabase link --project-ref <ref>` → `npx supabase db push`)
3. **Auth 설정** — Authentication → Sign In / Providers → Email:
   - **Confirm email 끄기** (필수. 아이디를 `<아이디>@users.invalid` 로 바꿔 쓰므로 메일 인증이 불가능)
   - Allow new user signups 는 켜 둔다(초대 코드 없는 가입은 DB 트리거가 막는다)
   - Minimum password length: **10**
4. **GitHub 저장소 변수** — Settings → Secrets and variables → Actions → **Variables**:
   - `SUPABASE_URL` = 프로젝트 → Settings → API 의 Project URL
   - `SUPABASE_ANON_KEY` = 같은 곳의 anon public 키 (브라우저에 실리는 공개 키 — 권한은 RLS 가 지킨다. **service_role 키는 절대 넣지 말 것**)
   - `PAGES_BASE` (선택) = 자체 도메인을 붙이면 `/`. 비우면 `/<저장소이름>/`
5. **GitHub Pages 켜기** — Settings → Pages → Source: **GitHub Actions**. 이후 main 에 push 하면 자동 배포.
6. **첫 관리자** — SQL Editor 에서 `select private.bootstrap_admin_invite();` → 나온 코드로
   `https://<사이트>/signup#<코드>` 를 열어 가입(1시간 유효). 관리자가 이미 있으면 거부된다.
   이후 회원은 관리 화면에서 만든 초대 링크로 가입한다.

## 로그인·권한

- **Supabase Auth.** 아이디 → `<아이디>@users.invalid`(RFC 2606 예약 도메인 — 메일이 나갈 일이 없음).
  로그인 유지: localStorage(브라우저를 닫아도 유지) / 안 함: sessionStorage(닫으면 끝).
- **가입은 초대 코드로만.** `auth.users` INSERT 직전 트리거(`private.before_auth_user_insert`)가 코드를 검사·소모하고,
  이메일과 아이디가 맞는지 본다. 화면은 `check_signup()` 으로 먼저 검사해 이유를 보여준다. 초대 코드 원문은 저장하지 않는다(해시만).
- **비밀번호 찾기 = 관리자 재설정 링크**(1회용, 24시간) → `reset_password_with_code()`. 바꾸면 그 회원의 모든 기기 로그아웃.
- **비밀번호 규칙**(NIST): 10~64자, 72바이트 이하, 아이디 포함·흔한 비밀번호 금지. 재설정·변경은 DB 함수가 직접 검사,
  가입은 비밀번호가 해시돼 들어오므로 화면이 검사하고 Auth 최소 길이(10)가 서버 쪽 최소선.
- **개인 데이터**(`reading_marks`·`highlights`·`reading_plans`): RLS `user_id = auth.uid()`. 관리자도 남의 기록은 못 본다.
- **관리 기능**: `admin_*` 함수(security definer, 함수 안에서 관리자 확인). `invites` 테이블은 직접 접근 불가.
  관리자 등급은 화면에서 주거나 뺏을 수 없다(회원↔책임자만).
- 에러: DB 함수는 `message` = 화면 문구, `hint` = 코드(`INVITE_INVALID` 등) → `api/client.ts` 가 `ApiError` 로 바꾼다.
- 예전 서버 버전과 다른 점: 세션 토큰이 HttpOnly 쿠키가 아니라 브라우저 저장소에 있다(Supabase 방식). 계정 잠금(5회 실패) 대신
  Supabase Auth 의 요청 속도 제한. "전체 로그아웃"은 갱신 토큰을 끊는 것이라 이미 받은 액세스 토큰은 최대 1시간 유효.

## 데이터

- 본문은 DB 에 없다 — `frontend/public/bible/*.json`. 재생성: `node frontend/scripts/copy-bible.mjs <원본폴더> frontend/public/bible`
  (원본: `backend/bible-api/src/main/resources/bible`, 만드는 스크립트 `backend/scripts/ingest_bible.py`).
- 읽기표 진도·통독 계획 배정은 저장하지 않고 화면에서 계산한다(장 단위 행만 저장).

## 개발

```bash
npx supabase start          # 로컬 Supabase(Docker). 마이그레이션 자동 적용
npx supabase status -o env  # API_URL·ANON_KEY → frontend/.env.local 에 VITE_SUPABASE_URL·VITE_SUPABASE_ANON_KEY 로
docker exec supabase_db_bible psql -U postgres -c "select private.bootstrap_admin_invite();"   # 로컬 첫 관리자 코드
cd frontend && npm install && npm run dev   # http://localhost:5173
```

스키마를 바꿀 때는 `supabase/migrations/` 에 새 파일을 추가한다(이미 배포한 파일은 고치지 않는다).
