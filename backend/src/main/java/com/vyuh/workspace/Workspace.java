package com.vyuh.workspace;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "workspaces")
public class Workspace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "subscription_tier", nullable = false, length = 20)
    private WorkspacePlanTier subscriptionTier = WorkspacePlanTier.FREE;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    protected Workspace() {
    }

    public Workspace(String name) {
        this.name = name;
    }

    public void rename(String name) {
        this.name = name;
    }
    
    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public WorkspacePlanTier getSubscriptionTier() {
        return subscriptionTier;
    }

    public void changeSubscriptionTier(WorkspacePlanTier subscriptionTier) {
        this.subscriptionTier = subscriptionTier;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
