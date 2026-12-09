package com.vyuh.kanban;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "kanban_boards", uniqueConstraints = {
        @UniqueConstraint(
                name = "uk_kanban_boards_project_name",
                columnNames = {"project_id", "name"})
}, indexes = {
        @Index(
                name = "idx_kanban_boards_project_visibility",
                columnList = "project_id, visibility"),
        @Index(name = "idx_kanban_boards_creator", columnList = "created_by")
})
public class KanbanBoard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workspace_id", nullable = false)
    private Long workspaceId;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, length = 20)
    private String visibility;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "filters_json", nullable = false, columnDefinition = "json")
    private String filtersJson;

    @Column(name = "columns_json", columnDefinition = "json")
    private String columnsJson;

    @Column(name = "wip_limits_json", nullable = false, columnDefinition = "json")
    private String wipLimitsJson;

    @Column(name = "wip_policy", nullable = false, length = 20)
    private String wipPolicy;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected KanbanBoard() {
    }

    public KanbanBoard(
            Long workspaceId,
            Long projectId,
            String name,
            String description,
            String visibility,
            Long createdBy,
            String filtersJson,
            String columnsJson,
            String wipLimitsJson,
            String wipPolicy) {
        this.workspaceId = workspaceId;
        this.projectId = projectId;
        this.name = name;
        this.description = description;
        this.visibility = visibility;
        this.createdBy = createdBy;
        this.filtersJson = filtersJson;
        this.columnsJson = columnsJson;
        this.wipLimitsJson = wipLimitsJson;
        this.wipPolicy = wipPolicy;
    }

    public void updateConfiguration(
            String name,
            String description,
            String visibility,
            String filtersJson,
            String columnsJson,
            String wipLimitsJson,
            String wipPolicy) {
        this.name = name;
        this.description = description;
        this.visibility = visibility;
        this.filtersJson = filtersJson;
        this.columnsJson = columnsJson;
        this.wipLimitsJson = wipLimitsJson;
        this.wipPolicy = wipPolicy;
    }

    public Long getId() { return id; }
    public Long getWorkspaceId() { return workspaceId; }
    public Long getProjectId() { return projectId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getVisibility() { return visibility; }
    public Long getCreatedBy() { return createdBy; }
    public String getFiltersJson() { return filtersJson; }
    public String getColumnsJson() { return columnsJson; }
    public String getWipLimitsJson() { return wipLimitsJson; }
    public String getWipPolicy() { return wipPolicy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
