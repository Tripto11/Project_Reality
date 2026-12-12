package com.projectreality.repository;

import com.projectreality.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TimelineEventRepository extends JpaRepository<TimelineEvent, Long> {
    List<TimelineEvent> findByProjectOrderByEventAtDesc(Project project);
    List<TimelineEvent> findTop10ByOrderByEventAtDesc();
}
