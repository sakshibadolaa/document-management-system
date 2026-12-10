
package com.sakshi.documentmanagementsystem.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "documents")
@Getter
@Setter
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String originalFilename;

    //a generated unique name used on disk, reducing filename collisions and path-manipulation risks.
    @Column(nullable = false, unique = true)
    private String storedFilename;

    private String contentType;

    private Long fileSize;

    @Column(nullable = false)
    private String uploadedBy;

    private LocalDateTime uploadedAt;

    @PrePersist
    protected void onCreate() {
        uploadedAt = LocalDateTime.now();
    }
}
