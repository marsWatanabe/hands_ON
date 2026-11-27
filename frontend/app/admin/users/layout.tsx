import type { Metadata } from 'next';

export const metadata: Metadata = {
  title: 'アカウント管理',
  description: '管理者がアカウントを検索し、状態を確認・無効化します。',
};

export default function AdminUsersLayout({ children }: { children: React.ReactNode }) {
  return children;
}
