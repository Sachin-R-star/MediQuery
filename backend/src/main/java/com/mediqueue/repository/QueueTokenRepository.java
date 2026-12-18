package com.mediqueue.repository;

import com.mediqueue.entity.QueueToken;
import com.mediqueue.entity.TokenStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface QueueTokenRepository extends JpaRepository<QueueToken, Long> {

    @Query("SELECT COALESCE(MAX(t.sequenceNumber), 0) FROM QueueToken t WHERE t.doctor.id = :doctorId AND t.queueDate = :queueDate")
    int findMaxSequenceNumber(@Param("doctorId") Long doctorId, @Param("queueDate") LocalDate queueDate);

    List<QueueToken> findByQueueDateOrderByBookedAtAsc(LocalDate queueDate);

    List<QueueToken> findByDoctorIdAndQueueDateOrderBySequenceNumberAsc(Long doctorId, LocalDate queueDate);

    Optional<QueueToken> findByTokenNumberIgnoreCaseAndQueueDate(String tokenNumber, LocalDate queueDate);

    List<QueueToken> findByPatientPhoneAndQueueDateOrderByBookedAtDesc(String patientPhone, LocalDate queueDate);

    List<QueueToken> findByPatientPhoneOrderByBookedAtDesc(String patientPhone);

    long countByDoctorIdAndQueueDateAndStatus(Long doctorId, LocalDate queueDate, TokenStatus status);
}
