package com.github.accessreport.model;

import java.time.Instant;
import java.util.List;

public record AccessReportResponse(
        String organization,
        Instant generatedAt,
        int repositoryCount,
        int userCount,
        List<UserAccess> users
) {
}
