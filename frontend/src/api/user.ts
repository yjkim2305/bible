import { ApiError, fromPostgrestError } from './client';
import { supabase } from '../lib/supabase';
import type { UserResponse } from './auth';

interface ProfileRow {
  id: string;
  login_id: string;
  name: string;
  cohort: string | null;
  role: UserResponse['role'];
  created_at: string;
}

/** 로그인한 회원 정보. 세션이 없으면 401(화면이 "로그인 전"으로 처리). */
export async function getMe(): Promise<UserResponse> {
  const { data: { session } } = await supabase.auth.getSession();
  if (!session) throw new ApiError(401, { code: 'UNAUTHORIZED', message: '로그인이 필요합니다.' });
  const { data, error } = await supabase.from('profiles')
    .select('id,login_id,name,cohort,role,created_at')
    .eq('id', session.user.id)
    .single<ProfileRow>();
  if (error) throw fromPostgrestError(error);
  return {
    id: data.id, loginId: data.login_id, name: data.name, cohort: data.cohort,
    role: data.role, createdDate: data.created_at,
  };
}

/** 성공하면 이 기기만 로그인 유지, 다른 기기는 로그아웃된다(DB 함수가 다른 세션을 지운다). */
export async function changePassword(currentPassword: string, newPassword: string): Promise<void> {
  const { error } = await supabase.rpc('change_password', {
    current_password: currentPassword, new_password: newPassword,
  });
  if (error) throw fromPostgrestError(error);
}
