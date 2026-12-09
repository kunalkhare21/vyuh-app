package com.vyuh.platformadmin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "platform_modules")
public class PlatformModule {

    @Id
    @Column(name = "module_key", nullable = false, length = 80)
    private String moduleKey;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false, length = 300)
    private String description;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "free_enabled", nullable = false)
    private boolean freeEnabled;

    @Column(name = "paid_enabled", nullable = false)
    private boolean paidEnabled;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "updated_at", nullable = false,
            insertable = false, updatable = false)
    private Instant updatedAt;

    protected PlatformModule() {
    }

    public PlatformModule(
            String moduleKey,
            String name,
            String category,
            String description,
            boolean enabled,
            boolean freeEnabled,
            boolean paidEnabled,
            int displayOrder) {
        this.moduleKey = moduleKey;
        this.name = name;
        this.category = category;
        this.description = description;
        this.enabled = enabled;
        this.freeEnabled = freeEnabled;
        this.paidEnabled = paidEnabled;
        this.displayOrder = displayOrder;
    }

    public void update(
            String name,
            String category,
            String description,
            boolean enabled,
            boolean freeEnabled,
            boolean paidEnabled,
            int displayOrder) {
        this.name = name;
        this.category = category;
        this.description = description;
        this.enabled = enabled;
        this.freeEnabled = freeEnabled;
        this.paidEnabled = paidEnabled;
        this.displayOrder = displayOrder;
    }

    public String getModuleKey() { return moduleKey; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public boolean isEnabled() { return enabled; }
    public boolean isFreeEnabled() { return freeEnabled; }
    public boolean isPaidEnabled() { return paidEnabled; }
    public int getDisplayOrder() { return displayOrder; }
    public Instant getUpdatedAt() { return updatedAt; }
}
