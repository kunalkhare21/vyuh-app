package com.vyuh.user;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users", uniqueConstraints = {
        @UniqueConstraint(name = "uk_users_email", columnNames = "email")
})
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 20)
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    @Column(name = "avatar_url", columnDefinition = "MEDIUMTEXT")
    private String avatarUrl;

    @Column(name = "role_title", length = 80)
    private String roleTitle;

    @Column(length = 300)
    private String about;

    @Column(name = "default_reminder_days", nullable = false)
    private int defaultReminderDays = 0;

    @Column(name = "daily_summary_enabled", nullable = false)
    private boolean dailySummaryEnabled = false;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    private Instant createdAt;

    protected User() {
    }

    public User(String fullName, String email, String passwordHash) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.accountStatus = AccountStatus.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public String getRoleTitle() {
        return roleTitle;
    }

    public String getAbout() {
        return about;
    }

    public int getDefaultReminderDays() {
        return defaultReminderDays;
    }

    public boolean isDailySummaryEnabled() {
        return dailySummaryEnabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void updateProfile(
            String fullName,
            String email,
            String avatarUrl,
            String roleTitle,
            String about,
            int defaultReminderDays,
            boolean dailySummaryEnabled) {
        this.fullName = fullName;
        this.email = email;
        this.avatarUrl = avatarUrl;
        this.roleTitle = roleTitle;
        this.about = about;
        this.defaultReminderDays = defaultReminderDays;
        this.dailySummaryEnabled = dailySummaryEnabled;
    }
}