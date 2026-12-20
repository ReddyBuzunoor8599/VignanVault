package edu.vignan.vignanvault.admin.controller;

import edu.vignan.vignanvault.admin.dto.CreateFacultyRequest;
import edu.vignan.vignanvault.admin.dto.StudentProgressionRequest;
import edu.vignan.vignanvault.admin.dto.VerifyStudentRequest;
import edu.vignan.vignanvault.admin.service.AdminService;
import edu.vignan.vignanvault.auth.dto.UserResponse;
import edu.vignan.vignanvault.security.UserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/faculty")
    public ResponseEntity<UserResponse> createFaculty(@Valid @RequestBody CreateFacultyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createFaculty(request));
    }

    @PatchMapping("/students/{studentId}/verify")
    public ResponseEntity<UserResponse> verifyStudent(
            @PathVariable UUID studentId,
            @Valid @RequestBody VerifyStudentRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(adminService.verifyStudent(studentId, request, principal.getId()));
    }

    @PatchMapping("/students/progression")
    public ResponseEntity<List<UserResponse>> updateProgression(
            @Valid @RequestBody StudentProgressionRequest request
    ) {
        return ResponseEntity.ok(adminService.updateStudentProgression(request));
    }
}
