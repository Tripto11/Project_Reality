package com.projectreality.web;

import com.projectreality.model.Role;
import com.projectreality.model.UserAccount;
import com.projectreality.repository.CitizenReportRepository;
import com.projectreality.repository.UserAccountRepository;
import com.projectreality.repository.NotificationRepository;
import com.projectreality.repository.ReportResponseRepository;
import com.projectreality.service.AuditService;
import com.projectreality.service.CurrentUserService;
import com.projectreality.service.OtpService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Controller
public class AuthController {

    private final UserAccountRepository users;
    private final CitizenReportRepository reports;
    private final NotificationRepository notifications;
    private final ReportResponseRepository responses;
    private final PasswordEncoder encoder;
    private final OtpService otp;
    private final CurrentUserService currentUser;
    private final AuditService audit;
    private final ReportController uploads;

    public AuthController(UserAccountRepository users, CitizenReportRepository reports,
                          NotificationRepository notifications,
                          ReportResponseRepository responses,
                          PasswordEncoder encoder, OtpService otp,
                          CurrentUserService currentUser, AuditService audit,
                          ReportController uploads) {
        this.users = users;
        this.reports = reports;
        this.notifications = notifications;
        this.responses = responses;
        this.encoder = encoder;
        this.otp = otp;
        this.currentUser = currentUser;
        this.audit = audit;
        this.uploads = uploads;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/signup")
    public String signupForm(Model model) {
        model.addAttribute("otpDemoMode", otp.isDemoMode());
        return "signup";
    }

    /**
     * Sign-up collects profile details. The mobile number is optional:
     * a verified number is saved, an unverified/skipped number never blocks
     * account creation. Validation errors are shown under the exact field.
     */
    @PostMapping("/signup")
    public String signup(@RequestParam String fullName,
                         @RequestParam String email,
                         @RequestParam String password,
                         @RequestParam(required = false) String phone,
                         @RequestParam(required = false) String phoneCode,
                         @RequestParam(required = false) String district,
                         @RequestParam(required = false) String occupation,
                         @RequestParam(required = false) String bio,
                         @RequestParam(required = false) MultipartFile photo,
                         Model model) throws IOException {
        Map<String, String> errors = new HashMap<>();
        if (fullName == null || fullName.isBlank()) errors.put("fullName", "Please enter your full name.");
        if (email == null || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            errors.put("email", "Please enter a valid email address.");
        else if (users.existsByEmailIgnoreCase(email.trim()))
            errors.put("email", "An account with this email already exists. Please log in.");
        if (password == null || password.length() < 6)
            errors.put("password", "Password must be at least 6 characters - yours has "
                    + (password == null ? 0 : password.length()) + ".");

        if (!errors.isEmpty()) {
            model.addAttribute("errors", errors);
            model.addAttribute("fullName", fullName);
            model.addAttribute("email", email);
            model.addAttribute("phone", phone);
            model.addAttribute("district", district);
            model.addAttribute("occupation", occupation);
            model.addAttribute("bio", bio);
            model.addAttribute("otpDemoMode", otp.isDemoMode());
            return "signup";
        }

        UserAccount u = new UserAccount();
        u.setFullName(fullName.trim());
        u.setEmail(email.trim().toLowerCase());
        u.setPasswordHash(encoder.encode(password));
        u.setDistrict(district);
        u.setOccupation(occupation);
        u.setBio(bio);
        u.setRole(Role.CITIZEN);

        if (phone != null && !phone.isBlank() && phoneCode != null && !phoneCode.isBlank()) {
            var result = otp.verify(phone, phoneCode);
            if (result.ok()) {
                u.setPhone(OtpService.normalize(phone));
                u.setPhoneVerified(true);
            }
        }
        if (photo != null && !photo.isEmpty()) {
            u.setPhotoPath(uploads.saveUpload(photo));
        }
        users.save(u);
        audit.log("SIGNUP", u.getEmail());
        return "redirect:/login?registered=true";
    }

    /** Step 1 of phone verification: request a code. */
    @PostMapping("/signup/otp/request")
    @ResponseBody
    public Map<String, Object> requestOtp(@RequestParam String phone) {
        if (phone == null || OtpService.normalize(phone).length() < 10) {
            return Map.of("ok", false, "message", "Please enter a valid mobile number first.");
        }
        var result = otp.requestCode(phone);
        Map<String, Object> out = new HashMap<>();
        out.put("ok", true);
        out.put("alreadySent", result.alreadySent());
        out.put("demoCode", result.demoCode());
        out.put("realSms", result.realSms());
        out.put("message", result.message());
        return out;
    }

    /** Step 2: verify the code the user typed. */
    @PostMapping("/signup/otp/verify")
    @ResponseBody
    public Map<String, Object> verifyOtp(@RequestParam String phone,
                                         @RequestParam String code) {
        var result = otp.verify(phone, code);
        return Map.of("ok", result.ok(), "message", result.message());
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        UserAccount me = currentUser.current().orElseThrow();
        model.addAttribute("me", me);
        var myReports = reports.findByReporterOrderByCreatedAtDesc(me);
        model.addAttribute("myReports", myReports);
        java.util.Map<Long, java.util.List<com.projectreality.model.ReportResponse>> threads =
                new java.util.HashMap<>();
        myReports.forEach(r -> threads.put(r.getId(),
                responses.findByReportAndHiddenFalseOrderByCreatedAtAsc(r)));
        model.addAttribute("threads", threads);
        model.addAttribute("notifications",
                notifications.findByUserOrderByCreatedAtDesc(me));
        return "dashboard";
    }

    @GetMapping("/profile")
    public String profile(Model model) {
        UserAccount me = currentUser.current().orElseThrow();
        model.addAttribute("me", me);
        model.addAttribute("myReports", reports.findByReporterOrderByCreatedAtDesc(me));
        return "profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@RequestParam String fullName,
                                @RequestParam(required = false) String district,
                                @RequestParam(required = false) String occupation,
                                @RequestParam(required = false) String bio,
                                @RequestParam(required = false) MultipartFile photo,
                                RedirectAttributes redirect) throws IOException {
        UserAccount me = currentUser.current().orElseThrow();
        me.setFullName(fullName);
        me.setDistrict(district);
        me.setOccupation(occupation);
        me.setBio(bio);
        if (photo != null && !photo.isEmpty()) {
            me.setPhotoPath(uploads.saveUpload(photo));
        }
        users.save(me);
        audit.log("PROFILE_UPDATED", me.getEmail());
        redirect.addFlashAttribute("message", "Profile updated.");
        return "redirect:/profile";
    }
}
