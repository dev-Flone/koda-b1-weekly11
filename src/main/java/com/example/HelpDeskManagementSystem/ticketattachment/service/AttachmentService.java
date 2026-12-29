package com.example.HelpDeskManagementSystem.ticketattachment.service;


import com.example.HelpDeskManagementSystem.ticketattachment.dto.AttachmentDownload;
import com.example.HelpDeskManagementSystem.ticketattachment.dto.AttachmentResponse;
import com.example.HelpDeskManagementSystem.ticketattachment.repository.AttachmentRepository;
import com.example.HelpDeskManagementSystem.ticketattachment.validation.AttachmentValidator;
import com.example.HelpDeskManagementSystem.ticketcomment.entity.TicketCommentEntity;
import com.example.HelpDeskManagementSystem.ticketcomment.repository.TicketCommentRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.HelpDeskManagementSystem.ticketattachment.entity.TicketAttachmentEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.service.TicketService;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AttachmentService {

    private final AttachmentRepository attachmentRepository;
    private final TicketCommentRepository commentRepository;
    private final TicketService ticketService;
    private final AttachmentValidator validator;
    private final Path attachmentStoragePath;

    @Transactional
    public AttachmentResponse upload(Long ticketId, MultipartFile file) throws IOException {
        TicketEntity ticket = ticketService.findTicket(ticketId);
        UserEntity uploader = ticketService.getCurrentActor();
        ticketService.requireTicketAccess(uploader, ticket);
        return store(ticket, null, uploader, file);
    }

    @Transactional
    public AttachmentResponse uploadForComment(Long ticketId, Long commentId, MultipartFile file) throws IOException {
        TicketEntity ticket = ticketService.findTicket(ticketId);
        UserEntity uploader = ticketService.getCurrentActor();
        ticketService.requireTicketAccess(uploader, ticket);

        TicketCommentEntity comment = commentRepository.findById(commentId)
                .filter(candidate -> candidate.getTicket().getId().equals(ticketId))
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));

        if (comment.isInternal() && hasRole(uploader, "REQUESTER")
                && !hasRole(uploader, "AGENT", "SUPERVISOR", "ADMIN")) {
            throw new AccessDeniedException("Requester cannot attach files to an internal note");
        }

        return store(ticket, comment, uploader, file);
    }

    private AttachmentResponse store(TicketEntity ticket, TicketCommentEntity comment,
            UserEntity uploader, MultipartFile file) throws IOException {

        validator.validate(file);

        String originalFilename = file.getOriginalFilename().trim();
        String extension = getExtension(originalFilename);
        String storeFilename = UUID.randomUUID() + "." + extension;

        Path targetPath = attachmentStoragePath.resolve(storeFilename).normalize();

        if (!targetPath.startsWith(attachmentStoragePath))
            throw new IllegalArgumentException("Invalid attachment path");

        try {
            try (var inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath);
            }

            TicketAttachmentEntity attachment = new TicketAttachmentEntity();

            attachment.setTicket(ticket);
            attachment.setComment(comment);
            attachment.setUploadedBy(uploader);
            attachment.setOriginalFilename(originalFilename);
            attachment.setStoredFilename(storeFilename);
            attachment.setStoragePath(targetPath.toString());
            attachment.setContentType(validator.detectMimeType(file));
            attachment.setFileExtension(extension);
            attachment.setFileSize(file.getSize());

            TicketAttachmentEntity saved = attachmentRepository.saveAndFlush(attachment);

            return toResponse(saved);

        } catch (IOException | RuntimeException exception) {

            try {
                Files.deleteIfExists(targetPath);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> findByTicketId(Long ticketId) {

        TicketEntity ticket = ticketService.findTicket(ticketId);
        ticketService.requireTicketAccess(ticketService.getCurrentActor(), ticket);

        return attachmentRepository.findByTicket_Id(ticketId)
                .stream()
                .filter(attachment -> attachment.getComment() == null
                        || !attachment.getComment().isInternal()
                        || hasRole(ticketService.getCurrentActor(), "AGENT", "SUPERVISOR", "ADMIN"))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AttachmentDownload download(Long attachmentId) {

        TicketAttachmentEntity attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));
        UserEntity actor = ticketService.getCurrentActor();
        ticketService.requireTicketAccess(actor, attachment.getTicket());
        requireCommentVisibility(actor, attachment);

        Path filePath = Path.of(attachment.getStoragePath()).toAbsolutePath().normalize();

        if (!filePath.startsWith(attachmentStoragePath))
            throw new IllegalStateException("Invalid attachment storage path");

        Resource resource = new FileSystemResource(filePath);

        if (!resource.exists() || !resource.isReadable())
            throw new ResourceNotFoundException("Attachment file not found");

        String contentType = attachment.getContentType();

        if (contentType == null || contentType.isBlank()) {
            contentType = "application/octet-stream";
        }

        return new AttachmentDownload(
                resource,
                attachment.getOriginalFilename(),
                contentType,
                attachment.getFileSize());
    }

    @Transactional
    public void delete(Long attachmentId) throws IOException {

        TicketAttachmentEntity attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Attachment not found"));
        UserEntity actor = ticketService.getCurrentActor();
        ticketService.requireTicketAccess(actor, attachment.getTicket());
        requireCommentVisibility(actor, attachment);

        if (!attachment.getUploadedBy().getId().equals(actor.getId()) && !hasRole(actor, "ADMIN"))
            throw new AccessDeniedException("Only the uploader or an administrator can delete this attachment");

        Path filePath = Path.of(attachment.getStoragePath()).toAbsolutePath().normalize();

        if (!filePath.startsWith(attachmentStoragePath))
            throw new IllegalStateException("Invlid attachment storage path");

        Files.deleteIfExists(filePath);

        attachmentRepository.delete(attachment);
    }

    // Helper
    private void requireCommentVisibility(UserEntity actor, TicketAttachmentEntity attachment) {
        if (attachment.getComment() != null
                && attachment.getComment().isInternal()
                && hasRole(actor, "REQUESTER")
                && !hasRole(actor, "AGENT", "SUPERVISOR", "ADMIN")) {
            throw new AccessDeniedException("This attachment belongs to an internal note");
        }
    }

    private boolean hasRole(UserEntity user, String... roleCodes) {
        return user.getRoles().stream()
                .anyMatch(role -> Arrays.stream(roleCodes)
                        .anyMatch(code -> code.equalsIgnoreCase(role.getCode())));
    }

    private AttachmentResponse toResponse(TicketAttachmentEntity attachment) {

        return new AttachmentResponse(
                attachment.getId(),
                attachment.getTicket().getId(),
                attachment.getOriginalFilename(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.getCreatedAt());
    }

    private String getExtension(String filename) {

        int lastDot = filename.lastIndexOf(".");

        return filename.substring(lastDot + 1).toLowerCase();
    }
}
