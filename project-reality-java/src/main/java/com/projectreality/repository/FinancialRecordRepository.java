package com.projectreality.repository;

import com.projectreality.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FinancialRecordRepository extends JpaRepository<FinancialRecord, Long> {
    List<FinancialRecord> findByProjectOrderByRecordDateDesc(Project project);
    Optional<FinancialRecord> findFirstByProjectOrderByRecordDateDescIdDesc(Project project);
}
