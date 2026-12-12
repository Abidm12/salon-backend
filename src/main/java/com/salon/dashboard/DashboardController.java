package com.salon.dashboard;

import com.salon.dashboard.DashboardService.DailyRevenue;
import com.salon.dashboard.DashboardService.DashboardSummary;
import com.salon.dashboard.DashboardService.ServiceStats;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Admin-only (covered by the /api/admin/** rule in SecurityConfig). */
@RestController
@RequestMapping("/api/admin/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** Pending count, today's bookings by status, today's revenue, and this week's and month's revenue. */
    @GetMapping("/summary")
    public DashboardSummary summary() {
        return dashboardService.summary();
    }

    /** Daily revenue, e.g. ?from=2026-12-01&to=2026-12-31. Both optional (default: last 30 days). */
    @GetMapping("/revenue")
    public List<DailyRevenue> revenue(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return dashboardService.dailyRevenue(from, to);
    }

    /** Best services by revenue, e.g. ?limit=5. Same optional from/to as /revenue. */
    @GetMapping("/top-services")
    public List<ServiceStats> topServices(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer limit) {
        return dashboardService.topServices(from, to, limit);
    }
}
