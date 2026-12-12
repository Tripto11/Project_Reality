package com.projectreality.repository;

import com.projectreality.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PhoneOtpRepository extends JpaRepository<PhoneOtp, Long> {
    Optional<PhoneOtp> findFirstByPhoneAndConsumedFalseOrderByCreatedAtDesc(String phone);
}
