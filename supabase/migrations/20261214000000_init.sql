-- 은혜성경 — Supabase 스키마
--
-- 서버(Spring) 없이 GitHub Pages 정적 화면 + Supabase 로 돈다.
--  * 로그인: Supabase Auth. 아이디(loginId)는 '<loginId>@users.invalid' 이메일로 바꿔 쓴다
--    (.invalid 는 RFC 2606 예약 도메인 — 메일이 실제로 나갈 일이 없다).
--  * 가입: 관리자 초대 코드가 있어야만 된다. auth.users INSERT 직전 트리거가 코드를 검사·소모한다.
--  * 개인 데이터(읽기표·형광펜·통독 계획): RLS 로 자기 행만.
--  * 초대·재설정·관리 기능: security definer 함수(RPC)로만. 테이블은 직접 못 건드린다.
--
-- 에러는 message = 화면에 보여줄 한국어, hint = 에러 코드(INVITE_INVALID 등)로 던진다.

create schema if not exists private;
revoke all on schema private from public, anon, authenticated;

-- ───────────────────────── 테이블 ─────────────────────────

create table public.profiles (
  id          uuid primary key references auth.users (id) on delete cascade,
  login_id    text not null unique check (login_id ~ '^[a-z][a-z0-9._-]{3,19}$'),
  name        text not null check (char_length(name) between 1 and 30),
  cohort      text,
  role        text not null default 'MEMBER' check (role in ('ADMIN', 'RESPONSIBLE', 'MEMBER')),
  created_at  timestamptz not null default now()
);

create table public.invites (
  id              bigint generated always as identity primary key,
  token_hash      text not null unique,
  purpose         text not null check (purpose in ('SIGNUP', 'PASSWORD_RESET')),
  -- 이 초대로 가입한 사람의 등급. 평소엔 MEMBER, 첫 관리자 만들 때만 ADMIN.
  grant_role      text not null default 'MEMBER' check (grant_role in ('ADMIN', 'MEMBER')),
  target_user_id  uuid references auth.users (id) on delete cascade,
  memo            text check (char_length(memo) <= 100),
  max_uses        int not null check (max_uses between 1 and 200),
  used_count      int not null default 0,
  expires_at      timestamptz,            -- null = 무제한
  revoked         boolean not null default false,
  created_by      uuid references auth.users (id) on delete set null,
  created_at      timestamptz not null default now()
);

create table public.reading_marks (
  user_id  uuid not null default auth.uid() references auth.users (id) on delete cascade,
  book_id  smallint not null check (book_id between 1 and 66),
  chapter  smallint not null check (chapter between 1 and 150),
  read_at  timestamptz not null default now(),
  primary key (user_id, book_id, chapter)
);

create table public.highlights (
  user_id     uuid not null default auth.uid() references auth.users (id) on delete cascade,
  book_id     smallint not null check (book_id between 1 and 66),
  chapter     smallint not null check (chapter between 1 and 150),
  verse       smallint not null check (verse between 1 and 176),
  color       text not null check (color in ('YELLOW', 'GREEN', 'BLUE', 'PINK', 'PURPLE')),
  updated_at  timestamptz not null default now(),
  primary key (user_id, book_id, chapter, verse)
);

create table public.reading_plans (
  user_id     uuid primary key default auth.uid() references auth.users (id) on delete cascade,
  start_date  date not null,
  days        int not null check (days between 1 and 3650),
  scope       text not null check (scope in ('ALL', 'OLD', 'NEW')),
  updated_at  timestamptz not null default now()
);

-- ───────────────────────── 내부 함수 ─────────────────────────

create function private.hash_code(code text) returns text
language sql immutable set search_path = '' as $$
  select encode(extensions.digest(coalesce(code, ''), 'sha256'), 'hex')
$$;

-- 256비트 난수 → base64url(패딩 없음). 원문은 발급 응답에서 한 번만 나가고 DB 에는 해시만.
create function private.new_code() returns text
language sql volatile set search_path = '' as $$
  select rtrim(translate(encode(extensions.gen_random_bytes(32), 'base64'), '+/', '-_'), '=')
$$;

create function private.is_admin() returns boolean
language sql stable security definer set search_path = '' as $$
  select exists (select 1 from public.profiles where id = auth.uid() and role = 'ADMIN')
$$;

create function private.require_admin() returns void
language plpgsql stable security definer set search_path = '' as $$
begin
  if not private.is_admin() then
    raise exception '관리자만 할 수 있어요.' using hint = 'FORBIDDEN', errcode = '42501';
  end if;
end $$;

create function private.invite_status(i public.invites) returns text
language sql stable set search_path = '' as $$
  select case
    when i.revoked then 'REVOKED'
    when i.used_count >= i.max_uses then 'USED_UP'
    when i.expires_at is not null and i.expires_at <= now() then 'EXPIRED'
    else 'ACTIVE'
  end
$$;

create function private.raise_invite_invalid() returns void
language plpgsql set search_path = '' as $$
begin
  raise exception '링크가 만료됐거나 이미 사용됐어요. 관리자에게 새 링크를 요청하세요.'
    using hint = 'INVITE_INVALID';
end $$;

-- 사용 가능한 초대를 잠그고 돌려준다. 없거나 못 쓰면 INVITE_INVALID.
create function private.lock_usable_invite(code text, want_purpose text) returns public.invites
language plpgsql security definer set search_path = '' as $$
declare
  inv public.invites;
begin
  select * into inv from public.invites where token_hash = private.hash_code(code) for update;
  if not found or inv.purpose <> want_purpose or private.invite_status(inv) <> 'ACTIVE' then
    perform private.raise_invite_invalid();
  end if;
  return inv;
end $$;

create function private.check_login_id(login_id text) returns void
language plpgsql immutable set search_path = '' as $$
begin
  if login_id is null or login_id !~ '^[a-z][a-z0-9._-]{3,19}$' then
    raise exception '아이디는 영문 소문자로 시작하고, 영문 소문자·숫자·. _ - 로 4~20자여야 해요.'
      using hint = 'INVALID_INPUT';
  end if;
end $$;

-- NIST SP 800-63B: 길이 + 흔한 비밀번호 차단. 조합 규칙은 강제하지 않는다.
-- (가입 때는 비밀번호가 이미 해시돼 트리거로 들어오므로 화면이 같은 규칙을 먼저 본다.
--  Auth 설정의 최소 길이 10자가 서버 쪽 최소 방어선.)
create function private.check_password(pw text, login_id text) returns void
language plpgsql immutable set search_path = '' as $$
declare
  lower_pw text := lower(coalesce(pw, ''));
begin
  if pw is null or char_length(pw) < 10 then
    raise exception '비밀번호는 10자 이상이어야 해요.' using hint = 'WEAK_PASSWORD';
  end if;
  if char_length(pw) > 64 or octet_length(pw) > 72 then
    raise exception '비밀번호가 너무 길어요(최대 64자, 한글은 24자).' using hint = 'WEAK_PASSWORD';
  end if;
  if login_id is not null and login_id <> '' and position(login_id in lower_pw) > 0 then
    raise exception '비밀번호에 아이디를 넣을 수 없어요.' using hint = 'WEAK_PASSWORD';
  end if;
  if lower_pw = any (array[
      '1234567890', '0123456789', '12345678910', '1q2w3e4r5t', '1q2w3e4r5t6y', 'qwertyuiop',
      'qwerty1234', 'asdfghjkl;', 'password12', 'password123', 'password1!', 'iloveyou12',
      'abcd123456', 'abc1234567', 'a123456789', 'qwer123456', 'zxcvbnm123', '1qaz2wsx3edc',
      '11111111111', '0000000000', '1111111111', 'aaaaaaaaaa', 'passw0rd12', 'admin12345',
      'admin1234!', 'jesus12345', 'jesuschrist', 'hallelujah', 'gracegrace', 'bible12345'])
     or (select count(distinct c) from regexp_split_to_table(pw, '') as c) < 4 then
    raise exception '너무 흔하거나 단순한 비밀번호예요. 다른 비밀번호를 써 주세요.' using hint = 'WEAK_PASSWORD';
  end if;
end $$;

create function private.set_password(target uuid, pw text) returns void
language plpgsql security definer set search_path = '' as $$
begin
  update auth.users
     set encrypted_password = extensions.crypt(pw, extensions.gen_salt('bf', 10)),
         updated_at = now()
   where id = target;
end $$;

-- ───────────────────────── 가입 트리거 ─────────────────────────
-- Supabase Auth 가 auth.users 에 넣기 직전에 실행된다. 여기서 예외가 나면 가입 자체가 취소된다.
-- 화면은 check_signup() 으로 먼저 검사해 친절한 메시지를 보이고, 이 트리거가 최종 관문이다.

create function private.before_auth_user_insert() returns trigger
language plpgsql security definer set search_path = '' as $$
declare
  meta  jsonb := coalesce(new.raw_user_meta_data, '{}'::jsonb);
  lid   text := lower(trim(coalesce(meta ->> 'login_id', '')));
  nm    text := trim(coalesce(meta ->> 'name', ''));
  inv   public.invites;
begin
  inv := private.lock_usable_invite(meta ->> 'invite_code', 'SIGNUP');
  perform private.check_login_id(lid);
  if new.email is distinct from lid || '@users.invalid' then
    raise exception '잘못된 가입 요청이에요.' using hint = 'INVALID_INPUT';
  end if;
  if exists (select 1 from public.profiles where login_id = lid) then
    raise exception '이미 쓰고 있는 아이디예요.' using hint = 'DUPLICATE_LOGIN_ID';
  end if;
  if nm = '' or char_length(nm) > 30 then
    raise exception '이름을 입력해주세요.' using hint = 'INVALID_INPUT';
  end if;

  update public.invites set used_count = used_count + 1 where id = inv.id;
  -- 초대 코드 원문은 저장하지 않는다.
  new.raw_user_meta_data := jsonb_build_object('login_id', lid, 'name', nm, 'grant_role', inv.grant_role);
  return new;
end $$;

create function private.after_auth_user_insert() returns trigger
language plpgsql security definer set search_path = '' as $$
begin
  insert into public.profiles (id, login_id, name, role)
  values (new.id,
          new.raw_user_meta_data ->> 'login_id',
          new.raw_user_meta_data ->> 'name',
          coalesce(new.raw_user_meta_data ->> 'grant_role', 'MEMBER'));
  return new;
end $$;

-- Auth 는 가입 직후 요청 메타데이터를 다시 합쳐 UPDATE 한다 → 초대 코드 원문이 되살아난다. 여기서도 지운다.
create function private.strip_invite_code() returns trigger
language plpgsql set search_path = '' as $$
begin
  if new.raw_user_meta_data ? 'invite_code' then
    new.raw_user_meta_data := new.raw_user_meta_data - 'invite_code';
  end if;
  return new;
end $$;

create trigger strip_invite_code before update on auth.users
  for each row execute function private.strip_invite_code();
create trigger before_auth_user_insert before insert on auth.users
  for each row execute function private.before_auth_user_insert();
create trigger after_auth_user_insert after insert on auth.users
  for each row execute function private.after_auth_user_insert();

-- ───────────────────────── RLS ─────────────────────────

alter table public.profiles      enable row level security;
alter table public.invites       enable row level security;   -- 정책 없음 = 직접 접근 불가
alter table public.reading_marks enable row level security;
alter table public.highlights    enable row level security;
alter table public.reading_plans enable row level security;

create policy profiles_select on public.profiles for select to authenticated
  using (id = (select auth.uid()) or private.is_admin());

create policy reading_marks_own on public.reading_marks for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
create policy highlights_own on public.highlights for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));
create policy reading_plans_own on public.reading_plans for all to authenticated
  using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));

revoke all on public.profiles, public.invites from anon, authenticated;
grant select on public.profiles to authenticated;
revoke all on public.reading_marks, public.highlights, public.reading_plans from anon;
grant select, insert, update, delete on public.reading_marks, public.highlights, public.reading_plans to authenticated;

-- ───────────────────────── 공개 RPC ─────────────────────────

-- 링크를 연 사람에게 보여줄 정보(로그인 전). 재설정 링크면 대상 아이디·이름(확인용).
create function public.inspect_invite(code text) returns jsonb
language plpgsql stable security definer set search_path = '' as $$
declare
  inv public.invites;
  p   public.profiles;
begin
  select * into inv from public.invites where token_hash = private.hash_code(code);
  if not found or private.invite_status(inv) <> 'ACTIVE' then
    perform private.raise_invite_invalid();
  end if;
  if inv.target_user_id is not null then
    select * into p from public.profiles where id = inv.target_user_id;
  end if;
  return jsonb_build_object('purpose', inv.purpose, 'loginId', p.login_id, 'name', p.name,
                            'expiresAt', inv.expires_at);
end $$;

-- 가입 전 검사 — 트리거와 같은 규칙을 먼저 돌려 화면에 정확한 이유를 보여준다.
create function public.check_signup(code text, login_id text, name text) returns void
language plpgsql stable security definer set search_path = '' as $$
declare
  inv public.invites;
  lid text := lower(trim(coalesce(login_id, '')));
begin
  select * into inv from public.invites where token_hash = private.hash_code(code);
  if not found or inv.purpose <> 'SIGNUP' or private.invite_status(inv) <> 'ACTIVE' then
    perform private.raise_invite_invalid();
  end if;
  perform private.check_login_id(lid);
  if exists (select 1 from public.profiles p where p.login_id = lid) then
    raise exception '이미 쓰고 있는 아이디예요.' using hint = 'DUPLICATE_LOGIN_ID';
  end if;
  if trim(coalesce(name, '')) = '' or char_length(trim(name)) > 30 then
    raise exception '이름을 입력해주세요.' using hint = 'INVALID_INPUT';
  end if;
end $$;

-- 관리자가 보낸 재설정 링크로 새 비밀번호 정하기. 성공하면 그 회원의 모든 기기가 로그아웃된다.
create function public.reset_password_with_code(code text, new_password text) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare
  inv public.invites;
  p   public.profiles;
begin
  inv := private.lock_usable_invite(code, 'PASSWORD_RESET');
  select * into p from public.profiles where id = inv.target_user_id;
  if not found then
    perform private.raise_invite_invalid();
  end if;
  perform private.check_password(new_password, p.login_id);
  perform private.set_password(p.id, new_password);
  update public.invites set used_count = used_count + 1 where id = inv.id;
  delete from auth.sessions where user_id = p.id;
  return jsonb_build_object('loginId', p.login_id);
end $$;

-- 내 비밀번호 바꾸기. 지금 기기는 유지하고 다른 기기는 로그아웃.
create function public.change_password(current_password text, new_password text) returns void
language plpgsql security definer set search_path = '' as $$
declare
  uid  uuid := auth.uid();
  hash text;
  lid  text;
begin
  if uid is null then
    raise exception '로그인이 필요해요.' using hint = 'UNAUTHORIZED', errcode = '42501';
  end if;
  select u.encrypted_password into hash from auth.users u where u.id = uid;
  if hash is null or extensions.crypt(coalesce(current_password, ''), hash) <> hash then
    raise exception '현재 비밀번호가 올바르지 않아요.' using hint = 'INVALID_CREDENTIALS';
  end if;
  select login_id into lid from public.profiles where id = uid;
  perform private.check_password(new_password, lid);
  perform private.set_password(uid, new_password);
  delete from auth.sessions
   where user_id = uid
     and id is distinct from nullif(auth.jwt() ->> 'session_id', '')::uuid;
end $$;

-- ───────────────────────── 관리자 RPC ─────────────────────────

create function public.admin_list_users() returns jsonb
language plpgsql stable security definer set search_path = '' as $$
begin
  perform private.require_admin();
  return coalesce((
    select jsonb_agg(jsonb_build_object(
             'id', p.id, 'loginId', p.login_id, 'name', p.name, 'cohort', p.cohort,
             'role', p.role, 'createdDate', p.created_at,
             'locked', coalesce(u.banned_until > now(), false))
           order by p.created_at)
      from public.profiles p join auth.users u on u.id = p.id), '[]'::jsonb);
end $$;

create function public.admin_list_invites() returns jsonb
language plpgsql stable security definer set search_path = '' as $$
begin
  perform private.require_admin();
  return coalesce((
    select jsonb_agg(jsonb_build_object(
             'id', i.id, 'purpose', i.purpose, 'memo', i.memo, 'targetName', p.name,
             'maxUses', i.max_uses, 'usedCount', i.used_count, 'expiresAt', i.expires_at,
             'createdAt', i.created_at, 'status', private.invite_status(i))
           order by i.id desc)
      from public.invites i left join public.profiles p on p.id = i.target_user_id), '[]'::jsonb);
end $$;

create function public.admin_create_invite(memo text, max_uses int, valid_days int) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare
  code text := private.new_code();
  inv  public.invites;
begin
  perform private.require_admin();
  if coalesce(max_uses, 1) not between 1 and 200 then
    raise exception '사용 인원은 1~200명이에요.' using hint = 'INVALID_INPUT';
  end if;
  if valid_days is not null and valid_days not between 1 and 30 then
    raise exception '유효 기간은 1~30일이에요.' using hint = 'INVALID_INPUT';
  end if;
  insert into public.invites (token_hash, purpose, memo, max_uses, expires_at, created_by)
  values (private.hash_code(code), 'SIGNUP', nullif(trim(memo), ''), coalesce(max_uses, 1),
          case when valid_days is null then null else now() + make_interval(days => valid_days) end,
          auth.uid())
  returning * into inv;
  return jsonb_build_object('id', inv.id, 'purpose', inv.purpose, 'code', code, 'expiresAt', inv.expires_at);
end $$;

create function public.admin_revoke_invite(invite_id bigint) returns void
language plpgsql security definer set search_path = '' as $$
begin
  perform private.require_admin();
  update public.invites set revoked = true where id = invite_id;
  if not found then
    raise exception '없는 링크입니다.' using hint = 'INVALID_INPUT';
  end if;
end $$;

-- 비밀번호를 잊은 회원용 1회용 24시간 링크. 같은 회원의 이전 재설정 링크는 무효화.
create function public.admin_create_reset_link(user_id uuid) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare
  code text := private.new_code();
  inv  public.invites;
begin
  perform private.require_admin();
  if not exists (select 1 from public.profiles where id = user_id) then
    raise exception '회원을 찾을 수 없어요.' using hint = 'USER_NOT_FOUND';
  end if;
  update public.invites set revoked = true
   where purpose = 'PASSWORD_RESET' and target_user_id = user_id and not revoked;
  insert into public.invites (token_hash, purpose, target_user_id, max_uses, expires_at, created_by)
  values (private.hash_code(code), 'PASSWORD_RESET', user_id, 1, now() + interval '24 hours', auth.uid())
  returning * into inv;
  return jsonb_build_object('id', inv.id, 'purpose', inv.purpose, 'code', code, 'expiresAt', inv.expires_at);
end $$;

-- 회원 ↔ 책임자만. 관리자 지정·해제는 화면에서 하지 않는다 — 관리자 세션 하나가 털렸을 때
-- 다른 계정을 관리자로 올려 거점을 늘리는 길을 막는다.
create function public.admin_change_role(user_id uuid, new_role text) returns jsonb
language plpgsql security definer set search_path = '' as $$
declare
  p public.profiles;
begin
  perform private.require_admin();
  if new_role not in ('RESPONSIBLE', 'MEMBER') then
    raise exception '관리자 등급은 여기서 지정할 수 없어요.' using hint = 'INVALID_INPUT';
  end if;
  select * into p from public.profiles where id = user_id for update;
  if not found then
    raise exception '회원을 찾을 수 없어요.' using hint = 'USER_NOT_FOUND';
  end if;
  if p.role = 'ADMIN' then
    raise exception '관리자 등급은 여기서 바꿀 수 없어요.' using hint = 'INVALID_INPUT';
  end if;
  update public.profiles set role = new_role where id = user_id returning * into p;
  return jsonb_build_object('id', p.id, 'loginId', p.login_id, 'name', p.name, 'cohort', p.cohort,
                            'role', p.role, 'createdDate', p.created_at, 'locked', false);
end $$;

-- 이 회원의 모든 기기 로그아웃(분실·도용 의심). 남은 액세스 토큰은 만료(최대 1시간)까지 유효하다.
create function public.admin_logout_all(user_id uuid) returns void
language plpgsql security definer set search_path = '' as $$
begin
  perform private.require_admin();
  delete from auth.sessions s where s.user_id = admin_logout_all.user_id;
end $$;

-- ───────────────────────── 첫 관리자 ─────────────────────────
-- SQL Editor 에서 한 번:  select private.bootstrap_admin_invite();
-- 나온 코드로 /signup#<코드> 를 열어 가입하면 그 계정이 관리자가 된다. 관리자가 이미 있으면 거부.
create function private.bootstrap_admin_invite() returns text
language plpgsql security definer set search_path = '' as $$
declare
  code text := private.new_code();
begin
  if exists (select 1 from public.profiles where role = 'ADMIN') then
    raise exception '관리자가 이미 있어요.';
  end if;
  update public.invites set revoked = true where grant_role = 'ADMIN' and not revoked;
  insert into public.invites (token_hash, purpose, grant_role, memo, max_uses, expires_at)
  values (private.hash_code(code), 'SIGNUP', 'ADMIN', '첫 관리자', 1, now() + interval '1 hour');
  return code;
end $$;

-- ───────────────────────── 실행 권한 ─────────────────────────
-- Supabase 는 public 함수를 기본으로 anon·authenticated 에게 열어둔다 → 전부 닫고 필요한 것만 연다.

revoke execute on all functions in schema public from public, anon, authenticated;
revoke execute on all functions in schema private from public, anon, authenticated;

grant usage on schema private to authenticated;   -- RLS 정책이 private.is_admin() 을 부른다
grant execute on function private.is_admin() to authenticated;

grant execute on function public.inspect_invite(text) to anon, authenticated;
grant execute on function public.check_signup(text, text, text) to anon, authenticated;
grant execute on function public.reset_password_with_code(text, text) to anon, authenticated;
grant execute on function public.change_password(text, text) to authenticated;
grant execute on function public.admin_list_users() to authenticated;
grant execute on function public.admin_list_invites() to authenticated;
grant execute on function public.admin_create_invite(text, int, int) to authenticated;
grant execute on function public.admin_revoke_invite(bigint) to authenticated;
grant execute on function public.admin_create_reset_link(uuid) to authenticated;
grant execute on function public.admin_change_role(uuid, text) to authenticated;
grant execute on function public.admin_logout_all(uuid) to authenticated;

-- 앞으로 만드는 함수도 기본은 닫힌 상태로.
alter default privileges in schema public revoke execute on functions from public, anon, authenticated;
