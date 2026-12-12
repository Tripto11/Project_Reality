package com.projectreality.repository;

import com.projectreality.model.Notification;
import com.projectreality.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserOrderByCreatedAtDesc(UserAccount user);
    long countByUserAndReadFlagFalse(UserAccount user);
}
