package edu.vignan.vignanvault.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.vignan.vignanvault.academics.entity.AcademicYear;
import edu.vignan.vignanvault.academics.entity.Branch;
import edu.vignan.vignanvault.academics.entity.Semester;
import edu.vignan.vignanvault.academics.repository.AcademicYearRepository;
import edu.vignan.vignanvault.academics.repository.BranchRepository;
import edu.vignan.vignanvault.academics.repository.SemesterRepository;
import edu.vignan.vignanvault.admin.dto.CreateFacultyRequest;
import edu.vignan.vignanvault.admin.dto.StudentProgressionRequest;
import edu.vignan.vignanvault.admin.dto.VerifyStudentRequest;
import edu.vignan.vignanvault.auth.dto.LoginRequest;
import edu.vignan.vignanvault.auth.dto.StudentRegisterRequest;
import edu.vignan.vignanvault.auth.entity.Role;
import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.entity.VerificationStatus;
import edu.vignan.vignanvault.auth.repository.RefreshTokenRepository;
import edu.vignan.vignanvault.auth.repository.RoleRepository;
import edu.vignan.vignanvault.auth.repository.StudentProfileRepository;
import edu.vignan.vignanvault.auth.repository.UserRepository;
import edu.vignan.vignanvault.security.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.vignan.vignanvault.config.AdminBootstrapRunner;
import java.nio.charset.StandardCharsets;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private BranchRepository branchRepository;
    @Autowired private AcademicYearRepository yearRepository;
    @Autowired private SemesterRepository semesterRepository;
    @Autowired private edu.vignan.vignanvault.folders.repository.FolderRepository folderRepository;
    @Autowired private edu.vignan.vignanvault.academics.repository.FacultySubjectOfferingRepository facultyOfferingRepository;
    @Autowired private edu.vignan.vignanvault.academics.repository.SubjectOfferingRepository offeringRepository;
    @Autowired private edu.vignan.vignanvault.academics.repository.SubjectRepository subjectRepository;
    @Autowired private edu.vignan.vignanvault.auth.repository.FacultyProfileRepository facultyProfileRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    @Value("${vignanvault.jwt.secret}")
    private String jwtSecret;

    private Branch cseBranch;
    private AcademicYear year2;
    private AcademicYear year3;
    private Semester sem21;
    private Semester sem31;
    private User adminUser;

    @BeforeEach
    void setUp() {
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
        year2 = years.stream().filter(y -> y.getYearNumber() == 2).findFirst()
                .orElseGet(() -> yearRepository.save(new AcademicYear(2, "2nd Year", "Year 2")));
        year3 = years.stream().filter(y -> y.getYearNumber() == 3).findFirst()
                .orElseGet(() -> yearRepository.save(new AcademicYear(3, "3rd Year", "Year 3")));

        List<Semester> sems = semesterRepository.findAll();
        sem21 = sems.stream().filter(s -> s.getCode().equals("2-1")).findFirst()
                .orElseGet(() -> semesterRepository.save(new Semester(year2, "2-1", "Semester 2-1")));
        sem31 = sems.stream().filter(s -> s.getCode().equals("3-1")).findFirst()
                .orElseGet(() -> semesterRepository.save(new Semester(year3, "3-1", "Semester 3-1")));

        Role adminRole = roleRepository.findByName(RoleName.ADMIN).orElseThrow();
        adminUser = userRepository.save(new User(
                adminRole,
                "System Admin",
                "admin@vignan.edu.in",
                passwordEncoder.encode("AdminPass123!"),
                "+91 90000 00000"
        ));
    }

    @Test
    void studentRegistrationDuplicatesAndPendingRestrictionThenAdminVerification() throws Exception {
        StudentRegisterRequest reg = new StudentRegisterRequest(
                "Nikhil Sharma",
                "nikhil@vignan.edu.in",
                "StrongPass123",
                "2301A0512",
                "2023-2027",
                cseBranch.getId(),
                year2.getId(),
                sem21.getId(),
                "Section A",
                "+91 98480 11234"
        );

        // 1. Register student -> 201 Created, PENDING
        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.studentProfile.verificationStatus").value("PENDING"))
                .andReturn();

        UUID studentId = UUID.fromString(
                objectMapper.readTree(regResult.getResponse().getContentAsString()).get("id").asText()
        );

        // 2. Duplicate email -> 409 Conflict
        mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isConflict());

        // 3. Duplicate roll number -> 409 Conflict
        StudentRegisterRequest dupRoll = new StudentRegisterRequest(
                "Other Student", "other@vignan.edu.in", "StrongPass123", "2301A0512",
                "2023-2027", cseBranch.getId(), year2.getId(), sem21.getId(), "Section A", null
        );
        mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dupRoll)))
                .andExpect(status().isConflict());

        // 4. Pending student login blocked -> 403 Forbidden
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("nikhil@vignan.edu.in", "StrongPass123"))))
                .andExpect(status().isForbidden());

        // 5. Admin logs in and verifies student
        String adminToken = loginAndGetAccessToken("admin@vignan.edu.in", "AdminPass123!");
        mockMvc.perform(patch("/api/v1/admin/students/{studentId}/verify", studentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyStudentRequest(VerificationStatus.VERIFIED))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentProfile.verificationStatus").value("VERIFIED"));

        // 6. Verified student can now log in and call /auth/me
        String studentToken = loginAndGetAccessToken("nikhil@vignan.edu.in", "StrongPass123");
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("nikhil@vignan.edu.in"));

        // 7. Student cannot access admin endpoints -> 403 Forbidden
        mockMvc.perform(patch("/api/v1/admin/students/progression")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new StudentProgressionRequest(List.of(studentId), year3.getId(), sem31.getId(), "Section A")
                        )))
                .andExpect(status().isForbidden());

        // 8. Admin updates student progression without changing admissionBatch
        mockMvc.perform(patch("/api/v1/admin/students/progression")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new StudentProgressionRequest(List.of(studentId), year3.getId(), sem31.getId(), "Section B")
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentProfile.admissionBatch").value("2023-2027"))
                .andExpect(jsonPath("$[0].studentProfile.semesterCode").value("3-1"))
                .andExpect(jsonPath("$[0].studentProfile.section").value("Section B"));
    }

    @Test
    void facultyProvisioningAndRoleRestrictionsAndBadLogin() throws Exception {
        // Unsuccessful login -> 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@vignan.edu.in", "WrongPassword"))))
                .andExpect(status().isUnauthorized());

        String adminToken = loginAndGetAccessToken("admin@vignan.edu.in", "AdminPass123!");

        CreateFacultyRequest facultyReq = new CreateFacultyRequest(
                "Dr. Anitha Rao", "anitha@vignan.edu.in", "FacultyPass123", "+91 98480 55678",
                "VV-FAC-042", "Associate Professor", "CSE", "Block A, 308", null
        );

        mockMvc.perform(post("/api/v1/admin/faculty")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(facultyReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("FACULTY"));

        String facultyToken = loginAndGetAccessToken("anitha@vignan.edu.in", "FacultyPass123");

        // Faculty cannot call admin endpoints -> 403
        mockMvc.perform(post("/api/v1/admin/faculty")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(facultyReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    void refreshTokenRotationReuseDetectionAndLogout() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@vignan.edu.in", "AdminPass123!"))))
                .andExpect(status().isOk())
                .andReturn();

        // Refresh token must NOT appear in JSON body
        assertThat(loginResult.getResponse().getContentAsString()).doesNotContain("refreshToken");

        Cookie refreshCookie1 = loginResult.getResponse().getCookie("vv_refresh_token");
        assertThat(refreshCookie1).isNotNull();
        assertThat(refreshCookie1.isHttpOnly()).isTrue();

        // Missing CSRF on refresh -> 403
        mockMvc.perform(post("/api/v1/auth/refresh").cookie(refreshCookie1))
                .andExpect(status().isForbidden());

        // Fetch real CSRF cookie & token from /api/v1/auth/csrf
        MvcResult csrfResult = mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        Cookie xsrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrfCookie).isNotNull();
        String xsrfToken = objectMapper.readTree(csrfResult.getResponse().getContentAsString()).get("token").asText();

        // Valid refresh rotates token
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie1, xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        Cookie refreshCookie2 = refreshResult.getResponse().getCookie("vv_refresh_token");
        assertThat(refreshCookie2).isNotNull();
        assertThat(refreshCookie2.getValue()).isNotEqualTo(refreshCookie1.getValue());

        // Reuse of refreshCookie1 -> 401 AND revokes refreshCookie2
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie1, xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie2, xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfToken))
                .andExpect(status().isUnauthorized());

        // Fresh login + logout revokes token
        MvcResult login2 = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@vignan.edu.in", "AdminPass123!"))))
                .andExpect(status().isOk())
                .andReturn();
        Cookie refreshCookie3 = login2.getResponse().getCookie("vv_refresh_token");

        mockMvc.perform(post("/api/v1/auth/logout")
                        .cookie(refreshCookie3, xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie3, xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingInvalidAndExpiredJwtHandling() throws Exception {
        // Missing JWT -> 401
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());

        // Malformed JWT -> 401
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not.a.valid.jwt"))
                .andExpect(status().isUnauthorized());

        // Expired JWT -> 401
        String expiredToken = Jwts.builder()
                .issuer("vignanvault")
                .subject(adminUser.getId().toString())
                .claim("email", adminUser.getEmail())
                .claim("role", "ADMIN")
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret)))
                .compact();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());

        // Wrong issuer JWT -> 401
        String wrongIssuerToken = Jwts.builder()
                .issuer("untrusted-issuer")
                .subject(adminUser.getId().toString())
                .claim("email", adminUser.getEmail())
                .claim("role", "ADMIN")
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret)))
                .compact();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wrongIssuerToken))
                .andExpect(status().isUnauthorized());

        // Tampered signature JWT -> 401
        String tamperedToken = Jwts.builder()
                .issuer("vignanvault")
                .subject(adminUser.getId().toString())
                .claim("email", adminUser.getEmail())
                .claim("role", "ADMIN")
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(Keys.hmacShaKeyFor("different-secret-key-for-tamper-test-256-bits".getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tamperedToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectedStudentAndInactiveUserAreBlockedAndLogoutRequiresCsrfAndCorsEnforced() throws Exception {
        // 1. Register & reject a student -> login blocked (403)
        StudentRegisterRequest reg = new StudentRegisterRequest(
                "Rejected Student", "rejected@vignan.edu.in", "StrongPass123", "2301A0999",
                "2023-2027", cseBranch.getId(), year2.getId(), sem21.getId(), "Section A", null
        );
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register/student")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andReturn();
        UUID rejectedId = UUID.fromString(
                objectMapper.readTree(regRes.getResponse().getContentAsString()).get("id").asText()
        );

        String adminToken = loginAndGetAccessToken("admin@vignan.edu.in", "AdminPass123!");
        mockMvc.perform(patch("/api/v1/admin/students/{studentId}/verify", rejectedId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyStudentRequest(VerificationStatus.REJECTED))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("rejected@vignan.edu.in", "StrongPass123"))))
                .andExpect(status().isForbidden());

        // 2. Deactivated user cannot use existing JWT or log in
        adminUser.setActive(false);
        userRepository.save(adminUser);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@vignan.edu.in", "AdminPass123!"))))
                .andExpect(status().isForbidden());

        // 3. Logout without CSRF token -> 403 Forbidden
        mockMvc.perform(post("/api/v1/auth/logout"))
                .andExpect(status().isForbidden());

        // 4. CORS allows configured origin and rejects untrusted origin
        mockMvc.perform(options("/api/v1/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));

        mockMvc.perform(options("/api/v1/auth/login")
                        .header(HttpHeaders.ORIGIN, "https://evil.example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminBootstrapProvisionsOnlyWhenNoAdminExists() throws Exception {
        userRepository.deleteAll();
        assertThat(userRepository.existsByRoleName(RoleName.ADMIN)).isFalse();

        AdminBootstrapRunner runner = new AdminBootstrapRunner(
                userRepository, roleRepository, passwordEncoder,
                "Bootstrap Admin", "boot.admin@vignan.edu.in", "BootAdmin123!"
        );
        runner.run(null);
        assertThat(userRepository.existsByRoleName(RoleName.ADMIN)).isTrue();
        assertThat(userRepository.findByEmailIgnoreCase("boot.admin@vignan.edu.in")).isPresent();

        // Running again does not create duplicate or overwrite
        runner.run(null);
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void expiredAndInvalidRefreshTokensAndCookieAttributesAndCsrfEndpoint() throws Exception {
        // 1. CSRF endpoint issues token & XSRF-TOKEN cookie; login sets HttpOnly, SameSite=Strict, Path=/api/v1/auth
        MvcResult csrfRes = mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        assertThat(csrfRes.getResponse().getCookie("XSRF-TOKEN")).isNotNull();

        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("admin@vignan.edu.in", "AdminPass123!"))))
                .andExpect(status().isOk())
                .andReturn();

        String setCookieHeader = loginRes.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookieHeader)
                .contains("vv_refresh_token=")
                .contains("HttpOnly")
                .contains("SameSite=Strict")
                .contains("Path=/api/v1/auth");

        // 2. Invalid/unknown refresh token -> 401
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("vv_refresh_token", "non-existent-opaque-token"))
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        // 3. Expired refresh token -> 401 and marked revoked
        String expiredRaw = jwtService.generateOpaqueRefreshToken();
        String expiredHash = jwtService.hashRefreshToken(expiredRaw);
        refreshTokenRepository.save(new edu.vignan.vignanvault.auth.entity.RefreshToken(
                adminUser, expiredHash, Instant.now().minusSeconds(60)
        ));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("vv_refresh_token", expiredRaw))
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        assertThat(refreshTokenRepository.findByTokenHash(expiredHash))
                .isPresent()
                .get()
                .satisfies(rt -> assertThat(rt.isRevoked()).isTrue());
    }

    private String loginAndGetAccessToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
