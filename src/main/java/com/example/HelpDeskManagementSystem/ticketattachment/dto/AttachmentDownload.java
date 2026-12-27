package com.example.HelpDeskManagementSystem.ticketattachment.dto;

import org.springframework.core.io.Resource;

public record AttachmentDownload(
        Resource resource,
        String originalFilename,
        String contentType,
        long size) {

}
