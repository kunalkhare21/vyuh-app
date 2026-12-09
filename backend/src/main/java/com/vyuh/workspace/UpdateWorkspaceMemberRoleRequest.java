
package com.vyuh.workspace;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateWorkspaceMemberRoleRequest(

        @NotBlank(message = "Role is required")
        @Pattern(
                regexp = "(?i)ADMIN|MEMBER",
                message = "Role must be ADMIN or MEMBER"
        )
        String role

) {}
