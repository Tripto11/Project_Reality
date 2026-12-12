package com.projectreality.web;

import com.projectreality.model.*;
import com.projectreality.repository.*;
import com.projectreality.service.AuditService;
import com.projectreality.service.CurrentUserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

/**
 * Verification officer queue. Reports are not public before verification;
 * "Verified Observation" means the observation was checked - it is not
 * confirmed misconduct.
 */
@Controller
public class RoleDashboardController {

    private final CitizenReportRepository reports;
    private final ReportResponseRepository responses;
    private final NotificationRepository notifications;
    private final UserAccountRepository users;
    private final CurrentUserService currentUser;
    private final AuditService audit;

    public RoleDashboardController(CitizenReportRepository reports,
                                   ReportResponseRepository responses,
                                   NotificationRepository notifications,
                                   UserAccountRepository users,
                                   CurrentUserService currentUser,
                                   AuditService audit) {
        this.reports = reports;
        this.responses = responses;
        this.notifications = notifications;
        this.users = users;
        this.currentUser = currentUser;
        this.audit = audit;
    }

    @GetMapping("/verifier")
    public String verifierQueue(Model model) {
        var all = reports.findAllByOrderByCreatedAtDesc();
        model.addAttribute("reports", all);
        java.util.Map<Long, java.util.List<ReportResponse>> threads = new java.util.HashMap<>();
        all.forEach(r -> threads.put(r.getId(),
                responses.findByReportOrderByCreatedAtAsc(r)));
        model.addAttribute("threads", threads);
        model.addAttribute("statuses", ReportStatus.values());
        return "verifier";
    }

    @PostMapping("/verifier/reports/{id}/status")
    public String updateReportStatus(@PathVariable Long id,
                                     @RequestParam ReportStatus status,
                                     @RequestParam(required = false) String verifierNote,
                                     RedirectAttributes redirect) {
        var report = reports.findById(id).orElseThrow();
        report.setStatus(status);
        if (verifierNote != null && !verifierNote.isBlank()) {
            report.setVerifierNote(verifierNote);
        }
        report.setUpdatedAt(LocalDateTime.now());
        reports.save(report);
        audit.log("REPORT_STATUS", report.getTrackingId() + " -> " + status);
        redirect.addFlashAttribute("message",
                "Report " + report.getTrackingId() + " is now " + status.getLabel());
        return "redirect:/verifier";
    }

    @GetMapping("/authority")
    public String authority(Model model) {
        var queue = reports.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> r.getStatus() == ReportStatus.REFERRED
                        || r.getStatus() == ReportStatus.VERIFIED_OBSERVATION
                        || r.getStatus() == ReportStatus.RESPONSE_RECEIVED)
                .toList();
        model.addAttribute("reports", queue);
        java.util.Map<Long, java.util.List<ReportResponse>> threads = new java.util.HashMap<>();
        queue.forEach(r -> threads.put(r.getId(),
                responses.findByReportOrderByCreatedAtAsc(r)));
        model.addAttribute("threads", threads);
        return "authority";
    }

    /** Official authority reply: delivered to the reporter as a reply to their report. */
    @PostMapping("/authority/reports/{id}/respond")
    public String respond(@PathVariable Long id,
                          @RequestParam String body,
                          @RequestParam(required = false) String actionTaken,
                          @RequestParam(required = false) String expectedResolutionDate,
                          @RequestParam(required = false) String documentRef,
                          RedirectAttributes redirect) {
        var report = reports.findById(id).orElseThrow();
        var me = currentUser.current().orElseThrow();
        ReportResponse reply = new ReportResponse();
        reply.setReport(report);
        reply.setAuthor(me);
        reply.setAuthorName(me.getFullName());
        reply.setAuthorRole("Project Authority");
        reply.setKind(ReportResponse.Kind.AUTHORITY_REPLY);
        reply.setBody(body);
        reply.setActionTaken(actionTaken);
        if (expectedResolutionDate != null && !expectedResolutionDate.isBlank()) {
            reply.setExpectedResolutionDate(java.time.LocalDate.parse(expectedResolutionDate));
        }
        reply.setDocumentRef(documentRef);
        responses.save(reply);
        report.setStatus(ReportStatus.RESPONSE_RECEIVED);
        report.setUpdatedAt(LocalDateTime.now());
        reports.save(report);
        if (report.getReporter() != null) {
            notifications.save(new Notification(report.getReporter(),
                    "Authority replied to your report " + report.getTrackingId(),
                    body, "/track?trackingId=" + report.getTrackingId()));
        }
        audit.log("AUTHORITY_REPLY", report.getTrackingId());
        redirect.addFlashAttribute("message",
                "Official reply sent to the reporter of " + report.getTrackingId());
        return "redirect:/authority";
    }

    /** Moderation: verifier/admin hide or restore a thread entry. */
    @PostMapping("/verifier/responses/{id}/hide")
    public String hideResponse(@PathVariable Long id, RedirectAttributes redirect) {
        var r = responses.findById(id).orElseThrow();
        r.setHidden(true);
        responses.save(r);
        audit.log("RESPONSE_HIDDEN", r.getReport().getTrackingId());
        redirect.addFlashAttribute("message", "Reply hidden from the public thread.");
        return "redirect:/verifier";
    }

    @PostMapping("/verifier/responses/{id}/restore")
    public String restoreResponse(@PathVariable Long id, RedirectAttributes redirect) {
        var r = responses.findById(id).orElseThrow();
        r.setHidden(false);
        responses.save(r);
        audit.log("RESPONSE_RESTORED", r.getReport().getTrackingId());
        redirect.addFlashAttribute("message", "Reply restored to the public thread.");
        return "redirect:/verifier";
    }

    @GetMapping("/journalist")
    public String journalist(Model model) {
        model.addAttribute("reports", reports.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> r.getStatus().isPublic()).toList());
        return "journalist";
    }
}
