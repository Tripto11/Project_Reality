package com.projectreality.web;

import com.projectreality.model.*;
import com.projectreality.repository.*;
import com.projectreality.service.AuditService;
import com.projectreality.service.ProjectService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Owner/admin area. Only ADMIN can create/edit projects. Financial and
 * progress updates are always added as NEW records - history is never
 * overwritten. Every change is written to the audit log.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ProjectRepository projects;
    private final FinancialRecordRepository financials;
    private final ProgressRecordRepository progress;
    private final TimelineEventRepository timeline;
    private final UserAccountRepository users;
    private final AuditLogRepository auditLogs;
    private final ProjectService projectService;
    private final AuditService audit;

    public AdminController(ProjectRepository projects, FinancialRecordRepository financials,
                           ProgressRecordRepository progress, TimelineEventRepository timeline,
                           UserAccountRepository users, AuditLogRepository auditLogs,
                           ProjectService projectService, AuditService audit) {
        this.projects = projects;
        this.financials = financials;
        this.progress = progress;
        this.timeline = timeline;
        this.users = users;
        this.auditLogs = auditLogs;
        this.projectService = projectService;
        this.audit = audit;
    }

    @GetMapping
    public String adminHome(Model model) {
        model.addAttribute("views", projectService.views(projects.findAllByOrderByLastUpdatedAtDesc()));
        model.addAttribute("users", users.findAll());
        model.addAttribute("auditLogs", auditLogs.findTop100ByOrderByCreatedAtDesc());
        model.addAttribute("statuses", ProjectStatus.values());
        return "admin";
    }

    @PostMapping("/projects")
    public String createProject(@RequestParam String code,
                                @RequestParam String name,
                                @RequestParam(required = false) String type,
                                @RequestParam(required = false) String ministry,
                                @RequestParam(required = false) String agency,
                                @RequestParam(required = false) String division,
                                @RequestParam String district,
                                @RequestParam(required = false) String upazila,
                                @RequestParam(required = false) Double latitude,
                                @RequestParam(required = false) Double longitude,
                                @RequestParam(required = false) String contractor,
                                @RequestParam(required = false) String description,
                                @RequestParam BigDecimal approvedBudgetCrore,
                                @RequestParam(required = false) String startDate,
                                @RequestParam(required = false) String expectedEndDate,
                                RedirectAttributes redirect) {
        Project p = new Project();
        p.setCode(code.trim());
        p.setName(name.trim());
        p.setType(type);
        p.setMinistry(ministry);
        p.setAgency(agency);
        p.setDivision(division);
        p.setDistrict(district);
        p.setUpazila(upazila);
        p.setLatitude(latitude);
        p.setLongitude(longitude);
        p.setContractor(contractor);
        p.setDescription(description);
        p.setApprovedBudget(approvedBudgetCrore.multiply(BigDecimal.valueOf(10_000_000)));
        if (startDate != null && !startDate.isBlank()) p.setStartDate(LocalDate.parse(startDate));
        if (expectedEndDate != null && !expectedEndDate.isBlank())
            p.setExpectedEndDate(LocalDate.parse(expectedEndDate));
        p.setDemoData(false);
        projects.save(p);
        audit.log("PROJECT_CREATED", p.getCode() + " " + p.getName());
        redirect.addFlashAttribute("message", "Project created: " + p.getName());
        return "redirect:/admin";
    }

    @PostMapping("/projects/{id}/status")
    public String updateStatus(@PathVariable Long id, @RequestParam ProjectStatus status,
                               RedirectAttributes redirect) {
        Project p = projects.findById(id).orElseThrow();
        p.setStatus(status);
        p.setLastUpdatedAt(LocalDateTime.now());
        projects.save(p);
        audit.log("PROJECT_STATUS", p.getCode() + " -> " + status);
        redirect.addFlashAttribute("message", "Status updated for " + p.getName());
        return "redirect:/admin";
    }

    /** Adds a NEW financial record (never overwrites history). Amounts in crore taka. */
    @PostMapping("/projects/{id}/financial")
    public String addFinancial(@PathVariable Long id,
                               @RequestParam BigDecimal releasedCrore,
                               @RequestParam BigDecimal expenditureCrore,
                               @RequestParam(required = false) BigDecimal contractorPaymentCrore,
                               @RequestParam(required = false) String note,
                               @RequestParam(required = false) String source,
                               RedirectAttributes redirect) {
        Project p = projects.findById(id).orElseThrow();
        FinancialRecord f = new FinancialRecord();
        f.setProject(p);
        f.setRecordDate(LocalDate.now());
        f.setReleased(crore(releasedCrore));
        f.setExpenditure(crore(expenditureCrore));
        f.setContractorPayment(contractorPaymentCrore == null ? BigDecimal.ZERO : crore(contractorPaymentCrore));
        f.setNote(note);
        f.setSource(source);
        financials.save(f);
        touch(p);
        audit.log("FINANCIAL_RECORD_ADDED", p.getCode());
        redirect.addFlashAttribute("message", "Financial update added for " + p.getName());
        return "redirect:/admin";
    }

    /** Adds a NEW progress record (never overwrites history). */
    @PostMapping("/projects/{id}/progress")
    public String addProgress(@PathVariable Long id,
                              @RequestParam double physicalProgressPercent,
                              @RequestParam(required = false) String completedWork,
                              @RequestParam(required = false) String note,
                              RedirectAttributes redirect) {
        Project p = projects.findById(id).orElseThrow();
        ProgressRecord r = new ProgressRecord();
        r.setProject(p);
        r.setRecordDate(LocalDate.now());
        r.setPhysicalProgressPercent(Math.max(0, Math.min(100, physicalProgressPercent)));
        r.setCompletedWork(completedWork);
        r.setNote(note);
        progress.save(r);
        TimelineEvent e = new TimelineEvent();
        e.setProject(p);
        e.setTitle("Progress update: " + r.getPhysicalProgressPercent() + "%");
        e.setDetail(note != null && !note.isBlank() ? note : completedWork);
        timeline.save(e);
        touch(p);
        audit.log("PROGRESS_RECORD_ADDED", p.getCode());
        redirect.addFlashAttribute("message", "Progress update added for " + p.getName());
        return "redirect:/admin";
    }

    @PostMapping("/users/{id}/role")
    public String setRole(@PathVariable Long id, @RequestParam Role role,
                          RedirectAttributes redirect) {
        UserAccount u = users.findById(id).orElseThrow();
        u.setRole(role);
        users.save(u);
        audit.log("ROLE_CHANGED", u.getEmail() + " -> " + role);
        redirect.addFlashAttribute("message", "Role updated for " + u.getEmail());
        return "redirect:/admin";
    }

    private void touch(Project p) {
        p.setLastUpdatedAt(LocalDateTime.now());
        projects.save(p);
    }

    private BigDecimal crore(BigDecimal v) {
        return v.multiply(BigDecimal.valueOf(10_000_000));
    }
}
