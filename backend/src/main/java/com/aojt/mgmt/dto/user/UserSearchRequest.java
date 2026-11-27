package com.aojt.mgmt.dto.user;

import com.aojt.mgmt.model.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 管理者用アカウント一覧の検索、ページング、ソート条件。 */
public class UserSearchRequest {

    private static final String SORT_PATTERN = "id|firstname|lastname|email|role|deleteFlag|createDate|updateDate";

    @Schema(description = "氏名・メールアドレスの部分一致")
    @Size(max = 255, message = "検索文字列は255文字以内で入力してください")
    private String query;

    @Schema(description = "ロール")
    private Role role;

    @Schema(description = "有効状態。未指定なら全件")
    private Boolean active;

    @Schema(description = "ページ番号（1始まり）", defaultValue = "1")
    @Min(value = 1, message = "ページ番号は1以上を指定してください")
    @NotNull(message = "ページ番号は必須です")
    private Integer page = 1;

    @Schema(description = "1ページの件数（1〜100）", defaultValue = "20")
    @Min(value = 1, message = "件数は1以上を指定してください")
    @Max(value = 100, message = "件数は100以下を指定してください")
    @NotNull(message = "件数は必須です")
    private Integer size = 20;

    @Schema(defaultValue = "id")
    @Pattern(regexp = SORT_PATTERN, message = "並び替え項目が不正です")
    @NotNull(message = "並び替え項目は必須です")
    private String sort = "id";

    @Schema(defaultValue = "desc", allowableValues = {"asc", "desc"})
    @Pattern(regexp = "(?i)asc|desc", message = "ソート順は asc または desc を指定してください")
    @NotNull(message = "ソート順は必須です")
    private String order = "desc";

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        if (query == null) {
            this.query = null;
            return;
        }
        String normalized = query.trim();
        this.query = normalized.isEmpty() ? null : normalized;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getSize() {
        return size;
    }

    public void setSize(Integer size) {
        this.size = size;
    }

    public String getSort() {
        return sort;
    }

    public void setSort(String sort) {
        this.sort = sort;
    }

    public String getOrder() {
        return order;
    }

    public void setOrder(String order) {
        this.order = order;
    }
}
