package com.projectreality.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "phone_otps")
public class PhoneOtp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String phone;

    /** BCrypt hash of the 6-digit code - the plain code is never stored. */
    @Column(nullable = false)
    private String codeHash;

    private LocalDateTime expiresAt;
    private int attempts;
    private boolean consumed;
    private LocalDateTime createdAt = LocalDateTime.now();

    public PhoneOtp() {
    }

    public Long getId() { return id; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getCodeHash() { return codeHash; }
    public void setCodeHash(String codeHash) { this.codeHash = codeHash; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public boolean isConsumed() { return consumed; }
    public void setConsumed(boolean consumed) { this.consumed = consumed; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
