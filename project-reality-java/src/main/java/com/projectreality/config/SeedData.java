package com.projectreality.config;

import com.projectreality.model.*;
import com.projectreality.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Seeds clearly-labelled DEMO data on first run: 15 demo projects across
 * Bangladesh's 8 divisions, financial/progress history, citizen reports in
 * various verification states, timeline events and one demo account per role.
 * Idempotent: does nothing if projects already exist.
 * Set SEED_ENABLED=false to start with an empty database.
 */
@Component
public class SeedData implements CommandLineRunner {

    private final ProjectRepository projects;
    private final FinancialRecordRepository financials;
    private final ProgressRecordRepository progress;
    private final CitizenReportRepository reports;
    private final TimelineEventRepository timeline;
    private final UserAccountRepository users;
    private final ReportResponseRepository responses;
    private final PasswordEncoder encoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.admin.email:admin@projectreality.local}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Value("${app.seed.demo-users:false}")
    private boolean seedDemoUsers;

    public SeedData(ProjectRepository projects, FinancialRecordRepository financials,
                    ProgressRecordRepository progress, CitizenReportRepository reports,
                    TimelineEventRepository timeline, UserAccountRepository users,
                    ReportResponseRepository responses,
                    PasswordEncoder encoder) {
        this.projects = projects;
        this.financials = financials;
        this.progress = progress;
        this.reports = reports;
        this.timeline = timeline;
        this.users = users;
        this.responses = responses;
        this.encoder = encoder;
    }

    private static BigDecimal cr(double crore) {
        return BigDecimal.valueOf(Math.round(crore * 1e7));
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) return;

        seedUsers();
        if (projects.count() > 0) return;

        // 1. The blueprint example: ৳10 crore road, 70% spent vs 60% work done.
        Project road = project("PRJ-BD-2026-001", "Kaliakair-Shafipur Rural Road Development Project",
                "Road", "Ministry of Local Government", "LGED", "Dhaka", "Gazipur", "Kaliakair",
                24.065, 90.215, "Demo Construction Ltd.", ProjectStatus.ONGOING,
                LocalDate.of(2025, 1, 15), LocalDate.of(2027, 6, 30), cr(10), null, 0,
                "10 km rural road widening and carpeting with drainage on both sides.");
        fin(road, LocalDate.of(2025, 6, 30), cr(4.0), cr(3.2), cr(2.9), "First instalment");
        fin(road, LocalDate.of(2026, 11, 15), cr(8.2), cr(7.0), cr(6.4), "Second instalment released");
        prog(road, LocalDate.of(2026, 6, 30), 38, "3.8 km of 10 km");
        prog(road, LocalDate.of(2026, 11, 15), 60, "6 km of 10 km");
        event(road, LocalDate.of(2025, 2, 1), "Work started", "Contractor mobilised equipment to site.");
        event(road, LocalDate.of(2026, 11, 15), "Progress update", "6 km carpeting complete; drainage work ongoing.");

        Project bridge = project("PRJ-BD-2026-002", "Shitalakshya River Bridge Construction",
                "Bridge", "Ministry of Road Transport and Bridges", "Roads and Highways Department",
                "Dhaka", "Narayanganj", "Narayanganj Sadar", 23.633, 90.500,
                "Demo Bridge Builders", ProjectStatus.DELAYED,
                LocalDate.of(2023, 7, 1), LocalDate.of(2026, 3, 31), cr(85), cr(102), 2,
                "Four-lane bridge over the Shitalakshya river with approach roads.");
        fin(bridge, LocalDate.of(2026, 10, 31), cr(70), cr(66), cr(60), "Budget revised twice");
        prog(bridge, LocalDate.of(2026, 10, 31), 42, "Piers complete, deck pending");

        Project hospital = project("PRJ-BD-2026-007", "Cumilla District Hospital Expansion",
                "Health", "Ministry of Health and Family Welfare", "Health Engineering Department (HED)",
                "Chattogram", "Cumilla", "Cumilla Sadar", 23.461, 91.185,
                "Demo Health Infra", ProjectStatus.ONGOING,
                LocalDate.of(2025, 9, 1), LocalDate.of(2028, 2, 29), cr(32), null, 0,
                "New six-storey building inside the district hospital compound.");
        fin(hospital, LocalDate.of(2026, 11, 15), cr(19), cr(15.05), cr(13.8), "Structural work billed");
        prog(hospital, LocalDate.of(2026, 6, 30), 22.5, "Foundation and 2 floors");
        prog(hospital, LocalDate.of(2026, 11, 15), 45, "Structure up to 4th floor");
        event(hospital, LocalDate.of(2026, 11, 15), "Progress update", "45% complete; finishing work starts next quarter.");

        Project school = project("PRJ-BD-2026-003", "Rajshahi Government College Academic Building",
                "Education", "Ministry of Education", "Education Engineering Department",
                "Rajshahi", "Rajshahi", "Rajshahi Sadar", 24.374, 88.604,
                "Demo Builders Rajshahi", ProjectStatus.ONGOING,
                LocalDate.of(2025, 3, 1), LocalDate.of(2027, 3, 31), cr(18.5), null, 0,
                "Ten-storey academic building with laboratories and library.");
        fin(school, LocalDate.of(2026, 10, 15), cr(9), cr(8.1), cr(7.5), null);
        prog(school, LocalDate.of(2026, 10, 15), 40, "Structure up to 5th floor");

        Project drainage = project("PRJ-BD-2026-004", "Khulna City Drainage Improvement Project",
                "Drainage", "Ministry of Local Government", "Khulna City Corporation",
                "Khulna", "Khulna", "Khulna Sadar", 22.845, 89.540,
                "Demo Drainage Works", ProjectStatus.ONGOING,
                LocalDate.of(2025, 6, 1), LocalDate.of(2027, 12, 31), cr(24), null, 0,
                "Re-excavation and lining of 12 km of city drains to reduce waterlogging.");
        fin(drainage, LocalDate.of(2026, 11, 1), cr(10), cr(7.2), cr(6.6), null);
        prog(drainage, LocalDate.of(2026, 11, 1), 35, "4.2 km of 12 km");

        Project water = project("PRJ-BD-2026-005", "Barishal Water Supply Expansion",
                "Water Supply", "Ministry of Local Government", "DPHE",
                "Barishal", "Barishal", "Barishal Sadar", 22.701, 90.353,
                "Demo Water Systems", ProjectStatus.ONGOING,
                LocalDate.of(2025, 2, 1), LocalDate.of(2027, 8, 31), cr(15.75), null, 0,
                "New treatment plant and 40 km pipeline network for the city.");
        fin(water, LocalDate.of(2026, 11, 20), cr(8), cr(5.9), cr(5.2), null);
        prog(water, LocalDate.of(2026, 11, 20), 44, "Plant 60%, pipeline 18 km");

        Project port = project("PRJ-BD-2026-006", "Chattogram Port Access Road Upgradation",
                "Road", "Ministry of Shipping", "Chattogram Port Authority",
                "Chattogram", "Chattogram", "Patenga", 22.258, 91.800,
                "Demo Port Infra", ProjectStatus.DELAYED,
                LocalDate.of(2024, 1, 10), LocalDate.of(2026, 1, 31), cr(46), cr(54), 1,
                "Widening the port access road to six lanes with flyover.");
        fin(port, LocalDate.of(2026, 9, 30), cr(40), cr(38.5), cr(35), null);
        prog(port, LocalDate.of(2026, 9, 30), 52, "Flyover piers complete");

        Project sylhet = project("PRJ-BD-2026-008", "Sylhet City Bypass Road",
                "Road", "Ministry of Road Transport and Bridges", "Roads and Highways Department",
                "Sylhet", "Sylhet", "Sylhet Sadar", 24.904, 91.861,
                "Demo Sylhet Roads", ProjectStatus.ONGOING,
                LocalDate.of(2025, 5, 1), LocalDate.of(2028, 5, 31), cr(38), null, 0,
                "14 km bypass to divert highway traffic around Sylhet city.");
        fin(sylhet, LocalDate.of(2026, 11, 10), cr(12), cr(9.5), cr(8.8), null);
        prog(sylhet, LocalDate.of(2026, 11, 10), 28, "Earthwork 6 km");

        Project rangpur = project("PRJ-BD-2026-009", "Rangpur Agricultural Research Centre",
                "Agriculture", "Ministry of Agriculture", "BARI",
                "Rangpur", "Rangpur", "Rangpur Sadar", 25.743, 89.275,
                "Demo Agri Infra", ProjectStatus.COMPLETED,
                LocalDate.of(2023, 4, 1), LocalDate.of(2026, 4, 30), cr(9.6), null, 0,
                "Research laboratories, greenhouses and farmer training centre.");
        fin(rangpur, LocalDate.of(2026, 4, 30), cr(9.6), cr(9.31), cr(9.31), "Final bill");
        prog(rangpur, LocalDate.of(2026, 4, 30), 100, "Handed over");

        Project mym = project("PRJ-BD-2026-010", "Mymensingh Medical College Hostel Building",
                "Health", "Ministry of Health and Family Welfare", "Health Engineering Department (HED)",
                "Mymensingh", "Mymensingh", "Mymensingh Sadar", 24.747, 90.420,
                "Demo Hostel Builders", ProjectStatus.ONGOING,
                LocalDate.of(2025, 8, 1), LocalDate.of(2027, 10, 31), cr(12.4), null, 0,
                "500-bed student hostel with dining hall.");
        fin(mym, LocalDate.of(2026, 11, 5), cr(5), cr(3.7), cr(3.3), null);
        prog(mym, LocalDate.of(2026, 11, 5), 33, "Structure up to 3rd floor");

        Project jashore = project("PRJ-BD-2026-011", "Jashore Software Technology Park",
                "ICT", "Ministry of Posts, Telecommunications and IT", "Bangladesh Hi-Tech Park Authority",
                "Khulna", "Jashore", "Jashore Sadar", 23.163, 89.218,
                "Demo Tech Parks", ProjectStatus.ONGOING,
                LocalDate.of(2025, 1, 20), LocalDate.of(2027, 6, 30), cr(21), null, 0,
                "IT park building with training labs for 2,000 trainees.");
        fin(jashore, LocalDate.of(2026, 10, 20), cr(11), cr(8.4), cr(7.9), null);
        prog(jashore, LocalDate.of(2026, 10, 20), 47, "Main structure complete");

        Project jamalpur = project("PRJ-BD-2026-012", "Jamalpur Flood Protection Embankment",
                "Water", "Ministry of Water Resources", "Bangladesh Water Development Board",
                "Mymensingh", "Jamalpur", "Jamalpur Sadar", 24.937, 89.937,
                "Demo Embankment Co.", ProjectStatus.ONGOING,
                LocalDate.of(2025, 11, 1), LocalDate.of(2027, 5, 31), cr(16.8), null, 0,
                "22 km embankment repair along the Jamuna river.");
        fin(jamalpur, LocalDate.of(2026, 11, 25), cr(6), cr(4.2), cr(3.9), null);
        prog(jamalpur, LocalDate.of(2026, 11, 25), 30, "6.5 km of 22 km");
        Project jamalpur2 = project("PRJ-BD-2026-013", "Jamalpur District Stadium Renovation",
                "Sports", "Ministry of Youth and Sports", "National Sports Council",
                "Mymensingh", "Jamalpur", "Jamalpur Sadar", 24.919, 89.954,
                "Demo Stadium Works", ProjectStatus.PLANNED,
                LocalDate.of(2027, 2, 1), LocalDate.of(2028, 8, 31), cr(6.5), null, 0,
                "Gallery, floodlights and drainage renovation.");
        fin(jamalpur2, LocalDate.of(2026, 11, 1), cr(0.5), cr(0.12), cr(0.1), "Design phase");
        prog(jamalpur2, LocalDate.of(2026, 11, 1), 2, "Design approval pending");

        Project cox = project("PRJ-BD-2026-014", "Cox's Bazar Marine Drive Extension",
                "Road", "Ministry of Road Transport and Bridges", "Roads and Highways Department",
                "Chattogram", "Cox's Bazar", "Cox's Bazar Sadar", 21.427, 92.005,
                "Demo Coastal Roads", ProjectStatus.DELAYED,
                LocalDate.of(2024, 6, 1), LocalDate.of(2026, 9, 30), cr(29), cr(34.5), 1,
                "Extension of Marine Drive with sea-protection blocks.");
        fin(cox, LocalDate.of(2026, 10, 31), cr(26), cr(24.8), cr(22.5), null);
        prog(cox, LocalDate.of(2026, 10, 31), 55, "9 km of 16 km");

        Project mirpur = project("PRJ-BD-2026-015", "Mirpur Pedestrian Overbridge",
                "Bridge", "Ministry of Local Government", "Dhaka North City Corporation",
                "Dhaka", "Dhaka", "Mirpur", 23.822, 90.365,
                "Demo City Infra", ProjectStatus.ONGOING,
                LocalDate.of(2026, 2, 1), LocalDate.of(2027, 1, 31), cr(2.9), null, 0,
                "Steel pedestrian overbridge with lifts at Mirpur-10 intersection.");
        fin(mirpur, LocalDate.of(2026, 11, 18), cr(1.8), cr(1.5), cr(1.35), null);
        prog(mirpur, LocalDate.of(2026, 11, 18), 50, "Piers and one span installed");

        // Citizen reports in various verification states (demo).
        report("PR-2026-100231", road, "Poor quality work",
                "Carpeting thickness looks thinner than specification near Shafipur bazar.",
                ReportStatus.VERIFIED_OBSERVATION, true);
        report("PR-2026-100245", road, "Work stopped",
                "No workers seen on site for the last two weeks.",
                ReportStatus.UNDER_REVIEW, true);
        report("PR-2026-100260", bridge, "Budget-progress mismatch",
                "Most of the budget is spent but the deck work has not started.",
                ReportStatus.VERIFIED_OBSERVATION, false);
        report("PR-2026-100271", hospital, "Missing information",
                "No project signboard with budget information at the site gate.",
                ReportStatus.MORE_EVIDENCE_NEEDED, true);
        CitizenReport coxReport = report("PR-2026-100288", cox, "Incomplete work",
                "Sea-protection blocks missing on a 500 m stretch.",
                ReportStatus.RESPONSE_RECEIVED, false);
        ReportResponse demoReply = new ReportResponse();
        demoReply.setReport(coxReport);
        demoReply.setAuthorName("Demo Project Authority");
        demoReply.setAuthorRole("Project Authority");
        demoReply.setKind(ReportResponse.Kind.AUTHORITY_REPLY);
        demoReply.setBody("Thank you for the report. Our site team inspected the stretch and "
                + "confirmed the missing blocks. The contractor has been instructed to complete "
                + "the remaining 500 m before the next monsoon. (Demo reply)");
        demoReply.setActionTaken("Contractor instructed; work order variation issued");
        demoReply.setExpectedResolutionDate(LocalDate.of(2027, 1, 15));
        demoReply.setDocumentRef("Inspection report DEMO-2026-114");
        responses.save(demoReply);
        report("PR-2026-100301", drainage, "Poor quality work",
                "Drain lining cracked within a month of completion.",
                ReportStatus.SUBMITTED, true);
    }

    private void seedUsers() {
        // Owner admin is created only from Railway variables, never a
        // password printed in code or on the login page.
        if (adminPassword != null && !adminPassword.isBlank()) {
            user("Platform Owner (Admin)", adminEmail, adminPassword, Role.ADMIN, "Dhaka");
        }
        // Role demo accounts are opt-in for local demos only
        // (SEED_DEMO_USERS=true); they are off by default in production.
        if (!seedDemoUsers) return;
        user("Platform Owner (Admin)", "admin@projectreality.local", "admin123", Role.ADMIN, "Dhaka");
        user("Demo Verification Officer", "verifier@projectreality.local", "verifier123", Role.VERIFIER, "Dhaka");
        user("Demo Project Authority", "authority@projectreality.local", "authority123", Role.AUTHORITY, "Gazipur");
        user("Demo Journalist", "journalist@projectreality.local", "journalist123", Role.JOURNALIST, "Chattogram");
        user("Demo Citizen", "citizen@projectreality.local", "citizen123", Role.CITIZEN, "Cumilla");
    }

    private void user(String name, String email, String password, Role role, String district) {
        if (users.existsByEmailIgnoreCase(email)) return;
        UserAccount u = new UserAccount();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        u.setDistrict(district);
        u.setBio("Demo account - change or delete before real launch.");
        users.save(u);
    }

    private Project project(String code, String name, String type, String ministry, String agency,
                            String division, String district, String upazila,
                            double lat, double lng, String contractor, ProjectStatus status,
                            LocalDate start, LocalDate end, BigDecimal approved,
                            BigDecimal revised, int revisions, String description) {
        Project p = new Project();
        p.setCode(code);
        p.setName(name);
        p.setType(type);
        p.setMinistry(ministry);
        p.setAgency(agency);
        p.setDivision(division);
        p.setDistrict(district);
        p.setUpazila(upazila);
        p.setLatitude(lat);
        p.setLongitude(lng);
        p.setContractor(contractor);
        p.setStatus(status);
        p.setStartDate(start);
        p.setExpectedEndDate(end);
        p.setApprovedBudget(approved);
        p.setRevisedBudget(revised);
        p.setBudgetRevisions(revisions);
        p.setDescription(description);
        p.setDemoData(true);
        p.setLastUpdatedAt(LocalDateTime.now().minusDays(10));
        return projects.save(p);
    }

    private void fin(Project p, LocalDate date, BigDecimal released, BigDecimal expenditure,
                     BigDecimal contractorPayment, String note) {
        FinancialRecord f = new FinancialRecord();
        f.setProject(p);
        f.setRecordDate(date);
        f.setReleased(released);
        f.setExpenditure(expenditure);
        f.setContractorPayment(contractorPayment);
        f.setNote(note);
        f.setSource("Demo data");
        financials.save(f);
    }

    private void prog(Project p, LocalDate date, double percent, String completed) {
        ProgressRecord r = new ProgressRecord();
        r.setProject(p);
        r.setRecordDate(date);
        r.setPhysicalProgressPercent(percent);
        r.setCompletedWork(completed);
        r.setNote("Demo progress measurement");
        progress.save(r);
    }

    private void event(Project p, LocalDate date, String title, String detail) {
        TimelineEvent e = new TimelineEvent();
        e.setProject(p);
        e.setEventAt(date.atTime(10, 0));
        e.setTitle(title);
        e.setDetail(detail);
        timeline.save(e);
    }

    private CitizenReport report(String trackingId, Project p, String category, String description,
                        ReportStatus status, boolean anonymous) {
        CitizenReport r = new CitizenReport();
        r.setTrackingId(trackingId);
        r.setProject(p);
        r.setCategory(category);
        r.setDescription(description + " (demo report)");
        r.setLocationText(p.getUpazila() + ", " + p.getDistrict());
        r.setIncidentDate(LocalDate.now().minusDays(20));
        r.setAnonymous(anonymous);
        r.setStatus(status);
        if (status.isPublic()) {
            r.setVerifierNote("Observation checked against site evidence. "
                    + "This is a verified observation, not confirmed misconduct.");
        }
        return reports.save(r);
    }
}
