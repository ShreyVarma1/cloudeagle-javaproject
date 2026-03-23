package com.github.accessreport.api;

import com.github.accessreport.model.AccessReportResponse;
import com.github.accessreport.service.AccessReportService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api")
public class AccessReportController {

    private final AccessReportService accessReportService;

    public AccessReportController(AccessReportService accessReportService) {
        this.accessReportService = accessReportService;
    }

    @GetMapping("/access-report")
    public AccessReportResponse getAccessReport(@RequestParam("org") @NotBlank String organization) {
        return accessReportService.buildReport(organization);
    }
}
