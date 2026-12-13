# 은혜성경 (bible)

성경 읽기·검색·통독 앱. 로그인·회원·개인화(읽기표·통독계획·형광펜)까지 이 안에서 끝난다.

```
backend/    Gradle 멀티모듈 (Java 25 / Spring Boot 4)
  bible-common/   JWT · 보안 설정 · 공통 예외                 (io.life.bible.common)
  bible-api/      로그인·회원 + 성경 본문·검색 + 개인화        (io.life.bible, :8089)
frontend/   Vite + React 19 — /login · /bible · /bible/:book/:chapter · /bible/reading · /bible/highlights
db/init/    bible-postgres 최초 생성 때 실행(bible 스키마)
scripts/    migrate-legacy-db.sh — 예전 DB 에서 회원·개인화 데이터 1회 이관
```

## 로그인

- `POST /api/auth/login` — 회원 `{ name, cohort, rememberMe }` / 관리자 `{ name, password, rememberMe }`
- **자동 회원가입 없음.** 로스터 회원만 로그인. 로스터 정본은 `bible-api/src/main/resources/members.csv`(`name,cohort,role`, **실명이라 git 에 올리지 않는다** — 형식은 `members.example.csv`) — 기동 시 (이름,소속) 기준 upsert(`MemberBootstrap`). 회원 추가·책임자 교체 = CSV 수정 + 재기동. CSV 에서 빠져도 지우지 않는다(개인화 데이터가 주인을 잃는다).
- 관리자: `ADMIN_NAME`·`ADMIN_PASSWORD`(`AdminBootstrap`). 비밀번호를 비우면 기존 값을 건드리지 않는다.
- `GET /api/auth/roster`(로그인 드롭다운) · `POST /api/auth/refresh`(HttpOnly 쿠키, 슬라이딩 30일) · `POST /api/auth/logout` · `GET /api/users/me`
- 로그인은 IP 당 분당 10회 제한(`LoginRateLimitFilter`).

## 데이터

- **본문은 DB 에 없다** — `bible-api/src/main/resources/bible/*.json`(66권)을 기동 시 메모리로 올린다. 재생성: `backend/scripts/ingest_bible.py`.
- DB 는 PostgreSQL, 모든 테이블이 `bible` 스키마: `users` · `bible_reading_mark` · `bible_reading_plan` · `bible_highlight` · `audit_logs`.
- **`users.id` = 개인화 테이블의 `user_id`.** 회원 id 를 바꾸면 진도가 남의 것이 된다.
- 개인화 데이터는 실사용 중 — 테이블·컬럼을 지우거나 이름 바꾸면 실데이터가 날아간다.

## 실행

```bash
# 개발 — 백엔드 :8089 (DB_URL·DB_USERNAME·DB_PASSWORD·JWT_SECRET 환경변수), 프론트 :3001 (/api → :8089)
cd backend && ./gradlew :bible-api:bootRun --console=plain
cd frontend && npm install && npm run dev

# Docker — bible-postgres · bible-api · bible-web(:WEB_PORT, 기본 3001)
cp .env.example .env   # 값 채우기
docker compose up -d --build
```

Cloudflare 터널 `grace.dpdns.org` → `localhost:3001` 이 bible-web 으로 들어온다.
