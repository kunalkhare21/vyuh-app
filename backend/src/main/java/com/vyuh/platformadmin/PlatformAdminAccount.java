package com.vyuh.platformadmin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
        name = "platform_admin_accounts",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_platform_admin_accounts_email",
                columnNames = "email"))
public class PlatformAdminAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "created_by_email", nullable = false, length = 254)
    private String createdByEmail;

    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false)
    private Instant createdAt;

    protected PlatformAdminAccount() {
    }

    public PlatformAdminAccount(
            String email,
            String passwordHash,
            String createdByEmail) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdByEmail = createdByEmail;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getCreatedByEmail() {
        return createdByEmail;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
