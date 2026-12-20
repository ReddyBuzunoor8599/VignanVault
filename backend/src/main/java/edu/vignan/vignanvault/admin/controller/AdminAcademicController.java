package edu.vignan.vignanvault.admin.controller;

import edu.vignan.vignanvault.academics.dto.AssignFacultyRequest;
import edu.vignan.vignanvault.academics.dto.CreateOfferingRequest;
import edu.vignan.vignanvault.academics.dto.CreateSubjectRequest;
import edu.vignan.vignanvault.academics.dto.SubjectOfferingResponse;
import edu.vignan.vignanvault.academics.dto.SubjectResponse;
import edu.vignan.vignanvault.academics.service.AcademicService;
import edu.vignan.vignanvault.security.UserPrincipal;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAcademicController {

    private final AcademicService academicService;

    public AdminAcademicController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @PostMapping("/subjects")
    public ResponseEntity<SubjectResponse> createSubject(@Valid @RequestBody CreateSubjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.createSubject(request));
    }

    @PostMapping("/offerings")
    public ResponseEntity<SubjectOfferingResponse> createOffering(@Valid @RequestBody CreateOfferingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.createOffering(request));
    }

    @PostMapping("/offerings/{offeringId}/assign")
    public ResponseEntity<SubjectOfferingResponse> assignFaculty(
            @PathVariable UUID offeringId,
            @Valid @RequestBody AssignFacultyRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(academicService.assignFaculty(offeringId, request, principal.getId()));
    }
}
