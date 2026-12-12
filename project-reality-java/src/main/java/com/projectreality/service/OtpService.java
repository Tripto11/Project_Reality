package com.projectreality.service;

import com.projectreality.model.PhoneOtp;
import com.projectreality.repository.PhoneOtpRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/**
 * Phone OTP: 6-digit code, stored only as a BCrypt hash, 5-minute expiry,
 * 5 attempts maximum, 60-second resend cooldown.
 */
@Service
public class OtpService {

    public static final int EXPIRY_MINUTES = 5;
    public static final int MAX_ATTEMPTS = 5;
    public static final int COOLDOWN_SECONDS = 60;

    private final PhoneOtpRepository otps;
    private final PasswordEncoder encoder;
    private final SmsSender sms;
    private final SecureRandom random = new SecureRandom();

    public OtpService(PhoneOtpRepository otps, PasswordEncoder encoder, SmsSender sms) {
        this.otps = otps;
        this.encoder = encoder;
        this.sms = sms;
    }

    public record RequestResult(boolean sent, boolean alreadySent, String demoCode,
                                boolean realSms, String message) {
    }

    @Transactional
    public RequestResult requestCode(String phone) {
        String normalized = normalize(phone);
        var existing = otps.findFirstByPhoneAndConsumedFalseOrderByCreatedAtDesc(normalized);
        if (existing.isPresent()
                && existing.get().getCreatedAt().plusSeconds(COOLDOWN_SECONDS).isAfter(LocalDateTime.now())
                && existing.get().getExpiresAt().isAfter(LocalDateTime.now())) {
            return new RequestResult(false, true, null, sms.isRealProviderConfigured(),
                    "A code was already sent to this number a moment ago. "
                            + "Enter that code below, or wait a minute to resend.");
        }
        String code = String.format("%06d", random.nextInt(1_000_000));
        PhoneOtp otp = new PhoneOtp();
        otp.setPhone(normalized);
        otp.setCodeHash(encoder.encode(code));
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(EXPIRY_MINUTES));
        otps.save(otp);

        boolean real = sms.send(normalized,
                "Your Project Reality verification code is " + code
                        + ". It expires in " + EXPIRY_MINUTES + " minutes.");
        return new RequestResult(true, false, real ? null : code, real,
                real ? "Verification code sent by SMS."
                        : "Demo mode: no SMS service is connected yet, so your code is shown here.");
    }

    public record VerifyResult(boolean ok, String message) {
    }

    @Transactional
    public VerifyResult verify(String phone, String code) {
        String normalized = normalize(phone);
        var found = otps.findFirstByPhoneAndConsumedFalseOrderByCreatedAtDesc(normalized);
        if (found.isEmpty()) {
            return new VerifyResult(false, "No code was requested for this number. Request a code first.");
        }
        PhoneOtp otp = found.get();
        if (otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            otp.setConsumed(true);
            otps.save(otp);
            return new VerifyResult(false, "This code has expired. Request a new code.");
        }
        if (otp.getAttempts() >= MAX_ATTEMPTS) {
            otp.setConsumed(true);
            otps.save(otp);
            return new VerifyResult(false, "Too many wrong attempts - this code is now cancelled. Request a new code.");
        }
        if (code == null || !encoder.matches(code.trim(), otp.getCodeHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            otps.save(otp);
            int left = MAX_ATTEMPTS - otp.getAttempts();
            return new VerifyResult(false, left > 0
                    ? "Incorrect code. (" + left + " attempts left)"
                    : "Too many wrong attempts - this code is now cancelled. Request a new code.");
        }
        otp.setConsumed(true);
        otps.save(otp);
        return new VerifyResult(true, "Phone number verified.");
    }

    public boolean isDemoMode() {
        return !sms.isRealProviderConfigured();
    }

    public static String normalize(String phone) {
        if (phone == null) return "";
        return phone.replaceAll("[^0-9+]", "");
    }
}
