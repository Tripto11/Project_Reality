package com.projectreality.service;

import com.projectreality.model.*;
import com.projectreality.repository.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Computes the public view of a project: money, progress, gap and risk.
 *
 * Risk score (0-100) is a VERIFICATION SIGNAL only - it is never proof of
 * corruption and the UI always shows the indicator breakdown behind it.
 * Weights: budget-vs-progress mismatch 30, delay 25, repeated budget
 * revision 15, multiple verified reports 20, stale data 10.
 */
@Service
public class ProjectService {

    private final FinancialRecordRepository financials;
    private final ProgressRecordRepository progress;
    private final CitizenReportRepository reports;

    public ProjectService(FinancialRecordRepository financials,
                          ProgressRecordRepository progress,
                          CitizenReportRepository reports) {
        this.financials = financials;
        this.progress = progress;
        this.reports = reports;
    }

    public record RiskBreakdown(int mismatch, int delay, int revision, int reports, int staleness) {
        public int total() {
            return Math.min(100, mismatch + delay + revision + reports + staleness);
        }
        public String level() {
            int t = total();
            return t >= 60 ? "High" : t >= 30 ? "Medium" : "Low";
        }
    }

    public record ProjectView(Project project, FinancialRecord latestFinancial,
                              ProgressRecord latestProgress,
                              double financialProgress, double physicalProgress,
                              double gap, boolean needsReview,
                              RiskBreakdown risk, long verifiedReports) {
        public BigDecimal released() {
            return latestFinancial != null ? latestFinancial.getReleased() : BigDecimal.ZERO;
        }
        public BigDecimal expenditure() {
            return latestFinancial != null ? latestFinancial.getExpenditure() : BigDecimal.ZERO;
        }
        public BigDecimal remaining() {
            return released().subtract(expenditure());
        }
    }

    public ProjectView view(Project p) {
        FinancialRecord fin = financials.findFirstByProjectOrderByRecordDateDescIdDesc(p).orElse(null);
        ProgressRecord prog = progress.findFirstByProjectOrderByRecordDateDescIdDesc(p).orElse(null);

        double finPct = 0;
        BigDecimal budget = p.effectiveBudget();
        if (fin != null && budget != null && budget.signum() > 0) {
            finPct = fin.getExpenditure().multiply(BigDecimal.valueOf(100))
                    .divide(budget, 1, RoundingMode.HALF_UP).doubleValue();
        }
        double physPct = prog != null ? prog.getPhysicalProgressPercent() : 0;
        double gap = Math.round((finPct - physPct) * 10.0) / 10.0;
        boolean needsReview = gap >= 10.0;

        long verified = reports.countByProjectAndStatusIn(p,
                List.of(ReportStatus.VERIFIED_OBSERVATION, ReportStatus.REFERRED,
                        ReportStatus.RESPONSE_RECEIVED));

        RiskBreakdown risk = risk(p, gap, verified, prog);
        return new ProjectView(p, fin, prog, finPct, physPct, gap, needsReview, risk, verified);
    }

    private RiskBreakdown risk(Project p, double gap, long verifiedReports, ProgressRecord prog) {
        int mismatch = gap <= 0 ? 0 : (int) Math.min(30, Math.round(gap * 0.75));

        int delay = 0;
        LocalDate today = LocalDate.now();
        if (p.getStatus() == ProjectStatus.DELAYED) delay = 18;
        if (p.getExpectedEndDate() != null && p.getStatus() != ProjectStatus.COMPLETED
                && today.isAfter(p.getExpectedEndDate())) {
            long months = ChronoUnit.MONTHS.between(p.getExpectedEndDate(), today);
            delay = Math.max(delay, (int) Math.min(25, 10 + months * 3));
        }

        int revision = Math.min(15, p.getBudgetRevisions() * 5);
        int reportScore = (int) Math.min(20, verifiedReports * 7);

        int staleness = 0;
        LocalDate last = prog != null ? prog.getRecordDate() : null;
        if (p.getStatus() == ProjectStatus.ONGOING || p.getStatus() == ProjectStatus.DELAYED) {
            if (last == null) staleness = 10;
            else {
                long days = ChronoUnit.DAYS.between(last, today);
                if (days > 180) staleness = 10;
                else if (days > 90) staleness = 5;
            }
        }
        return new RiskBreakdown(mismatch, delay, revision, reportScore, staleness);
    }

    public List<ProjectView> views(List<Project> projects) {
        return projects.stream().map(this::view).toList();
    }

    /** Formats taka as crore, e.g. ৳10 crore / ৳2.9 crore / ৳45 lakh. */
    public static String money(BigDecimal taka) {
        if (taka == null) return "৳0";
        double v = taka.doubleValue();
        if (Math.abs(v) >= 1e7) {
            double cr = v / 1e7;
            return "৳" + trim(cr) + " crore";
        }
        if (Math.abs(v) >= 1e5) {
            return "৳" + trim(v / 1e5) + " lakh";
        }
        return "৳" + String.format("%,.0f", v);
    }

    private static String trim(double v) {
        String s = String.format("%.2f", v);
        if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }
}
