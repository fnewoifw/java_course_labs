package space.cosmocats.marketplace.ordering.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import space.cosmocats.marketplace.ordering.api.dto.PopularProductResponse;
import space.cosmocats.marketplace.ordering.application.report.SalesReportService;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final SalesReportService reportService;
    private final OrderMapper orderMapper;

    /** ?since=2026-11-01&limit=10 — since defaults to 30 days ago. */
    @GetMapping("/popular-products")
    public List<PopularProductResponse> popularProducts(
            @RequestParam(required = false) LocalDate since,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "must be between 1 and 50")
            @Max(value = 50, message = "must be between 1 and 50") int limit) {
        return orderMapper.toReport(reportService.popularProducts(since, limit));
    }
}
