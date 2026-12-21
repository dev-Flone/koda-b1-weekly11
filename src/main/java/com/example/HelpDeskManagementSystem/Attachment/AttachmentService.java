package com.example.HelpDeskManagementSystem.attachment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.HelpDeskManagementSystem.ticket.TicketAttachmentEntity;
import com.example.HelpDeskManagementSystem.ticket.TicketEntity;
import com.example.HelpDeskManagementSystem.ticket.TicketRepository;
import com.example.HelpDeskManagementSystem.user.UserEntity;
import com.example.HelpDeskManagementSystem.user.UserRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AttachmentService {

    private final AttachmentRepository attachmentRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final AttachmentValidator validator;
    private final Path attachmentStoragePath;

    @Transactional
    public AttachmentResponse upload(Long ticketId, MultipartFile file) throws IOException {

        TicketEntity ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new EntityNotFoundException("Ticket not found"));

        UserEntity uploader = getAuthenticatedUser();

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
            attachment.setUploadedBy(uploader);
            attachment.setOriginalFilename(originalFilename);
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

        if (!ticketRepository.existsById(ticketId))
            throw new EntityNotFoundException("Ticket not found");

        return attachmentRepository.findByTicket_Id(ticketId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AttachmentDownload download(Long attachmentId) {

        TicketAttachmentEntity attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new EntityNotFoundException("Attachment not found"));

        Path filePath = Path.of(attachment.getStoragePath()).toAbsolutePath().normalize();

        if (!filePath.startsWith(attachmentStoragePath))
            throw new IllegalStateException("Invalid attachment storage path");

        Resource resource = new FileSystemResource(filePath);

        if (!resource.exists() || !resource.isReadable())
            throw new EntityNotFoundException("Attachment file not found");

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
                .orElseThrow(() -> new EntityNotFoundException("Attachment not found"));

        Path filePath = Path.of(attachment.getStoragePath()).toAbsolutePath().normalize();

        if (!filePath.startsWith(attachmentStoragePath))
            throw new IllegalStateException("Invlid attachment storage path");

        Files.deleteIfExists(filePath);

        attachmentRepository.delete(attachment);
    }

    // Helper
    private UserEntity getAuthenticatedUser() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken)
            throw new IllegalStateException("User must be authenticated to upload attachment");

        String username = authentication.getName();

        return userRepository.findByUsername(username).orElseThrow(() -> new EntityNotFoundException("User not found"));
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
