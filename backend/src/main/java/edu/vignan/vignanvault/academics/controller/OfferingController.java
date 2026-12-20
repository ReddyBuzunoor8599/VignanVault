package edu.vignan.vignanvault.academics.controller;

import edu.vignan.vignanvault.academics.dto.SubjectOfferingResponse;
import edu.vignan.vignanvault.academics.service.AcademicService;
import edu.vignan.vignanvault.security.UserPrincipal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/offerings")
public class OfferingController {

    private final AcademicService academicService;

    public OfferingController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<List<SubjectOfferingResponse>> getStudentOfferings(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(academicService.getOfferingsForStudent(principal.getId()));
    }

    @GetMapping("/faculty")
    @PreAuthorize("hasRole('FACULTY')")
    public ResponseEntity<List<SubjectOfferingResponse>> getFacultyOfferings(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(academicService.getOfferingsForFaculty(principal.getId()));
    }
}
