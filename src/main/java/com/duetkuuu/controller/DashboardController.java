package com.duetkuuu.controller;

import com.duetkuuu.dto.ChartDataDto;
import com.duetkuuu.dto.DashboardSummaryDto;
import com.duetkuuu.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        DashboardSummaryDto summary = dashboardService.getSummary();
        model.addAttribute("summary", summary);
        model.addAttribute("activeMenu", "dashboard");
        return "dashboard";
    }

    @GetMapping("/api/report/weekly-chart")
    @ResponseBody
    public ChartDataDto weeklyChart() {
        return dashboardService.getWeeklyChartData();
    }
}
