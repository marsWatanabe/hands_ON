package com.aojt.mgmt.service.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aojt.mgmt.dto.auth.AuthenticationResponse;
import com.aojt.mgmt.dto.user.AccountDeleteRequest;
import com.aojt.mgmt.dto.user.PasswordChangeRequest;
import com.aojt.mgmt.dto.user.UserProfileUpdateRequest;
import com.aojt.mgmt.exception.BusinessException;
import com.aojt.mgmt.exception.ConflictException;
import com.aojt.mgmt.model.Role;
import com.aojt.mgmt.model.User;
import com.aojt.mgmt.repository.user.UserRepository;
import com.aojt.mgmt.service.jwt.JwtService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

/** {@link UserService} の本人更新、退会、管理者削除の単体テスト。 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    UserRepository repository;

    @Mock
    PasswordEncoder passwordEncoder;

    @Mock
    JwtService jwtService;

    @InjectMocks
    UserService service;

    private static User user(String email, Role role) {
        return new User("太郎", "山田", email, "old-hash", role);
    }

    @Test
    void updateCurrent_normalizesEmailAndReturnsReplacementTokens() {
        User user = user("old@example.com", Role.USER);
        when(repository.findByEmailAndDeleteFlag("old@example.com", User.NOT_DELETED))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "old-hash")).thenReturn(true);
        when(repository.existsByEmailAndIdNot("new@example.com", null)).thenReturn(false);
        when(repository.saveAndFlush(user)).thenReturn(user);
        when(jwtService.generateAccessToken(user)).thenReturn("access");
        when(jwtService.generateRefreshToken(user)).thenReturn("refresh");

        AuthenticationResponse response = service.updateCurrent("old@example.com",
                new UserProfileUpdateRequest(" 新 ", " 氏 ", " New@Example.COM ", "password123"));

        assertEquals("new@example.com", response.user().email());
        assertEquals("新", response.user().firstname());
        assertEquals(1, user.getTokenVersion());
        assertEquals("access", response.accessToken());
    }

    @Test
    void updateCurrent_rejectsEmailUsedByAnotherAccount() {
        User user = user("old@example.com", Role.USER);
        when(repository.findByEmailAndDeleteFlag("old@example.com", User.NOT_DELETED))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "old-hash")).thenReturn(true);
        when(repository.existsByEmailAndIdNot("used@example.com", null)).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.updateCurrent("old@example.com",
                new UserProfileUpdateRequest("太郎", "山田", "used@example.com", "password123")));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void updateCurrent_rejectsWrongCurrentPassword() {
        User user = user("old@example.com", Role.USER);
        when(repository.findByEmailAndDeleteFlag("old@example.com", User.NOT_DELETED))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-pass", "old-hash")).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.updateCurrent("old@example.com",
                new UserProfileUpdateRequest("太郎", "山田", "new@example.com", "wrong-pass")));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void changePassword_requiresCurrentPasswordAndAdvancesTokenVersion() {
        User user = user("taro@example.com", Role.USER);
        when(repository.findByEmailAndDeleteFlag("taro@example.com", User.NOT_DELETED))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("current-pass", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("new-password", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");
        when(repository.saveAndFlush(user)).thenReturn(user);

        service.changePassword("taro@example.com", new PasswordChangeRequest("current-pass", "new-password"));

        assertEquals("new-hash", user.getPassword());
        assertEquals(1, user.getTokenVersion());
    }

    @Test
    void changePassword_rejectsWrongCurrentPassword() {
        User user = user("taro@example.com", Role.USER);
        when(repository.findByEmailAndDeleteFlag("taro@example.com", User.NOT_DELETED))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-pass", "old-hash")).thenReturn(false);

        assertThrows(BusinessException.class,
                () -> service.changePassword("taro@example.com",
                        new PasswordChangeRequest("wrong-pass", "new-password")));
    }

    @Test
    void deleteCurrent_marksRegularUserDeletedAfterPasswordCheck() {
        User user = user("taro@example.com", Role.USER);
        when(repository.findByEmailAndDeleteFlag("taro@example.com", User.NOT_DELETED))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "old-hash")).thenReturn(true);

        service.deleteCurrent("taro@example.com", new AccountDeleteRequest("password123"));

        assertFalse(user.isActive());
        assertEquals(1, user.getTokenVersion());
    }

    @Test
    void deleteCurrent_rejectsLastActiveAdmin() {
        User admin = user("admin@example.com", Role.ADMIN);
        when(repository.findByEmailAndDeleteFlag("admin@example.com", User.NOT_DELETED))
                .thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("password123", "old-hash")).thenReturn(true);
        when(repository.findByRoleAndDeleteFlagForUpdate(Role.ADMIN, User.NOT_DELETED))
                .thenReturn(List.of(admin));

        assertThrows(BusinessException.class,
                () -> service.deleteCurrent("admin@example.com", new AccountDeleteRequest("password123")));
    }

    @Test
    void deleteByAdmin_rejectsDeletingOwnAccount() {
        User admin = user("admin@example.com", Role.ADMIN);
        when(repository.findByIdAndDeleteFlag(1, User.NOT_DELETED)).thenReturn(Optional.of(admin));

        assertThrows(BusinessException.class, () -> service.deleteByAdmin(1,
                new UsernamePasswordAuthenticationToken("admin@example.com", "n/a")));
    }
}
