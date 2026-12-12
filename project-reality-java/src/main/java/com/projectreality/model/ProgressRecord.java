package com.projectreality.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/** A physical-progress snapshot. Always a new record, never an overwrite. */
@Entity
@Table(name = "progress_records")
public class ProgressRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Project project;

    private LocalDate recordDate = LocalDate.now();
    /** 0-100 */
    private double physicalProgressPercent;
    private String completedWork;
    private String totalWork;
    private String note;
    private String photoUrl;

    public ProgressRecord() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Project getProject() { return project; }
    public void setProject(Project project) { this.project = project; }
    public LocalDate getRecordDate() { return recordDate; }
    public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }
    public double getPhysicalProgressPercent() { return physicalProgressPercent; }
    public void setPhysicalProgressPercent(double physicalProgressPercent) { this.physicalProgressPercent = physicalProgressPercent; }
    public String getCompletedWork() { return completedWork; }
    public void setCompletedWork(String completedWork) { this.completedWork = completedWork; }
    public String getTotalWork() { return totalWork; }
    public void setTotalWork(String totalWork) { this.totalWork = totalWork; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
}
