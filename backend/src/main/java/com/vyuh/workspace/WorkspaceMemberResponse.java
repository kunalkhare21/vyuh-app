package com.vyuh.workspace;

public record WorkspaceMemberResponse(
        Long userId,
        String fullName,
        String email,
        String role
) {
}
