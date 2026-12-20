package edu.vignan.vignanvault.files;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.vignan.vignanvault.academics.dto.AssignFacultyRequest;
import edu.vignan.vignanvault.academics.dto.CreateOfferingRequest;
import edu.vignan.vignanvault.academics.dto.CreateSubjectRequest;
import edu.vignan.vignanvault.academics.entity.AcademicYear;
import edu.vignan.vignanvault.academics.entity.Branch;
import edu.vignan.vignanvault.academics.entity.Semester;
import edu.vignan.vignanvault.academics.entity.SubjectType;
import edu.vignan.vignanvault.academics.repository.AcademicYearRepository;
import edu.vignan.vignanvault.academics.repository.BranchRepository;
import edu.vignan.vignanvault.academics.repository.FacultySubjectOfferingRepository;
import edu.vignan.vignanvault.academics.repository.SemesterRepository;
import edu.vignan.vignanvault.academics.repository.SubjectOfferingRepository;
import edu.vignan.vignanvault.academics.repository.SubjectRepository;
import edu.vignan.vignanvault.admin.dto.CreateFacultyRequest;
import edu.vignan.vignanvault.admin.dto.VerifyStudentRequest;
import edu.vignan.vignanvault.auth.dto.LoginRequest;
import edu.vignan.vignanvault.auth.dto.StudentRegisterRequest;
import edu.vignan.vignanvault.auth.entity.Role;
import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.entity.VerificationStatus;
import edu.vignan.vignanvault.auth.repository.FacultyProfileRepository;
import edu.vignan.vignanvault.auth.repository.RefreshTokenRepository;
import edu.vignan.vignanvault.auth.repository.RoleRepository;
import edu.vignan.vignanvault.auth.repository.StudentProfileRepository;
import edu.vignan.vignanvault.auth.repository.UserRepository;
import edu.vignan.vignanvault.files.entity.FileEntity;
import edu.vignan.vignanvault.files.entity.FileVersion;
import edu.vignan.vignanvault.files.repository.DownloadHistoryRepository;
import edu.vignan.vignanvault.files.repository.FileRepository;
import edu.vignan.vignanvault.files.repository.FileVersionRepository;
import edu.vignan.vignanvault.folders.dto.CreateFolderRequest;
import edu.vignan.vignanvault.folders.repository.FolderRepository;
import edu.vignan.vignanvault.storage.InMemoryStorageService;
import edu.vignan.vignanvault.storage.StorageDeletionOutbox;
import edu.vignan.vignanvault.storage.StorageDeletionOutboxRepository;
import edu.vignan.vignanvault.storage.StorageDeletionOutboxStatus;
import edu.vignan.vignanvault.storage.StorageOutboxService;
import edu.vignan.vignanvault.storage.StorageProperties;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FileManagementIntegrationTest {

        @Autowired
        private MockMvc mockMvc;
        @Autowired
        private ObjectMapper objectMapper;
        @Autowired
        private JdbcTemplate jdbcTemplate;
        @Autowired
        private InMemoryStorageService storageService;
        @Autowired
        private StorageProperties storageProperties;
        @Autowired
        private StorageOutboxService storageOutboxService;
        @Autowired
        private StorageDeletionOutboxRepository outboxRepository;
        @Autowired
        private DownloadHistoryRepository downloadHistoryRepository;
        @Autowired
        private FileRepository fileRepository;
        @Autowired
        private FileVersionRepository fileVersionRepository;
        @Autowired
        private FolderRepository folderRepository;
        @Autowired
        private FacultySubjectOfferingRepository facultyOfferingRepository;
        @Autowired
        private SubjectOfferingRepository offeringRepository;
        @Autowired
        private SubjectRepository subjectRepository;
        @Autowired
        private RefreshTokenRepository refreshTokenRepository;
        @Autowired
        private StudentProfileRepository studentProfileRepository;
        @Autowired
        private FacultyProfileRepository facultyProfileRepository;
        @Autowired
        private UserRepository userRepository;
        @Autowired
        private RoleRepository roleRepository;
        @Autowired
        private BranchRepository branchRepository;
        @Autowired
        private AcademicYearRepository yearRepository;
        @Autowired
        private SemesterRepository semesterRepository;
        @Autowired
        private PasswordEncoder passwordEncoder;

        private Branch cseBranch;
        private AcademicYear year2;
        private Semester sem21;
        private String adminToken;

        @BeforeEach
        void setUp() throws Exception {
                cleanDatabase();
                storageService.clear();

                if (roleRepository.count() == 0) {
                        roleRepository.saveAll(List.of(
                                        new Role(RoleName.STUDENT),
                                        new Role(RoleName.FACULTY),
                                        new Role(RoleName.ADMIN)));
                }

                cseBranch = branchRepository.findByCodeIgnoreCase("CSE")
                                .orElseGet(() -> branchRepository
                                                .save(new Branch("CSE", "Computer Science & Engineering")));

                List<AcademicYear> years = yearRepository.findAll();
                if (years.isEmpty()) {
                        year2 = yearRepository.save(new AcademicYear(2, "2nd Year", "Year 2"));
                        sem21 = semesterRepository.save(new Semester(year2, "2-1", "Semester 2-1"));
                } else {
                        year2 = years.stream().filter(y -> y.getYearNumber() == 2).findFirst().orElseThrow();
                        sem21 = semesterRepository.findAll().stream()
                                        .filter(s -> s.getCode().equals("2-1"))
                                        .findFirst()
                                        .orElseThrow();
                }

                Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
                userRepository.save(new User(
                                adminRole,
                                "System Admin",
                                "admin-files@vignan.edu.in",
                                passwordEncoder.encode("AdminPass123!"),
                                null));

                adminToken = loginAndGetAccessToken("admin-files@vignan.edu.in", "AdminPass123!");
        }

        @AfterEach
        void tearDown() {
                cleanDatabase();
                storageService.clear();
        }

        private void cleanDatabase() {
                outboxRepository.deleteAll();
                downloadHistoryRepository.deleteAll();
                jdbcTemplate.execute("UPDATE files SET current_version_id = NULL");
                fileVersionRepository.deleteAll();
                fileRepository.deleteAll();
                folderRepository.deleteAll();
                facultyOfferingRepository.deleteAll();
                offeringRepository.deleteAll();
                subjectRepository.deleteAll();
                refreshTokenRepository.deleteAll();
                studentProfileRepository.deleteAll();
                facultyProfileRepository.deleteAll();
                userRepository.deleteAll();
        }

        @Test
        void authorization_studentEligibleCanListAndDownload_cannotMutate() throws Exception {
                UUID offeringA = createSubjectAndOffering("CS401", "Computer Networks", "CN", "A");
                UUID offeringB = createSubjectAndOffering("CS402", "Operating Systems", "OS", "B");

                String facultyAToken = createFacultyAndAssign("fac-a@vignan.edu.in", "EMP401", offeringA);
                String facultyBToken = createFacultyAndAssign("fac-b@vignan.edu.in", "EMP402", offeringB);

                UUID folderA = createFolder(facultyAToken, offeringA, null, "Unit 1");
                UUID folderB = createFolder(facultyBToken, offeringB, null, "OS Unit 1");

                // Faculty A uploads to Offering A
                byte[] pdfV1 = "%PDF-1.4\n%CN Unit 1\n%%EOF".getBytes(StandardCharsets.US_ASCII);
                UUID fileIdA = uploadFile(facultyAToken, offeringA, folderA, "CN Notes", pdfV1, "CN.pdf");

                // Verified eligible student (CSE, Year 2, Sem 2-1, Section A)
                String studentAToken = registerAndVerifyStudent("221FA04101", "stu-a@vignan.edu.in", "A");
                // Student whose verification is later revoked/pending (dynamic check on every
                // request)
                String pendingToken = registerAndVerifyStudent("221FA04102", "stu-pending@vignan.edu.in", "A");
                jdbcTemplate.update(
                                "UPDATE student_profiles SET verification_status = 'PENDING' WHERE roll_number = '221FA04102'");
                // Ineligible student (Section B)
                String studentBToken = registerAndVerifyStudent("221FA04103", "stu-b@vignan.edu.in", "B");

                // Verified student A can list and view metadata and generate download URL
                mockMvc.perform(get("/api/v1/offerings/" + offeringA + "/files")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content", hasSize(1)))
                                .andExpect(jsonPath("$.content[0].title").value("CN Notes"))
                                .andExpect(jsonPath("$.content[0].currentVersionNumber").value(1));

                mockMvc.perform(get("/api/v1/files/" + fileIdA)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.originalFilename").value("CN.pdf"));

                mockMvc.perform(post("/api/v1/files/" + fileIdA + "/download-url")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.signedUrl", containsString("mock-token")))
                                .andExpect(jsonPath("$.trackingMode").value("SIGNED_URL_REQUEST"));

                assertEquals(1, downloadHistoryRepository.countByFileId(fileIdA));

                // Pending (unverified) student is rejected at authentication filter (401)
                mockMvc.perform(get("/api/v1/offerings/" + offeringA + "/files")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + pendingToken))
                                .andExpect(status().isUnauthorized());

                mockMvc.perform(post("/api/v1/files/" + fileIdA + "/download-url")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentBToken))
                                .andExpect(status().isForbidden());

                // Student cannot upload, replace, restore, view version history, or delete
                MockMultipartFile stuFile = new MockMultipartFile("file", "hack.pdf", "application/pdf", pdfV1);
                mockMvc.perform(multipart("/api/v1/offerings/" + offeringA + "/files")
                                .file(stuFile)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken))
                                .andExpect(status().isForbidden());

                mockMvc.perform(multipart("/api/v1/files/" + fileIdA + "/versions")
                                .file(stuFile)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken))
                                .andExpect(status().isForbidden());

                mockMvc.perform(get("/api/v1/files/" + fileIdA + "/versions")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken))
                                .andExpect(status().isForbidden());

                mockMvc.perform(delete("/api/v1/files/" + fileIdA)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentAToken))
                                .andExpect(status().isForbidden());

                // Unassigned faculty B cannot access or mutate Offering A's files
                mockMvc.perform(get("/api/v1/offerings/" + offeringA + "/files")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyBToken))
                                .andExpect(status().isForbidden());

                mockMvc.perform(delete("/api/v1/files/" + fileIdA)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyBToken))
                                .andExpect(status().isForbidden());

                // Cross-offering folder UUID guessing: Faculty A tries to upload to Offering A
                // using Folder B
                mockMvc.perform(multipart("/api/v1/offerings/" + offeringA + "/files")
                                .file(stuFile)
                                .param("folderId", folderB.toString())
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyAToken))
                                .andExpect(status().isBadRequest());

                // Admin can access and list across offerings
                mockMvc.perform(get("/api/v1/offerings/" + offeringA + "/files")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content", hasSize(1)));
        }

        @Test
        void versioning_replaceAndRestoreCreateNewVersionsAndPreserveHistory() throws Exception {
                UUID offeringId = createSubjectAndOffering("CS403", "DBMS", "DBMS", "A");
                String facultyToken = createFacultyAndAssign("fac-dbms@vignan.edu.in", "EMP403", offeringId);

                byte[] v1Bytes = "%PDF-1.4\n%Version 1 content\n%%EOF".getBytes(StandardCharsets.US_ASCII);
                byte[] v2Bytes = "%PDF-1.4\n%Version 2 updated content\n%%EOF".getBytes(StandardCharsets.US_ASCII);

                UUID fileId = uploadFile(facultyToken, offeringId, null, "DBMS Notes", v1Bytes, "DBMS_v1.pdf");

                // Replace -> Version 2
                MockMultipartFile replacePart = new MockMultipartFile("file", "DBMS_v2.pdf", "application/pdf",
                                v2Bytes);
                mockMvc.perform(multipart("/api/v1/files/" + fileId + "/versions")
                                .file(replacePart)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyToken))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.currentVersionNumber").value(2))
                                .andExpect(jsonPath("$.originalFilename").value("DBMS_v2.pdf"));

                // Version history has 2 entries (v2 current, v1 preserved)
                MvcResult histRes = mockMvc.perform(get("/api/v1/files/" + fileId + "/versions")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$", hasSize(2)))
                                .andExpect(jsonPath("$[0].versionNumber").value(2))
                                .andExpect(jsonPath("$[0].current").value(true))
                                .andExpect(jsonPath("$[1].versionNumber").value(1))
                                .andExpect(jsonPath("$[1].current").value(false))
                                .andReturn();

                JsonNode histJson = objectMapper.readTree(histRes.getResponse().getContentAsString());
                UUID v1Id = UUID.fromString(histJson.get(1).get("id").asText());
                String v1Checksum = histJson.get(1).get("checksumSha256").asText();

                // Restore Version 1 -> creates Version 3 with Version 1's content
                MvcResult restoreRes = mockMvc
                                .perform(post("/api/v1/files/" + fileId + "/versions/" + v1Id + "/restore")
                                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyToken))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.currentVersionNumber").value(3))
                                .andExpect(jsonPath("$.checksumSha256").value(v1Checksum))
                                .andReturn();

                JsonNode restoredJson = objectMapper.readTree(restoreRes.getResponse().getContentAsString());
                UUID v3Id = UUID.fromString(restoredJson.get("currentVersionId").asText());
                assertNotEquals(v1Id, v3Id);

                // Verify composite FK prevents referencing another file's version
                UUID otherFileId = uploadFile(facultyToken, offeringId, null, "Other File", v1Bytes, "Other.pdf");
                FileEntity otherFile = fileRepository.findById(otherFileId).orElseThrow();
                UUID otherVersionId = otherFile.getCurrentVersion().getId();

                assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                                "UPDATE files SET current_version_id = ? WHERE id = ?",
                                otherVersionId, fileId));
        }

        @Test
        void storageAndOutbox_handlesUploadFailureAndOutboxRetryAndReferenceGuard() throws Exception {
                UUID offeringId = createSubjectAndOffering("CS404", "Algorithms", "ALGO", "A");
                String facultyToken = createFacultyAndAssign("fac-algo@vignan.edu.in", "EMP404", offeringId);

                byte[] pdfBytes = "%PDF-1.4\n%Algo\n%%EOF".getBytes(StandardCharsets.US_ASCII);
                MockMultipartFile filePart = new MockMultipartFile("file", "Algo.pdf", "application/pdf", pdfBytes);

                // 1. Simulated storage upload failure -> 502 and no DB records created
                storageService.setFailNextUpload(true);
                mockMvc.perform(multipart("/api/v1/offerings/" + offeringId + "/files")
                                .file(filePart)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyToken))
                                .andExpect(status().isBadGateway());
                assertEquals(0, fileRepository.count());
                assertEquals(0, storageService.count());

                // 2. Outbox retry lifecycle: enqueue orphan key, fail first delete, succeed on
                // retry
                String orphanKey = "offerings/" + offeringId + "/files/orphan-1";
                storageService.putDirect(storageProperties.getBucket(), orphanKey, pdfBytes, "application/pdf");
                assertTrue(storageService.exists(storageProperties.getBucket(), orphanKey));

                storageOutboxService.enqueueDeletion(storageProperties.getBucket(), orphanKey, "DB rollback");
                // Idempotent duplicate enqueue should not create a second PENDING row
                storageOutboxService.enqueueDeletion(storageProperties.getBucket(), orphanKey, "Duplicate");
                assertEquals(1, outboxRepository.count());

                // First worker run fails delete -> retryCount=1, still PENDING
                storageService.setFailNextDelete(true);
                storageOutboxService.processPendingDeletions();
                StorageDeletionOutbox outbox = outboxRepository.findAll().get(0);
                assertEquals(StorageDeletionOutboxStatus.PENDING, outbox.getStatus());
                assertEquals(1, outbox.getRetryCount());
                assertTrue(storageService.exists(storageProperties.getBucket(), orphanKey));

                // Reset nextRetryAt to 24 hours in the past (timezone-safe) so we can trigger
                // retry immediately
                jdbcTemplate.update(
                                "UPDATE storage_deletion_outbox SET next_retry_at = DATEADD('HOUR', -24, CURRENT_TIMESTAMP)");
                storageOutboxService.processPendingDeletions();
                outbox = outboxRepository.findAll().get(0);
                assertEquals(StorageDeletionOutboxStatus.COMPLETED, outbox.getStatus());
                assertFalse(storageService.exists(storageProperties.getBucket(), orphanKey));

                // 3. Safety guard: outbox must NOT delete a key still referenced by
                // file_versions
                UUID savedFileId = uploadFile(facultyToken, offeringId, null, "Protected", pdfBytes, "Protected.pdf");
                FileVersion savedVersion = fileVersionRepository
                                .findByFileIdWithUploaderOrderByVersionNumberDesc(savedFileId).get(0);
                storageOutboxService.enqueueDeletion(
                                storageProperties.getBucket(), savedVersion.getStoragePath(), "Accidental enqueue");
                storageOutboxService.processPendingDeletions();
                assertTrue(storageService.exists(storageProperties.getBucket(), savedVersion.getStoragePath()));
        }

        @Test
        void deletion_softDeleteAndRecursiveFolderDeleteHideFilesButPreserveHistory() throws Exception {
                UUID offeringId = createSubjectAndOffering("CS405", "Software Engg", "SE", "A");
                String facultyToken = createFacultyAndAssign("fac-se@vignan.edu.in", "EMP405", offeringId);
                String studentToken = registerAndVerifyStudent("221FA04109", "stu-se@vignan.edu.in", "A");

                UUID parentFolder = createFolder(facultyToken, offeringId, null, "Module 1");
                UUID childFolder = createFolder(facultyToken, offeringId, parentFolder, "Slides");

                byte[] pdfBytes = "%PDF-1.4\n%SE Slides\n%%EOF".getBytes(StandardCharsets.US_ASCII);
                UUID rootFileId = uploadFile(facultyToken, offeringId, null, "Syllabus", pdfBytes, "Syllabus.pdf");
                UUID nestedFileId = uploadFile(facultyToken, offeringId, childFolder, "Lecture 1", pdfBytes, "L1.pdf");

                FileVersion nestedVersion = fileVersionRepository
                                .findByFileIdWithUploaderOrderByVersionNumberDesc(nestedFileId).get(0);

                // Soft-delete root file
                mockMvc.perform(delete("/api/v1/files/" + rootFileId)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyToken))
                                .andExpect(status().isNoContent());

                // Soft-deleted file cannot be viewed or downloaded
                mockMvc.perform(get("/api/v1/files/" + rootFileId)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                                .andExpect(status().isNotFound());
                mockMvc.perform(post("/api/v1/files/" + rootFileId + "/download-url")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                                .andExpect(status().isNotFound());

                // Recursively soft-delete parentFolder -> nestedFileId must also be
                // soft-deleted
                mockMvc.perform(delete("/api/v1/folders/" + parentFolder)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyToken))
                                .andExpect(status().isNoContent());

                mockMvc.perform(get("/api/v1/files/" + nestedFileId)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                                .andExpect(status().isNotFound());
                mockMvc.perform(post("/api/v1/files/" + nestedFileId + "/download-url")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                                .andExpect(status().isNotFound());

                // Offering listing now has 0 active files
                mockMvc.perform(get("/api/v1/offerings/" + offeringId + "/files")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.content", hasSize(0)));

                // Version metadata & storage object remain preserved after soft delete
                assertTrue(fileVersionRepository.findById(nestedVersion.getId()).isPresent());
                assertTrue(storageService.exists(storageProperties.getBucket(), nestedVersion.getStoragePath()));
        }

        // --- Helpers ---

        private UUID uploadFile(
                        String token,
                        UUID offeringId,
                        UUID folderId,
                        String title,
                        byte[] content,
                        String filename) throws Exception {
                MockMultipartFile part = new MockMultipartFile("file", filename, "application/pdf", content);
                var req = multipart("/api/v1/offerings/" + offeringId + "/files")
                                .file(part)
                                .param("title", title)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
                if (folderId != null) {
                        req.param("folderId", folderId.toString());
                }
                MvcResult res = mockMvc.perform(req)
                                .andExpect(status().isCreated())
                                .andReturn();
                return UUID.fromString(
                                objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText());
        }

        private UUID createSubjectAndOffering(String code, String name, String shortName, String section)
                        throws Exception {
                MvcResult subRes = mockMvc.perform(post("/api/v1/admin/subjects")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new CreateSubjectRequest(code, name, shortName, SubjectType.THEORY, 4,
                                                                null, null))))
                                .andExpect(status().isCreated())
                                .andReturn();
                UUID subjectId = UUID.fromString(
                                objectMapper.readTree(subRes.getResponse().getContentAsString()).get("id").asText());

                MvcResult offRes = mockMvc.perform(post("/api/v1/admin/offerings")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new CreateOfferingRequest(
                                                                subjectId, cseBranch.getId(), year2.getId(),
                                                                sem21.getId(), section))))
                                .andExpect(status().isCreated())
                                .andReturn();
                return UUID.fromString(
                                objectMapper.readTree(offRes.getResponse().getContentAsString()).get("id").asText());
        }

        private String createFacultyAndAssign(String email, String empId, UUID offeringId) throws Exception {
                MvcResult facRes = mockMvc.perform(post("/api/v1/admin/faculty")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new CreateFacultyRequest(
                                                "Prof. " + empId, email, "FacPass123!", null,
                                                empId, "Professor", "CSE", "Block A", null))))
                                .andExpect(status().isCreated())
                                .andReturn();
                UUID facId = UUID.fromString(
                                objectMapper.readTree(facRes.getResponse().getContentAsString()).get("id").asText());

                mockMvc.perform(post("/api/v1/admin/offerings/" + offeringId + "/assign")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new AssignFacultyRequest(facId))))
                                .andExpect(status().isOk());

                return loginAndGetAccessToken(email, "FacPass123!");
        }

        private UUID createFolder(String token, UUID offeringId, UUID parentId, String name) throws Exception {
                MvcResult res = mockMvc.perform(post("/api/v1/folders")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new CreateFolderRequest(offeringId, parentId, name))))
                                .andExpect(status().isCreated())
                                .andReturn();
                return UUID.fromString(
                                objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText());
        }

        private String registerStudentOnly(String roll, String email, String section) throws Exception {
                mockMvc.perform(post("/api/v1/auth/register/student")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new StudentRegisterRequest(
                                                "Student " + roll, email, "StuPass123!",
                                                roll, "2022-2026", cseBranch.getId(), year2.getId(), sem21.getId(),
                                                section, null))))
                                .andExpect(status().isCreated());
                return loginAndGetAccessToken(email, "StuPass123!");
        }

        private String registerAndVerifyStudent(String roll, String email, String section) throws Exception {
                MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register/student")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new StudentRegisterRequest(
                                                "Student " + roll, email, "StuPass123!",
                                                roll, "2022-2026", cseBranch.getId(), year2.getId(), sem21.getId(),
                                                section, null))))
                                .andExpect(status().isCreated())
                                .andReturn();
                UUID studentId = UUID.fromString(
                                objectMapper.readTree(regRes.getResponse().getContentAsString()).get("id").asText());

                mockMvc.perform(patch("/api/v1/admin/students/" + studentId + "/verify")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                                new VerifyStudentRequest(VerificationStatus.VERIFIED))))
                                .andExpect(status().isOk());

                return loginAndGetAccessToken(email, "StuPass123!");
        }

        private String loginAndGetAccessToken(String email, String password) throws Exception {
                MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                                .andExpect(status().isOk())
                                .andReturn();
                return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
        }
}
