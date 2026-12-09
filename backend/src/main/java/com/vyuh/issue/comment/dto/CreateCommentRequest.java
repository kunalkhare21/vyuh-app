package com.vyuh.issue.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateCommentRequest(

        @NotBlank(message = "Comment content is required")
        @Size(max = 10000, message = "Comment must not exceed 10000 characters")
        String content,
        @Size(max = 50) List<Long> mentionedUserIds
) {
    public CreateCommentRequest {
        if (mentionedUserIds == null) {
            mentionedUserIds = List.of();
        }
    }

    public CreateCommentRequest(String content) {
        this(content, List.of());
    }
}