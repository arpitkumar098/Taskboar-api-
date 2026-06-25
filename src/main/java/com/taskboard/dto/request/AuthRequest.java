package com.taskboard.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

public class AuthRequest {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class Register {
        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        @Pattern(regexp = ".*[A-Z].*", message = "Password must contain at least one uppercase letter")
        @Pattern(regexp = ".*[0-9].*", message = "Password must contain at least one number")
        private String password;

        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 50, message = "Name must be 2-50 characters")
        private String name;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class Login {
        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email")
        private String email;

        @NotBlank(message = "Password is required")
        private String password;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class RefreshToken {
        @NotBlank(message = "Refresh token is required")
        private String refreshToken;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class Logout {
        private String refreshToken;
    }
}
