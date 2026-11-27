'use client';

import { useAuth } from '../contexts/AuthContext';
import { useRouter } from 'next/navigation';
import { useEffect } from 'react';
import { Box, Spinner, VStack } from '@chakra-ui/react';
import type { Role } from '../types/api';

interface ProtectedRouteProps {
  children: React.ReactNode;
  /** 指定した場合、このロールだけに画面を表示する。 */
  requiredRole?: Role;
}

export function ProtectedRoute({ children, requiredRole }: ProtectedRouteProps) {
  const { user, loading } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (!loading && !user) {
      router.push('/login');
    } else if (!loading && user && requiredRole && user.role !== requiredRole) {
      router.push('/centers');
    }
  }, [user, loading, requiredRole, router]);

  if (loading) {
    return (
      <Box minH="100vh" display="flex" alignItems="center" justifyContent="center">
        <VStack spacing={4}>
          <Spinner size="xl" color="primary.500" />
        </VStack>
      </Box>
    );
  }

  if (!user || (requiredRole && user.role !== requiredRole)) {
    return null;
  }

  return <>{children}</>;
}
