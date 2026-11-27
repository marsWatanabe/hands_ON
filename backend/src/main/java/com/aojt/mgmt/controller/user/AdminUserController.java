package com.aojt.mgmt.controller.user;

import com.aojt.mgmt.dto.common.PageResponse;
import com.aojt.mgmt.dto.user.UserResponse;
import com.aojt.mgmt.dto.user.UserSearchRequest;
import com.aojt.mgmt.service.user.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** ADMINロール専用のアカウント一覧・無効化API。 */
@RestController
@RequestMapping("/api/v1/admin/users")
@Tag(name = "Admin users", description = "管理者用アカウント管理 API")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    /** 削除済みを含むアカウントを検索する。 */
    @GetMapping
    public PageResponse<UserResponse> list(
            @Valid @ParameterObject @ModelAttribute UserSearchRequest request) {
        return userService.search(request);
    }

    /** 対象アカウントを論理削除する。 */
    @DeleteMapping("/{id}")
    public Map<String, String> delete(@PathVariable Integer id, Authentication authentication) {
        return userService.deleteByAdmin(id, authentication);
    }
}
