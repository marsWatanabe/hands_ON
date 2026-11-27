import { apiFetch } from './api-client';
import type {
  AuthResponse,
  PageResponse,
  PasswordChangeRequest,
  User,
  UserProfileUpdateRequest,
  UserSearchParams,
} from '../types/api';

/** 管理者一覧の既定検索条件。 */
export const DEFAULT_USER_SEARCH: UserSearchParams = {
  query: '',
  role: '',
  active: '',
  page: 1,
  size: 20,
  sort: 'id',
  order: 'desc',
};

/** 管理者一覧APIのクエリ文字列を組み立てる。 */
export function buildUserQuery(params: UserSearchParams): string {
  const query = new URLSearchParams({
    page: String(params.page),
    size: String(params.size),
    sort: params.sort,
    order: params.order,
  });
  if (params.query.trim()) query.set('query', params.query.trim());
  if (params.role) query.set('role', params.role);
  if (params.active) query.set('active', params.active);
  return `?${query.toString()}`;
}

/** 本人のアカウント情報を取得する。 */
export function fetchCurrentUser(): Promise<User> {
  return apiFetch<User>('/users/me');
}

/** 本人の氏名・メールアドレスを更新する。 */
export function updateCurrentUser(request: UserProfileUpdateRequest): Promise<AuthResponse> {
  return apiFetch<AuthResponse>('/users/me', { method: 'PUT', body: request });
}

/** 本人のパスワードを変更する。 */
export function changeCurrentPassword(request: PasswordChangeRequest): Promise<AuthResponse> {
  return apiFetch<AuthResponse>('/users/me/password', { method: 'PUT', body: request });
}

/** 本人のアカウントを論理削除する。 */
export function deleteCurrentUser(password: string): Promise<{ result: string }> {
  return apiFetch('/users/me', { method: 'DELETE', body: { password } });
}

/** ADMIN専用のアカウント一覧を取得する。 */
export function fetchAdminUsers(params: UserSearchParams): Promise<PageResponse<User>> {
  return apiFetch<PageResponse<User>>(`/admin/users${buildUserQuery(params)}`);
}

/** ADMINが対象アカウントを論理削除する。 */
export function deleteUserByAdmin(id: number): Promise<{ result: string }> {
  return apiFetch(`/admin/users/${id}`, { method: 'DELETE' });
}
