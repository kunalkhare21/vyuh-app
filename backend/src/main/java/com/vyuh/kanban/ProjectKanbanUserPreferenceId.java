package com.vyuh.kanban;

import java.io.Serializable;
import java.util.Objects;

public class ProjectKanbanUserPreferenceId implements Serializable {

    private Long projectId;
    private Long userId;

    public ProjectKanbanUserPreferenceId() {
    }

    public ProjectKanbanUserPreferenceId(Long projectId, Long userId) {
        this.projectId = projectId;
        this.userId = userId;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }

        if (!(object instanceof ProjectKanbanUserPreferenceId that)) {
            return false;
        }

        return Objects.equals(projectId, that.projectId)
                && Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(projectId, userId);
    }
}