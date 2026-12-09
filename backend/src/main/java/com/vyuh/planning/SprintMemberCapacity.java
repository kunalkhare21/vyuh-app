package com.vyuh.planning;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "sprint_member_capacities",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_sprint_member_capacities_member",
                columnNames = {"sprint_id", "user_id"}
        )
)
public class SprintMemberCapacity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sprint_id", nullable = false)
    private Long sprintId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "capacity_points", nullable = false, precision = 7, scale = 2)
    private BigDecimal capacityPoints;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected SprintMemberCapacity() {
    }

    public SprintMemberCapacity(Long sprintId, Long userId, BigDecimal capacityPoints) {
        this.sprintId = sprintId;
        this.userId = userId;
        this.capacityPoints = capacityPoints;
    }

    public void setCapacityPoints(BigDecimal capacityPoints) {
        this.capacityPoints = capacityPoints;
    }

    public Long getId() { return id; }
    public Long getSprintId() { return sprintId; }
    public Long getUserId() { return userId; }
    public BigDecimal getCapacityPoints() { return capacityPoints; }
    public Instant getUpdatedAt() { return updatedAt; }
}
