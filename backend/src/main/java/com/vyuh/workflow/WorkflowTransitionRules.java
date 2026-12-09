package com.vyuh.workflow;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "workflow_transition_rules",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_workflow_transition_rules_transition",
            columnNames = "transition_id"
        )
    },
    indexes = {
        @Index(
            name = "idx_workflow_transition_rules_transition",
            columnList = "transition_id"
        )
    }
)
public class WorkflowTransitionRules {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transition_id", nullable = false)
    private Long transitionId;

    @Column(name = "allowed_roles", columnDefinition = "json")
    private String allowedRoles;

    @Column(columnDefinition = "json")
    private String conditions;

    @Column(columnDefinition = "json")
    private String validators;

    @Column(name = "approval_stages", columnDefinition = "json")
    private String approvalStages;

    @Column(name = "require_assignee", nullable = false)
    private boolean requireAssignee;

    @Column(name = "require_acceptance_criteria", nullable = false)
    private boolean requireAcceptanceCriteria;

    @Column(name = "require_story_points", nullable = false)
    private boolean requireStoryPoints;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected WorkflowTransitionRules() {
    }

    public WorkflowTransitionRules(Long transitionId) {
        if (transitionId == null) {
            throw new IllegalArgumentException("Transition ID is required");
        }
        this.transitionId = transitionId;
    }

    public void updateConfiguration(
            String allowedRoles,
            String conditions,
            String validators,
            boolean requireAssignee,
            boolean requireAcceptanceCriteria,
            boolean requireStoryPoints) {

        this.allowedRoles = allowedRoles;
        this.conditions = conditions;
        this.validators = validators;
        this.requireAssignee = requireAssignee;
        this.requireAcceptanceCriteria = requireAcceptanceCriteria;
        this.requireStoryPoints = requireStoryPoints;
    }

    public Long getId() {
        return id;
    }

    public Long getTransitionId() {
        return transitionId;
    }

    public String getAllowedRoles() {
        return allowedRoles;
    }

    public String getConditions() {
        return conditions;
    }

    public String getValidators() {
        return validators;
    }

    public String getApprovalStages() {
        return approvalStages;
    }

    public void updateApprovalStages(String approvalStages) {
        this.approvalStages = approvalStages;
    }

    public boolean isRequireAssignee() {
        return requireAssignee;
    }

    public boolean isRequireAcceptanceCriteria() {
        return requireAcceptanceCriteria;
    }

    public boolean isRequireStoryPoints() {
        return requireStoryPoints;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}