package com.sakshi.documentmanagementsystem.dto;

import com.sakshi.documentmanagementsystem.entity.Document;

import java.time.LocalDateTime;

public record DocumentResponseDTO(

        Long id,
        String originalFilename,
        String contentType,
        Long fileSize,
        String uploadedBy,
        LocalDateTime uploadedAt

) {
public static DocumentResponseDTO fromEntity(Document document) {

    return new DocumentResponseDTO(
            document.getId(),
            document.getOriginalFilename(),
            document.getContentType(),
            document.getFileSize(),
            document.getUploadedBy(),
            document.getUploadedAt()
    );
}
}