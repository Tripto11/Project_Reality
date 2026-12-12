package com.projectreality.repository;

import com.projectreality.model.CitizenReport;
import com.projectreality.model.ReportResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReportResponseRepository extends JpaRepository<ReportResponse, Long> {
    List<ReportResponse> findByReportOrderByCreatedAtAsc(CitizenReport report);
    List<ReportResponse> findByReportAndHiddenFalseOrderByCreatedAtAsc(CitizenReport report);
}
