
package com.sakshi.documentmanagementsystem.service;

import com.sakshi.documentmanagementsystem.entity.Document;
import com.sakshi.documentmanagementsystem.repository.DocumentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.apache.tika.Tika;
import java.io.InputStream;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final Path uploadPath;
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10 MB
    public DocumentService(
            DocumentRepository documentRepository,
            @Value("${app.file.upload-dir:uploads}") String uploadDir) {
        this.documentRepository = documentRepository;
        this.uploadPath = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize();
    }

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf",
            "doc",
            "docx",
            "jpg",
            "jpeg",
            "png"
    );
    // Upload a document and save its metadata
    //metadata in h2 database and physical file in storedfiletype under uploads folder
    public Document uploadDocument(MultipartFile file, String username) {
        String originalFilename = validateUploadFile(file);

        String detectedContentType = validateFileContent(
                file,
                originalFilename
        );

        String storedFilename = UUID.randomUUID().toString();
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Please select a file to upload");
        }


        if (originalFilename == null || originalFilename.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid filename");
        }

        try {
            Files.createDirectories(uploadPath);

            Path destination = uploadPath.resolve(storedFilename).normalize();

            if (!destination.startsWith(uploadPath)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Invalid file path");
            }

            Files.copy(file.getInputStream(), destination);

            Document document = new Document();
            document.setOriginalFilename(
                    Paths.get(originalFilename).getFileName().toString());
            document.setStoredFilename(storedFilename);
            document.setContentType(detectedContentType);
            document.setFileSize(file.getSize());
            document.setUploadedBy(username);

            try {
                return documentRepository.save(document);
            } catch (RuntimeException ex) {
                Files.deleteIfExists(destination);
                throw ex;
            }

        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to save the uploaded file", ex);
        }
    }
    private String validateFileContent(
            MultipartFile file,
            String originalFilename) {

        String extension = originalFilename.substring(
                originalFilename.lastIndexOf('.') + 1
        ).toLowerCase(Locale.ROOT);

        Map<String, String> expectedMimeTypes = Map.of(
                "pdf", "application/pdf",
                "doc", "application/msword",
                "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "jpg", "image/jpeg",
                "jpeg", "image/jpeg",
                "png", "image/png"
        );

        String expectedMimeType = expectedMimeTypes.get(extension);

        try (InputStream inputStream = file.getInputStream()) {

            Tika tika = new Tika();

            String detectedMimeType = tika.detect(
                    inputStream,
                    originalFilename
            );

            if (!expectedMimeType.equalsIgnoreCase(detectedMimeType)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "File content does not match its extension"
                );
            }

            return detectedMimeType;

        } catch (IOException ex) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to validate uploaded file",
                    ex
            );
        }
    }

    // List only the logged-in user's documents
    public Page<Document> getMyDocuments(
            String username,
            int page,
            int size,
            String sortBy,
            String direction) {

        Pageable pageable = createPageable(
                page, size, sortBy, direction
        );

        return documentRepository.findByUploadedBy(
                username, pageable
        );
    }

    // Find a document only if it belongs to the logged-in user
    public Document getOwnedDocument(Long id, String username) {
        return documentRepository.findByIdAndUploadedBy(id, username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document not found"));
    }
    private String validateUploadFile(MultipartFile file) {

        // Check whether a file was selected
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please select a file to upload"
            );
        }

        // Validate file size
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File size cannot exceed 10 MB"
            );
        }

        // Check original filename
        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null || originalFilename.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid filename"
            );
        }

        // Extract only the filename, not any supplied directory path
        originalFilename = originalFilename.replace('\\', '/');

        originalFilename = originalFilename.substring(
                originalFilename.lastIndexOf('/') + 1
        );

        if (originalFilename.isBlank() || originalFilename.length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid filename"
            );
        }

        // Extract file extension
        int extensionIndex = originalFilename.lastIndexOf('.');

        if (extensionIndex <= 0 || extensionIndex == originalFilename.length() - 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File must have a valid extension"
            );
        }

        String extension = originalFilename
                .substring(extensionIndex + 1)
                .toLowerCase(Locale.ROOT);

        // Check whether the extension is allowed
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File type not allowed. Allowed types: PDF, DOC, DOCX, JPG, JPEG, PNG"
            );
        }

        return originalFilename;
    }
    // Load an owned document from local storage
    public Resource downloadDocument(Document document) {

        try {
            Path filePath = uploadPath
                    .resolve(document.getStoredFilename())
                    .normalize();

            if (!filePath.startsWith(uploadPath)
                    || !Files.isRegularFile(filePath)) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Stored file not found");
            }

            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "File is not readable");
            }

            return resource;

        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read the file", ex);
        }
    }

    // Delete both the physical file and its database record
    public void deleteDocument(Long id, String username) {

        Document document = getOwnedDocument(id, username);

        Path filePath = uploadPath
                .resolve(document.getStoredFilename())
                .normalize();

        if (!filePath.startsWith(uploadPath)) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Invalid stored file path");
        }

        try {
            Files.deleteIfExists(filePath);
            documentRepository.delete(document);
        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to delete the file", ex);
        }
    }
    // Search documents by filename for the logged-in user
    public Page<Document> searchDocuments(
            String username,
            String filename,
            int page,
            int size,
            String sortBy,
            String direction) {

        if (filename == null || filename.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Filename search value cannot be empty"
            );
        }

        Pageable pageable = createPageable(
                page, size, sortBy, direction
        );

        return documentRepository
                .findByUploadedByAndOriginalFilenameContainingIgnoreCase(
                        username,
                        filename.trim(),
                        pageable
                );
    }
    private Pageable createPageable(
            int page,
            int size,
            String sortBy,
            String direction) {

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and 100"
            );
        }

        Set<String> allowedSortFields = Set.of(
                "id",
                "originalFilename",
                "uploadedAt",
                "fileSize"
        );

        if (!allowedSortFields.contains(sortBy)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sorting field"
            );
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Direction must be asc or desc"
            );
        }

        return PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortBy)
        );
    }
}
