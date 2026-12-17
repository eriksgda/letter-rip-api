package com.eriksgda.letterrip.model.user.dto;

import com.eriksgda.letterrip.model.user.User;
import org.springframework.data.domain.Page;

public record PageDataDTO(int currentPage, int pageSize, long totalElements,
                          int totalPages, boolean first, boolean last,
                          boolean hasPrevious, boolean hasNext) {

    public static PageDataDTO fromEntity(Page<User> usersPage) {
        return new PageDataDTO(
                usersPage.getNumber(),
                usersPage.getSize(),
                usersPage.getTotalElements(),
                usersPage.getTotalPages(),
                usersPage.isFirst(),
                usersPage.isLast(),
                usersPage.hasPrevious(),
                usersPage.hasNext()
        );
    }
}
