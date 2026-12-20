package edu.vignan.vignanvault.academics;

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
import edu.vignan.vignanvault.folders.dto.CreateFolderRequest;
import edu.vignan.vignanvault.folders.dto.UpdateFolderRequest;
import edu.vignan.vignanvault.folders.repository.FolderRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OfferingAndFolderIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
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

    private Branch cseBranch;
    private AcademicYear year2;
    private Semester sem21;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        folderRepository.deleteAll();
        facultyOfferingRepository.deleteAll();
        offeringRepository.deleteAll();
        subjectRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        studentProfileRepository.deleteAll();
        facultyProfileRepository.deleteAll();
        userRepository.deleteAll();

        if (roleRepository.count() == 0) {
            roleRepository.saveAll(List.of(
                    new Role(RoleName.STUDENT),
                    new Role(RoleName.FACULTY),
                    new Role(RoleName.ADMIN)
            ));
        }

        cseBranch = branchRepository.findByCodeIgnoreCase("CSE")
                .orElseGet(() -> branchRepository.save(new Branch("CSE", "Computer Science & Engineering")));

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
                "admin@vignan.edu.in",
                passwordEncoder.encode("AdminPass123!"),
                null
        ));
        adminToken = loginAndGetToken("admin@vignan.edu.in", "AdminPass123!");
    }

    @Test
    void publicMetadataAndOfferingsAndFolderLifecycleWithAuthorization() throws Exception {
        // 1. Public metadata endpoint
        mockMvc.perform(get("/api/v1/academics/metadata"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.branches[0].code").value("CSE"));

        // 2. Admin creates subject + two offerings (Section A & Section B)
        UUID subjectId = createSubject("CS2101", "Computer Networks", "CN");
        UUID offeringSecA = createOffering(subjectId, cseBranch.getId(), year2.getId(), sem21.getId(), "Section A");
        UUID offeringSecB = createOffering(subjectId, cseBranch.getId(), year2.getId(), sem21.getId(), "Section B");

        // 3. Admin provisions two faculty members, assigns only Faculty 1 to Section A
        UUID fac1Id = createFaculty("Dr. Anitha Rao", "anitha@vignan.edu.in", "VV-FAC-001");
        createFaculty("Prof. Prakash", "prakash@vignan.edu.in", "VV-FAC-002");

        mockMvc.perform(post("/api/v1/admin/offerings/{offeringId}/assign", offeringSecA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignFacultyRequest(fac1Id))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.facultyNames[0]").value("Dr. Anitha Rao"));

        String fac1Token = loginAndGetToken("anitha@vignan.edu.in", "FacultyPass123");
        String fac2Token = loginAndGetToken("prakash@vignan.edu.in", "FacultyPass123");

        // Faculty 1 sees Section A; Faculty 2 sees empty
        mockMvc.perform(get("/api/v1/offerings/faculty")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fac1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].section").value("Section A"));

        mockMvc.perform(get("/api/v1/offerings/faculty")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fac2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // 4. Register & verify Student in Section A
        UUID stuId = registerStudent("Nikhil", "nikhil@vignan.edu.in", "2301A0512", "Section A");
        verifyStudent(stuId);
        String studentToken = loginAndGetToken("nikhil@vignan.edu.in", "StrongPass123");

        // Student sees only Section A offering
        mockMvc.perform(get("/api/v1/offerings/student")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(offeringSecA.toString()));

        // 5. Faculty 1 creates parent + child folder in Section A; duplicate name -> 409
        UUID unit1Id = createFolder(fac1Token, offeringSecA, null, "Unit 1");
        UUID slidesId = createFolder(fac1Token, offeringSecA, unit1Id, "Slides");

        mockMvc.perform(post("/api/v1/folders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fac1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFolderRequest(offeringSecA, null, "unit 1"))))
                .andExpect(status().isConflict());

        // Cross-offering parent rejected -> 400
        mockMvc.perform(post("/api/v1/folders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFolderRequest(offeringSecB, unit1Id, "Bad"))))
                .andExpect(status().isBadRequest());

        // 6. Unassigned Faculty 2 cannot read or create folders in Section A -> 403
        mockMvc.perform(get("/api/v1/offerings/{offeringId}/folders", offeringSecA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fac2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/folders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fac2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFolderRequest(offeringSecA, null, "Hack"))))
                .andExpect(status().isForbidden());

        // 7. Student can read Section A folders, cannot read Section B folders, cannot create/delete
        mockMvc.perform(get("/api/v1/offerings/{offeringId}/folders", offeringSecA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Unit 1"));

        mockMvc.perform(get("/api/v1/offerings/{offeringId}/folders", offeringSecB)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/folders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFolderRequest(offeringSecA, null, "StudentFld"))))
                .andExpect(status().isForbidden());

        // 8. Cycle prevention: moving Unit 1 into its child Slides -> 400
        mockMvc.perform(patch("/api/v1/folders/{folderId}", unit1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fac1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateFolderRequest(null, slidesId, false))))
                .andExpect(status().isBadRequest());

        // Rename Slides -> Lecture Slides
        mockMvc.perform(patch("/api/v1/folders/{folderId}", slidesId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fac1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateFolderRequest("Lecture Slides", null, false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Lecture Slides"));

        // 9. Soft delete Unit 1 cascades to Slides
        mockMvc.perform(delete("/api/v1/folders/{folderId}", unit1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fac1Token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/offerings/{offeringId}/folders", offeringSecA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Child folder is also soft-deleted
        mockMvc.perform(get("/api/v1/offerings/{offeringId}/folders", offeringSecA)
                        .param("parentId", unit1Id.toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fac1Token))
                .andExpect(status().isNotFound());

        // 10. Folder name can be reused after soft deletion
        UUID recreatedUnit1Id = createFolder(fac1Token, offeringSecA, null, "Unit 1");
        mockMvc.perform(get("/api/v1/offerings/{offeringId}/folders", offeringSecA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + fac1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(recreatedUnit1Id.toString()));
    }

    @Test
    void phase3AuditSecurityProgressionAndIntegrityChecks() throws Exception {
        AcademicYear year3 = yearRepository.findAll().stream()
                .filter(y -> y.getYearNumber() == 3)
                .findFirst()
                .orElseGet(() -> yearRepository.save(new AcademicYear(3, "3rd Year", "Year 3")));
        Semester sem31 = semesterRepository.findAll().stream()
                .filter(s -> s.getCode().equals("3-1"))
                .findFirst()
                .orElseGet(() -> semesterRepository.save(new Semester(year3, "3-1", "Semester 3-1")));

        UUID subjectId = createSubject("CS2102", "Operating Systems", "OS");
        UUID offering21A = createOffering(subjectId, cseBranch.getId(), year2.getId(), sem21.getId(), "Section A");

        // 1. Duplicate offering & year/semester mismatch rejected
        mockMvc.perform(post("/api/v1/admin/offerings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateOfferingRequest(subjectId, cseBranch.getId(), year2.getId(), sem21.getId(), "Section A")
                        )))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/admin/offerings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateOfferingRequest(subjectId, cseBranch.getId(), year3.getId(), sem21.getId(), "Section A")
                        )))
                .andExpect(status().isBadRequest());

        // 2. Faculty cannot self-assign or create subjects/offerings; inactive faculty cannot be assigned
        UUID facId = createFaculty("Dr. Rao", "rao@vignan.edu.in", "VV-FAC-010");
        String facToken = loginAndGetToken("rao@vignan.edu.in", "FacultyPass123");

        mockMvc.perform(post("/api/v1/admin/offerings/{offeringId}/assign", offering21A)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + facToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignFacultyRequest(facId))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/subjects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + facToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateSubjectRequest("CS9999", "Hack", "H", SubjectType.THEORY, 3, null, null)
                        )))
                .andExpect(status().isForbidden());

        User facUser = userRepository.findById(facId).orElseThrow();
        facUser.setActive(false);
        userRepository.save(facUser);

        mockMvc.perform(post("/api/v1/admin/offerings/{offeringId}/assign", offering21A)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignFacultyRequest(facId))))
                .andExpect(status().isBadRequest());

        // 3. Student progression immediately updates eligible offerings
        UUID stuId = registerStudent("Student A", "stua@vignan.edu.in", "2301A0777", "Section A");
        verifyStudent(stuId);
        String stuToken = loginAndGetToken("stua@vignan.edu.in", "StrongPass123");

        mockMvc.perform(get("/api/v1/offerings/student")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(patch("/api/v1/admin/students/progression")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new edu.vignan.vignanvault.admin.dto.StudentProgressionRequest(
                                        List.of(stuId), year3.getId(), sem31.getId(), "Section B")
                        )))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/offerings/student")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + stuToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // 4. Folder self-parenting, moveToRoot, and random UUID guessing
        UUID rootA = createFolder(adminToken, offering21A, null, "RootA");
        UUID rootB = createFolder(adminToken, offering21A, null, "RootB");
        UUID childC = createFolder(adminToken, offering21A, rootA, "ChildC");

        // Self-parenting -> 400
        mockMvc.perform(patch("/api/v1/folders/{folderId}", rootA)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateFolderRequest(null, rootA, false))))
                .andExpect(status().isBadRequest());

        // Move ChildC under RootB, then moveToRoot
        mockMvc.perform(patch("/api/v1/folders/{folderId}", childC)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateFolderRequest(null, rootB, false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentId").value(rootB.toString()));

        mockMvc.perform(patch("/api/v1/folders/{folderId}", childC)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateFolderRequest(null, null, true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentId").isEmpty());

        // Random UUID guessing -> 404
        mockMvc.perform(get("/api/v1/offerings/{offeringId}/folders", UUID.randomUUID())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + stuToken))
                .andExpect(status().isNotFound());
    }

    private UUID createSubject(String code, String name, String shortName) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/admin/subjects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateSubjectRequest(code, name, shortName, SubjectType.THEORY, 4, "Network", "Desc")
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText());
    }

    private UUID createOffering(UUID subjectId, UUID branchId, UUID yearId, UUID semId, String section) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/admin/offerings")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateOfferingRequest(subjectId, branchId, yearId, semId, section)
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText());
    }

    private UUID createFaculty(String name, String email, String empId) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/admin/faculty")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateFacultyRequest(name, email, "FacultyPass123", null, empId, "Prof", "CSE", null, null)
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText());
    }

    private UUID registerStudent(String name, String email, String roll, String section) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new StudentRegisterRequest(name, email, "StrongPass123", roll, "2023-2027",
                                        cseBranch.getId(), year2.getId(), sem21.getId(), section, null)
                        )))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText());
    }

    private void verifyStudent(UUID studentId) throws Exception {
        mockMvc.perform(patch("/api/v1/admin/students/{studentId}/verify", studentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyStudentRequest(VerificationStatus.VERIFIED))))
                .andExpect(status().isOk());
    }

    private UUID createFolder(String token, UUID offeringId, UUID parentId, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/folders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateFolderRequest(offeringId, parentId, name))))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
