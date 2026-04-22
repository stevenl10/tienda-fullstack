package com.tienda.inventory.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class JsonApiResponse {

    private JsonApiResponse() {}

    @Getter
    @Builder
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class DataNode<T> {
        private String type;
        private String id;
        private T attributes;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Single<T> {
        private DataNode<T> data;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Paginated<T> {
        private List<DataNode<T>> data;
        private Meta meta;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    public static class Meta {
        private long total;
        private int page;
        private int pageSize;
        private int totalPages;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ErrorResponse {
        private List<ErrorDetail> errors;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ErrorDetail {
        private String status;
        private String title;
        private String detail;
        private Map<String, Object> meta;
    }

    public static <T> Single<T> single(String type, String id, T attributes) {
        return Single.<T>builder()
                .data(DataNode.<T>builder()
                        .type(type)
                        .id(id)
                        .attributes(attributes)
                        .build())
                .build();
    }

    public static <T> Paginated<T> paginated(
            List<T> items,
            String type,
            Function<T, String> idExtractor,
            long total,
            int page,
            int pageSize) {

        List<DataNode<T>> nodes = items.stream()
                .map(item -> DataNode.<T>builder()
                        .type(type)
                        .id(idExtractor.apply(item))
                        .attributes(item)
                        .build())
                .toList();

        int totalPages = pageSize == 0 ? 0
                : (int) Math.ceil((double) total / pageSize);

        return Paginated.<T>builder()
                .data(nodes)
                .meta(Meta.builder()
                        .total(total)
                        .page(page)
                        .pageSize(pageSize)
                        .totalPages(totalPages)
                        .build())
                .build();
    }

    public static ErrorResponse error(String httpStatus,
                                      String title,
                                      String detail) {
        return ErrorResponse.builder()
                .errors(List.of(ErrorDetail.builder()
                        .status(httpStatus)
                        .title(title)
                        .detail(detail)
                        .build()))
                .build();
    }
}