package edu.vignan.vignanvault.academics.dto;

import edu.vignan.vignanvault.academics.entity.SubjectType;
import java.util.UUID;

public record SubjectResponse(
        UUID id,
        String code,
        String name,
        String shortName,
        SubjectType type,
        int credits,
        String icon,
        String description
) {}
