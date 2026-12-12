package com.projectreality.web;

import com.projectreality.model.*;
import com.projectreality.repository.*;
import com.projectreality.model.ReportResponse;
import com.projectreality.model.Notification;
import com.projectreality.repository.ProjectRepository;
import com.projectreality.service.AuditService;
import com.projectreality.service.CurrentUserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.*;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Controller
public class ReportController {

    public static final List<String> CATEGORIES = List.of(
            "Incomplete work", "Work stopped", "Poor quality work",
            "Budget-progress mismatch", "Missing information",
            "Duplicate work claim", "Project not found at location", "Other");

    private final ProjectRepository projects;
    private final CitizenReportRepository reports;
    private final ReportResponseRepository responses;
    private final NotificationRepository notifications;
    private final UserAccountRepository users;
    private final CurrentUserService currentUser;
    private final AuditService audit;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    public ReportController(ProjectRepository projects, CitizenReportRepository reports,
                            ReportResponseRepository responses,
                            NotificationRepository notifications,
                            UserAccountRepository users,
                            CurrentUserService currentUser, AuditService audit) {
        this.projects = projects;
        this.reports = reports;
        this.responses = responses;
        this.notifications = notifications;
        this.users = users;
        this.currentUser = currentUser;
        this.audit = audit;
    }

    @GetMapping("/report")
    public String form(@RequestParam(required = false) Long projectId, Model model) {
        model.addAttribute("projects", projects.findAllByOrderByLastUpdatedAtDesc());
        model.addAttribute("categories", CATEGORIES);
        model.addAttribute("selectedProjectId", projectId);
        return "report";
    }

    @PostMapping("/report")
    public String submit(@RequestParam(required = false) Long projectId,
                         @RequestParam String category,
                         @RequestParam String description,
                         @RequestParam(required = false) String locationText,
                         @RequestParam(required = false) String incidentDate,
                         @RequestParam(required = false) String contact,
                         @RequestParam(required = false) boolean anonymous,
                         @RequestParam(required = false) MultipartFile evidence,
                         RedirectAttributes redirect) throws IOException {
        CitizenReport r = new CitizenReport();
        r.setTrackingId("PR-" + LocalDate.now().getYear() + "-"
                + String.format("%06d", 100000 + random.nextInt(900000)));
        if (projectId != null) {
            projects.findById(projectId).ifPresent(r::setProject);
        }
        r.setCategory(category);
        r.setDescription(description);
        r.setLocationText(locationText);
        if (incidentDate != null && !incidentDate.isBlank()) {
            r.setIncidentDate(LocalDate.parse(incidentDate));
        }
        r.setContact(contact);
        r.setAnonymous(anonymous);
        if (!anonymous) {
            currentUser.current().ifPresent(r::setReporter);
        }
        if (evidence != null && !evidence.isEmpty()) {
            r.setEvidencePath(saveUpload(evidence));
        }
        r.setStatus(ReportStatus.SUBMITTED);
        reports.save(r);
        audit.log("REPORT_SUBMITTED", r.getTrackingId());
        redirect.addFlashAttribute("trackingId", r.getTrackingId());
        return "redirect:/track?submitted=true";
    }

    @GetMapping("/track")
    public String track(@RequestParam(required = false) String trackingId, Model model) {
        if (trackingId != null && !trackingId.isBlank()) {
            String normalized = trackingId.trim()
                    .replaceAll("[০-৯]", "0"); // tolerate stray input; ids are Latin digits
            var found = reports.findByTrackingIdIgnoreCase(trackingId.trim());
            if (found.isPresent()) {
                var report = found.get();
                model.addAttribute("report", report);
                model.addAttribute("steps", ReportStatus.values());
                model.addAttribute("thread",
                        responses.findByReportAndHiddenFalseOrderByCreatedAtAsc(report));
                boolean canFollowUp = report.getStatus() == ReportStatus.RESPONSE_RECEIVED;
                model.addAttribute("canFollowUp", canFollowUp);
            } else {
                model.addAttribute("notFound", trackingId);
            }
        }
        return "track";
    }

    /**
     * Reporter follow-up after an authority reply. The reporter confirms the
     * fix (report closes), says not resolved (report reopens to the
     * authority), or comments. Anonymous reporters use the tracking ID alone;
     * a logged-in non-reporter cannot follow up on someone else's report.
     */
    @PostMapping("/track/{trackingId}/followup")
    public String followUp(@PathVariable String trackingId,
                           @RequestParam String kind,
                           @RequestParam(required = false) String body,
                           RedirectAttributes redirect) {
        var report = reports.findByTrackingIdIgnoreCase(trackingId).orElseThrow();
        var me = currentUser.current();
        if (!report.isAnonymous() && report.getReporter() != null
                && (me.isEmpty() || !me.get().getId().equals(report.getReporter().getId()))) {
            redirect.addFlashAttribute("message",
                    "Only the reporter can follow up on this report. Please log in.");
            return "redirect:/track?trackingId=" + trackingId;
        }
        ReportResponse entry = new ReportResponse();
        entry.setReport(report);
        me.ifPresent(entry::setAuthor);
        entry.setAuthorName(report.isAnonymous() ? "Anonymous reporter"
                : me.map(u -> u.getFullName()).orElse("Reporter"));
        entry.setAuthorRole("Reporter");
        entry.setKind(switch (kind) {
            case "accepted" -> ReportResponse.Kind.FOLLOWUP_ACCEPTED;
            case "not_resolved" -> ReportResponse.Kind.FOLLOWUP_NOT_RESOLVED;
            default -> ReportResponse.Kind.COMMENT;
        });
        entry.setBody(body == null || body.isBlank() ? entry.kindLabel() : body);
        responses.save(entry);
        if (entry.getKind() == ReportResponse.Kind.FOLLOWUP_ACCEPTED) {
            report.setStatus(ReportStatus.CLOSED);
        } else if (entry.getKind() == ReportResponse.Kind.FOLLOWUP_NOT_RESOLVED) {
            report.setStatus(ReportStatus.REFERRED);
            users.findAll().stream()
                    .filter(u -> u.getRole() == Role.AUTHORITY || u.getRole() == Role.ADMIN)
                    .forEach(u -> notifications.save(new Notification(u,
                            "Reporter says not resolved: " + report.getTrackingId(),
                            entry.getBody(), "/authority")));
        }
        report.setUpdatedAt(java.time.LocalDateTime.now());
        reports.save(report);
        audit.log("REPORTER_FOLLOWUP", report.getTrackingId() + " " + entry.getKind());
        redirect.addFlashAttribute("message", "Your reply was sent. Thank you.");
        return "redirect:/track?trackingId=" + trackingId;
    }

    public String saveUpload(MultipartFile file) throws IOException {
        Path dir = Paths.get(uploadDir).toAbsolutePath();
        Files.createDirectories(dir);
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = original.contains(".")
                ? original.substring(original.lastIndexOf('.')).replaceAll("[^A-Za-z0-9.]", "")
                : "";
        String name = UUID.randomUUID() + ext;
        Files.copy(file.getInputStream(), dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        return "/uploads/" + name;
    }
}
