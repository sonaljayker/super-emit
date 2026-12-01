package com.superemit.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        PaginationMeta pagination
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> paged(T data, String cursor, String nextCursor, boolean hasMore, int limit) {
        return new ApiResponse<>(true, data, new PaginationMeta(cursor, nextCursor, hasMore, limit));
    }

    public record PaginationMeta(
            String cursor,
            String nextCursor,
            boolean hasMore,
            int limit
    ) {
    }
}
