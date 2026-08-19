package com.nextdocs.backend.user.repository;

import com.nextdocs.backend.auth.entity.RoleName;
import com.nextdocs.backend.user.entity.User;
import com.nextdocs.backend.user.entity.UserStatus;
import org.springframework.data.jpa.domain.Specification;

public final class UserSpecifications {

    private UserSpecifications() {
    }

    public static Specification<User> withFilters(
            String keyword,
            UserStatus status,
            RoleName role
    ) {
        return (root, query, cb) -> {
            var predicates = cb.conjunction();

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.toLowerCase() + "%";
                predicates = cb.and(
                        predicates,
                        cb.or(
                                cb.like(cb.lower(root.get("firstName")), pattern),
                                cb.like(cb.lower(root.get("lastName")), pattern),
                                cb.like(cb.lower(root.get("email")), pattern)
                        )
                );
            }

            if (status != null) {
                predicates = cb.and(
                        predicates,
                        cb.equal(root.get("status"), status)
                );
            }

            if (role != null) {
                predicates = cb.and(
                        predicates,
                        cb.equal(root.get("role").get("name"), role)
                );
            }

            return predicates;
        };
    }
}
