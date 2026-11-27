package com.aojt.mgmt.controller.user;

import com.aojt.mgmt.dto.auth.AuthenticationResponse;
import com.aojt.mgmt.dto.user.AccountDeleteRequest;
import com.aojt.mgmt.dto.user.PasswordChangeRequest;
import com.aojt.mgmt.dto.user.UserProfileUpdateRequest;
import com.aojt.mgmt.dto.user.UserResponse;
import com.aojt.mgmt.model.Role;
import com.aojt.mgmt.model.User;
import com.aojt.mgmt.service.user.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * ユーザー API。
 */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "ユーザー関連 API")
public class UserController {

    private static final String ROLE_PREFIX = "ROLE_";
    private static final String MSG_ACCESS_DENIED = "他のユーザーの情報は参照できません。";

    private final UserService userService;

    /**
     * コントローラーを生成する。
     *
     * @param userService アカウント管理サービス
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** 本人のアカウント情報を返す。 */
    @GetMapping("/me")
    public UserResponse getCurrent(Authentication authentication) {
        return userService.getCurrent(authentication.getName());
    }

    /** 本人の氏名とメールアドレスを更新し、新しいトークンを返す。 */
    @PutMapping("/me")
    public AuthenticationResponse updateCurrent(
            @Valid @RequestBody UserProfileUpdateRequest request, Authentication authentication) {
        return userService.updateCurrent(authentication.getName(), request);
    }

    /** 本人のパスワードを変更し、新しいトークンを返す。 */
    @PutMapping("/me/password")
    public AuthenticationResponse changePassword(
            @Valid @RequestBody PasswordChangeRequest request, Authentication authentication) {
        return userService.changePassword(authentication.getName(), request);
    }

    /** 本人確認として現在のパスワードを照合し、アカウントを論理削除する。 */
    @DeleteMapping("/me")
    public Map<String, String> deleteCurrent(
            @Valid @RequestBody AccountDeleteRequest request, Authentication authentication) {
        return userService.deleteCurrent(authentication.getName(), request);
    }

    /**
     * ユーザー情報を返す。パスワードは含めない。管理者以外は、本人の情報だけ参照できる。
     *
     * @param id ユーザーID
     * @param authentication 認証情報
     * @return ユーザー情報
     * @throws AccessDeniedException 管理者以外が他のユーザーを参照した場合
     */
    @GetMapping("/{id}")
    public UserResponse getUser(@PathVariable Integer id, Authentication authentication) {
        User user = userService.getActiveById(id);
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(ROLE_PREFIX + Role.ADMIN.name()));
        if (!admin && !user.getEmail().equals(authentication.getName())) {
            throw new AccessDeniedException(MSG_ACCESS_DENIED);
        }
        return UserResponse.from(user);
    }
}
