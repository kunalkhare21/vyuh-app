package com.vyuh.planning;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "release_versions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_release_versions_project_version",
                columnNames = {"project_id", "version"}
        ),
        indexes = @Index(
                name = "idx_release_versions_project_date",
                columnList = "project_id, release_date"
        )
)
public class ReleaseVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 60)
    private String version;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "release_date")
    private LocalDate releaseDate;

    @Column(nullable = false, length = 20)
    private String status = "UNRELEASED";

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected ReleaseVersion() {
    }

    public ReleaseVersion(
            Long projectId,
            String name,
            String version,
            String description,
            LocalDate releaseDate,
            String status,
            Long createdBy) {
        this.projectId = projectId;
        this.name = name;
        this.version = version;
        this.description = description;
        this.releaseDate = releaseDate;
        this.status = status;
        this.createdBy = createdBy;
    }

    public void update(
            String name,
            String version,
            String description,
            LocalDate releaseDate,
            String status) {
        this.name = name;
        this.version = version;
        this.description = description;
        this.releaseDate = releaseDate;
        this.status = status;
    }

    public Long getId() { return id; }
    public Long getProjectId() { return projectId; }
    public String getName() { return name; }
    public String getVersion() { return version; }
    public String getDescription() { return description; }
    public LocalDate getReleaseDate() { return releaseDate; }
    public String getStatus() { return status; }
    public Long getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
