package com.taskboard.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

/**
 * Standardized API response — every endpoint returns this shape.
 * Equivalent of Node.js utils/apiResponse.js
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse {
    private boolean success;
    private String message;
    private Object data;
    private Object errors;

    public static ApiResponse success(String message, Object data) {
        return ApiResponse.builder().success(true).message(message).data(data).build();
    }

    public static ApiResponse success(String message) {
        return ApiResponse.builder().success(true).message(message).build();
    }

    public static ApiResponse error(String message) {
        return ApiResponse.builder().success(false).message(message).build();
    }

    public static ApiResponse error(String message, Object errors) {
        return ApiResponse.builder().success(false).message(message).errors(errors).build();
    }
}
