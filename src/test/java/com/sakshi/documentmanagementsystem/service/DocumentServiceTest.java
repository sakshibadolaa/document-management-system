package com.sakshi.documentmanagementsystem.service;

import com.sakshi.documentmanagementsystem.entity.Document;
import com.sakshi.documentmanagementsystem.repository.DocumentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockMultipartFile;

import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock
    private DocumentRepository documentRepository;

    private DocumentService documentService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        documentService = new DocumentService(
                documentRepository,
                tempDir.toString()
        );
    }

    // Test 1: Get documents with pagination
    @Test
    void getMyDocuments_shouldReturnPagedDocuments() {

        String username = "sakshi";

        Pageable pageable = PageRequest.of(
                0,
                10,
                Sort.by(Sort.Direction.DESC, "uploadedAt")
        );

        Page<com.sakshi.documentmanagementsystem.entity.Document>
                expectedPage = Page.empty(pageable);

        when(documentRepository.findByUploadedBy(
                username, pageable
        )).thenReturn(expectedPage);

        Page<com.sakshi.documentmanagementsystem.entity.Document>
                result = documentService.getMyDocuments(
                username, 0, 10, "uploadedAt", "desc"
        );

        assertNotNull(result);
        assertEquals(0, result.getTotalElements());

        verify(documentRepository).findByUploadedBy(
                username, pageable
        );
    }

    // Test 2: Search documents by filename
    @Test
    void searchDocuments_shouldCallRepositoryWithFilename() {

        String username = "sakshi";
        String filename = "resume";

        Pageable pageable = PageRequest.of(
                0,
                5,
                Sort.by(Sort.Direction.DESC, "uploadedAt")
        );

        Page<com.sakshi.documentmanagementsystem.entity.Document>
                expectedPage = Page.empty(pageable);

        when(documentRepository
                .findByUploadedByAndOriginalFilenameContainingIgnoreCase(
                        username, filename, pageable
                )).thenReturn(expectedPage);

        Page<com.sakshi.documentmanagementsystem.entity.Document>
                result = documentService.searchDocuments(
                username, filename, 0, 5, "uploadedAt", "desc"
        );

        assertNotNull(result);

        verify(documentRepository)
                .findByUploadedByAndOriginalFilenameContainingIgnoreCase(
                        username, filename, pageable
                );
    }

    // Test 3: Reject negative page number
    @Test
    void getMyDocuments_shouldRejectNegativePageNumber() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> documentService.getMyDocuments(
                        "sakshi", -1, 10, "uploadedAt", "desc"
                )
        );

        assertEquals(
                400,
                exception.getStatusCode().value()
        );

        verifyNoInteractions(documentRepository);
    }

    // Test 4: Handle document not found
    @Test
    void getOwnedDocument_shouldThrowExceptionWhenNotFound() {

        Long documentId = 100L;
        String username = "sakshi";

        when(documentRepository.findByIdAndUploadedBy(
                documentId, username
        )).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> documentService.getOwnedDocument(
                        documentId, username
                )
        );

        assertEquals(
                404,
                exception.getStatusCode().value()
        );

        verify(documentRepository).findByIdAndUploadedBy(
                documentId, username
        );
    }
    @Test
    void uploadDocument_shouldRejectEmptyFile() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "empty.pdf",
                "application/pdf",
                new byte[0]
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> documentService.uploadDocument(file, "sakshi")
        );

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(documentRepository);
    }
    @Test
    void uploadDocument_shouldRejectUnsupportedFileType() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "malware.exe",
                "application/octet-stream",
                "sample content".getBytes()
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> documentService.uploadDocument(file, "sakshi")
        );

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(documentRepository);
    }
    @Test
    void uploadDocument_shouldRejectFileLargerThan10MB() {

        byte[] largeContent = new byte[10 * 1024 * 1024 + 1];

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "large.pdf",
                "application/pdf",
                largeContent
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> documentService.uploadDocument(file, "sakshi")
        );

        assertEquals(400, exception.getStatusCode().value());
        verifyNoInteractions(documentRepository);
    }


    @Test
    void uploadDocument_shouldSaveFileAndMetadataSuccessfully() throws Exception {

        String username = "sakshi";

        byte[] pdfContent = (
                "%PDF-1.4\n" +
                        "Sample PDF document\n" +
                        "%%EOF"
        ).getBytes();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.pdf",
                "application/pdf",
                pdfContent
        );

        // Return the same Document object passed to repository.save()
        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Document savedDocument = documentService.uploadDocument(file, username);

        // Verify document metadata
        assertNotNull(savedDocument);
        assertEquals("sample.pdf", savedDocument.getOriginalFilename());
        assertEquals(username, savedDocument.getUploadedBy());
        assertEquals("application/pdf", savedDocument.getContentType());
        assertEquals(pdfContent.length, savedDocument.getFileSize());

        // Verify physical file was created
        Path savedFile = tempDir.resolve(savedDocument.getStoredFilename());

        assertTrue(Files.exists(savedFile));
        assertArrayEquals(pdfContent, Files.readAllBytes(savedFile));

        // Verify repository was called
        verify(documentRepository).save(any(Document.class));
    }
    @Test
    void deleteDocument_shouldDeleteFileAndMetadataSuccessfully() throws Exception {

        String username = "sakshi";
        Long documentId = 1L;

        // Create a document record
        Document document = new Document();
        document.setStoredFilename("stored-file-123.pdf");
        document.setOriginalFilename("sample.pdf");
        document.setUploadedBy(username);

        // Create a physical file in the temporary directory
        Path storedFile = tempDir.resolve(document.getStoredFilename());
        Files.write(storedFile, "Sample PDF content".getBytes());

        // Mock repository response
        when(documentRepository.findByIdAndUploadedBy(documentId, username))
                .thenReturn(Optional.of(document));

        // Execute deletion
        documentService.deleteDocument(documentId, username);

        // Verify physical file is deleted
        assertFalse(Files.exists(storedFile));

        // Verify database record deletion
        verify(documentRepository).delete(document);
    }
    @Test
    void downloadDocument_shouldThrowExceptionWhenFileDoesNotExist() {

        String username = "sakshi";
        Long documentId = 1L;

        Document document = new Document();
        document.setStoredFilename("missing-file.pdf");
        document.setOriginalFilename("sample.pdf");
        document.setUploadedBy(username);

        when(documentRepository.findByIdAndUploadedBy(documentId, username))
                .thenReturn(Optional.of(document));

        // The document exists in DB, but the physical file doesn't exist
        assertFalse(Files.exists(tempDir.resolve("missing-file.pdf")));

        // Fetch document metadata
        Document ownedDocument = documentService.getOwnedDocument(documentId, username);

        // Attempt to download
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> documentService.downloadDocument(ownedDocument)
        );

        // Verify HTTP 404
        assertEquals(404, exception.getStatusCode().value());
    }
    @Test
    void uploadDocument_shouldDeleteFileWhenDatabaseSaveFails() throws Exception {

        String username = "sakshi";

        byte[] pdfContent = (
                "%PDF-1.4\n" +
                        "Sample PDF document\n" +
                        "%%EOF"
        ).getBytes();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.pdf",
                "application/pdf",
                pdfContent
        );

        // Simulate database failure
        when(documentRepository.save(any(Document.class)))
                .thenThrow(new RuntimeException("Database failure"));

        // Upload should fail
        assertThrows(
                RuntimeException.class,
                () -> documentService.uploadDocument(file, username)
        );

        // Verify uploaded file was cleaned up
        try (var files = Files.list(tempDir)) {
            assertEquals(0, files.count(),
                    "Uploaded file should be deleted when database save fails");
        }

        // Verify database save was attempted
        verify(documentRepository).save(any(Document.class));
    }

}