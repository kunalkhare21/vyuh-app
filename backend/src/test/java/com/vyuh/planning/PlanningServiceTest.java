package com.vyuh.planning;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.sprint.Sprint;
import com.vyuh.sprint.SprintRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanningServiceTest {

    @Mock private WorkspaceRepository workspaceRepository;
    @Mock private WorkspaceMembershipRepository membershipRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private IssueRepository issueRepository;
    @Mock private ReleaseVersionRepository releaseRepository;
    @Mock private IssueDependencyRepository dependencyRepository;
    @Mock private SprintRepository sprintRepository;
    @Mock private SprintMemberCapacityRepository capacityRepository;
    @Mock private UserRepository userRepository;

    private PlanningService service;

    @BeforeEach
    void setUp() {
        service = new PlanningService(
                workspaceRepository,
                membershipRepository,
                projectRepository,
                issueRepository,
                releaseRepository,
                dependencyRepository,
                sprintRepository,
                capacityRepository,
                userRepository
        );
        when(workspaceRepository.existsById(10L)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(10L, 1L)).thenReturn(true);
        Project project = new Project(10L, "Project", "PRJ", "", 1L);
        ReflectionTestUtils.setField(project, "id", 20L);
        when(projectRepository.findByIdAndWorkspaceId(20L, 10L)).thenReturn(Optional.of(project));
    }

    @Test
    void blockingDependencyRejectsCycles() {
        Issue existingLink = issue(20L, 2L);
        IssueDependency dependency = new IssueDependency(20L, 2L, 1L, "BLOCKS", 1L);
        when(issueRepository.findByIdAndProjectId(1L, 20L)).thenReturn(Optional.of(issue(20L, 1L)));
        when(issueRepository.findByIdAndProjectId(2L, 20L)).thenReturn(Optional.of(existingLink));
        when(dependencyRepository.findAllByProjectId(20L)).thenReturn(List.of(dependency));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createDependency(
                        10L, 20L, 1L, 1L, new IssueDependencyRequest(2L, "BLOCKS"))
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(dependencyRepository, never()).save(any());
    }

    @Test
    void backlogReorderPersistsTheSubmittedOrdering() {
        Issue first = issue(20L, 1L);
        Issue second = issue(20L, 2L);
        when(issueRepository.findBacklogIssuesByProjectId(20L)).thenReturn(List.of(first, second));
        when(issueRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        var reordered = service.reorderBacklog(10L, 20L, 1L, List.of(2L, 1L));

        assertEquals("0000001000", reordered.get(0).backlogRank());
        assertEquals("0000002000", reordered.get(1).backlogRank());
        verify(issueRepository).saveAll(any());
    }

    @Test
    void rejectsIssueWhenItIsOutsideTheSelectedProject() {
        when(issueRepository.findByIdAndProjectId(99L, 20L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateIssuePlanning(
                        10L,
                        20L,
                        99L,
                        1L,
                        new IssuePlanningRequest(null, null, null, null))
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void sprintCapacityComparesMemberStoryPointsAgainstConfiguredCapacity() {
        Sprint sprint = new Sprint(20L, "Sprint 1", null, LocalDate.now(), LocalDate.now().plusDays(14), 1L);
        ReflectionTestUtils.setField(sprint, "id", 30L);
        when(sprintRepository.findByIdAndProjectId(30L, 20L)).thenReturn(Optional.of(sprint));
        when(membershipRepository.findAllByWorkspaceId(10L))
                .thenReturn(List.of(new WorkspaceMembership(10L, 1L, "OWNER")));
        User user = new User("Alice Example", "alice@example.com", "hash");
        ReflectionTestUtils.setField(user, "id", 1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(capacityRepository.findAllBySprintId(30L))
                .thenReturn(List.of(new SprintMemberCapacity(30L, 1L, new BigDecimal("5"))));

        Issue assigned = issue(20L, 1L);
        ReflectionTestUtils.setField(assigned, "assigneeId", 1L);
        assigned.updateAgileDetails(null, null, new BigDecimal("8"), null, null);
        when(issueRepository.findAllByProjectIdAndSprintId(20L, 30L)).thenReturn(List.of(assigned));

        var result = service.getSprintCapacity(10L, 20L, 30L, 1L);

        assertEquals(new BigDecimal("8"), result.totalAssignedStoryPoints());
        assertEquals(new BigDecimal("-3"), result.members().get(0).remainingPoints());
        assertEquals(true, result.members().get(0).overCapacity());
    }

    @Test
    void releaseProgressReportsCompletedRemainingAndOverdueIssues() {
        ReleaseVersion release = new ReleaseVersion(
                20L,
                "Release 1",
                "1.0",
                null,
                LocalDate.now().minusDays(1),
                "UNRELEASED",
                1L
        );
        ReflectionTestUtils.setField(release, "id", 50L);
        Issue completed = issue(20L, 1L);
        completed.changeStatus("DONE");
        ReflectionTestUtils.setField(completed, "fixVersionId", 50L);
        Issue remaining = issue(20L, 2L);
        ReflectionTestUtils.setField(remaining, "fixVersionId", 50L);
        when(issueRepository.findAllByProjectIdOrderByIssueNumberAsc(20L))
                .thenReturn(List.of(completed, remaining));
        when(releaseRepository.findAllByProjectIdOrderByReleaseDateAscIdAsc(20L))
                .thenReturn(List.of(release));

        var result = service.listVersions(10L, 20L, 1L).get(0);

        assertEquals(2, result.issueCount());
        assertEquals(1, result.completedIssueCount());
        assertEquals(1, result.remainingIssueCount());
        assertEquals(1, result.overdueIssueCount());
    }

    @Test
    void epicIssueFilterIncludesEpicChildrenAndTheirSubtasks() {
        Issue epic = issue(20L, 10L);
        ReflectionTestUtils.setField(epic, "issueType", "EPIC");
        Issue story = issue(20L, 11L);
        ReflectionTestUtils.setField(story, "epicId", 10L);
        Issue subtask = issue(20L, 12L);
        ReflectionTestUtils.setField(subtask, "issueType", "SUB_TASK");
        ReflectionTestUtils.setField(subtask, "parentIssueId", 11L);
        Issue unrelated = issue(20L, 13L);
        when(issueRepository.findByIdAndProjectId(10L, 20L)).thenReturn(Optional.of(epic));
        when(issueRepository.findAllByProjectIdOrderByIssueNumberAsc(20L))
                .thenReturn(List.of(epic, story, subtask, unrelated));

        var result = service.filterIssues(10L, 20L, 1L, 10L, null, null, null);

        assertEquals(List.of("PRJ-10", "PRJ-11", "PRJ-12"),
                result.stream().map(com.vyuh.issue.dto.IssueResponse::issueKey).toList());
    }

    private Issue issue(Long projectId, Long id) {
        Issue issue = new Issue(projectId, id, "Issue " + id, null, "TASK", "OPEN", "MEDIUM", 1L, null);
        ReflectionTestUtils.setField(issue, "id", id);
        return issue;
    }
}
