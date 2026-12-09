package com.vyuh.kanban;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "project_kanban_user_preferences",
    uniqueConstraints = @UniqueConstraint(
        name = "PRIMARY",
        columnNames = {"project_id", "user_id"}
    )
)
@IdClass(ProjectKanbanUserPreferenceId.class)
public class ProjectKanbanUserPreference {

    @Id
    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Id
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "swimlane_mode", nullable = false, length = 20)
    private String swimlaneMode = "NONE";

    @Column(name = "selected_board_id")
    private Long selectedBoardId;

    @Column(name = "updated_at", nullable = false,
            insertable = false, updatable = false)
    private Instant updatedAt;

    protected ProjectKanbanUserPreference() {
    }

    public ProjectKanbanUserPreference(
            Long projectId,
            Long userId,
            String swimlaneMode) {

        this.projectId = projectId;
        this.userId = userId;
        this.swimlaneMode = swimlaneMode;
    }

    public Long getProjectId() {
        return projectId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getSwimlaneMode() {
        return swimlaneMode;
    }

    public Long getSelectedBoardId() {
        return selectedBoardId;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateSwimlaneMode(String swimlaneMode) {
        this.swimlaneMode = swimlaneMode;
    }

    public void selectBoard(Long boardId) {
        this.selectedBoardId = boardId;
    }
}