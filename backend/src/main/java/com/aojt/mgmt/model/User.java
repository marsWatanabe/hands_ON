package com.aojt.mgmt.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * アプリケーションユーザー（テーブル {@code _user}）。
 *
 * <p>スキーマは Flyway（{@code db/migration}）が管理し、本クラスは起動時に構造を検証される。
 */
@Entity
@Table(name = "_user")
public class User {

    /** 有効なアカウントを表す削除フラグ。 */
    public static final short NOT_DELETED = 0;

    /** 退会・無効化済みのアカウントを表す削除フラグ。 */
    public static final short DELETED = 1;

    /** ID（自動採番）。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** 名。 */
    @Column(nullable = false, length = 100)
    private String firstname;

    /** 姓。 */
    @Column(nullable = false, length = 100)
    private String lastname;

    /** メールアドレス（ログインに使用。ユニーク）。 */
    @Column(nullable = false, unique = true, length = 255)
    private String email;

    /** パスワードの BCrypt ハッシュ。 */
    @Column(nullable = false)
    private String password;

    /** ロール。 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Role role;

    /** 論理削除フラグ（0: 有効、1: 退会・無効化済み）。 */
    @Column(name = "delete_flag", nullable = false)
    private short deleteFlag = NOT_DELETED;

    /** 作成日時。 */
    @Column(name = "create_date", nullable = false)
    private LocalDateTime createDate;

    /** 最終更新日時。 */
    @Column(name = "update_date", nullable = false)
    private LocalDateTime updateDate;

    /** refresh token を一括失効するための世代番号。 */
    @Column(name = "token_version", nullable = false)
    private int tokenVersion;

    /** JPA 用の引数なしコンストラクタ。 */
    protected User() {
    }

    /**
     * ユーザーを生成する。
     *
     * @param firstname 名
     * @param lastname 姓
     * @param email メールアドレス
     * @param password パスワードのハッシュ
     * @param role ロール
     */
    public User(String firstname, String lastname, String email, String password, Role role) {
        this.firstname = firstname;
        this.lastname = lastname;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    /**
     * IDを返す。
     *
     * @return ID
     */
    public Integer getId() {
        return id;
    }

    /**
     * 名を返す。
     *
     * @return 名
     */
    public String getFirstname() {
        return firstname;
    }

    /**
     * 姓を返す。
     *
     * @return 姓
     */
    public String getLastname() {
        return lastname;
    }

    /**
     * メールアドレスを返す。
     *
     * @return メールアドレス
     */
    public String getEmail() {
        return email;
    }

    /**
     * パスワードのハッシュを返す。
     *
     * @return パスワードのハッシュ
     */
    public String getPassword() {
        return password;
    }

    /**
     * ロールを返す。
     *
     * @return ロール
     */
    public Role getRole() {
        return role;
    }

    /**
     * 論理削除フラグを返す。
     *
     * @return 0: 有効、1: 退会・無効化済み
     */
    public short getDeleteFlag() {
        return deleteFlag;
    }

    /**
     * アカウントが有効かを返す。
     *
     * @return 有効なら true
     */
    public boolean isActive() {
        return deleteFlag == NOT_DELETED;
    }

    /**
     * 作成日時を返す。
     *
     * @return 作成日時
     */
    public LocalDateTime getCreateDate() {
        return createDate;
    }

    /**
     * 最終更新日時を返す。
     *
     * @return 最終更新日時
     */
    public LocalDateTime getUpdateDate() {
        return updateDate;
    }

    /**
     * トークン世代を返す。
     *
     * @return トークン世代
     */
    public int getTokenVersion() {
        return tokenVersion;
    }

    /**
     * 氏名とメールアドレスを更新する。メール変更時は既存 refresh token を失効する。
     *
     * @param firstname 名
     * @param lastname 姓
     * @param email メールアドレス
     */
    public void updateProfile(String firstname, String lastname, String email) {
        boolean emailChanged = !this.email.equals(email);
        this.firstname = firstname;
        this.lastname = lastname;
        this.email = email;
        if (emailChanged) {
            tokenVersion++;
        }
    }

    /**
     * パスワードハッシュを変更し、既存 refresh token を失効する。
     *
     * @param encodedPassword BCrypt ハッシュ
     */
    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
        tokenVersion++;
    }

    /** アカウントを論理削除し、既存 refresh token を失効する。 */
    public void markDeleted() {
        deleteFlag = DELETED;
        tokenVersion++;
    }

    /** 作成・更新日時を初期化する。 */
    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createDate = now;
        updateDate = now;
    }

    /** 更新日時を更新する。 */
    @PreUpdate
    void onUpdate() {
        updateDate = LocalDateTime.now();
    }
}
