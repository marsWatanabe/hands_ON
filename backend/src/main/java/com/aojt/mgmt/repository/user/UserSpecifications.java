package com.aojt.mgmt.repository.user;

import com.aojt.mgmt.dto.user.UserSearchRequest;
import com.aojt.mgmt.model.User;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/** 管理者用アカウント検索の条件を組み立てる。 */
public final class UserSpecifications {

    private UserSpecifications() {
    }

    /**
     * 検索条件をJPA Specificationへ変換する。
     *
     * @param request 検索条件
     * @return Specification
     */
    public static Specification<User> search(UserSearchRequest request) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (request.getQuery() != null) {
                String escaped = escapeLike(request.getQuery().toLowerCase(Locale.ROOT));
                String pattern = "%" + escaped + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("firstname")), pattern, '\\'),
                        builder.like(builder.lower(root.get("lastname")), pattern, '\\'),
                        builder.like(builder.lower(root.get("email")), pattern, '\\')));
            }
            if (request.getRole() != null) {
                predicates.add(builder.equal(root.get("role"), request.getRole()));
            }
            if (request.getActive() != null) {
                short deleteFlag = request.getActive() ? User.NOT_DELETED : User.DELETED;
                predicates.add(builder.equal(root.get("deleteFlag"), deleteFlag));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
