package com.vyuh.project.attachment;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.project.attachment.ProjectAttachmentService.DownloadedAttachment;
import com.vyuh.project.attachment.ProjectAttachmentService.ProjectAttachmentResponse;
import com.vyuh.user.User;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/projects/{projectId}/attachments")
@RequiresModule("projects")
public class ProjectAttachmentController {

    private final ProjectAttachmentService attachmentService;

    public ProjectAttachmentController(ProjectAttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @GetMapping
    public List<ProjectAttachmentResponse> list(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user) {
        return attachmentService.listAttachments(workspaceId, projectId, user.getId());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectAttachmentResponse upload(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal User user,
            @RequestParam("file") MultipartFile file) {
        return attachmentService.uploadAttachment(workspaceId, projectId, user.getId(), file);
    }

    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<byte[]> download(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long attachmentId,
            @AuthenticationPrincipal User user) {
        DownloadedAttachment downloaded = attachmentService.download(
                workspaceId, projectId, attachmentId, user.getId());

        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(downloaded.contentType());
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(downloaded.fileName(), StandardCharsets.UTF_8)
                .build());
        headers.add("X-Content-Type-Options", "nosniff");
        headers.setCacheControl("no-store");
        return ResponseEntity.ok()
                .headers(headers)
                .contentType(mediaType)
                .body(downloaded.content());
    }

    @DeleteMapping("/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long attachmentId,
            @AuthenticationPrincipal User user) {
        attachmentService.deleteAttachment(workspaceId, projectId, attachmentId, user.getId());
    }
}
