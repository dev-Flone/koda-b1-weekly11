package com.example.HelpDeskManagementSystem.ticketattachment.dto;

import java.time.Instant;

public record AttachmentResponse(

                Long id,
                Long ticketId,
                String originalFilename,
                String contentType,
                long size,
                Instant uploadedAt

) {

}
