package com.aojt.mgmt.service.user;

import com.aojt.mgmt.dto.auth.AuthenticationResponse;
import com.aojt.mgmt.dto.common.PageResponse;
import com.aojt.mgmt.dto.user.AccountDeleteRequest;
import com.aojt.mgmt.dto.user.PasswordChangeRequest;
import com.aojt.mgmt.dto.user.UserProfileUpdateRequest;
import com.aojt.mgmt.dto.user.UserResponse;
import com.aojt.mgmt.dto.user.UserSearchRequest;
import com.aojt.mgmt.exception.BusinessException;
import com.aojt.mgmt.exception.ConflictException;
import com.aojt.mgmt.exception.NotFoundException;
import com.aojt.mgmt.model.Role;
import com.aojt.mgmt.model.User;
import com.aojt.mgmt.repository.user.UserRepository;
import com.aojt.mgmt.repository.user.UserSpecifications;
import com.aojt.mgmt.service.jwt.JwtService;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 本人用アカウント管理と、管理者用アカウント一覧・無効化の業務ロジック。 */
@Service
public class UserService {

    /** 管理者一覧で許可するソート項目。 */
    static final Set<String> SORTABLE_FIELDS = Set.of(
            "id", "firstname", "lastname", "email", "role", "deleteFlag", "createDate", "updateDate");

    private static final String TIE_BREAKER = "id";
    private static final long MAX_JPA_OFFSET = Integer.MAX_VALUE;
    private static final Map<String, String> DELETE_SUCCESS = Map.of("result", "success");
    private static final String MSG_NOT_FOUND = "アカウントが見つかりません。";
    private static final String MSG_EMAIL_EXISTS = "このメールアドレスは既に登録されています。";
    private static final String MSG_PASSWORD_MISMATCH = "現在のパスワードが正しくありません。";
    private static final String MSG_SAME_PASSWORD = "新しいパスワードには現在と異なる値を指定してください。";
    private static final String MSG_LAST_ADMIN = "最後の有効な管理者アカウントは削除できません。";
    private static final String MSG_SELF_ADMIN_DELETE = "管理画面から自分自身のアカウントは削除できません。";
    private static final String MSG_INVALID_SORT = "並び替え項目が不正です。";

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** 本人の有効なアカウント情報を返す。 */
    @Transactional(readOnly = true)
    public UserResponse getCurrent(String email) {
        return UserResponse.from(findActiveByEmail(email));
    }

    /** 互換用のID検索。削除済みは返さない。 */
    @Transactional(readOnly = true)
    public User getActiveById(Integer id) {
        return repository.findByIdAndDeleteFlag(id, User.NOT_DELETED)
                .orElseThrow(() -> new NotFoundException(MSG_NOT_FOUND));
    }

    /** 本人の氏名とメールアドレスを更新し、現在セッション用の新しいトークンを返す。 */
    @Transactional
    public AuthenticationResponse updateCurrent(String currentEmail, UserProfileUpdateRequest request) {
        User user = findActiveByEmail(currentEmail);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BusinessException(MSG_PASSWORD_MISMATCH);
        }
        String email = normalizeEmail(request.email());
        if (repository.existsByEmailAndIdNot(email, user.getId())) {
            throw new ConflictException(MSG_EMAIL_EXISTS);
        }
        user.updateProfile(request.firstname().trim(), request.lastname().trim(), email);
        repository.saveAndFlush(user);
        return tokens(user);
    }

    /** 現在のパスワードを照合して変更し、現在セッション用の新しいトークンを返す。 */
    @Transactional
    public AuthenticationResponse changePassword(String email, PasswordChangeRequest request) {
        User user = findActiveByEmail(email);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BusinessException(MSG_PASSWORD_MISMATCH);
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new BusinessException(MSG_SAME_PASSWORD);
        }
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        repository.saveAndFlush(user);
        return tokens(user);
    }

    /** 現在のパスワードを照合し、本人のアカウントを論理削除する。 */
    @Transactional
    public Map<String, String> deleteCurrent(String email, AccountDeleteRequest request) {
        User user = findActiveByEmail(email);
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(MSG_PASSWORD_MISMATCH);
        }
        ensureNotLastAdmin(user);
        user.markDeleted();
        return DELETE_SUCCESS;
    }

    /** 管理者向けに、削除済みを含むアカウントを検索する。 */
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(UserSearchRequest request) {
        Sort sort = toSort(request);
        if (exceedsJpaOffset(request)) {
            long total = repository.count(UserSpecifications.search(request));
            return PageResponse.empty(total, request.getPage(), request.getSize());
        }
        Page<UserResponse> page = repository.findAll(
                UserSpecifications.search(request),
                PageRequest.of(request.getPage() - 1, request.getSize(), sort))
                .map(UserResponse::from);
        return PageResponse.of(page);
    }

    /** 管理者が対象アカウントを論理削除する。 */
    @Transactional
    public Map<String, String> deleteByAdmin(Integer id, Authentication authentication) {
        User target = repository.findByIdAndDeleteFlag(id, User.NOT_DELETED)
                .orElseThrow(() -> new NotFoundException(MSG_NOT_FOUND));
        if (target.getEmail().equals(authentication.getName())) {
            throw new BusinessException(MSG_SELF_ADMIN_DELETE);
        }
        ensureNotLastAdmin(target);
        target.markDeleted();
        return DELETE_SUCCESS;
    }

    private User findActiveByEmail(String email) {
        return repository.findByEmailAndDeleteFlag(normalizeEmail(email), User.NOT_DELETED)
                .orElseThrow(() -> new NotFoundException(MSG_NOT_FOUND));
    }

    private void ensureNotLastAdmin(User user) {
        if (user.getRole() == Role.ADMIN
                && repository.findByRoleAndDeleteFlagForUpdate(Role.ADMIN, User.NOT_DELETED).size() <= 1) {
            throw new BusinessException(MSG_LAST_ADMIN);
        }
    }

    private AuthenticationResponse tokens(User user) {
        return new AuthenticationResponse(
                jwtService.generateAccessToken(user), jwtService.generateRefreshToken(user), UserResponse.from(user));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static Sort toSort(UserSearchRequest request) {
        if (!SORTABLE_FIELDS.contains(request.getSort())) {
            throw new BusinessException(MSG_INVALID_SORT);
        }
        Sort sort = Sort.by(Sort.Direction.fromString(request.getOrder()), request.getSort());
        return TIE_BREAKER.equals(request.getSort()) ? sort : sort.and(Sort.by(TIE_BREAKER));
    }

    private static boolean exceedsJpaOffset(UserSearchRequest request) {
        return ((long) request.getPage() - 1) * request.getSize() > MAX_JPA_OFFSET;
    }
}
