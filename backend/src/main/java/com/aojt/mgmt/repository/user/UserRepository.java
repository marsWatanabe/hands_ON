package com.aojt.mgmt.repository.user;

import com.aojt.mgmt.model.User;
import com.aojt.mgmt.model.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * ユーザーのリポジトリ。
 */
public interface UserRepository extends JpaRepository<User, Integer>, JpaSpecificationExecutor<User> {

    /**
     * メールアドレスでユーザーを検索する。
     *
     * @param email メールアドレス
     * @return 該当するユーザー
     */
    Optional<User> findByEmail(String email);

    /**
     * メールアドレスと削除フラグでユーザーを検索する。
     *
     * @param email メールアドレス
     * @param deleteFlag 削除フラグ
     * @return 該当するユーザー
     */
    Optional<User> findByEmailAndDeleteFlag(String email, short deleteFlag);

    /**
     * IDと削除フラグでユーザーを検索する。
     *
     * @param id ユーザーID
     * @param deleteFlag 削除フラグ
     * @return 該当するユーザー
     */
    Optional<User> findByIdAndDeleteFlag(Integer id, short deleteFlag);

    /**
     * メールアドレスが登録済みかを確認する。
     *
     * @param email メールアドレス
     * @return 登録済みなら true
     */
    boolean existsByEmail(String email);

    /**
     * 指定ID以外にメールアドレスが存在するか確認する。削除済みも含め、メールは再利用しない。
     *
     * @param email メールアドレス
     * @param id 除外するユーザーID
     * @return 存在すれば true
     */
    boolean existsByEmailAndIdNot(String email, Integer id);

    /**
     * 最後の管理者を競合なく判定するため、同一トランザクション中の有効管理者をロックする。
     *
     * @param role ロール
     * @param deleteFlag 削除フラグ
     * @return 条件に一致するユーザー
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.role = :role and u.deleteFlag = :deleteFlag")
    List<User> findByRoleAndDeleteFlagForUpdate(
            @Param("role") Role role, @Param("deleteFlag") short deleteFlag);
}
