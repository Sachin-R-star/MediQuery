package com.mediqueue.service;

import com.mediqueue.dto.*;
import com.mediqueue.entity.*;
import com.mediqueue.repository.DoctorRepository;
import com.mediqueue.repository.PrescriptionRepository;
import com.mediqueue.repository.QueueTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class QueueService {

    private static final Comparator<QueueToken> WAITING_ORDER = Comparator
            .comparing((QueueToken t) -> t.getPriority() == TokenPriority.URGENT ? 0 : 1)
            .thenComparingInt(QueueToken::getSequenceNumber);

    private final DoctorRepository doctorRepository;
    private final QueueTokenRepository tokenRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final QueueEventService queueEventService;
    private final NotificationService notificationService;

    private final String clinicName;
    private final String clinicAddress;
    private final String clinicPhone;
    private final String clinicTagline;

    public QueueService(
            DoctorRepository doctorRepository,
            QueueTokenRepository tokenRepository,
            PrescriptionRepository prescriptionRepository,
            QueueEventService queueEventService,
            NotificationService notificationService,
            @Value("${app.clinic.name:MediQueue Care Clinic}") String clinicName,
            @Value("${app.clinic.address:12 MG Road, Sector 4, City Center}") String clinicAddress,
            @Value("${app.clinic.phone:+91-98765-43210}") String clinicPhone,
            @Value("${app.clinic.tagline:Smart OPD Token & Live Queue Management}") String clinicTagline
    ) {
        this.doctorRepository = doctorRepository;
        this.tokenRepository = tokenRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.queueEventService = queueEventService;
        this.notificationService = notificationService;
        this.clinicName = clinicName;
        this.clinicAddress = clinicAddress;
        this.clinicPhone = clinicPhone;
        this.clinicTagline = clinicTagline;
    }

    @Transactional(readOnly = true)
    public ClinicOverviewDto getClinicOverview() {
        LocalDate today = LocalDate.now();
        List<Doctor> doctors = doctorRepository.findAllByOrderByIdAsc();
        List<QueueToken> todaysTokens = tokenRepository.findByQueueDateOrderByBookedAtAsc(today);
        Map<Long, List<QueueToken>> byDoctor = todaysTokens.stream()
                .collect(Collectors.groupingBy(t -> t.getDoctor().getId()));

        List<DoctorQueueSummaryDto> summaries = doctors.stream()
                .map(doc -> buildDoctorSummary(doc, byDoctor.getOrDefault(doc.getId(), List.of())))
                .toList();

        return new ClinicOverviewDto(
                clinicName,
                clinicAddress,
                clinicPhone,
                clinicTagline,
                summaries,
                LocalDateTime.now()
        );
    }

    @Transactional
    public synchronized TokenResponseDto bookToken(BookTokenRequest req, BookingType bookingType) {
        Doctor doctor = doctorRepository.findById(req.doctorId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Selected doctor not found"));

        if (bookingType == BookingType.ONLINE && !doctor.isAvailable()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    doctor.getName() + " is currently unavailable for online booking. Please choose another doctor or contact reception.");
        }

        LocalDate today = LocalDate.now();
        int nextSeq = tokenRepository.findMaxSequenceNumber(doctor.getId(), today) + 1;
        String tokenNumber = String.format("%s-%03d", doctor.getTokenPrefix(), nextSeq);

        TokenPriority priority = (bookingType == BookingType.WALK_IN && req.priority() != null)
                ? req.priority()
                : TokenPriority.NORMAL;

        QueueToken token = new QueueToken();
        token.setDoctor(doctor);
        token.setQueueDate(today);
        token.setSequenceNumber(nextSeq);
        token.setTokenNumber(tokenNumber);
        token.setPatientName(req.patientName().trim());
        token.setPatientPhone(normalizePhone(req.patientPhone()));
        token.setPatientAge(req.patientAge());
        token.setPatientGender(req.patientGender());
        token.setPatientEmail(req.patientEmail());
        token.setSymptoms(req.symptoms());
        token.setSlotWindow(req.slotWindow() != null && !req.slotWindow().isBlank()
                ? req.slotWindow()
                : (bookingType == BookingType.WALK_IN ? "Immediate Walk-in" : "Next Available Slot"));
        token.setBookingType(bookingType);
        token.setPriority(priority);
        token.setStatus(TokenStatus.WAITING);
        token.setBookedAt(LocalDateTime.now());

        QueueToken saved = tokenRepository.save(token);
        TokenResponseDto dto = toTokenResponse(saved);

        notificationService.sendSmsAlert(saved.getPatientPhone(),
                String.format("MediQueue Token %s booked with %s (%s). Patients ahead: %d, Est. wait: %d mins.",
                        saved.getTokenNumber(), doctor.getName(), doctor.getRoomNumber(),
                        dto.patientsAhead(), dto.estimatedWaitMinutes()));
        notificationService.sendEmailAlert(saved.getPatientEmail(),
                "Token Confirmed: " + saved.getTokenNumber(),
                String.format("Hello %s,\n\nYour token %s is confirmed with %s (%s).\nPatients ahead: %d\nEstimated wait: %d mins.\n\nTrack live status anytime on MediQueue.",
                        saved.getPatientName(), saved.getTokenNumber(), doctor.getName(),
                        doctor.getRoomNumber(), dto.patientsAhead(), dto.estimatedWaitMinutes()));

        broadcastOverview();
        return dto;
    }

    @Transactional(readOnly = true)
    public TokenResponseDto trackByTokenNumber(String tokenNumber, String phone) {
        LocalDate today = LocalDate.now();
        QueueToken token = tokenRepository.findByTokenNumberIgnoreCaseAndQueueDate(tokenNumber.trim(), today)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "No token found today with number " + tokenNumber));

        if (phone != null && !phone.isBlank() && !phonesMatch(token.getPatientPhone(), phone)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Phone number does not match this token");
        }
        return toTokenResponse(token);
    }

    @Transactional(readOnly = true)
    public List<TokenResponseDto> trackByPhone(String phone) {
        String normalized = normalizePhone(phone);
        if (normalized.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number is required");
        }
        List<QueueToken> all = tokenRepository.findByPatientPhoneOrderByBookedAtDesc(normalized);
        if (all.isEmpty()) {
            // Fallback match by last 10 digits if user entered +91 or formatting
            all = tokenRepository.findByQueueDateOrderByBookedAtAsc(LocalDate.now()).stream()
                    .filter(t -> phonesMatch(t.getPatientPhone(), phone))
                    .sorted(Comparator.comparing(QueueToken::getBookedAt).reversed())
                    .toList();
        }
        return all.stream().map(this::toTokenResponse).toList();
    }

    @Transactional
    public TokenResponseDto cancelByPatient(Long tokenId, String phone) {
        QueueToken token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Token not found"));

        if (!phonesMatch(token.getPatientPhone(), phone)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Phone verification failed for token cancellation");
        }
        if (token.getStatus() != TokenStatus.WAITING && token.getStatus() != TokenStatus.CALLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Only waiting or called tokens can be cancelled (current status: " + token.getStatus() + ")");
        }

        token.setStatus(TokenStatus.CANCELLED);
        QueueToken saved = tokenRepository.save(token);
        broadcastOverview();
        return toTokenResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TokenResponseDto> getStaffTokens(LocalDate date, Long doctorId, TokenStatus status) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        List<QueueToken> tokens = (doctorId != null)
                ? tokenRepository.findByDoctorIdAndQueueDateOrderBySequenceNumberAsc(doctorId, targetDate)
                : tokenRepository.findByQueueDateOrderByBookedAtAsc(targetDate);

        return tokens.stream()
                .filter(t -> status == null || t.getStatus() == status)
                .sorted(Comparator
                        .comparingInt((QueueToken t) -> statusSortRank(t.getStatus()))
                        .thenComparing(t -> t.getPriority() == TokenPriority.URGENT ? 0 : 1)
                        .thenComparingInt(QueueToken::getSequenceNumber))
                .map(this::toTokenResponse)
                .toList();
    }

    @Transactional
    public TokenResponseDto updateTokenStatus(Long tokenId, TokenStatus newStatus) {
        QueueToken token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Token not found"));

        LocalDateTime now = LocalDateTime.now();
        if (newStatus == TokenStatus.CALLED) {
            token.setCalledAt(now);
            notificationService.sendSmsAlert(token.getPatientPhone(),
                    String.format("Your turn! Token %s is now CALLED at %s (%s).",
                            token.getTokenNumber(), token.getDoctor().getRoomNumber(), token.getDoctor().getName()));
        } else if (newStatus == TokenStatus.IN_CONSULTATION) {
            if (token.getCalledAt() == null) {
                token.setCalledAt(now);
            }
        } else if (newStatus == TokenStatus.COMPLETED) {
            token.setCompletedAt(now);
        }

        token.setStatus(newStatus);
        QueueToken saved = tokenRepository.save(token);
        broadcastOverview();
        return toTokenResponse(saved);
    }

    @Transactional
    public TokenResponseDto callNextToken(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Doctor not found"));

        LocalDate today = LocalDate.now();
        List<QueueToken> doctorTokens = tokenRepository.findByDoctorIdAndQueueDateOrderBySequenceNumberAsc(doctorId, today);
        LocalDateTime now = LocalDateTime.now();

        // Complete any token currently in consultation or already called so the queue moves forward cleanly
        for (QueueToken t : doctorTokens) {
            if (t.getStatus() == TokenStatus.IN_CONSULTATION) {
                t.setStatus(TokenStatus.COMPLETED);
                t.setCompletedAt(now);
                tokenRepository.save(t);
            }
        }

        QueueToken nextWaiting = doctorTokens.stream()
                .filter(t -> t.getStatus() == TokenStatus.WAITING)
                .min(WAITING_ORDER)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "No waiting patients in queue for " + doctor.getName()));

        nextWaiting.setStatus(TokenStatus.CALLED);
        nextWaiting.setCalledAt(now);
        QueueToken saved = tokenRepository.save(nextWaiting);

        notificationService.sendSmsAlert(saved.getPatientPhone(),
                String.format("MediQueue Alert: Token %s is now CALLED! Please proceed to %s (%s).",
                        saved.getTokenNumber(), doctor.getRoomNumber(), doctor.getName()));

        broadcastOverview();
        return toTokenResponse(saved);
    }

    @Transactional
    public DoctorQueueSummaryDto updateDoctorAvailability(Long doctorId, DoctorAvailabilityRequest req) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Doctor not found"));

        if (req.available() != null) {
            doctor.setAvailable(req.available());
        }
        if (req.avgConsultMinutes() != null && req.avgConsultMinutes() >= 2 && req.avgConsultMinutes() <= 60) {
            doctor.setAvgConsultMinutes(req.avgConsultMinutes());
        }
        doctorRepository.save(doctor);
        broadcastOverview();

        List<QueueToken> tokens = tokenRepository.findByDoctorIdAndQueueDateOrderBySequenceNumberAsc(doctorId, LocalDate.now());
        return buildDoctorSummary(doctor, tokens);
    }

    @Transactional(readOnly = true)
    public StaffStatsDto getStaffStats(LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        List<QueueToken> tokens = tokenRepository.findByQueueDateOrderByBookedAtAsc(targetDate);

        long total = tokens.size();
        long online = tokens.stream().filter(t -> t.getBookingType() == BookingType.ONLINE).count();
        long walkIn = tokens.stream().filter(t -> t.getBookingType() == BookingType.WALK_IN).count();
        long waiting = tokens.stream().filter(t -> t.getStatus() == TokenStatus.WAITING).count();
        long inProgress = tokens.stream().filter(t -> t.getStatus() == TokenStatus.CALLED || t.getStatus() == TokenStatus.IN_CONSULTATION).count();
        long completed = tokens.stream().filter(t -> t.getStatus() == TokenStatus.COMPLETED).count();
        long skippedOrCancelled = tokens.stream().filter(t -> t.getStatus() == TokenStatus.SKIPPED || t.getStatus() == TokenStatus.CANCELLED).count();

        int avgWait = (int) Math.round(doctorRepository.findAll().stream()
                .mapToInt(d -> {
                    long docWait = tokens.stream()
                            .filter(t -> t.getDoctor().getId().equals(d.getId()) && t.getStatus() == TokenStatus.WAITING)
                            .count();
                    return (int) (docWait * d.getAvgConsultMinutes());
                })
                .average()
                .orElse(0));

        return new StaffStatsDto(targetDate, total, online, walkIn, waiting, inProgress, completed, skippedOrCancelled, avgWait);
    }

    public void broadcastOverview() {
        queueEventService.broadcastQueueUpdate(getClinicOverview());
    }

    public TokenResponseDto toTokenResponse(QueueToken token) {
        List<QueueToken> docTokens = tokenRepository
                .findByDoctorIdAndQueueDateOrderBySequenceNumberAsc(token.getDoctor().getId(), token.getQueueDate());

        QueueToken activeServing = findActiveServing(docTokens);
        List<QueueToken> waitingQueue = docTokens.stream()
                .filter(t -> t.getStatus() == TokenStatus.WAITING)
                .sorted(WAITING_ORDER)
                .toList();

        int patientsAhead = 0;
        int estimatedWait = 0;
        if (token.getStatus() == TokenStatus.WAITING) {
            int idx = 0;
            for (int i = 0; i < waitingQueue.size(); i++) {
                if (waitingQueue.get(i).getId().equals(token.getId())) {
                    idx = i;
                    break;
                }
            }
            patientsAhead = idx;
            int activeOffset = activeServing != null ? 1 : 0;
            estimatedWait = (patientsAhead + activeOffset) * token.getDoctor().getAvgConsultMinutes();
        }

        Optional<Prescription> rx = prescriptionRepository.findByTokenId(token.getId());

        return new TokenResponseDto(
                token.getId(),
                token.getTokenNumber(),
                token.getQueueDate(),
                token.getSequenceNumber(),
                token.getPatientName(),
                token.getPatientPhone(),
                token.getPatientAge(),
                token.getPatientGender(),
                token.getPatientEmail(),
                token.getSymptoms(),
                token.getSlotWindow(),
                token.getBookingType(),
                token.getPriority(),
                token.getStatus(),
                token.getDoctor().getId(),
                token.getDoctor().getName(),
                token.getDoctor().getSpecialization(),
                token.getDoctor().getRoomNumber(),
                token.getBookedAt(),
                token.getCalledAt(),
                token.getCompletedAt(),
                patientsAhead,
                estimatedWait,
                activeServing != null ? activeServing.getTokenNumber() : null,
                rx.isPresent(),
                rx.map(Prescription::getId).orElse(null)
        );
    }

    private DoctorQueueSummaryDto buildDoctorSummary(Doctor doctor, List<QueueToken> docTokens) {
        QueueToken activeServing = findActiveServing(docTokens);
        List<QueueToken> waitingQueue = docTokens.stream()
                .filter(t -> t.getStatus() == TokenStatus.WAITING)
                .sorted(WAITING_ORDER)
                .toList();
        long completedCount = docTokens.stream()
                .filter(t -> t.getStatus() == TokenStatus.COMPLETED)
                .count();

        int estNewWait = (waitingQueue.size() + (activeServing != null ? 1 : 0)) * doctor.getAvgConsultMinutes();

        List<DoctorQueueSummaryDto.NextTokenPreview> nextTokens = waitingQueue.stream()
                .limit(5)
                .map(t -> new DoctorQueueSummaryDto.NextTokenPreview(
                        t.getTokenNumber(),
                        t.getPatientName(),
                        t.getBookingType().name(),
                        t.getPriority().name()
                ))
                .toList();

        return new DoctorQueueSummaryDto(
                doctor.getId(),
                doctor.getName(),
                doctor.getSpecialization(),
                doctor.getQualification(),
                doctor.getRegistrationNumber(),
                doctor.getRoomNumber(),
                doctor.getTokenPrefix(),
                doctor.getAvgConsultMinutes(),
                doctor.isAvailable(),
                doctor.getScheduleWindow(),
                activeServing != null ? activeServing.getTokenNumber() : null,
                activeServing != null ? activeServing.getPatientName() : null,
                waitingQueue.size(),
                completedCount,
                estNewWait,
                nextTokens
        );
    }

    private QueueToken findActiveServing(List<QueueToken> docTokens) {
        return docTokens.stream()
                .filter(t -> t.getStatus() == TokenStatus.IN_CONSULTATION)
                .findFirst()
                .orElseGet(() -> docTokens.stream()
                        .filter(t -> t.getStatus() == TokenStatus.CALLED)
                        .findFirst()
                        .orElse(null));
    }

    private int statusSortRank(TokenStatus status) {
        return switch (status) {
            case IN_CONSULTATION -> 0;
            case CALLED -> 1;
            case WAITING -> 2;
            case SKIPPED -> 3;
            case COMPLETED -> 4;
            case CANCELLED -> 5;
        };
    }

    private String normalizePhone(String phone) {
        if (phone == null) return "";
        return phone.replaceAll("[^0-9+]", "").trim();
    }

    private boolean phonesMatch(String a, String b) {
        String da = a == null ? "" : a.replaceAll("[^0-9]", "");
        String db = b == null ? "" : b.replaceAll("[^0-9]", "");
        if (da.isEmpty() || db.isEmpty()) return false;
        if (da.equals(db)) return true;
        if (da.length() >= 10 && db.length() >= 10) {
            return da.substring(da.length() - 10).equals(db.substring(db.length() - 10));
        }
        return false;
    }
}
