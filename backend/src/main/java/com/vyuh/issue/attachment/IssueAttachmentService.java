package com.vyuh.issue.attachment;

import com.vyuh.issue.Issue;
import com.vyuh.issue.IssueRepository;
import com.vyuh.issue.comment.IssueComment;
import com.vyuh.issue.comment.IssueCommentRepository;
import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
public class IssueAttachmentService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(IssueAttachmentService.class);
    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;
    private static final String OCTET_STREAM = "application/octet-stream";

    private final IssueAttachmentRepository attachmentRepository;
    private final IssueRepository issueRepository;
    private final IssueCommentRepository commentRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final EntityManager entityManager;
    private final Path storageRoot;

    public IssueAttachmentService(
            IssueAttachmentRepository attachmentRepository,
            IssueRepository issueRepository,
            IssueCommentRepository commentRepository,
            ProjectRepository projectRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            UserRepository userRepository,
            EntityManager entityManager,
            @Value("${vyuh.attachments.storage-dir:${user.dir}/uploads/issues}")
            String storageDirectory) {
        this.attachmentRepository = attachmentRepository;
        this.issueRepository = issueRepository;
        this.commentRepository = commentRepository;
        this.projectRepository = projectRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.entityManager = entityManager;
        this.storageRoot = Paths.get(storageDirectory)
                .toAbsolutePath()
                .normalize();
    }

    @Transactional(readOnly = true)
    public List<IssueAttachmentResponse> listAttachments(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId) {
        validateIssueAccess(workspaceId, projectId, issueId, userId);
        return attachmentRepository
                .findAllByIssueIdAndCommentIdIsNullOrderByCreatedAtDesc(issueId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<IssueAttachmentResponse> listCommentAttachments(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long userId) {
        validateCommentAccess(
                workspaceId, projectId, issueId, commentId, userId);
        return attachmentRepository.findAllByCommentIdOrderByCreatedAtDesc(
                        commentId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public IssueAttachmentResponse uploadAttachment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId,
            MultipartFile file) {
        return uploadAttachment(
                workspaceId, projectId, issueId, null, userId, file);
    }

    @Transactional
    public IssueAttachmentResponse uploadCommentAttachment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long userId,
            MultipartFile file) {
        return uploadAttachment(
                workspaceId, projectId, issueId, commentId, userId, file);
    }

    private IssueAttachmentResponse uploadAttachment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long userId,
            MultipartFile file) {
        if (commentId == null) {
            validateIssueAccess(workspaceId, projectId, issueId, userId);
        } else {
            validateCommentAccess(
                    workspaceId, projectId, issueId, commentId, userId);
        }

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Attachment file is required");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Attachment file is too large. Maximum size is 10 MB.");
        }

        String originalName = sanitizeFileName(file.getOriginalFilename());
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Attachment file could not be read",
                    exception);
        }
        if (content.length == 0 || content.length > MAX_FILE_SIZE_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Attachment file size is invalid");
        }
        String contentType = validateFileContent(
                originalName, file.getContentType(), content);

        String storedFileName = UUID.randomUUID().toString()
                + extensionOf(originalName);
        Path targetPath = storageRoot.resolve(storedFileName).normalize();
        if (!targetPath.startsWith(storageRoot)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid attachment file name");
        }

        try {
            Files.createDirectories(storageRoot);
            Files.write(
                    targetPath,
                    content,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not save attachment",
                    exception);
        }

        try {
            IssueAttachment attachment = attachmentRepository.saveAndFlush(
                    new IssueAttachment(
                            issueId,
                            commentId,
                            workspaceId,
                            userId,
                            originalName,
                            storedFileName,
                            contentType,
                            content.length,
                            targetPath.toString()));
            entityManager.refresh(attachment);
            return toResponse(attachment);
        } catch (RuntimeException exception) {
            try {
                Files.deleteIfExists(targetPath);
            } catch (IOException cleanupException) {
                LOGGER.error(
                        "Could not clean up attachment after persistence failure",
                        cleanupException);
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public byte[] downloadAttachment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long attachmentId,
            Long userId) {
        IssueAttachment attachment = getAttachment(
                workspaceId, projectId, issueId, attachmentId, userId);
        Path targetPath = resolveStoragePath(attachment);
        try {
            if (!Files.isRegularFile(targetPath)
                    || Files.isSymbolicLink(targetPath)) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Attachment not found");
            }
            return Files.readAllBytes(targetPath);
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Attachment file could not be read",
                    exception);
        }
    }

    @Transactional(readOnly = true)
    public byte[] downloadCommentAttachment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long attachmentId,
            Long userId) {
        requireCommentAttachment(
                workspaceId, projectId, issueId, commentId, attachmentId, userId);
        return downloadAttachment(
                workspaceId, projectId, issueId, attachmentId, userId);
    }

    @Transactional(readOnly = true)
    public IssueAttachment getAttachment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long attachmentId,
            Long userId) {
        validateIssueAccess(workspaceId, projectId, issueId, userId);
        IssueAttachment attachment = attachmentRepository
                .findByIdAndIssueId(attachmentId, issueId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Attachment not found"));
        if (!Objects.equals(attachment.getWorkspaceId(), workspaceId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Attachment not found");
        }
        return attachment;
    }

    @Transactional
    public void deleteAttachment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long attachmentId,
            Long userId) {
        IssueAttachment attachment = getAttachment(
                workspaceId, projectId, issueId, attachmentId, userId);
        if (!Objects.equals(attachment.getUploaderId(), userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the uploader can delete this attachment");
        }

        deleteStoredAttachment(attachment);
    }

    private void deleteStoredAttachment(IssueAttachment attachment) {
        Path targetPath = resolveStoragePath(attachment);
        try {
            Files.deleteIfExists(targetPath);
        } catch (IOException exception) {
            LOGGER.error(
                    "Could not delete attachment file id={}",
                    attachment.getId(), 
                    exception);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not delete attachment",
                    exception);
        }
        attachmentRepository.delete(attachment);
    }

    @Transactional
    public void deleteCommentAttachment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long attachmentId,
            Long userId) {
        requireCommentAttachment(
                workspaceId, projectId, issueId, commentId, attachmentId, userId);
        deleteAttachment(
                workspaceId, projectId, issueId, attachmentId, userId);
    }

    @Transactional
    public void deleteCommentAttachments(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long userId) {
        validateCommentAccess(
                workspaceId, projectId, issueId, commentId, userId);
        for (IssueAttachment attachment :
                attachmentRepository.findAllByCommentIdOrderByCreatedAtDesc(
                        commentId)) {
            deleteStoredAttachment(attachment);
        }
    }

    @Transactional(readOnly = true)
    public IssueAttachment getCommentAttachment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long attachmentId,
            Long userId) {
        return requireCommentAttachment(
                workspaceId, projectId, issueId, commentId, attachmentId, userId);
    }

    private IssueAttachment requireCommentAttachment(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long attachmentId,
            Long userId) {
        validateCommentAccess(
                workspaceId, projectId, issueId, commentId, userId);
        IssueAttachment attachment = getAttachment(
                workspaceId, projectId, issueId, attachmentId, userId);
        if (!Objects.equals(attachment.getCommentId(), commentId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Attachment not found");
        }
        return attachment;
    }

    private Issue validateCommentAccess(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long commentId,
            Long userId) {
        Issue issue = validateIssueAccess(
                workspaceId, projectId, issueId, userId);
        commentRepository.findByIdAndIssueId(commentId, issueId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Comment not found"));
        return issue;
    }

    private Issue validateIssueAccess(
            Long workspaceId,
            Long projectId,
            Long issueId,
            Long userId) {
        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(
                        workspaceId, userId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Workspace not found");
        }
        projectRepository.findByIdAndWorkspaceId(projectId, workspaceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));
        return issueRepository.findByIdAndProjectId(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Issue not found"));
    }

    private IssueAttachmentResponse toResponse(IssueAttachment attachment) {
        User uploader = userRepository.findById(attachment.getUploaderId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Attachment references a missing user"));
        Issue issue = issueRepository.findById(attachment.getIssueId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Attachment references a missing issue"));

        String downloadUrl = "/api/workspaces/"
                + attachment.getWorkspaceId()
                + "/projects/" + issue.getProjectId()
                + "/issues/" + attachment.getIssueId()
                + "/attachments/" + attachment.getId() + "/download";

        return new IssueAttachmentResponse(
                attachment.getId(),
                attachment.getIssueId(),
                attachment.getCommentId(),
                attachment.getUploaderId(),
                uploader.getFullName(),
                attachment.getOriginalFileName(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.getCreatedAt(),
                downloadUrl);
    }

    private Path resolveStoragePath(IssueAttachment attachment) {
        Path targetPath = Paths.get(attachment.getStoragePath())
                .toAbsolutePath()
                .normalize();
        if (!targetPath.startsWith(storageRoot)
                || !Objects.equals(
                        targetPath.getFileName().toString(),
                        attachment.getStoredFileName())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Attachment not found");
        }
        return targetPath;
    }

    private String sanitizeFileName(String originalName) {
        String sanitized = originalName == null
                ? "attachment"
                : originalName.trim().replace('\\', '/');
        int slashIndex = sanitized.lastIndexOf('/');
        if (slashIndex >= 0) {
            sanitized = sanitized.substring(slashIndex + 1);
        }
        sanitized = sanitized.replaceAll("[^A-Za-z0-9_.-]", "_");
        if (sanitized.isBlank() || sanitized.equals(".")
                || sanitized.equals("..")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Attachment file name is invalid");
        }
        if (sanitized.length() > 200) {
            sanitized = sanitized.substring(sanitized.length() - 200);
        }
        return sanitized;
    }

    private String validateFileContent(
            String fileName,
            String suppliedContentType,
            byte[] content) {
        String extension = extensionOf(fileName);
        String clientType = suppliedContentType == null
                ? OCTET_STREAM
                : suppliedContentType.toLowerCase(Locale.ROOT)
                        .split(";", 2)[0].trim();

        String expectedType;
        boolean valid;
        switch (extension) {
            case ".png" -> {
                expectedType = "image/png";
                valid = startsWith(content, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a);
            }
            case ".jpg", ".jpeg" -> {
                expectedType = "image/jpeg";
                valid = startsWith(content, 0xff, 0xd8, 0xff);
            }
            case ".gif" -> {
                expectedType = "image/gif";
                valid = startsWithAscii(content, "GIF87a")
                        || startsWithAscii(content, "GIF89a");
            }
            case ".webp" -> {
                expectedType = "image/webp";
                valid = content.length >= 12
                        && startsWithAscii(content, "RIFF")
                        && asciiAt(content, 8, "WEBP");
            }
            case ".pdf" -> {
                expectedType = "application/pdf";
                valid = startsWithAscii(content, "%PDF-");
            }
            case ".xlsx" -> {
                expectedType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                valid = startsWith(content, 0x50, 0x4b, 0x03, 0x04);
            }
            case ".xls" -> {
                expectedType = "application/vnd.ms-excel";
                valid = startsWith(
                        content, 0xd0, 0xcf, 0x11, 0xe0, 0xa1, 0xb1, 0x1a, 0xe1);
            }
            case ".txt" -> {
                expectedType = "text/plain";
                valid = isUtf8Text(content);
            }
            case ".csv" -> {
                expectedType = "text/csv";
                valid = isUtf8Text(content);
            }
            case ".json" -> {
                expectedType = "application/json";
                valid = isUtf8Text(content);
            }
            case ".xml" -> {
                expectedType = "application/xml";
                valid = isUtf8Text(content);
            }
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Supported attachments are PNG, JPEG, GIF, WebP, PDF, XLS, XLSX, TXT, CSV, JSON, and XML");
        }

        if (!valid || (!clientType.equals(OCTET_STREAM)
                && !clientType.equals(expectedType)
                && !(extension.equals(".xml") && clientType.equals("text/xml"))
                && !(extension.equals(".csv") && clientType.equals("text/plain")))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Attachment file type does not match its content");
        }
        return expectedType;
    }

    private String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0) {
            return "";
        }
        return fileName.substring(dot).toLowerCase(Locale.ROOT);
    }

    private boolean startsWith(byte[] bytes, int... expected) {
        if (bytes.length < expected.length) {
            return false;
        }
        for (int index = 0; index < expected.length; index++) {
            if ((bytes[index] & 0xff) != expected[index]) {
                return false;
            }
        }
        return true;
    }

    private boolean startsWithAscii(byte[] bytes, String expected) {
        return asciiAt(bytes, 0, expected);
    }

    private boolean asciiAt(byte[] bytes, int offset, String expected) {
        if (bytes.length < offset + expected.length()) {
            return false;
        }
        for (int index = 0; index < expected.length(); index++) {
            if (bytes[offset + index] != (byte) expected.charAt(index)) {
                return false;
            }
        }
        return true;
    }

    private boolean isUtf8Text(byte[] content) {
        for (byte value : content) {
            if (value == 0) {
                return false;
            }
        }
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content));
            return true;
        } catch (CharacterCodingException exception) {
            return false;
        }
    }
}
