package com.vyuh.project.attachment;

import com.vyuh.project.ProjectRepository;
import com.vyuh.user.User;
import com.vyuh.user.UserRepository;
import com.vyuh.workspace.WorkspaceMembershipRepository;
import com.vyuh.workspace.WorkspaceRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ProjectAttachmentService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;

    private final ProjectAttachmentRepository attachmentRepository;
    private final ProjectRepository projectRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final Path storageRoot;

    public ProjectAttachmentService(
            ProjectAttachmentRepository attachmentRepository,
            ProjectRepository projectRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMembershipRepository membershipRepository,
            UserRepository userRepository,
            @Value("${vyuh.attachments.storage-dir:${user.dir}/uploads/issues}") String storageDirectory) {
        this.attachmentRepository = attachmentRepository;
        this.projectRepository = projectRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.storageRoot = Paths.get(storageDirectory).toAbsolutePath().normalize().resolve("projects");
    }

    @Transactional(readOnly = true)
    public List<ProjectAttachmentResponse> listAttachments(Long workspaceId, Long projectId, Long userId) {
        requireAccess(workspaceId, projectId, userId);
        return attachmentRepository.findAllByProjectIdOrderByCreatedAtDesc(projectId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProjectAttachmentResponse uploadAttachment(
            Long workspaceId,
            Long projectId,
            Long userId,
            MultipartFile file) {
        requireAccess(workspaceId, projectId, userId);
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File is required");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "File exceeds 10 MB limit");
        }

        String originalName = Paths.get(file.getOriginalFilename() == null ? "attachment" : file.getOriginalFilename())
                .getFileName().toString().replaceAll("[\\r\\n]", "_");
        if (originalName.isBlank()) originalName = "attachment";
        String contentType = file.getContentType() == null || file.getContentType().isBlank()
                ? "application/octet-stream"
                : file.getContentType();

        String storedName = UUID.randomUUID() + "_" + originalName.replaceAll("[^A-Za-z0-9._-]", "_");
        Path projectDir = storageRoot.resolve("project-" + projectId).normalize();
        Path target = projectDir.resolve(storedName).normalize();
        if (!target.startsWith(storageRoot)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file path");
        }

        try {
            Files.createDirectories(projectDir);
            Files.write(target, file.getBytes(), StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store file");
        }

        ProjectAttachment saved = attachmentRepository.save(new ProjectAttachment(
                projectId,
                userId,
                originalName,
                contentType,
                file.getSize(),
                target.toString()
        ));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public DownloadedAttachment download(Long workspaceId, Long projectId, Long attachmentId, Long userId) {
        requireAccess(workspaceId, projectId, userId);
        ProjectAttachment attachment = attachmentRepository.findByIdAndProjectId(attachmentId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found"));

        Path path = Paths.get(attachment.getStoragePath()).toAbsolutePath().normalize();
        if (!path.startsWith(storageRoot) || !Files.exists(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment file not found");
        }

        try {
            return new DownloadedAttachment(
                    attachment.getFileName(),
                    attachment.getContentType(),
                    Files.readAllBytes(path)
            );
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read attachment");
        }
    }

    @Transactional
    public void deleteAttachment(Long workspaceId, Long projectId, Long attachmentId, Long userId) {
        requireAccess(workspaceId, projectId, userId);
        ProjectAttachment attachment = attachmentRepository.findByIdAndProjectId(attachmentId, projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found"));

        Path path = Paths.get(attachment.getStoragePath()).toAbsolutePath().normalize();
        attachmentRepository.delete(attachment);
        if (path.startsWith(storageRoot)) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
            }
        }
    }

    private void requireAccess(Long workspaceId, Long projectId, Long userId) {
        if (!workspaceRepository.existsById(workspaceId)
                || !membershipRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found");
        }
        if (projectRepository.findByIdAndWorkspaceId(projectId, workspaceId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found");
        }
    }

    private ProjectAttachmentResponse toResponse(ProjectAttachment attachment) {
        User uploader = userRepository.findById(attachment.getUploadedBy()).orElse(null);
        return new ProjectAttachmentResponse(
                attachment.getId(),
                attachment.getProjectId(),
                attachment.getUploadedBy(),
                uploader == null ? "Unknown" : uploader.getFullName(),
                attachment.getFileName(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.getCreatedAt()
        );
    }

    public record ProjectAttachmentResponse(
            Long id,
            Long projectId,
            Long uploadedBy,
            String uploaderName,
            String fileName,
            String contentType,
            long fileSize,
            Instant createdAt
    ) {}

    public record DownloadedAttachment(
            String fileName,
            String contentType,
            byte[] content
    ) {}
}
