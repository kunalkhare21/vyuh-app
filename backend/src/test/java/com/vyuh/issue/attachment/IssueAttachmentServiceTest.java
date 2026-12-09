package com.vyuh.issue.attachment;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.comment.IssueCommentRepository;
import com.vyuh.project.Project;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IssueAttachmentServiceTest {

    private static final Long WORKSPACE_ID = 10L;
    private static final Long PROJECT_ID = 20L;
    private static final Long ISSUE_ID = 30L;
    private static final Long USER_ID = 40L;

    @Mock private IssueAttachmentRepository attachmentRepository;
    @Mock private IssueRepository issueRepository;
    @Mock private IssueCommentRepository commentRepository;
    @Mock private ProjectRepository projectRepository;
    @Mock private WorkspaceRepository workspaceRepository;
    @Mock private WorkspaceMembershipRepository membershipRepository;
    @Mock private UserRepository userRepository;
    @Mock private EntityManager entityManager;

    @TempDir Path tempDir;

    private IssueAttachmentService service;
    private Issue issue;

    @BeforeEach
    void setUp() {
        service = new IssueAttachmentService(
                attachmentRepository,
                issueRepository,
                commentRepository,
                projectRepository,
                workspaceRepository,
                membershipRepository,
                userRepository,
                entityManager,
                tempDir.toString());

        issue = new Issue(
                PROJECT_ID, 1L, "Attachment test", null, "TASK", "OPEN",
                "MEDIUM", USER_ID, null);
        ReflectionTestUtils.setField(issue, "id", ISSUE_ID);
        when(workspaceRepository.existsById(WORKSPACE_ID)).thenReturn(true);
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                WORKSPACE_ID, USER_ID)).thenReturn(true);
        lenient().when(projectRepository.findByIdAndWorkspaceId(PROJECT_ID, WORKSPACE_ID))
                .thenReturn(Optional.of(new Project(
                        WORKSPACE_ID, "Test project", "TEST", null, USER_ID)));
        lenient().when(issueRepository.findByIdAndProjectId(ISSUE_ID, PROJECT_ID))
                .thenReturn(Optional.of(issue));
    }

    @Test
    void rejectsImageWithMismatchedContentSignature() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "photo.png",
                "image/png",
                "not a PNG".getBytes(StandardCharsets.UTF_8));

        assertThrows(ResponseStatusException.class, () ->
                service.uploadAttachment(
                        WORKSPACE_ID, PROJECT_ID, ISSUE_ID, USER_ID, file));

        verifyNoInteractions(attachmentRepository);
    }

    @Test
    void storesValidTextAttachmentPrivatelyAndReturnsSafeMetadata() throws java.io.IOException {
        byte[] content = "A work note".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", content);
        when(attachmentRepository.saveAndFlush(any(IssueAttachment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        User user = new User("Test User", "test@example.com", "hash");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(issueRepository.findById(ISSUE_ID)).thenReturn(Optional.of(issue));

        IssueAttachmentResponse response = service.uploadAttachment(
                WORKSPACE_ID, PROJECT_ID, ISSUE_ID, USER_ID, file);

        assertEquals("notes.txt", response.fileName());
        assertEquals("text/plain", response.contentType());
        assertEquals((long) content.length, response.fileSize());
        try (var files = java.nio.file.Files.list(tempDir)) {
            assertTrue(files.findAny().isPresent());
        }
        verify(entityManager).refresh(any(IssueAttachment.class));
    }

    @Test
    void rejectsCrossWorkspaceUploadBeforeWritingFile() {
        when(membershipRepository.existsByWorkspaceIdAndUserId(
                WORKSPACE_ID, USER_ID)).thenReturn(false);
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "note".getBytes(StandardCharsets.UTF_8));

        assertThrows(ResponseStatusException.class, () ->
                service.uploadAttachment(
                        WORKSPACE_ID, PROJECT_ID, ISSUE_ID, USER_ID, file));

        assertFalse(java.nio.file.Files.exists(tempDir.resolve("notes.txt")));
        verifyNoInteractions(attachmentRepository);
    }
}
