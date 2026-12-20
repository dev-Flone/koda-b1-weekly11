package com.example.HelpDeskManagementSystem.attachment;

import java.util.List;
import java.util.Optional;

public interface AttachmentRepository {
    Attachment save(Attachment attachment);

    Optional<Attachment> findById(Long id);

    List<Attachment> findByTicketId(Long ticketId);

    void delete(Long id);
}
