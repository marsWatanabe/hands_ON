'use client';

import React, { FormEvent, useEffect, useState } from 'react';
import {
  Alert,
  AlertIcon,
  Badge,
  Box,
  Button,
  Divider,
  FormControl,
  FormLabel,
  Heading,
  Input,
  SimpleGrid,
  Text,
  VStack,
  useToast,
} from '@chakra-ui/react';
import { ProtectedRoute } from '../components/ProtectedRoute';
import { ConfirmDialog } from '../components/ConfirmDialog';
import { SidebarLayout } from '../components/layout/SidebarLayout';
import { useAuth } from '../contexts/AuthContext';
import { ApiError } from '../lib/api-client';
import { changeCurrentPassword, deleteCurrentUser, updateCurrentUser } from '../lib/users-api';

const TOAST_DURATION = 4000;
const PASSWORD_MIN_LENGTH = 8;
const PASSWORD_MAX_LENGTH = 72;

/** 本人用アカウント設定画面。パスワードそのものは取得・表示しない。 */
export default function AccountPage() {
  const { user, replaceSession, logout } = useAuth();
  const toast = useToast();
  const [firstname, setFirstname] = useState('');
  const [lastname, setLastname] = useState('');
  const [email, setEmail] = useState('');
  const [profilePassword, setProfilePassword] = useState('');
  const [profileBusy, setProfileBusy] = useState(false);
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [passwordBusy, setPasswordBusy] = useState(false);
  const [deletePassword, setDeletePassword] = useState('');
  const [deleteOpen, setDeleteOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!user) return;
    setFirstname(user.firstname);
    setLastname(user.lastname);
    setEmail(user.email);
  }, [user]);

  const messageOf = (unknownError: unknown) =>
    unknownError instanceof ApiError ? unknownError.message : '処理に失敗しました。';

  const saveProfile = async (event: FormEvent) => {
    event.preventDefault();
    setProfileBusy(true);
    setError(null);
    try {
      const response = await updateCurrentUser({ firstname, lastname, email, currentPassword: profilePassword });
      replaceSession(response);
      setProfilePassword('');
      toast({ status: 'success', title: 'アカウント情報を更新しました', duration: TOAST_DURATION });
    } catch (unknownError) {
      setError(messageOf(unknownError));
    } finally {
      setProfileBusy(false);
    }
  };

  const savePassword = async (event: FormEvent) => {
    event.preventDefault();
    if (newPassword !== confirmPassword) {
      setError('新しいパスワードと確認用パスワードが一致しません。');
      return;
    }
    if (newPassword.length < PASSWORD_MIN_LENGTH || newPassword.length > PASSWORD_MAX_LENGTH) {
      setError(`新しいパスワードは${PASSWORD_MIN_LENGTH}〜${PASSWORD_MAX_LENGTH}文字で入力してください。`);
      return;
    }
    setPasswordBusy(true);
    setError(null);
    try {
      const response = await changeCurrentPassword({ currentPassword, newPassword });
      replaceSession(response);
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      toast({ status: 'success', title: 'パスワードを変更しました', duration: TOAST_DURATION });
    } catch (unknownError) {
      setError(messageOf(unknownError));
    } finally {
      setPasswordBusy(false);
    }
  };

  const confirmDelete = async () => {
    try {
      await deleteCurrentUser(deletePassword);
      setDeleteOpen(false);
      logout();
    } catch (unknownError) {
      setError(messageOf(unknownError));
      setDeleteOpen(false);
    }
  };

  return (
    <ProtectedRoute>
      <SidebarLayout title="アカウント設定">
        <VStack align="stretch" spacing={8} maxW="900px">
          <Box>
            <Heading as="h1" size="lg">アカウント設定</Heading>
            <Text mt={2} color="gray.600" _dark={{ color: 'gray.300' }}>
              パスワードは表示できません。変更時だけ現在のパスワードを照合します。
            </Text>
            {user && <Badge mt={3} colorScheme={user.role === 'ADMIN' ? 'purple' : 'cyan'}>{user.role}</Badge>}
          </Box>

          {error && (
            <Alert status="error" borderRadius="md"><AlertIcon />{error}</Alert>
          )}

          <Box as="form" onSubmit={saveProfile}>
            <Heading as="h2" size="md" mb={4}>基本情報</Heading>
            <SimpleGrid columns={{ base: 1, md: 2 }} spacing={4}>
              <FormControl isRequired>
                <FormLabel>姓</FormLabel>
                <Input value={lastname} maxLength={100} onChange={(event) => setLastname(event.target.value)} />
              </FormControl>
              <FormControl isRequired>
                <FormLabel>名</FormLabel>
                <Input value={firstname} maxLength={100} onChange={(event) => setFirstname(event.target.value)} />
              </FormControl>
            </SimpleGrid>
            <FormControl isRequired mt={4}>
              <FormLabel>メールアドレス</FormLabel>
              <Input type="email" value={email} maxLength={255} onChange={(event) => setEmail(event.target.value)} />
            </FormControl>
            <FormControl isRequired mt={4}>
              <FormLabel>現在のパスワード</FormLabel>
              <Input type="password" autoComplete="current-password" minLength={PASSWORD_MIN_LENGTH}
                maxLength={PASSWORD_MAX_LENGTH} value={profilePassword}
                onChange={(event) => setProfilePassword(event.target.value)} />
            </FormControl>
            <Button type="submit" mt={5} colorScheme="cyan" color="white" isLoading={profileBusy}>
              基本情報を更新
            </Button>
          </Box>

          <Divider />

          <Box as="form" onSubmit={savePassword}>
            <Heading as="h2" size="md" mb={4}>パスワード変更</Heading>
            <VStack align="stretch" spacing={4}>
              <FormControl isRequired>
                <FormLabel>現在のパスワード</FormLabel>
                <Input type="password" autoComplete="current-password" value={currentPassword}
                  onChange={(event) => setCurrentPassword(event.target.value)} />
              </FormControl>
              <FormControl isRequired>
                <FormLabel>新しいパスワード</FormLabel>
                <Input type="password" autoComplete="new-password" minLength={PASSWORD_MIN_LENGTH}
                  maxLength={PASSWORD_MAX_LENGTH} value={newPassword}
                  onChange={(event) => setNewPassword(event.target.value)} />
              </FormControl>
              <FormControl isRequired>
                <FormLabel>新しいパスワード（確認）</FormLabel>
                <Input type="password" autoComplete="new-password" minLength={PASSWORD_MIN_LENGTH}
                  maxLength={PASSWORD_MAX_LENGTH} value={confirmPassword}
                  onChange={(event) => setConfirmPassword(event.target.value)} />
              </FormControl>
            </VStack>
            <Button type="submit" mt={5} colorScheme="cyan" color="white" isLoading={passwordBusy}>
              パスワードを変更
            </Button>
          </Box>

          <Divider />

          <Box>
            <Heading as="h2" size="md" color="red.500">退会</Heading>
            <Text mt={2}>退会すると、このアカウントではログインできなくなります。</Text>
            <FormControl mt={4} maxW="460px" isRequired>
              <FormLabel>確認用パスワード</FormLabel>
              <Input type="password" autoComplete="current-password" value={deletePassword}
                onChange={(event) => setDeletePassword(event.target.value)} />
            </FormControl>
            <Button mt={4} colorScheme="red" variant="outline" isDisabled={deletePassword.length < PASSWORD_MIN_LENGTH}
              onClick={() => setDeleteOpen(true)}>
              アカウントを削除
            </Button>
          </Box>
        </VStack>

        <ConfirmDialog isOpen={deleteOpen} title="アカウントを削除しますか" confirmLabel="退会する"
          onCancel={() => setDeleteOpen(false)} onConfirm={confirmDelete}>
          アカウントは無効化され、ログインできなくなります。この操作は画面から取り消せません。
        </ConfirmDialog>
      </SidebarLayout>
    </ProtectedRoute>
  );
}
