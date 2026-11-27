package com.aojt.mgmt.dto.user;

import com.aojt.mgmt.model.Role;
import com.aojt.mgmt.model.User;
import java.time.LocalDateTime;

/**
 * ユーザー情報のレスポンス。パスワード（ハッシュ）は含めない。
 *
 * @param id ID
 * @param firstname 名
 * @param lastname 姓
 * @param email メールアドレス
 * @param role ロール
 * @param active 有効なアカウントなら true
 * @param createDate 作成日時
 * @param updateDate 最終更新日時
 */
public record UserResponse(
        Integer id,
        String firstname,
        String lastname,
        String email,
        Role role,
        boolean active,
        LocalDateTime createDate,
        LocalDateTime updateDate) {

    /**
     * エンティティからレスポンスを生成する。
     *
     * @param user ユーザー
     * @return レスポンス
     */
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(), user.getFirstname(), user.getLastname(), user.getEmail(), user.getRole(),
                user.isActive(), user.getCreateDate(), user.getUpdateDate());
    }
}
