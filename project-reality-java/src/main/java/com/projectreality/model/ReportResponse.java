package com.projectreality.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * One entry in a report conversation thread: an official authority reply,
 * or a reporter follow-up (accepted / not resolved / comment).
 * Verified Observation is not confirmed misconduct; an authority reply is
 * the authority's official response, shown with context.
 */
@Entity
@Table(name = "report_responses")
public class ReportResponse {

    public enum Kind { AUTHORITY_REPLY, FOLLOWUP_ACCEPTED, FOLLOWUP_NOT_RESOLVED, COMMENT }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private CitizenReport report;

    /** Null for anonymous reporter follow-ups (tracking-ID only). */
    @ManyToOne
    private UserAccount author;

    private String authorName;
    private String authorRole;

    @Enumerated(EnumType.STRING)
    private Kind kind = Kind.AUTHORITY_REPLY;

    @Column(length = 4000)
    private String body;

    @Column(length = 2000)
    private String actionTaken;

    private LocalDate expectedResolutionDate;
    private String documentRef;
    private boolean hidden;
    private LocalDateTime createdAt = LocalDateTime.now();

    public ReportResponse() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CitizenReport getReport() { return report; }
    public void setReport(CitizenReport report) { this.report = report; }
    public UserAccount getAuthor() { return author; }
    public void setAuthor(UserAccount author) { this.author = author; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public String getAuthorRole() { return authorRole; }
    public void setAuthorRole(String authorRole) { this.authorRole = authorRole; }
    public Kind getKind() { return kind; }
    public void setKind(Kind kind) { this.kind = kind; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getActionTaken() { return actionTaken; }
    public void setActionTaken(String actionTaken) { this.actionTaken = actionTaken; }
    public LocalDate getExpectedResolutionDate() { return expectedResolutionDate; }
    public void setExpectedResolutionDate(LocalDate d) { this.expectedResolutionDate = d; }
    public String getDocumentRef() { return documentRef; }
    public void setDocumentRef(String documentRef) { this.documentRef = documentRef; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String kindLabel() {
        return switch (kind) {
            case AUTHORITY_REPLY -> "Official authority reply";
            case FOLLOWUP_ACCEPTED -> "Reporter confirmed resolved";
            case FOLLOWUP_NOT_RESOLVED -> "Reporter says not resolved";
            case COMMENT -> "Reporter comment";
        };
    }
}
