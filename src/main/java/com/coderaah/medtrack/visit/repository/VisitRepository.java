package com.coderaah.medtrack.visit.repository;

import com.coderaah.medtrack.visit.domain.Visit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisitRepository extends JpaRepository<Visit, Long> {
}
