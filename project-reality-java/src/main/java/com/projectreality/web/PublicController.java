package com.projectreality.web;

import com.projectreality.model.*;
import com.projectreality.repository.*;
import com.projectreality.service.ProjectService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class PublicController {

    private final ProjectRepository projects;
    private final FinancialRecordRepository financials;
    private final ProgressRecordRepository progress;
    private final CitizenReportRepository reports;
    private final TimelineEventRepository timeline;
    private final ReportResponseRepository responses;
    private final ProjectService projectService;

    @Value("${app.google-maps-api-key:}")
    private String googleMapsApiKey;

    public PublicController(ProjectRepository projects, FinancialRecordRepository financials,
                            ProgressRecordRepository progress, CitizenReportRepository reports,
                            TimelineEventRepository timeline,
                            ReportResponseRepository responses,
                            ProjectService projectService) {
        this.projects = projects;
        this.financials = financials;
        this.progress = progress;
        this.reports = reports;
        this.timeline = timeline;
        this.responses = responses;
        this.projectService = projectService;
    }

    @GetMapping("/")
    public String home(Model model) {
        List<Project> all = projects.findAllByOrderByLastUpdatedAtDesc();
        List<ProjectService.ProjectView> views = projectService.views(all);
        BigDecimal totalBudget = all.stream().map(Project::effectiveBudget)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalSpent = views.stream().map(ProjectService.ProjectView::expenditure)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("views", views);
        model.addAttribute("featured", views.stream().limit(6).toList());
        model.addAttribute("totalProjects", all.size());
        model.addAttribute("totalBudget", ProjectService.money(totalBudget));
        model.addAttribute("totalSpent", ProjectService.money(totalSpent));
        model.addAttribute("ongoing", all.stream()
                .filter(p -> p.getStatus() == ProjectStatus.ONGOING).count());
        model.addAttribute("flagged", views.stream()
                .filter(v -> v.needsReview() || v.risk().total() >= 60).count());
        model.addAttribute("latestEvents", timeline.findTop10ByOrderByEventAtDesc());
        model.addAttribute("verifiedReports", reports.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> r.getStatus().isPublic()).limit(5).toList());
        return "index";
    }

    @GetMapping("/projects")
    public String directory(@RequestParam(required = false) String q,
                            @RequestParam(required = false) String division,
                            @RequestParam(required = false) String district,
                            @RequestParam(required = false) String type,
                            @RequestParam(required = false) String status,
                            Model model) {
        List<Project> all = projects.findAllByOrderByLastUpdatedAtDesc();
        List<Project> filtered = all.stream()
                .filter(p -> q == null || q.isBlank()
                        || p.getName().toLowerCase().contains(q.toLowerCase())
                        || p.getCode().toLowerCase().contains(q.toLowerCase())
                        || p.getDistrict().toLowerCase().contains(q.toLowerCase()))
                .filter(p -> division == null || division.isBlank() || division.equals(p.getDivision()))
                .filter(p -> district == null || district.isBlank() || district.equals(p.getDistrict()))
                .filter(p -> type == null || type.isBlank() || type.equals(p.getType()))
                .filter(p -> status == null || status.isBlank()
                        || status.equals(p.getStatus().name()))
                .toList();
        model.addAttribute("views", projectService.views(filtered));
        model.addAttribute("divisions", distinct(all, Project::getDivision));
        model.addAttribute("districts", distinct(all, Project::getDistrict));
        model.addAttribute("types", distinct(all, Project::getType));
        model.addAttribute("statuses", ProjectStatus.values());
        model.addAttribute("q", q);
        model.addAttribute("division", division);
        model.addAttribute("district", district);
        model.addAttribute("type", type);
        model.addAttribute("status", status);
        return "projects";
    }

    @GetMapping("/projects/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Project p = projects.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        model.addAttribute("view", projectService.view(p));
        model.addAttribute("financialHistory", financials.findByProjectOrderByRecordDateDesc(p));
        model.addAttribute("progressHistory", progress.findByProjectOrderByRecordDateDesc(p));
        model.addAttribute("events", timeline.findByProjectOrderByEventAtDesc(p));
        var publicReports = reports.findByProjectOrderByCreatedAtDesc(p).stream()
                .filter(r -> r.getStatus().isPublic()).toList();
        model.addAttribute("publicReports", publicReports);
        java.util.Map<Long, java.util.List<ReportResponse>> threads = new java.util.HashMap<>();
        publicReports.forEach(r -> threads.put(r.getId(),
                responses.findByReportAndHiddenFalseOrderByCreatedAtAsc(r)));
        model.addAttribute("threads", threads);
        model.addAttribute("googleMapsApiKey", googleMapsApiKey);
        return "project-detail";
    }

    @GetMapping("/map")
    public String map(Model model) {
        List<Project> all = projects.findAllByOrderByLastUpdatedAtDesc();
        model.addAttribute("views", projectService.views(all));
        model.addAttribute("googleMapsApiKey", googleMapsApiKey);
        return "map";
    }

    @GetMapping("/compare")
    public String compare(@RequestParam(required = false) Long a,
                          @RequestParam(required = false) Long b, Model model) {
        List<Project> all = projects.findAllByOrderByLastUpdatedAtDesc();
        model.addAttribute("all", all);
        if (a != null) projects.findById(a).ifPresent(p ->
                model.addAttribute("viewA", projectService.view(p)));
        if (b != null) projects.findById(b).ifPresent(p ->
                model.addAttribute("viewB", projectService.view(p)));
        model.addAttribute("a", a);
        model.addAttribute("b", b);
        return "compare";
    }

    /**
     * Data-driven assistant: answers only from stored platform data, with the
     * project code and last-update date cited. It never invents answers.
     */
    @GetMapping("/assistant")
    public String assistant(@RequestParam(required = false) String q, Model model) {
        List<Project> all = projects.findAllByOrderByLastUpdatedAtDesc();
        List<ProjectService.ProjectView> views = projectService.views(all);
        model.addAttribute("views", views);
        model.addAttribute("q", q);
        if (q != null && !q.isBlank()) {
            String needle = q.toLowerCase();
            var match = views.stream()
                    .filter(v -> needle.contains(v.project().getDistrict().toLowerCase())
                            || needle.contains(v.project().getName().toLowerCase())
                            || v.project().getName().toLowerCase().contains(needle)
                            || needle.contains(v.project().getCode().toLowerCase()))
                    .findFirst();
            if (match.isPresent()) {
                var v = match.get();
                model.addAttribute("answer",
                        v.project().getName() + " (" + v.project().getCode() + ") in "
                        + v.project().getUpazila() + ", " + v.project().getDistrict()
                        + ": approved budget " + ProjectService.money(v.project().effectiveBudget())
                        + ", spent " + ProjectService.money(v.expenditure())
                        + " (" + v.financialProgress() + "% financial progress), physical work "
                        + v.physicalProgress() + "% done, risk score " + v.risk().total()
                        + "/100 (" + v.risk().level() + "). Status: " + v.project().getStatus()
                        + ". Source: platform record " + v.project().getCode()
                        + ", last updated " + v.project().getLastUpdatedAt().toLocalDate() + ".");
                model.addAttribute("answerView", v);
            } else if (needle.contains("risk") || needle.contains("flag")
                    || needle.contains("review")) {
                var flagged = views.stream().filter(v -> v.needsReview() || v.risk().total() >= 60)
                        .toList();
                model.addAttribute("answer", flagged.size()
                        + " project(s) are flagged for review (spending ahead of physical work "
                        + "or risk score 60+). A flag is a verification signal, not proof of "
                        + "corruption. Source: platform records, computed today.");
                model.addAttribute("answerList", flagged);
            } else {
                BigDecimal totalBudget = all.stream().map(Project::effectiveBudget)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                model.addAttribute("answer", "The platform tracks " + all.size()
                        + " projects with a combined budget of "
                        + ProjectService.money(totalBudget)
                        + ". Ask me about a district or project by name, for example "
                        + "\"Cumilla\" or \"which projects are flagged for review?\". "
                        + "I answer only from stored platform data.");
            }
        }
        return "assistant";
    }

    @GetMapping("/about")
    public String about() {
        return "about";
    }

    private List<String> distinct(List<Project> all,
                                  java.util.function.Function<Project, String> f) {
        return all.stream().map(f).filter(Objects::nonNull)
                .collect(Collectors.toCollection(TreeSet::new)).stream().toList();
    }
}
