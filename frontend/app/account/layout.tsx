import type { Metadata } from 'next';

export const metadata: Metadata = {
  title: 'アカウント設定',
  description: '氏名、メールアドレス、パスワード、退会を管理します。',
};

export default function AccountLayout({ children }: { children: React.ReactNode }) {
  return children;
}
