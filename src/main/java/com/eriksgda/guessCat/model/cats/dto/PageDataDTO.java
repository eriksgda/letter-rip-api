package com.eriksgda.guessCat.model.cats.dto;

import com.eriksgda.guessCat.model.cats.Cat;
import org.springframework.data.domain.Page;

public record PageDataDTO(int currentPage, int pageSize, long totalElements,
                          int totalPages, boolean first, boolean last,
                          boolean hasPrevious, boolean hasNext) {

    public static PageDataDTO fromEntity(Page<Cat> catsPage) {
        return new PageDataDTO(
                catsPage.getNumber(),
                catsPage.getSize(),
                catsPage.getTotalElements(),
                catsPage.getTotalPages(),
                catsPage.isFirst(),
                catsPage.isLast(),
                catsPage.hasPrevious(),
                catsPage.hasNext()
        );
    }
}
