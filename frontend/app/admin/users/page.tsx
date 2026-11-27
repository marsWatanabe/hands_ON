'use client';

import React, { useState } from 'react';
import {
  Alert,
  AlertIcon,
  Badge,
  Box,
  Button,
  Flex,
  FormControl,
  FormLabel,
  Heading,
  Input,
  Select,
  Spinner,
  Table,
  TableContainer,
  Tbody,
  Td,
  Text,
  Th,
  Thead,
  Tr,
  useToast,
} from '@chakra-ui/react';
import { ConfirmDialog } from '../../components/ConfirmDialog';
import { Pagination } from '../../components/Pagination';
import { ProtectedRoute } from '../../components/ProtectedRoute';
import { SortableTh } from '../../components/SortableTh';
import { SidebarLayout } from '../../components/layout/SidebarLayout';
import { useAuth } from '../../contexts/AuthContext';
import { useAdminUsers } from '../../hooks/useAdminUsers';
import { ApiError } from '../../lib/api-client';
import { deleteUserByAdmin } from '../../lib/users-api';
import type { User } from '../../types/api';

const TOAST_DURATION = 4000;

/** ADMIN専用アカウント一覧。削除済みも検索対象にできる。 */
export default function AdminUsersPage() {
  const { user: currentUser } = useAuth();
  const { params, users, meta, loading, error, applyFilters, toggleSort, goToPage, changePageSize, reload } =
    useAdminUsers();
  const [query, setQuery] = useState('');
  const [role, setRole] = useState('');
  const [active, setActive] = useState('');
  const [deleting, setDeleting] = useState<User | null>(null);
  const toast = useToast();

  const search = () => applyFilters({ query, role: role as typeof params.role, active: active as typeof params.active });

  const confirmDelete = async () => {
    if (!deleting) return;
    try {
      await deleteUserByAdmin(deleting.id);
      toast({ status: 'success', title: 'アカウントを無効化しました', description: deleting.email,
        duration: TOAST_DURATION, isClosable: true });
      setDeleting(null);
      reload();
    } catch (unknownError) {
      const message = unknownError instanceof ApiError ? unknownError.message : 'アカウントを無効化できませんでした。';
      toast({ status: 'error', title: '処理に失敗しました', description: message,
        duration: TOAST_DURATION, isClosable: true });
      setDeleting(null);
    }
  };

  return (
    <ProtectedRoute requiredRole="ADMIN">
      <SidebarLayout title="アカウント管理">
        <Flex direction="column" gap={6}>
          <Box>
            <Heading as="h1" size="lg">アカウント管理</Heading>
            <Text mt={2} color="gray.600" _dark={{ color: 'gray.300' }}>
              パスワードは参照できません。削除操作は論理削除として記録されます。
            </Text>
          </Box>

          <Flex gap={4} wrap="wrap" align="end">
            <FormControl maxW="340px">
              <FormLabel>氏名・メール</FormLabel>
              <Input value={query} maxLength={255} onChange={(event) => setQuery(event.target.value)}
                onKeyDown={(event) => { if (event.key === 'Enter') search(); }} />
            </FormControl>
            <FormControl maxW="180px">
              <FormLabel>権限</FormLabel>
              <Select value={role} onChange={(event) => setRole(event.target.value)}>
                <option value="">すべて</option>
                <option value="USER">USER</option>
                <option value="ADMIN">ADMIN</option>
              </Select>
            </FormControl>
            <FormControl maxW="180px">
              <FormLabel>状態</FormLabel>
              <Select value={active} onChange={(event) => setActive(event.target.value)}>
                <option value="">すべて</option>
                <option value="true">有効</option>
                <option value="false">削除済み</option>
              </Select>
            </FormControl>
            <Button colorScheme="cyan" color="white" onClick={search}>検索</Button>
          </Flex>

          {error && <Alert status="error"><AlertIcon />{error}<Button ml="auto" size="sm" onClick={reload}>再読み込み</Button></Alert>}

          <TableContainer borderWidth="1px" borderRadius="md">
            <Table size="sm">
              <Thead>
                <Tr>
                  <SortableTh label="ID" sortKey="id" activeKey={params.sort} order={params.order} onSort={toggleSort} />
                  <SortableTh label="氏名" sortKey="lastname" activeKey={params.sort} order={params.order} onSort={toggleSort} />
                  <SortableTh label="メール" sortKey="email" activeKey={params.sort} order={params.order} onSort={toggleSort} />
                  <SortableTh label="権限" sortKey="role" activeKey={params.sort} order={params.order} onSort={toggleSort} />
                  <SortableTh label="状態" sortKey="deleteFlag" activeKey={params.sort} order={params.order} onSort={toggleSort} />
                  <Th>操作</Th>
                </Tr>
              </Thead>
              <Tbody>
                {loading && <Tr><Td colSpan={6} textAlign="center" py={8}><Spinner /></Td></Tr>}
                {!loading && users.length === 0 && <Tr><Td colSpan={6} textAlign="center" py={8}>条件に一致するアカウントはありません。</Td></Tr>}
                {!loading && users.map((account) => (
                  <Tr key={account.id}>
                    <Td>{account.id}</Td>
                    <Td>{account.lastname} {account.firstname}</Td>
                    <Td>{account.email}</Td>
                    <Td><Badge colorScheme={account.role === 'ADMIN' ? 'purple' : 'cyan'}>{account.role}</Badge></Td>
                    <Td><Badge colorScheme={account.active ? 'green' : 'gray'}>{account.active ? '有効' : '削除済み'}</Badge></Td>
                    <Td>
                      <Button size="xs" colorScheme="red" variant="outline"
                        isDisabled={!account.active || account.id === currentUser?.id}
                        onClick={() => setDeleting(account)}>
                        無効化
                      </Button>
                    </Td>
                  </Tr>
                ))}
              </Tbody>
            </Table>
          </TableContainer>

          {meta && <Pagination meta={meta} onPageChange={goToPage} onSizeChange={changePageSize} />}
        </Flex>

        <ConfirmDialog isOpen={deleting !== null} title="アカウントを無効化しますか"
          onCancel={() => setDeleting(null)} onConfirm={confirmDelete}>
          {deleting?.email} はログインできなくなります。管理画面からの復元機能はまだありません。
        </ConfirmDialog>
      </SidebarLayout>
    </ProtectedRoute>
  );
}
