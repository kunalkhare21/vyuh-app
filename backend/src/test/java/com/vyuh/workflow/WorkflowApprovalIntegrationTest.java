package com.vyuh.workflow;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.dto.ChangeIssueStatusRequest;
import com.vyuh.issue.service.IssueService;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workflow.dto.WorkflowApprovalActionRequest;
import com.vyuh.workflow.dto.WorkflowApprovalRunResponse;
import com.vyuh.workflow.dto.WorkflowApprovalStageRequest;
import com.vyuh.workflow.dto.WorkflowTransitionRulesRequest;
import com.vyuh.workflow.service.WorkflowConfigurationService;
import com.vyuh.workspace.Workspace;
import com.vyuh.workspace.WorkspaceMembership;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.jwt.expiration-ms=86400000"
})
@Transactional
class WorkflowApprovalIntegrationTest {

    @Autowired private WorkspaceRepository workspaceRepository;
    @Autowired private WorkspaceMembershipRepository membershipRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ProjectWorkflowRepository workflowRepository;
    @Autowired private WorkflowStatusRepository statusRepository;
    @Autowired private WorkflowTransitionRepository transitionRepository;
    @Autowired private IssueRepository issueRepository;
    @Autowired private WorkflowApprovalRunRepository runRepository;
    @Autowired private WorkflowApprovalService approvalService;
    @Autowired private WorkflowConfigurationService configurationService;
    @Autowired private IssueService issueService;

    @Test
    void approvalStagesEnforceAssignmentsAndApplyTransitionAfterFinalApproval() {
        Workspace workspace = workspaceRepository.save(new Workspace("Approval integration"));
        User requester = userRepository.save(new User(
                "Workflow Requester",
                "workflow-requester-" + System.nanoTime() + "@example.test",
                "test-hash"));
        User approver = userRepository.save(new User(
                "Workflow Approver",
                "workflow-approver-" + System.nanoTime() + "@example.test",
                "test-hash"));
        membershipRepository.save(new WorkspaceMembership(
                workspace.getId(), requester.getId(), "OWNER"));
        membershipRepository.save(new WorkspaceMembership(
                workspace.getId(), approver.getId(), "MEMBER"));

        Project project = projectRepository.save(new Project(
                workspace.getId(),
                "Approval project",
                "AP" + Math.abs(System.nanoTime() % 100000),
                null,
                requester.getId()));
        ProjectWorkflow workflow = workflowRepository.save(
                new ProjectWorkflow(project.getId(), "Approval workflow", true));
        WorkflowStatus open = statusRepository.save(new WorkflowStatus(
                workflow.getId(), "OPEN", "Open", "TODO", 1, true, true));
        WorkflowStatus done = statusRepository.save(new WorkflowStatus(
                workflow.getId(), "DONE", "Done", "DONE", 2, false, true));
        WorkflowTransition transition = transitionRepository.save(
                new WorkflowTransition(
                        workflow.getId(),
                        open.getId(),
                        done.getId(),
                        "Complete with approval",
                        true));
        configurationService.saveTransitionRules(
                workspace.getId(),
                project.getId(),
                requester.getId(),
                transition.getId(),
                new WorkflowTransitionRulesRequest(
                        List.of(),
                        List.of(),
                        List.of(),
                        false,
                        false,
                        false,
                        List.of(
                                new WorkflowApprovalStageRequest(
                                        1, "Team review", null, approver.getId()),
                                new WorkflowApprovalStageRequest(
                                        2, "Owner review", "OWNER", null)
                        )
                )
        );

        Issue issue = new Issue(
                project.getId(),
                1L,
                "Requires approval",
                null,
                "TASK",
                "OPEN",
                "MEDIUM",
                requester.getId(),
                null);
        issue.assignWorkflowStatus(open);
        Issue savedIssue = issueRepository.saveAndFlush(issue);

        WorkflowApprovalRunResponse pending = approvalService.requestApproval(
                workspace.getId(),
                project.getId(),
                savedIssue.getId(),
                transition.getId(),
                requester.getId());
        assertEquals("PENDING", pending.status());
        assertEquals("PENDING", pending.steps().get(0).status());
        assertFalse(pending.steps().get(0).canCurrentUserAct());
        assertTrue(runRepository.existsByIssueIdAndStatus(savedIssue.getId(), "PENDING"));

        ResponseStatusException bypass = assertThrows(
                ResponseStatusException.class,
                () -> issueService.changeIssueStatus(
                        workspace.getId(),
                        project.getId(),
                        savedIssue.getId(),
                        requester.getId(),
                        new ChangeIssueStatusRequest("DONE")));
        assertEquals(HttpStatus.CONFLICT, bypass.getStatusCode());

        ResponseStatusException wrongApprover = assertThrows(
                ResponseStatusException.class,
                () -> approvalService.approve(
                        workspace.getId(),
                        project.getId(),
                        savedIssue.getId(),
                        pending.id(),
                        requester.getId(),
                        new WorkflowApprovalActionRequest("Not assigned")));
        assertEquals(HttpStatus.FORBIDDEN, wrongApprover.getStatusCode());

        WorkflowApprovalRunResponse secondStage = approvalService.approve(
                workspace.getId(),
                project.getId(),
                savedIssue.getId(),
                pending.id(),
                approver.getId(),
                new WorkflowApprovalActionRequest("Reviewed and accepted"));

        assertEquals("PENDING", secondStage.status());
        assertEquals(2, secondStage.currentStageOrder());
        assertEquals("APPROVED", secondStage.steps().get(0).status());
        assertEquals("PENDING", secondStage.steps().get(1).status());
        assertFalse(secondStage.steps().get(1).canCurrentUserAct());

        WorkflowApprovalRunResponse completed = approvalService.approve(
                workspace.getId(),
                project.getId(),
                savedIssue.getId(),
                pending.id(),
                requester.getId(),
                new WorkflowApprovalActionRequest("Owner approved"));

        assertEquals("APPROVED", completed.status());
        assertEquals("APPROVED", completed.steps().get(0).status());
        assertEquals("Reviewed and accepted", completed.steps().get(0).comment());
        assertNotNull(completed.steps().get(0).actedAt());
        assertEquals("APPROVED", completed.steps().get(1).status());
        assertEquals("DONE", issueRepository.findById(savedIssue.getId()).orElseThrow().getStatus());
        assertFalse(runRepository.existsByIssueIdAndStatus(savedIssue.getId(), "PENDING"));
    }

    @Test
    void rejectionRequiresCommentAndPersistsAuditOutcome() {
        ApprovalFixture fixture = createSingleApprovalFixture();
        WorkflowApprovalRunResponse pending = approvalService.requestApproval(
                fixture.workspace().getId(),
                fixture.project().getId(),
                fixture.issue().getId(),
                fixture.transition().getId(),
                fixture.requester().getId());

        ResponseStatusException noComment = assertThrows(
                ResponseStatusException.class,
                () -> approvalService.reject(
                        fixture.workspace().getId(),
                        fixture.project().getId(),
                        fixture.issue().getId(),
                        pending.id(),
                        fixture.approver().getId(),
                        new WorkflowApprovalActionRequest("  ")));
        assertEquals(HttpStatus.BAD_REQUEST, noComment.getStatusCode());

        WorkflowApprovalRunResponse rejected = approvalService.reject(
                fixture.workspace().getId(),
                fixture.project().getId(),
                fixture.issue().getId(),
                pending.id(),
                fixture.approver().getId(),
                new WorkflowApprovalActionRequest("Needs more detail"));

        assertEquals("REJECTED", rejected.status());
        assertEquals("REJECTED", rejected.steps().get(0).status());
        assertNotNull(rejected.steps().get(0).actedAt());
        assertEquals("OPEN", issueRepository.findById(fixture.issue().getId())
                .orElseThrow().getStatus());
    }

    private ApprovalFixture createSingleApprovalFixture() {
        Workspace workspace = workspaceRepository.save(new Workspace("Rejection integration"));
        User requester = userRepository.save(new User(
                "Rejection Requester",
                "rejection-requester-" + System.nanoTime() + "@example.test",
                "test-hash"));
        User approver = userRepository.save(new User(
                "Rejection Approver",
                "rejection-approver-" + System.nanoTime() + "@example.test",
                "test-hash"));
        membershipRepository.save(new WorkspaceMembership(
                workspace.getId(), requester.getId(), "OWNER"));
        membershipRepository.save(new WorkspaceMembership(
                workspace.getId(), approver.getId(), "MEMBER"));

        Project project = projectRepository.save(new Project(
                workspace.getId(),
                "Rejection project",
                "RJ" + Math.abs(System.nanoTime() % 100000),
                null,
                requester.getId()));
        ProjectWorkflow workflow = workflowRepository.save(
                new ProjectWorkflow(project.getId(), "Rejection workflow", true));
        WorkflowStatus open = statusRepository.save(new WorkflowStatus(
                workflow.getId(), "OPEN", "Open", "TODO", 1, true, true));
        WorkflowStatus done = statusRepository.save(new WorkflowStatus(
                workflow.getId(), "DONE", "Done", "DONE", 2, false, true));
        WorkflowTransition transition = transitionRepository.save(
                new WorkflowTransition(
                        workflow.getId(),
                        open.getId(),
                        done.getId(),
                        "Complete with approval",
                        true));
        configurationService.saveTransitionRules(
                workspace.getId(),
                project.getId(),
                requester.getId(),
                transition.getId(),
                new WorkflowTransitionRulesRequest(
                        List.of(),
                        List.of(),
                        List.of(),
                        false,
                        false,
                        false,
                        List.of(new WorkflowApprovalStageRequest(
                                1, "Team review", null, approver.getId()))
                )
        );

        Issue issue = new Issue(
                project.getId(),
        1L,
                "Must be reviewed",
                null,
                "TASK",
                "OPEN",
                "MEDIUM",
                requester.getId(),
                null);
        issue.assignWorkflowStatus(open);
        issue = issueRepository.saveAndFlush(issue);
        return new ApprovalFixture(workspace, requester, approver, project, transition, issue);
    }

    private record ApprovalFixture(
            Workspace workspace,
            User requester,
            User approver,
            Project project,
            WorkflowTransition transition,
            Issue issue) {
    }
}
