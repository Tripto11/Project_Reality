package com.projectreality.repository;

import com.projectreality.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CitizenReportRepository extends JpaRepository<CitizenReport, Long> {
    Optional<CitizenReport> findByTrackingIdIgnoreCase(String trackingId);
    List<CitizenReport> findByProjectOrderByCreatedAtDesc(Project project);
    List<CitizenReport> findByReporterOrderByCreatedAtDesc(UserAccount reporter);
    List<CitizenReport> findAllByOrderByCreatedAtDesc();
    long countByProjectAndStatusIn(Project project, List<ReportStatus> statuses);
}
