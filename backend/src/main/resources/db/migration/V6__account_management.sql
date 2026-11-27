-- ============================================================================
-- V6: アカウント管理に必要な状態、監査用日時、トークン世代を追加する
--
-- delete_flag  : 0=有効、1=退会・管理者無効化済み。レコードは監査のため保持する。
-- create_date  : アカウント作成日時。
-- update_date  : 氏名、メール、パスワード、状態の最終更新日時。
-- token_version: パスワード・メール・状態変更時に増やし、古い refresh token を拒否する。
-- ============================================================================

ALTER TABLE _user ADD COLUMN delete_flag SMALLINT NOT NULL DEFAULT 0;
ALTER TABLE _user ADD COLUMN create_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE _user ADD COLUMN update_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE _user ADD COLUMN token_version INT NOT NULL DEFAULT 0;

ALTER TABLE _user
    ADD CONSTRAINT chk_user_delete_flag CHECK (delete_flag IN (0, 1));
ALTER TABLE _user
    ADD CONSTRAINT chk_user_token_version CHECK (token_version >= 0);

CREATE INDEX idx_user_delete_flag ON _user (delete_flag);
CREATE INDEX idx_user_role_delete_flag ON _user (role, delete_flag);
