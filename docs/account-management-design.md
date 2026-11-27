# アカウント管理 詳細設計・追跡用定義

| 項目 | 内容 |
| --- | --- |
| 対象 | 本人用アカウント設定、ADMIN用アカウント一覧・論理削除 |
| 実装ブランチ | `feature/account-management-20261028` |
| Java | **21**（`backend/pom.xml` の `java.version`。Java 21を超えるAPI・構文は使用しない） |
| DB移行 | `V6__account_management.sql` |
| 削除方式 | 論理削除。`_user.delete_flag` を `0` から `1` へ変更する |

この文書は、変数、定数、API契約、認可境界を、後続作業者がコード横断で追跡する入口とする。

## 1. API契約

| 呼出元 | メソッド・パス | 用途 | 主な戻り値 |
| --- | --- | --- | --- |
| 本人 | `GET /api/v1/users/me` | 現在のアカウント取得 | `UserResponse` |
| 本人 | `PUT /api/v1/users/me` | 現在パスワードを照合して氏名・メール更新 | 新しいtokenと`UserResponse` |
| 本人 | `PUT /api/v1/users/me/password` | 現在パスワードを照合して変更 | 新しいtokenと`UserResponse` |
| 本人 | `DELETE /api/v1/users/me` | 現在パスワードを照合して退会 | `{ "result": "success" }` |
| ADMIN | `GET /api/v1/admin/users` | 全アカウント検索（削除済みを含む） | `PageResponse<UserResponse>` |
| ADMIN | `DELETE /api/v1/admin/users/{id}` | 対象アカウントの論理削除 | `{ "result": "success" }` |

既存の `GET /api/v1/users/{id}` は互換性のため維持する。パスワードおよびパスワードハッシュは、どのレスポンスにも含めない。

## 2. DB列の定義

| 列 | Javaフィールド | 型 | 既定値 | 更新条件 |
| --- | --- | --- | --- | --- |
| `delete_flag` | `deleteFlag` | SMALLINT / short | `0` | 退会・ADMIN無効化で`1` |
| `create_date` | `createDate` | TIMESTAMP / LocalDateTime | 作成時刻 | 作成時のみ |
| `update_date` | `updateDate` | TIMESTAMP / LocalDateTime | 作成時刻 | JPA更新時 |
| `token_version` | `tokenVersion` | INT / int | `0` | メール、パスワード、状態変更時に+1 |

`email` のユニーク制約は削除済みを含めて維持する。退会したメールアドレスの再登録は、本人確認・再開仕様が未定義なため許可しない。

## 3. コード定数と状態変数

### バックエンド

| 定義場所 | 名前 | 意味 |
| --- | --- | --- |
| `User` | `NOT_DELETED` / `DELETED` | `delete_flag` の `0` / `1` |
| `JwtService` | `CLAIM_TOKEN_VERSION` | access/refresh token発行時の世代 |
| `ActiveAccountFilter` | `AUTH_PATH_PREFIX` | refresh処理を含む公開認証APIを状態照合の対象外にするパス |
| `UserService` | `SORTABLE_FIELDS` | ADMIN一覧で許可するソート項目 |
| `UserService` | `TIE_BREAKER` | ページ順序を固定する第2ソートキー`id` |
| `UserSearchRequest` | `page`, `size` | 1始まり、既定20件、最大100件 |
| `UserSearchRequest` | `query`, `role`, `active` | 氏名・メール部分一致、権限、有効状態 |

### フロントエンド

| 定義場所 | 名前 | 意味 |
| --- | --- | --- |
| `users-api.ts` | `DEFAULT_USER_SEARCH` | ADMIN一覧の初期検索条件 |
| `account/page.tsx` | `PASSWORD_MIN_LENGTH` / `PASSWORD_MAX_LENGTH` | 8 / 72文字。バックエンドDTOと一致 |
| `account/page.tsx` | `profileBusy`, `passwordBusy` | 二重送信を防ぐ処理中状態 |
| `admin/users/page.tsx` | `query`, `role`, `active` | 画面入力中の検索条件 |
| `admin/users/page.tsx` | `deleting` | 確認ダイアログで無効化対象となるアカウント |

## 4. 認証・認可

- `/api/v1/admin/**` は `ROLE_ADMIN` だけが呼べる。画面側の非表示だけには依存しない。
- 自己登録で作成されるロールは常に `USER`。公開APIから `ADMIN` は付与できない。
- 最初のADMINは運用者がDBへ明示設定する。パスワードをmigrationやGitへ書かない。
- ADMINは管理画面から自分自身を削除できない。有効ADMINが1件だけの場合は、本人退会も他ADMINからの削除も拒否する。
- メール・パスワード更新時は `token_version` を使い、旧refresh tokenを拒否する。更新操作を行った現在の画面には新しいtokenを返す。
- 保護APIでは `ActiveAccountFilter` がtoken種別、有効アカウント、`token_version` をDBと照合する。削除・メール・パスワード変更前のaccess tokenと、access tokenとして送られたrefresh tokenは即時に401とする。
- 本人操作で現在パスワードが一致しない場合は400の業務エラーとし、有効なログインセッションを誤って失効させない。
- V6適用前に発行されたaccess tokenとrefresh tokenは`token_version`を持たないため、デプロイ後の最初の保護API呼び出しまたはtoken更新で401となり、再ログインが必要になる。

## 5. 画面・ファイル対応

| 画面 | ファイル | 主なAPI |
| --- | --- | --- |
| アカウント設定 | `frontend/app/account/page.tsx` | `/users/me` |
| ADMINアカウント管理 | `frontend/app/admin/users/page.tsx` | `/admin/users` |
| 通信定義 | `frontend/app/lib/users-api.ts` | 上記全API |
| 一覧状態 | `frontend/app/hooks/useAdminUsers.ts` | ページング共通hook |

## 6. 今回含めないもの

- 管理者によるパスワード参照・再設定
- 削除済みアカウントの復元
- 画面からのADMIN付与・解除
- メール本人確認、パスワード再発行メール
- 操作履歴テーブルへの記録（Q-6の範囲決定後に接続する）
- メール変更時の確認メール

これらは曖昧なまま隠れて実装せず、別の要件・migration・テストとして追加する。

## 7. 検証記録

2026-11-27に、Java 21.0.13.1でバックエンド316件と`verify -Pcoverage`を実行し、失敗0、命令カバレッジ95.7%を確認した。フロントエンドはlint、型検査、単体114件、production buildを確認した。

既存E2E 46件はアカウント設定画面とADMINアカウント管理画面を対象にしていない。新画面のブラウザE2Eは未実施として残し、既存E2E成功を新画面の証明として扱わない。
