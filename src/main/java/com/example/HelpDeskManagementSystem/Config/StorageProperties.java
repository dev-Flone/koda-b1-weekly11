package com.example.HelpDeskManagementSystem.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(
                String location,
                DataSize maxFileSize) {

}
