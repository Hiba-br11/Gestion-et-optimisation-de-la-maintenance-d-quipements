package tn.enetcom.maintenance.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.enetcom.maintenance.dto.DashboardStats;
import tn.enetcom.maintenance.service.StatistiquesService;

@RestController
@RequestMapping("/api/statistiques")
@RequiredArgsConstructor
public class StatistiquesController {

    private final StatistiquesService statistiquesService;

    @GetMapping
    public DashboardStats getDashboardStats() {
        return statistiquesService.getDashboardStats();
    }
}
