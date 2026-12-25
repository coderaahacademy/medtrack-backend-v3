// Temporary minimal repository until T7 provides the full Visit repository/service.
package com.coderaah.medtrack.visit.repository;

import com.coderaah.medtrack.visit.domain.Visit;
import org.springframework.data.repository.Repository;

import java.util.Optional;

public interface VisitRepository extends Repository<Visit, Long> {

    Optional<Visit> findById(Long id);
}
