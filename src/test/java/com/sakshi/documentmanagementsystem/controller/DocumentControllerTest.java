package com.sakshi.documentmanagementsystem.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class DocumentControllerTest {

    @Autowired
    private MockMvc mockMvc;
    private String jwtToken;
//    @Test
//    void registerUser_shouldReturnSuccess() throws Exception {
//
//        String requestBody = """
//                {
//                    "username": "integrationuser08",
//                    "email": "integrationuser08@gmail.com",
//                    "password": "Test@123"
//                }
//            """;
//
//        mockMvc.perform(post("/api/auth/register")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .content(requestBody))
//                .andExpect(status().isCreated());
//    }

    @Test
    void loginUser_shouldReturnJwtToken() throws Exception {

        String username = "loginuser" +
                java.util.UUID.randomUUID().toString()
                        .replace("-", "").substring(0, 8);

        String email = username + "@example.com";

        // First register the user
        String registerBody = """
            {
                "username": "%s",
                "email": "%s",
                "password": "Test@123"
            }
            """.formatted(username, email);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated());

        // Now login with the registered user
        String loginBody = """
            {
                "username": "%s",
                "password": "Test@123"
            }
            """.formatted(username);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void uploadDocument_shouldUploadSuccessfully() throws Exception {

        // 1. Generate unique user credentials
        String username = "uploaduser_" + UUID.randomUUID();
        String email = username + "@gmail.com";
        String password = "Test@123";

        // 2. Register the user
        String registerRequest = """
            {
                "username": "%s",
                "email": "%s",
                "password": "%s"
            }
            """.formatted(username, email, password);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // 3. Login to obtain JWT token
        String loginRequest = """
            {
                "username": "%s",
                "password": "%s"
            }
            """.formatted(username, password);

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn();

        String jwtToken = JsonPath.read(
                loginResult.getResponse().getContentAsString(),
                "$.token"
        );

        // 4. Create a sample PDF file
        byte[] pdfContent = """
            %PDF-1.4
            This is a sample PDF for integration testing.
            %%EOF
            """.getBytes();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "integration-test.pdf",
                "application/pdf",
                pdfContent
        );

        // 5. Upload document using JWT authentication
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.originalFilename")
                        .value("integration-test.pdf"));
    }


    @Test
    void getMyDocuments_shouldReturnUploadedDocuments() throws Exception {

        // 1. Generate unique user credentials
        String username = "listuser_" + UUID.randomUUID();
        String email = username + "@gmail.com";
        String password = "Test@123";

        // 2. Register user
        String registerRequest = """
            {
                "username": "%s",
                "email": "%s",
                "password": "%s"
            }
            """.formatted(username, email, password);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // 3. Login and obtain JWT token
        String loginRequest = """
            {
                "username": "%s",
                "password": "%s"
            }
            """.formatted(username, password);

        MvcResult loginResult = mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn();

        String jwtToken = JsonPath.read(
                loginResult.getResponse().getContentAsString(),
                "$.token"
        );

        assertNotNull(jwtToken);
        assertFalse(jwtToken.isBlank());

        // 4. Create a sample PDF
        byte[] pdfContent = """
            %PDF-1.4
            Sample PDF document for testing.
            %%EOF
            """.getBytes();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "my-document.pdf",
                "application/pdf",
                pdfContent
        );

        // 5. Upload document using JWT
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.originalFilename")
                        .value("my-document.pdf"));

        // 6. Retrieve uploaded documents using the same JWT
        mockMvc.perform(get("/api/documents")
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "uploadedAt")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].originalFilename")
                        .value("my-document.pdf"));
    }

    @Test
    void getMyDocuments_shouldSupportPaginationAndSorting() throws Exception {

        // 1. Generate user credentials
        String username = "paginationuser_" + UUID.randomUUID().toString().substring(0, 8);
        String email = username + "@gmail.com";
        String password = "Test@123";

        // 2. Register user
        String registerRequest = """
            {
                "username": "%s",
                "email": "%s",
                "password": "%s"
            }
            """.formatted(username, email, password);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        // 3. Login and get JWT token
        String loginRequest = """
            {
                "username": "%s",
                "password": "%s"
            }
            """.formatted(username, password);

        MvcResult loginResult = mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn();

        String jwtToken = JsonPath.read(
                loginResult.getResponse().getContentAsString(),
                "$.token"
        );

        assertNotNull(jwtToken);

        // 4. Upload three documents
        for (int i = 1; i <= 3; i++) {

            byte[] pdfContent = (
                    "%PDF-1.4\n" +
                            "Sample PDF document " + i + "\n" +
                            "%%EOF"
            ).getBytes();

            MockMultipartFile file = new MockMultipartFile(
                    "file",
                    "document-" + i + ".pdf",
                    "application/pdf",
                    pdfContent
            );

            mockMvc.perform(multipart("/api/documents/upload")
                            .file(file)
                            .header("Authorization", "Bearer " + jwtToken))
                    .andExpect(status().isCreated());
        }

        // 5. Retrieve first page (2 documents)
        mockMvc.perform(get("/api/documents")
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("page", "0")
                        .param("size", "2")
                        .param("sortBy", "uploadedAt")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.numberOfElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));

        // 6. Retrieve second page (remaining 1 document)
        mockMvc.perform(get("/api/documents")
                        .header("Authorization", "Bearer " + jwtToken)
                        .param("page", "1")
                        .param("size", "2")
                        .param("sortBy", "uploadedAt")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.numberOfElements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void getMyDocuments_shouldReturnOnlyLoggedInUsersDocuments() throws Exception {

        // 1. Create two users and obtain their JWT tokens
        String tokenA = registerAndLogin("userA_" + UUID.randomUUID());
        String tokenB = registerAndLogin("userB_" + UUID.randomUUID());

        // 2. Upload one document for User A
        uploadDocument(tokenA, "userA.pdf");

        // 3. Upload one document for User B
        uploadDocument(tokenB, "userB.pdf");

        // 4. Retrieve documents using User A's token
        MvcResult userAResult = mockMvc.perform(
                        get("/api/documents")
                                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].originalFilename")
                        .value("userA.pdf"))
                .andReturn();

        // Verify User A cannot see User B's document
        assertFalse(userAResult.getResponse()
                .getContentAsString().contains("userB.pdf"));

        // 5. Retrieve documents using User B's token
        MvcResult userBResult = mockMvc.perform(
                        get("/api/documents")
                                .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].originalFilename")
                        .value("userB.pdf"))
                .andReturn();

        // Verify User B cannot see User A's document
        assertFalse(userBResult.getResponse()
                .getContentAsString().contains("userA.pdf"));
    }


    // Helper method: Register user and obtain JWT
    private String registerAndLogin(String username) throws Exception {

        String password = "Test@123";
        String email = username + "@gmail.com";

        String registerRequest = """
            {
                "username": "%s",
                "email": "%s",
                "password": "%s"
            }
            """.formatted(username, email, password);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andDo(print())
                .andExpect(status().isCreated());

        String loginRequest = """
            {
                "username": "%s",
                "password": "%s"
            }
            """.formatted(username, password);

        MvcResult loginResult = mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(
                loginResult.getResponse().getContentAsString(),
                "$.token"
        );
    }


    // Helper method: Upload document using JWT
    private void uploadDocument(String jwtToken, String filename)
            throws Exception {

        byte[] pdfContent = (
                "%PDF-1.4\n" +
                        "Sample PDF document\n" +
                        "%%EOF"
        ).getBytes();

        MockMultipartFile file = new MockMultipartFile(
                "file",
                filename,
                "application/pdf",
                pdfContent
        );

        mockMvc.perform(multipart("/api/documents/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isCreated());
    }

    @Test
    void getMyDocuments_shouldRejectNegativePage() throws Exception {

        String token = registerAndLogin("negativepage_" + UUID.randomUUID());

        mockMvc.perform(get("/api/documents")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "-1")
                        .param("size", "10"))
                .andExpect(status().isBadRequest());
    }


    @Test
    void getMyDocuments_shouldRejectInvalidPageSize() throws Exception {

        String token = registerAndLogin("invalidsize_" + UUID.randomUUID());

        mockMvc.perform(get("/api/documents")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "0")
                        .param("size", "0"))
                .andExpect(status().isBadRequest());
    }


    @Test
    void getMyDocuments_shouldRejectInvalidSortField() throws Exception {

        String token = registerAndLogin("invalidsort_" + UUID.randomUUID());

        mockMvc.perform(get("/api/documents")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "password"))
                .andExpect(status().isBadRequest());
    }


    @Test
    void getMyDocuments_shouldRejectInvalidSortDirection() throws Exception {

        String token = registerAndLogin("invaliddirection_" + UUID.randomUUID().toString().substring(0, 8));

        mockMvc.perform(get("/api/documents")
                        .header("Authorization", "Bearer " + token)
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "uploadedAt")
                        .param("direction", "random"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchDocuments_shouldReturnMatchingDocumentsCaseInsensitively()
            throws Exception {

        // 1. Register and login
        String token = registerAndLogin("searchuser_" + UUID.randomUUID());

        // 2. Upload two documents
        uploadDocument(token, "Annual-Report.pdf");
        uploadDocument(token, "invoice.pdf");

        // 3. Search using lowercase filename
        mockMvc.perform(get("/api/documents/search")
                        .header("Authorization", "Bearer " + token)
                        .param("filename", "annual"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].originalFilename")
                        .value("Annual-Report.pdf"));
    }

    @Test
    void searchDocuments_shouldRejectEmptyFilename() throws Exception {

        String token = registerAndLogin("emptysearch_" + UUID.randomUUID());

        mockMvc.perform(get("/api/documents/search")
                        .header("Authorization", "Bearer " + token)
                        .param("filename", ""))
                .andExpect(status().isBadRequest());
    }


    @Test
    void searchDocuments_shouldReturnOnlyLoggedInUsersDocuments()
            throws Exception {

        String tokenA = registerAndLogin("searchA_" + UUID.randomUUID());
        String tokenB = registerAndLogin("searchB_" + UUID.randomUUID());

        uploadDocument(tokenA, "userA-confidential.pdf");
        uploadDocument(tokenB, "userB-confidential.pdf");

        // User A should only see their own document
        mockMvc.perform(get("/api/documents/search")
                        .header("Authorization", "Bearer " + tokenA)
                        .param("filename", "confidential"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].originalFilename")
                        .value("userA-confidential.pdf"));

        // User B should only see their own document
        mockMvc.perform(get("/api/documents/search")
                        .header("Authorization", "Bearer " + tokenB)
                        .param("filename", "confidential"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].originalFilename")
                        .value("userB-confidential.pdf"));
    }


    @Test
    void downloadDocument_shouldDownloadSuccessfully() throws Exception {

        String username = "download_" + UUID.randomUUID();
        String token = registerAndLogin(username);

        // Upload a document and capture its database ID
        long documentId = uploadDocumentAndGetId(
                token, "sample-download.pdf"
        );

        // Download the same document
        mockMvc.perform(get("/api/documents/" + documentId + "/download")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(
                        "Content-Disposition",
                        org.hamcrest.Matchers.containsString("sample-download.pdf")
                ))
                .andExpect(content().bytes(getSamplePdfContent()));
    }





    private long uploadDocumentAndGetId(String jwtToken, String filename)
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                filename,
                "application/pdf",
                getSamplePdfContent()
        );

        MvcResult result = mockMvc.perform(
                        multipart("/api/documents/upload")
                                .file(file)
                                .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isCreated())
                .andReturn();

        Number documentId = JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.id"
        );

        return documentId.longValue();
    }

    private byte[] getSamplePdfContent() {
        return (
                "%PDF-1.4\n" +
                        "Sample PDF document\n" +
                        "%%EOF"
        ).getBytes();
    }

    @Test
    void downloadDocument_shouldNotAllowAnotherUserToDownload()
            throws Exception {

        String tokenA = registerAndLogin(
                "downloadA_" + UUID.randomUUID()
        );

        String tokenB = registerAndLogin(
                "downloadB_" + UUID.randomUUID()
        );

        // User A uploads the document
        long documentId = uploadDocumentAndGetId(
                tokenA, "private-document.pdf"
        );

        // User B attempts to download User A's document
        mockMvc.perform(get("/api/documents/" + documentId + "/download")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void downloadDocument_shouldReturnNotFoundForInvalidId()
            throws Exception {

        String token = registerAndLogin(
                "downloadMissing_" + UUID.randomUUID().toString().substring(0, 8)
        );

        mockMvc.perform(get("/api/documents/999999999/download")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteDocument_shouldDeleteSuccessfully() throws Exception {

        String token = registerAndLogin(
                "delete_" + UUID.randomUUID()
        );

        long documentId = uploadDocumentAndGetId(
                token, "delete-test.pdf"
        );

        mockMvc.perform(delete("/api/documents/" + documentId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // Verify that the deleted document can no longer be downloaded
        mockMvc.perform(get("/api/documents/" + documentId + "/download")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteDocument_shouldNotAllowAnotherUserToDelete()
            throws Exception {

        String tokenA = registerAndLogin(
                "deleteA_" + UUID.randomUUID()
        );

        String tokenB = registerAndLogin(
                "deleteB_" + UUID.randomUUID()
        );

        long documentId = uploadDocumentAndGetId(
                tokenA, "private-delete.pdf"
        );

        // User B attempts to delete User A's document
        mockMvc.perform(delete("/api/documents/" + documentId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Verify User A can still download the document
        mockMvc.perform(get("/api/documents/" + documentId + "/download")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());
    }

    @Test
    void deleteDocument_shouldReturnNotFoundForInvalidId()
            throws Exception {

        String token = registerAndLogin(
                "deleteMissing_" + UUID.randomUUID()
        );

        mockMvc.perform(delete("/api/documents/999999999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }
    @Test
    void getMyDocuments_shouldRejectRequestWithoutJwt() throws Exception {

        mockMvc.perform(get("/api/documents"))
                .andExpect(status().isUnauthorized());
    }@Test
    void getMyDocuments_shouldRejectRequestWithInvalidJwt() throws Exception {

        mockMvc.perform(get("/api/documents")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }@Test
    void downloadDocument_shouldRejectAccessByAnotherAuthenticatedUser() throws Exception {

        // Register and login User C
        String tokenA = registerAndLogin("userv");

        // User C uploads a document
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "private.pdf",
                "application/pdf",
                "%PDF-1.4\nSample PDF\n%%EOF".getBytes()
        );

        String response = mockMvc.perform(
                        multipart("/api/documents/upload")
                                .file(file)
                                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Integer documentId = JsonPath.read(response, "$.id");

        // Register and login User B
        String tokenB = registerAndLogin("usero");

        // User B attempts to download User C's document
        mockMvc.perform(
                        get("/api/documents/" + documentId + "/download")
                                .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }
    @Test
    void downloadDocument_shouldRejectRequestWithoutJwt() throws Exception {

        mockMvc.perform(
                        get("/api/documents/1/download"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void uploadDocument_shouldRejectRequestWithoutJwt() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "%PDF-1.4\nSample PDF\n%%EOF".getBytes()
        );

        mockMvc.perform(
                        multipart("/api/documents/upload")
                                .file(file))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void uploadDocument_shouldRejectRequestWithInvalidJwt() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "%PDF-1.4\nSample PDF\n%%EOF".getBytes()
        );

        mockMvc.perform(
                        multipart("/api/documents/upload")
                                .file(file)
                                .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }
    @Test
    void register_shouldRejectEmptyUsername() throws Exception {

        String request = """
            {
                "username": "",
                "email": "test@gmail.com",
                "password": "Test@123"
            }
            """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }
    @Test
    void register_shouldRejectInvalidEmail() throws Exception {

        String request = """
            {
                "username": "testuser123",
                "email": "invalid-email",
                "password": "Test@123"
            }
            """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }
    @Test
    void register_shouldRejectShortPassword() throws Exception {

        String request = """
            {
                "username": "testuser123",
                "email": "testuser123@gmail.com",
                "password": "Test1"
            }
            """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }
    @Test
    void login_shouldRejectEmptyUsername() throws Exception {

        String request = """
            {
                "username": "",
                "password": "Test@123"
            }
            """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }
}