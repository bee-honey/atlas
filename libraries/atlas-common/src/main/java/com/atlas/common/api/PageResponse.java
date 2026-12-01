package com.atlas.common.api;

import java.util.List;

public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalElements,
        long totalPages,
        boolean hasNext
) {
    public PageResponse {
        items = List.copyOf(items);
    }

    public static <T> PageResponse<T> of(List<T> items, int page, int size, long totalElements) {
        if (page < 0 || size < 1 || totalElements < 0) {
            throw new IllegalArgumentException("Invalid pagination metadata");
        }
        long totalPages = totalElements / size + (totalElements % size == 0 ? 0 : 1);
        return new PageResponse<>(items, page, size, totalElements, totalPages,
                (long) page + 1 < totalPages);
    }
}
