package com.mediqueue.repository;

import com.mediqueue.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    Optional<Prescription> findByTokenId(Long tokenId);

    Optional<Prescription> findByTokenTokenNumberIgnoreCaseAndTokenQueueDate(String tokenNumber, LocalDate queueDate);
}
