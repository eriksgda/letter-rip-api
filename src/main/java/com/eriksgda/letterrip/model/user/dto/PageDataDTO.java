package com.eriksgda.letterrip.model.user.dto;

public record PageDataDTO(int currentPage, int pageSize, long totalElements,
                          int totalPages, boolean first, boolean last,
                          boolean hasPrevious, boolean hasNext) {

    public static PageDataDTO of(int page, int size, long totalElements) {
        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil(totalElements / (double) size);
        return new PageDataDTO(
                page,
                size,
                totalElements,
                totalPages,
                page == 0,
                totalPages == 0 || page >= totalPages - 1,
                page > 0 && totalPages > 0,
                page + 1 < totalPages
        );
    }
}
