package com.vyuh.workload;

import java.math.BigDecimal;
import java.util.List;

public record WorkloadOverviewResponse(
        Long workspaceId,
        Long projectId,
        Long sprintId,
        Long memberId,
        String periodLabel,
        int totalMembers,
        int totalIssues,
        BigDecimal totalStoryPoints,
        long totalEstimatedMinutes,
        long capacityMinutes,
        double teamUtilizationPercent,
        int overdueIssues,
        int blockedIssues,
        List<WorkloadMemberSummary> members,
        List<WorkloadMemberSummary> overloadedMembers,
        List<WorkloadMemberSummary> underutilizedMembers
) {
    public record WorkloadMemberSummary(
            Long userId,
            String fullName,
            String email,
            String role,
            int assignedIssueCount,
            BigDecimal storyPoints,
            long estimatedMinutes,
            int completedIssueCount,
            int blockedIssueCount,
            int overdueIssueCount,
            double loadPercent,
            String workloadStatus
    ) {
    }
}
