package edu.vignan.vignanvault.files;

import edu.vignan.vignanvault.academics.entity.AcademicYear;
import edu.vignan.vignanvault.academics.entity.Branch;
import edu.vignan.vignanvault.academics.entity.FacultySubjectOffering;
import edu.vignan.vignanvault.academics.entity.Semester;
import edu.vignan.vignanvault.academics.entity.Subject;
import edu.vignan.vignanvault.academics.entity.SubjectOffering;
import edu.vignan.vignanvault.academics.entity.SubjectType;
import edu.vignan.vignanvault.academics.repository.AcademicYearRepository;
import edu.vignan.vignanvault.academics.repository.BranchRepository;
import edu.vignan.vignanvault.academics.repository.FacultySubjectOfferingRepository;
import edu.vignan.vignanvault.academics.repository.SemesterRepository;
import edu.vignan.vignanvault.academics.repository.SubjectOfferingRepository;
import edu.vignan.vignanvault.academics.repository.SubjectRepository;
import edu.vignan.vignanvault.admin.dto.CreateFacultyRequest;
import edu.vignan.vignanvault.admin.service.AdminService;
import edu.vignan.vignanvault.auth.entity.Role;
import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.repository.FacultyProfileRepository;
import edu.vignan.vignanvault.auth.repository.RefreshTokenRepository;
import edu.vignan.vignanvault.auth.repository.RoleRepository;
import edu.vignan.vignanvault.auth.repository.StudentProfileRepository;
import edu.vignan.vignanvault.auth.repository.UserRepository;
import edu.vignan.vignanvault.files.dto.FileResponse;
import edu.vignan.vignanvault.files.entity.FileEntity;
import edu.vignan.vignanvault.files.entity.FileVersion;
import edu.vignan.vignanvault.files.repository.DownloadHistoryRepository;
import edu.vignan.vignanvault.files.repository.FileRepository;
import edu.vignan.vignanvault.files.repository.FileVersionRepository;
import edu.vignan.vignanvault.files.service.FileService;
import edu.vignan.vignanvault.folders.repository.FolderRepository;
import edu.vignan.vignanvault.security.UserPrincipal;
import edu.vignan.vignanvault.storage.InMemoryStorageService;
import edu.vignan.vignanvault.storage.StorageDeletionOutbox;
import edu.vignan.vignanvault.storage.StorageDeletionOutboxRepository;
import edu.vignan.vignanvault.storage.StorageDeletionOutboxStatus;
import edu.vignan.vignanvault.storage.StorageOutboxService;
import edu.vignan.vignanvault.storage.StorageProperties;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class ConcurrencyAndReliabilityIntegrationTest {

    @Autowired private FileService fileService;
    @Autowired private FileRepository fileRepository;
    @Autowired private FileVersionRepository fileVersionRepository;
    @Autowired private DownloadHistoryRepository downloadHistoryRepository;
    @Autowired private FolderRepository folderRepository;
    @Autowired private FacultySubjectOfferingRepository facultyOfferingRepository;
    @Autowired private SubjectOfferingRepository offeringRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private FacultyProfileRepository facultyProfileRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private BranchRepository branchRepository;
    @Autowired private AcademicYearRepository yearRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AdminService adminService;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private InMemoryStorageService storageService;
    @Autowired private StorageOutboxService storageOutboxService;
    @Autowired private StorageDeletionOutboxRepository outboxRepository;
    @Autowired private StorageProperties storageProperties;

    private UserPrincipal facultyPrincipal;
    private UUID offeringId;

    @BeforeEach
    void setUp() {
        cleanDatabase();
        storageService.clear();

        if (roleRepository.count() == 0) {
            roleRepository.saveAll(List.of(
                    new Role(RoleName.STUDENT),
                    new Role(RoleName.FACULTY),
                    new Role(RoleName.ADMIN)
            ));
        }

        Branch cse = branchRepository.findByCodeIgnoreCase("CSE")
                .orElseGet(() -> branchRepository.save(new Branch("CSE", "Computer Science & Engineering")));
        AcademicYear year2 = yearRepository.findAll().stream()
                .filter(y -> y.getYearNumber() == 2)
                .findFirst()
                .orElseGet(() -> yearRepository.save(new AcademicYear(2, "2nd Year", "Year 2")));
        Semester sem21 = semesterRepository.findAll().stream()
                .filter(s -> s.getCode().equals("2-1"))
                .findFirst()
                .orElseGet(() -> semesterRepository.save(new Semester(year2, "2-1", "Semester 2-1")));

        Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
        Role facultyRole = roleRepository.findByName(RoleName.FACULTY).orElseThrow();
        String hash = passwordEncoder.encode("Pass123!");

        User admin = userRepository.save(new User(adminRole, "Admin", "admin-conc@vignan.edu.in", hash, null));
        var facultyDto = adminService.createFaculty(new CreateFacultyRequest(
                "Faculty", "fac-conc@vignan.edu.in", "Pass123!", null,
                "EMP901", "Prof", "CSE", "A1", null));
        User faculty = userRepository.findById(facultyDto.id()).orElseThrow();

        Subject subject = subjectRepository.save(new Subject("CS901", "Concurrency", "CONC", SubjectType.THEORY, 4, null, null));
        SubjectOffering offering = offeringRepository.save(new SubjectOffering(subject, cse, year2, sem21, "A"));
        facultyOfferingRepository.save(new FacultySubjectOffering(faculty, offering, admin));

        offeringId = offering.getId();
        facultyPrincipal = new UserPrincipal(faculty, null);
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
    void concurrentReplacements_serializeSafelyWithSequentialVersions() throws Exception {
        byte[] v1Bytes = "%PDF-1.4\n%v1\n%%EOF".getBytes(StandardCharsets.US_ASCII);
        FileResponse uploaded = fileService.uploadFile(
                offeringId, null, "Notes", null, null,
                new MockMultipartFile("file", "notes_v1.pdf", "application/pdf", v1Bytes),
                facultyPrincipal
        );

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<FileResponse> taskA = () -> {
            ready.countDown();
            assertTrue(start.await(5, TimeUnit.SECONDS));
            return fileService.replaceFile(
                    uploaded.id(),
                    new MockMultipartFile("file", "notes_a.pdf", "application/pdf",
                            "%PDF-1.4\n%vA\n%%EOF".getBytes(StandardCharsets.US_ASCII)),
                    null, null, null, facultyPrincipal
            );
        };

        Callable<FileResponse> taskB = () -> {
            ready.countDown();
            assertTrue(start.await(5, TimeUnit.SECONDS));
            return fileService.replaceFile(
                    uploaded.id(),
                    new MockMultipartFile("file", "notes_b.pdf", "application/pdf",
                            "%PDF-1.4\n%vB\n%%EOF".getBytes(StandardCharsets.US_ASCII)),
                    null, null, null, facultyPrincipal
            );
        };

        Future<FileResponse> fA = pool.submit(taskA);
        Future<FileResponse> fB = pool.submit(taskB);
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();

        FileResponse rA = fA.get(15, TimeUnit.SECONDS);
        FileResponse rB = fB.get(15, TimeUnit.SECONDS);
        pool.shutdown();

        List<FileVersion> versions = fileVersionRepository
                .findByFileIdWithUploaderOrderByVersionNumberDesc(uploaded.id());
        assertEquals(3, versions.size());
        assertEquals(List.of(3, 2, 1), versions.stream().map(FileVersion::getVersionNumber).toList());

        FileEntity reloaded = fileRepository.findActiveByIdWithDetails(uploaded.id()).orElseThrow();
        assertNotNull(reloaded.getCurrentVersion());
        assertEquals(3, reloaded.getCurrentVersion().getVersionNumber());
        assertTrue(rA.currentVersionNumber() != rB.currentVersionNumber());
    }

    @Test
    void concurrentReplaceAndRestore_produceSequentialVersionsAndConsistentPointer() throws Exception {
        FileResponse v1 = fileService.uploadFile(
                offeringId, null, "Doc", null, null,
                new MockMultipartFile("file", "doc_v1.pdf", "application/pdf",
                        "%PDF-1.4\n%v1\n%%EOF".getBytes(StandardCharsets.US_ASCII)),
                facultyPrincipal
        );
        fileService.replaceFile(
                v1.id(),
                new MockMultipartFile("file", "doc_v2.pdf", "application/pdf",
                        "%PDF-1.4\n%v2\n%%EOF".getBytes(StandardCharsets.US_ASCII)),
                null, null, null, facultyPrincipal
        );

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Future<FileResponse> replaceFuture = pool.submit(() -> {
            ready.countDown();
            assertTrue(start.await(5, TimeUnit.SECONDS));
            return fileService.replaceFile(
                    v1.id(),
                    new MockMultipartFile("file", "doc_v3.pdf", "application/pdf",
                            "%PDF-1.4\n%v3\n%%EOF".getBytes(StandardCharsets.US_ASCII)),
                    null, null, null, facultyPrincipal
            );
        });

        Future<FileResponse> restoreFuture = pool.submit(() -> {
            ready.countDown();
            assertTrue(start.await(5, TimeUnit.SECONDS));
            return fileService.restoreVersion(v1.id(), v1.currentVersionId(), facultyPrincipal);
        });

        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();

        replaceFuture.get(15, TimeUnit.SECONDS);
        restoreFuture.get(15, TimeUnit.SECONDS);
        pool.shutdown();

        List<FileVersion> versions = fileVersionRepository
                .findByFileIdWithUploaderOrderByVersionNumberDesc(v1.id());
        assertEquals(4, versions.size());
        assertEquals(List.of(4, 3, 2, 1), versions.stream().map(FileVersion::getVersionNumber).toList());

        FileEntity reloaded = fileRepository.findActiveByIdWithDetails(v1.id()).orElseThrow();
        assertEquals(4, reloaded.getCurrentVersion().getVersionNumber());
    }

    @Test
    void concurrentOutboxWorkers_andExpiredLeaseRecovery() throws Exception {
        String bucket = storageProperties.getBucket();
        byte[] bytes = "%PDF-1.4\n%orphan\n%%EOF".getBytes(StandardCharsets.US_ASCII);

        for (int i = 1; i <= 4; i++) {
            String key = "offerings/" + offeringId + "/files/orphan-" + i;
            storageService.putDirect(bucket, key, bytes, "application/pdf");
            storageOutboxService.enqueueDeletion(bucket, key, "Orphan " + i);
        }
        storageService.resetDeleteCallCount();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Callable<Integer> worker = () -> {
            ready.countDown();
            assertTrue(start.await(5, TimeUnit.SECONDS));
            return storageOutboxService.processPendingDeletions();
        };

        Future<Integer> w1 = pool.submit(worker);
        Future<Integer> w2 = pool.submit(worker);
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();

        int totalClaimed = w1.get(15, TimeUnit.SECONDS) + w2.get(15, TimeUnit.SECONDS);
        pool.shutdown();

        assertEquals(4, totalClaimed);
        assertEquals(4, storageService.getDeleteCallCount());
        assertTrue(outboxRepository.findAll().stream()
                .allMatch(e -> e.getStatus() == StorageDeletionOutboxStatus.COMPLETED));

        // Expired PROCESSING lease recovery vs active PROCESSING lease
        String expiredKey = "offerings/" + offeringId + "/files/expired-lease";
        String activeKey = "offerings/" + offeringId + "/files/active-lease";
        storageService.putDirect(bucket, expiredKey, bytes, "application/pdf");
        storageService.putDirect(bucket, activeKey, bytes, "application/pdf");
        storageOutboxService.enqueueDeletion(bucket, expiredKey, "Crash 1");
        storageOutboxService.enqueueDeletion(bucket, activeKey, "In-flight 2");

        List<StorageDeletionOutbox> rows = outboxRepository.findAll().stream()
                .filter(r -> r.getStatus() == StorageDeletionOutboxStatus.PENDING)
                .toList();
        UUID expiredId = rows.stream().filter(r -> r.getStoragePath().equals(expiredKey)).findFirst().orElseThrow().getId();
        UUID activeId = rows.stream().filter(r -> r.getStoragePath().equals(activeKey)).findFirst().orElseThrow().getId();

        jdbcTemplate.update(
                "UPDATE storage_deletion_outbox SET status = 'PROCESSING', lease_expires_at = DATEADD('HOUR', -24, CURRENT_TIMESTAMP) WHERE id = ?",
                expiredId
        );
        jdbcTemplate.update(
                "UPDATE storage_deletion_outbox SET status = 'PROCESSING', lease_expires_at = DATEADD('HOUR', 24, CURRENT_TIMESTAMP) WHERE id = ?",
                activeId
        );

        int recovered = storageOutboxService.processPendingDeletions();
        assertEquals(1, recovered);
        assertFalse(storageService.exists(bucket, expiredKey));
        assertTrue(storageService.exists(bucket, activeKey));
        assertEquals(StorageDeletionOutboxStatus.COMPLETED, outboxRepository.findById(expiredId).orElseThrow().getStatus());
        assertEquals(StorageDeletionOutboxStatus.PROCESSING, outboxRepository.findById(activeId).orElseThrow().getStatus());
    }
}
