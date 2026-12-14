# 은혜성경 (bible)

성경 읽기·검색·통독 앱. 로그인·회원·개인화(읽기표·통독계획·형광펜)까지 이 안에서 끝난다.

```
backend/    Gradle 멀티모듈 (Java 25 / Spring Boot 4)
  bible-common/   공통 예외                                    (io.life.bible.common)
  bible-api/      로그인·세션·회원 + 성경 본문·검색 + 개인화   (io.life.bible, :8089)
frontend/   Vite + React 19 — /login · /signup · /reset-password · /bible · /bible/reading · /bible/highlights · /account · /admin
db/init/    bible-postgres 최초 생성 때 실행(bible 스키마)
```

## 로그인

**아이디 + 비밀번호 + 서버 세션.** 회원·관리자 모두 같은 로그인 화면, 등급은 계정이 정한다.

- **가입은 초대 링크로만.** 관리자가 `/admin` 에서 링크를 만든다(인원·유효기간 지정) → 받은 사람이 `/signup#코드` 에서 아이디·비밀번호·이름·소속을 정한다. 자유 가입 없음.
- **비밀번호 찾기 = 관리자 재설정 링크.** `/admin` 회원 목록 → 재설정 링크(1회용, 24시간) → `/reset-password#코드`. 바꾸면 잠금이 풀리고 그 회원의 모든 기기가 로그아웃된다.
- 링크 코드는 URL 해시(#)에 담는다(서버 로그·Referer 에 안 남음). DB 에는 SHA-256 해시만 — 원문은 발급 직후 한 번만 보인다.
- 아이디: 영문 소문자 시작, 소문자·숫자·`._-` 4~20자. 비밀번호: 10~64자, 흔한 비밀번호·아이디 포함 금지(`CredentialPolicy`). BCrypt cost 12.
- 연속 5회 실패 → 15분 잠금(423). 없는 아이디·틀린 비밀번호는 같은 오류·같은 응답 시간. 인증 엔드포인트는 IP·엔드포인트당 분당 10회(`AuthRateLimitFilter`).
- **세션**: 256비트 무작위 토큰을 `bible_sid` 쿠키(HttpOnly, SameSite=Lax, https 면 Secure)로, DB `auth_session` 에는 해시만. 요청마다 DB 에서 세션·회원을 읽으므로 등급 변경·강제 로그아웃이 즉시 반영된다.
  - 일반: 유휴 2시간 / 최대 12시간, 브라우저를 닫으면 끝. 로그인 유지: 유휴 30일 / 최대 90일. (`AUTH_SESSION_*`, `AUTH_REMEMBER_*`)
  - 내 비밀번호 변경(`/account`) → 이 기기만 유지, 다른 기기는 로그아웃.
- **CSRF**: 쿠키 인증이라 켜 둔다(`csrf.spa()`). 프론트는 `XSRF-TOKEN` 쿠키 값을 변경 요청마다 `X-XSRF-TOKEN` 헤더로 보낸다(`api/client.ts`).
- 관리자: `ADMIN_LOGIN_ID`·`ADMIN_NAME`·`ADMIN_PASSWORD`(`AdminBootstrap`). 비밀번호가 있으면 기동 때마다 그 값으로 맞추고 잠금을 푼다 — 첫 기동 뒤에는 비워두는 걸 권장. 관리자 등급은 화면에서 주거나 뺏을 수 없다(회원↔책임자만).
- API: `GET /api/auth/csrf` · `POST /api/auth/login` · `POST /api/auth/logout` · `GET /api/auth/invites/{code}` · `POST /api/auth/signup` · `POST /api/auth/password-reset` · `GET /api/users/me` · `PUT /api/users/me/password` · `/api/admin/**`(ADMIN)
- 알려진 한계: IP 속도 제한 키는 `CF-Connecting-IP`/`X-Forwarded-For` 라 Cloudflare 를 거치지 않고 :3001 로 직접 붙으면 위조할 수 있다. 계정 단위 잠금은 영향 없음.

## 데이터

- **본문은 DB 에 없다** — `bible-api/src/main/resources/bible/*.json`(66권)을 기동 시 메모리로 올린다. 재생성: `backend/scripts/ingest_bible.py`.
- DB 는 PostgreSQL, 모든 테이블이 `bible` 스키마: `users` · `auth_session` · `invite` · `bible_reading_mark` · `bible_reading_plan` · `bible_highlight` · `audit_logs`.
- **`users.id` = 개인화 테이블의 `user_id`.** 회원 id 를 바꾸면 진도가 남의 것이 된다.
- 개인화 데이터는 실사용 중 — 테이블·컬럼을 지우거나 이름 바꾸면 실데이터가 날아간다.

## 실행

```bash
# 개발 — 백엔드 :8089 (DB_URL·DB_USERNAME·DB_PASSWORD·ADMIN_PASSWORD 환경변수), 프론트 :3001 (/api → :8089)
cd backend && ./gradlew :bible-api:bootRun --console=plain
cd frontend && npm install && npm run dev

# Docker — bible-postgres · bible-api · bible-web(:WEB_PORT, 기본 3001)
cp .env.example .env   # 값 채우기
docker compose up -d --build
```

Cloudflare 터널 `grace.dpdns.org` → `localhost:3001` 이 bible-web 으로 들어온다.
