package com.demo.auth.auth_app_backend.dtos;

public record ErrorResponse(
        String message,
        int status) {
}
