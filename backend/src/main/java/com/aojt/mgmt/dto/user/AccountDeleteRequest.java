package com.aojt.mgmt.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 本人による退会確認リクエスト。
 *
 * @param password 現在のパスワード
 */
public record AccountDeleteRequest(
        @Schema(description = "現在のパスワード") @NotBlank(message = "パスワードは必須です")
        @Size(min = 8, max = 72, message = "パスワードは8〜72文字で入力してください")
        String password) {
}
