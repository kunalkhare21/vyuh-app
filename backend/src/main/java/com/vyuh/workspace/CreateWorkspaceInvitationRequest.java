
package com.vyuh.workspace;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CreateWorkspaceInvitationRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        String email,

        @Pattern(
                regexp = "(?i)ADMIN|MEMBER",
                message = "Role must be ADMIN or MEMBER"
        )
        String role
) {
}
