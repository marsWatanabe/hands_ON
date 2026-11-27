package com.aojt.mgmt.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 本人用プロフィール更新リクエスト。
 *
 * @param firstname 名
 * @param lastname 姓
 * @param email メールアドレス
 * @param currentPassword 本人確認用の現在のパスワード
 */
public record UserProfileUpdateRequest(
        @Schema(example = "Taro") @NotBlank(message = "名は必須です")
        @Size(max = 100, message = "名は100文字以内で入力してください")
        @Pattern(regexp = "^[^<>]*$", message = "名に < または > は使用できません")
        String firstname,

        @Schema(example = "Yamada") @NotBlank(message = "姓は必須です")
        @Size(max = 100, message = "姓は100文字以内で入力してください")
        @Pattern(regexp = "^[^<>]*$", message = "姓に < または > は使用できません")
        String lastname,

        @Schema(example = "taro@example.com") @NotBlank(message = "メールアドレスは必須です")
        @Email(message = "メールアドレスの形式が不正です")
        @Size(max = 255, message = "メールアドレスは255文字以内で入力してください")
        String email,

        @Schema(accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank(message = "現在のパスワードは必須です")
        @Size(min = 8, max = 72, message = "現在のパスワードは8〜72文字で入力してください")
        String currentPassword) {
}
