
package com.example.HelpDeskManagementSystem.Attachment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.lenient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.example.HelpDeskManagementSystem.ticketattachment.dto.AttachmentDownload;
import com.example.HelpDeskManagementSystem.ticketattachment.repository.AttachmentRepository;
import com.example.HelpDeskManagementSystem.ticketattachment.dto.AttachmentResponse;
import com.example.HelpDeskManagementSystem.ticketattachment.service.AttachmentService;
import com.example.HelpDeskManagementSystem.ticketattachment.validation.AttachmentValidator;
import com.example.HelpDeskManagementSystem.ticketattachment.entity.TicketAttachmentEntity;
import com.example.HelpDeskManagementSystem.ticket.entity.TicketEntity;
import com.example.HelpDeskManagementSystem.ticketcomment.entity.TicketCommentEntity;
import com.example.HelpDeskManagementSystem.ticketcomment.repository.TicketCommentRepository;
import com.example.HelpDeskManagementSystem.ticket.service.TicketService;
import com.example.HelpDeskManagementSystem.role.entity.RoleEntity;
import com.example.HelpDeskManagementSystem.user.entity.UserEntity;

import com.example.HelpDeskManagementSystem.exceptions.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class AttachmentServiceTest {

    @Mock
    AttachmentRepository attachmentRepository;

    @Mock
    TicketCommentRepository commentRepository;

    @Mock
    TicketService ticketService;

    @Mock
    AttachmentValidator validator;

    @TempDir
    Path storagePath;

    private AttachmentService service;
    private TicketEntity ticket;
    private UserEntity uploader;

    @BeforeEach
    void setUp() {

        service = new AttachmentService(
                attachmentRepository,
                commentRepository,
                ticketService,
                validator,
                storagePath);

        ticket = new TicketEntity();
        ticket.setId(7L);

        uploader = new UserEntity();
        uploader.setId(10L);
        uploader.setUsername("agent.it01");
        lenient().when(ticketService.getCurrentActor()).thenReturn(uploader);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void authenticatedUploader() {

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "agent.it01",
                        null,
                        List.of()));

    }

    private TicketAttachmentEntity createAttachment(
            Long id,
            String originalFilename,
            String storedFilename,
            String contentType,
            long size) {

        TicketAttachmentEntity attachment = new TicketAttachmentEntity();

        attachment.setId(id);
        attachment.setTicket(ticket);
        attachment.setUploadedBy(uploader);
        attachment.setOriginalFilename(originalFilename);
        attachment.setStoredFilename(storedFilename);
        attachment.setStoragePath(
                storagePath.resolve(storedFilename).toString());
        attachment.setContentType(contentType);
        attachment.setFileExtension("pdf");
        attachment.setFileSize(size);
        attachment.setCreatedAt(Instant.now());

        return attachment;
    }

    @Test
    void uploadShouldStoreFileAndMetadata() throws Exception {

        byte[] content = "%PDF-1.4\nsample pdf".getBytes();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "report.pdf",
                "application/pdf",
                content);

        authenticatedUploader();

        when(ticketService.findTicket(7L)).thenReturn(ticket);

        when(validator.detectMimeType(file))
                .thenReturn("application/pdf");

        when(attachmentRepository.saveAndFlush(
                any(TicketAttachmentEntity.class)))
                .thenAnswer(invocation -> {

                    TicketAttachmentEntity saved = invocation.getArgument(0);

                    saved.setId(21L);
                    saved.setCreatedAt(Instant.now());

                    return saved;
                });

        AttachmentResponse result = service.upload(7L, file);

        assertEquals(21L, result.id());
        assertEquals(7L, result.ticketId());
        assertEquals("report.pdf", result.originalFilename());
        assertEquals(content.length, result.size());

        try (var files = Files.list(storagePath)) {
            assertEquals(1, files.count());
        }

        verify(validator).validate(file);
        verify(attachmentRepository).saveAndFlush(
                any(TicketAttachmentEntity.class));
    }

    @Test
    void uploadShouldFailWhenTicketDoesNotExist() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "report.pdf",
                "application/pdf",
                new byte[] { 1 });

        when(ticketService.findTicket(7L))
                .thenThrow(new ResourceNotFoundException("Ticket not found"));

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.upload(7L, file));

        verify(validator, never()).validate(any());
        verify(attachmentRepository, never())
                .saveAndFlush(any());
    }

    @Test
    void uploadShouldDeleteStoredFileWhenMetadataSaveFails()
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "report.pdf",
                "application/pdf",
                "%PDF-1.4\nsample".getBytes());

        authenticatedUploader();

        when(ticketService.findTicket(7L)).thenReturn(ticket);

        when(validator.detectMimeType(file))
                .thenReturn("application/pdf");

        when(attachmentRepository.saveAndFlush(
                any(TicketAttachmentEntity.class)))
                .thenThrow(new IllegalStateException("storage failed"));

        assertThrows(
                IllegalStateException.class,
                () -> service.upload(7L, file));

        try (var files = Files.list(storagePath)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void requesterShouldNotSeeInternalNoteAttachmentsInTicketAttachmentList() {
        RoleEntity requesterRole = new RoleEntity();
        requesterRole.setCode("REQUESTER");
        uploader.setRoles(Set.of(requesterRole));

        TicketCommentEntity internalComment = new TicketCommentEntity();
        internalComment.setInternal(true);
        TicketAttachmentEntity internalAttachment = createAttachment(
                31L, "internal.pdf", "internal.pdf", "application/pdf", 10);
        internalAttachment.setComment(internalComment);
        TicketAttachmentEntity publicAttachment = createAttachment(
                32L, "public.pdf", "public.pdf", "application/pdf", 10);

        when(ticketService.findTicket(7L)).thenReturn(ticket);
        when(attachmentRepository.findByTicket_Id(7L))
                .thenReturn(List.of(internalAttachment, publicAttachment));

        List<AttachmentResponse> result = service.findByTicketId(7L);

        assertEquals(1, result.size());
        assertEquals(32L, result.getFirst().id());
    }

    @Test
    void uploadForCommentShouldSaveTheCommentRelationship() throws Exception {
        RoleEntity agentRole = new RoleEntity();
        agentRole.setCode("AGENT");
        uploader.setRoles(Set.of(agentRole));
        TicketCommentEntity comment = new TicketCommentEntity();
        comment.setId(90L);
        comment.setTicket(ticket);
        when(ticketService.findTicket(7L)).thenReturn(ticket);
        when(commentRepository.findById(90L)).thenReturn(Optional.of(comment));
        MockMultipartFile file = new MockMultipartFile(
                "file", "note.pdf", "application/pdf", "%PDF-1.4\ncontent".getBytes());
        when(validator.detectMimeType(file)).thenReturn("application/pdf");
        when(attachmentRepository.saveAndFlush(any(TicketAttachmentEntity.class)))
                .thenAnswer(invocation -> {
                    TicketAttachmentEntity saved = invocation.getArgument(0);
                    saved.setId(33L);
                    return saved;
                });

        AttachmentResponse result = service.uploadForComment(7L, 90L, file);

        assertEquals(33L, result.id());
        verify(attachmentRepository).saveAndFlush(argThat(attachment -> attachment.getComment() == comment));
    }

    @Test
    void requesterCannotAttachFileToInternalNote() throws Exception {
        RoleEntity requesterRole = new RoleEntity();
        requesterRole.setCode("REQUESTER");
        uploader.setRoles(Set.of(requesterRole));
        TicketCommentEntity comment = new TicketCommentEntity();
        comment.setId(90L);
        comment.setTicket(ticket);
        comment.setInternal(true);
        when(ticketService.findTicket(7L)).thenReturn(ticket);
        when(commentRepository.findById(90L)).thenReturn(Optional.of(comment));
        MockMultipartFile file = new MockMultipartFile(
                "file", "note.pdf", "application/pdf", "%PDF-1.4\ncontent".getBytes());

        assertThrows(AccessDeniedException.class,
                () -> service.uploadForComment(7L, 90L, file));

        verify(validator, never()).validate(any());
        verify(attachmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void findByTicketIdShouldReturnAttachmentMetadata() {

        TicketAttachmentEntity attachment = createAttachment(
                1L,
                "report.pdf",
                "stored.pdf",
                "application/pdf",
                100L);

        when(ticketService.findTicket(7L)).thenReturn(ticket);

        when(attachmentRepository.findByTicket_Id(7L))
                .thenReturn(List.of(attachment));

        List<AttachmentResponse> result = service.findByTicketId(7L);

        assertEquals(1, result.size());
        assertEquals("report.pdf",
                result.get(0).originalFilename());
        assertEquals(7L, result.get(0).ticketId());
    }

    @Test
    void findByTicketIdShouldFailWhenTicketMissing() {

        when(ticketService.findTicket(7L))
                .thenThrow(new ResourceNotFoundException("Ticket not found"));

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.findByTicketId(7L));

        verify(attachmentRepository, never())
                .findByTicket_Id(any());
    }

    @Test
    void downloadShouldReturnExistingFile() throws Exception {

        Path file = storagePath.resolve("stored.pdf");
        Files.writeString(file, "pdf");

        TicketAttachmentEntity attachment = createAttachment(
                2L,
                "original.pdf",
                "stored.pdf",
                "application/pdf",
                3L);

        when(attachmentRepository.findById(2L))
                .thenReturn(Optional.of(attachment));

        AttachmentDownload result = service.download(2L);

        assertEquals("original.pdf", result.originalFilename());
        assertEquals("application/pdf", result.contentType());
        assertTrue(result.resource().exists());
        assertEquals(3L, result.size());
    }

    @Test
    void downloadShouldFailWhenMetadataMissing() {

        when(attachmentRepository.findById(404L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.download(404L));
    }

    @Test
    void requesterCannotDownloadAttachmentFromInternalComment() {
        UserEntity requester = new UserEntity();
        requester.setId(12L);
        RoleEntity requesterRole = new RoleEntity();
        requesterRole.setCode("REQUESTER");
        requester.setRoles(Set.of(requesterRole));

        TicketCommentEntity internalComment = new TicketCommentEntity();
        internalComment.setInternal(true);
        TicketAttachmentEntity attachment = createAttachment(
                3L,
                "internal.pdf",
                "internal.pdf",
                "application/pdf",
                3L);
        attachment.setComment(internalComment);

        when(ticketService.getCurrentActor()).thenReturn(requester);
        when(attachmentRepository.findById(3L)).thenReturn(Optional.of(attachment));

        assertThrows(AccessDeniedException.class, () -> service.download(3L));
    }

    @Test
    void downloadShouldFailWhenPhysicalFileMissing() {

        TicketAttachmentEntity attachment = createAttachment(
                2L,
                "original.pdf",
                "missing.pdf",
                "application/pdf",
                3L);

        when(attachmentRepository.findById(2L))
                .thenReturn(Optional.of(attachment));

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.download(2L));
    }

    @Test
    void deleteShouldRemoveMetadataAndPhysicalFile()
            throws Exception {

        Path file = storagePath.resolve("stored.pdf");
        Files.writeString(file, "pdf");

        TicketAttachmentEntity attachment = createAttachment(
                2L,
                "original.pdf",
                "stored.pdf",
                "application/pdf",
                3L);

        when(attachmentRepository.findById(2L))
                .thenReturn(Optional.of(attachment));

        service.delete(2L);

        verify(attachmentRepository).delete(attachment);
        assertFalse(Files.exists(file));
    }

    @Test
    void deleteShouldFailWhenMetadataMissing() {

        when(attachmentRepository.findById(404L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.delete(404L));
    }
}
