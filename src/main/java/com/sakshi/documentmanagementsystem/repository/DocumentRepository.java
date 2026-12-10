package com.sakshi.documentmanagementsystem.repository;

import com.sakshi.documentmanagementsystem.entity.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    Page<Document> findByUploadedBy(
            String uploadedBy,
            Pageable pageable
    );

    Optional<Document> findByIdAndUploadedBy(
            Long id,
            String uploadedBy
    );

    Page<Document> findByUploadedByAndOriginalFilenameContainingIgnoreCase(
            String uploadedBy,
            String filename,
            Pageable pageable
    );
}