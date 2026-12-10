
package com.sakshi.documentmanagementsystem.controller;

import com.sakshi.documentmanagementsystem.entity.Document;
import com.sakshi.documentmanagementsystem.service.DocumentService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import java.nio.charset.StandardCharsets;
import java.util.List;
import com.sakshi.documentmanagementsystem.dto.DocumentResponseDTO;
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    // POST /api/documents/upload
    @PostMapping("/upload")
    public ResponseEntity<DocumentResponseDTO> uploadDocument(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {

        Document document = documentService.uploadDocument(
                file, authentication.getName());

        DocumentResponseDTO response =
                DocumentResponseDTO.fromEntity(document);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }



    // GET /api/documents/{id}/download
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long id,
            Authentication authentication) {

        Document document = documentService.getOwnedDocument(
                id, authentication.getName());

        Resource resource = documentService.downloadDocument(document);

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;

        try {
            if (document.getContentType() != null) {
                mediaType = MediaType.parseMediaType(
                        document.getContentType());
            }
        } catch (IllegalArgumentException ignored) {
            // Use application/octet-stream for an invalid content type
        }

        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(document.getOriginalFilename(),
                        StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString())
                .body(resource);
    }
    // GET /api/documents/search?filename=resume
    @GetMapping("/search")
    public ResponseEntity<Page<DocumentResponseDTO>> searchDocuments(
            @RequestParam String filename,
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "uploadedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Page<Document> documents = documentService.searchDocuments(
                authentication.getName(),
                filename,
                page,
                size,
                sortBy,
                direction
        );

        Page<DocumentResponseDTO> response =
                documents.map(DocumentResponseDTO::fromEntity);

        return ResponseEntity.ok(response);
    }
    @GetMapping
    public ResponseEntity<Page<DocumentResponseDTO>> getMyDocuments(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "uploadedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Page<Document> documents = documentService.getMyDocuments(
                authentication.getName(),
                page,
                size,
                sortBy,
                direction
        );

        Page<DocumentResponseDTO> response =
                documents.map(DocumentResponseDTO::fromEntity);

        return ResponseEntity.ok(response);
    }    // DELETE /api/documents/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(
            @PathVariable Long id,
            Authentication authentication) {

        documentService.deleteDocument(id, authentication.getName());

        return ResponseEntity.noContent().build();
    }
}
