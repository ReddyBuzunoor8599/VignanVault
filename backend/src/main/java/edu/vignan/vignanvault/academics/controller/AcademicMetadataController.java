package edu.vignan.vignanvault.academics.controller;

import edu.vignan.vignanvault.academics.dto.AcademicMetadataResponse;
import edu.vignan.vignanvault.academics.service.AcademicService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/academics")
public class AcademicMetadataController {

    private final AcademicService academicService;

    public AcademicMetadataController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @GetMapping("/metadata")
    public ResponseEntity<AcademicMetadataResponse> getMetadata() {
        return ResponseEntity.ok(academicService.getMetadata());
    }
}
