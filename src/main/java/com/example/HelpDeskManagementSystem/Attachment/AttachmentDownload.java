package com.example.HelpDeskManagementSystem.attachment;

import org.springframework.core.io.Resource;

public record AttachmentDownload(
        Resource resource,
        String originalFilename,
        String contentType,
        long size) {

}
