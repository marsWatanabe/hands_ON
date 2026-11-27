'use client';

import { usePagedList } from './usePagedList';
import { DEFAULT_USER_SEARCH, fetchAdminUsers } from '../lib/users-api';
import type { User, UserSearchParams } from '../types/api';

/** 管理者用アカウント一覧の検索、ソート、ページング状態。 */
export function useAdminUsers() {
  const result = usePagedList<User, UserSearchParams>(fetchAdminUsers, DEFAULT_USER_SEARCH);
  return { ...result, users: result.items };
}
