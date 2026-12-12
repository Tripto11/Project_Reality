package com.projectreality.repository;

import com.projectreality.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ProgressRecordRepository extends JpaRepository<ProgressRecord, Long> {
    List<ProgressRecord> findByProjectOrderByRecordDateDesc(Project project);
    Optional<ProgressRecord> findFirstByProjectOrderByRecordDateDescIdDesc(Project project);
}
