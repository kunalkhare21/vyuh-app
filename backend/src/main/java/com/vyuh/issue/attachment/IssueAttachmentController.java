package com.vyuh.issue.attachment;

import com.vyuh.platformadmin.RequiresModule;
import com.vyuh.user.User;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/workspaces/{workspaceId}/projects/{projectId}/issues/{issueId}")
@RequiresModule("tasks")
public class IssueAttachmentController {

    private final IssueAttachmentService attachmentService;

    public IssueAttachmentController(IssueAttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @GetMapping("/attachments")
    public List<IssueAttachmentResponse> listAttachments(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @AuthenticationPrincipal User user) {
        return attachmentService.listAttachments(workspaceId, projectId, issueId, user.getId());
    }

    @PostMapping(value = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public IssueAttachmentResponse uploadAttachment(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User user) {
        return attachmentService.uploadAttachment(workspaceId, projectId, issueId, user.getId(), file);
    }

    @GetMapping("/attachments/{attachmentId}/download")
    public ResponseEntity<byte[]> downloadAttachment(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long attachmentId,
            @AuthenticationPrincipal User user) {
        byte[] data = attachmentService.downloadAttachment(workspaceId, projectId, issueId, attachmentId, user.getId());
        IssueAttachment attachment = attachmentService.getAttachment(workspaceId, projectId, issueId, attachmentId, user.getId());
        return fileResponse(data, attachment);
    }

    @DeleteMapping("/attachments/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAttachment(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long attachmentId,
            @AuthenticationPrincipal User user) {
        attachmentService.deleteAttachment(workspaceId, projectId, issueId, attachmentId, user.getId());
    }

    @GetMapping("/comments/{commentId}/attachments")
    public List<IssueAttachmentResponse> listCommentAttachments(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long commentId,
            @AuthenticationPrincipal User user) {
        return attachmentService.listCommentAttachments(
                workspaceId, projectId, issueId, commentId, user.getId());
    }

    @PostMapping(
            value = "/comments/{commentId}/attachments",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public IssueAttachmentResponse uploadCommentAttachment(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long commentId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User user) {
        return attachmentService.uploadCommentAttachment(
                workspaceId, projectId, issueId, commentId, user.getId(), file);
    }

    @GetMapping(
            "/comments/{commentId}/attachments/{attachmentId}/download")
    public ResponseEntity<byte[]> downloadCommentAttachment(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long commentId,
            @PathVariable Long attachmentId,
            @AuthenticationPrincipal User user) {
        byte[] data = attachmentService.downloadCommentAttachment(
                workspaceId, projectId, issueId, commentId,
                attachmentId, user.getId());
        IssueAttachment attachment = attachmentService.getCommentAttachment(
                workspaceId, projectId, issueId, commentId,
                attachmentId, user.getId());
        return fileResponse(data, attachment);
    }

    @DeleteMapping("/comments/{commentId}/attachments/{attachmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCommentAttachment(
            @PathVariable Long workspaceId,
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @PathVariable Long commentId,
            @PathVariable Long attachmentId,
            @AuthenticationPrincipal User user) {
        attachmentService.deleteCommentAttachment(
                workspaceId, projectId, issueId, commentId,
                attachmentId, user.getId());
    }

    private ResponseEntity<byte[]> fileResponse(
            byte[] data,
            IssueAttachment attachment) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(attachment.getContentType()));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(attachment.getOriginalFileName(), StandardCharsets.UTF_8)
                .build());
        headers.set("X-Content-Type-Options", "nosniff");
        headers.setCacheControl("no-store");
        return new ResponseEntity<>(data, headers, HttpStatus.OK);
    }
}
