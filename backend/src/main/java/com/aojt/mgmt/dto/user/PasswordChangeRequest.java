package com.aojt.mgmt.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * パスワード変更リクエスト。
 *
 * @param currentPassword 現在のパスワード
 * @param newPassword 新しいパスワード
 */
public record PasswordChangeRequest(
        @Schema(description = "現在のパスワード") @NotBlank(message = "現在のパスワードは必須です")
        @Size(min = 8, max = 72, message = "現在のパスワードは8〜72文字で入力してください")
        String currentPassword,

        @Schema(description = "新しいパスワード") @NotBlank(message = "新しいパスワードは必須です")
        @Size(min = 8, max = 72, message = "新しいパスワードは8〜72文字で入力してください")
        String newPassword) {
}
