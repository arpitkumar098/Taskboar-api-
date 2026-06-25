package com.taskboard.security;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Authenticated user principal stored in SecurityContext.
 * Equivalent of req.user in Node.js.
 *
 * Accessible in controllers via @AuthenticationPrincipal UserPrincipal user
 */
@Getter
@AllArgsConstructor
public class UserPrincipal {
    private final String id;
    private final String email;
    private final String name;
    private final int tokenVersion;
}
