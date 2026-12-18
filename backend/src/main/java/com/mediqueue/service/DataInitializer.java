package com.mediqueue.service;

import com.mediqueue.entity.*;
import com.mediqueue.repository.DoctorRepository;
import com.mediqueue.repository.QueueTokenRepository;
import com.mediqueue.repository.StaffUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final DoctorRepository doctorRepository;
    private final StaffUserRepository staffUserRepository;
    private final QueueTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            DoctorRepository doctorRepository,
            StaffUserRepository staffUserRepository,
            QueueTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.doctorRepository = doctorRepository;
        this.staffUserRepository = staffUserRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (doctorRepository.count() > 0) {
            return;
        }

        Doctor drAarav = new Doctor();
        drAarav.setName("Dr. Aarav Sharma");
        drAarav.setSpecialization("General Physician");
        drAarav.setQualification("MBBS, MD (Internal Medicine)");
        drAarav.setRegistrationNumber("MCI-48291");
        drAarav.setRoomNumber("OPD-1");
        drAarav.setTokenPrefix("A");
        drAarav.setAvgConsultMinutes(8);
        drAarav.setAvailable(true);
        drAarav.setScheduleWindow("09:00 AM - 02:00 PM, 05:00 PM - 08:30 PM");
        drAarav = doctorRepository.save(drAarav);

        Doctor drPriya = new Doctor();
        drPriya.setName("Dr. Priya Nair");
        drPriya.setSpecialization("Pediatrician");
        drPriya.setQualification("MBBS, DCH");
        drPriya.setRegistrationNumber("MCI-51904");
        drPriya.setRoomNumber("OPD-2");
        drPriya.setTokenPrefix("B");
        drPriya.setAvgConsultMinutes(10);
        drPriya.setAvailable(true);
        drPriya.setScheduleWindow("09:30 AM - 01:30 PM, 04:30 PM - 07:30 PM");
        drPriya = doctorRepository.save(drPriya);

        Doctor drRohan = new Doctor();
        drRohan.setName("Dr. Rohan Deshmukh");
        drRohan.setSpecialization("Orthopedic Specialist");
        drRohan.setQualification("MBBS, MS (Ortho)");
        drRohan.setRegistrationNumber("MCI-60318");
        drRohan.setRoomNumber("OPD-3");
        drRohan.setTokenPrefix("C");
        drRohan.setAvgConsultMinutes(12);
        drRohan.setAvailable(true);
        drRohan.setScheduleWindow("10:00 AM - 02:00 PM, 05:30 PM - 08:30 PM");
        drRohan = doctorRepository.save(drRohan);

        saveStaff("reception", "Ananya Verma (Reception)", "MediQueue@123", StaffRole.RECEPTIONIST, null);
        saveStaff("dr.aarav", "Dr. Aarav Sharma", "Doctor@123", StaffRole.DOCTOR, drAarav.getId());
        saveStaff("dr.priya", "Dr. Priya Nair", "Doctor@123", StaffRole.DOCTOR, drPriya.getId());
        saveStaff("dr.rohan", "Dr. Rohan Deshmukh", "Doctor@123", StaffRole.DOCTOR, drRohan.getId());
        saveStaff("admin", "Clinic Administrator", "Admin@123", StaffRole.ADMIN, null);

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        createSampleToken(drAarav, today, 1, "A-001", "Rajesh Kumar", "9876500001", 42, "Male",
                "Seasonal fever & body ache", BookingType.ONLINE, TokenPriority.NORMAL, TokenStatus.IN_CONSULTATION, now.minusMinutes(25));
        createSampleToken(drAarav, today, 2, "A-002", "Sunita Devi", "9876500002", 56, "Female",
                "BP checkup & dizziness", BookingType.WALK_IN, TokenPriority.NORMAL, TokenStatus.WAITING, now.minusMinutes(18));
        createSampleToken(drAarav, today, 3, "A-003", "Vikram Joshi", "9876500003", 29, "Male",
                "Sore throat and cough", BookingType.ONLINE, TokenPriority.NORMAL, TokenStatus.WAITING, now.minusMinutes(10));

        createSampleToken(drPriya, today, 1, "B-001", "Aadhya Patel", "9876500004", 6, "Female",
                "Routine vaccination & fever", BookingType.ONLINE, TokenPriority.NORMAL, TokenStatus.CALLED, now.minusMinutes(15));
        createSampleToken(drPriya, today, 2, "B-002", "Kabir Mehta", "9876500005", 4, "Male",
                "Cold & mild ear pain", BookingType.WALK_IN, TokenPriority.NORMAL, TokenStatus.WAITING, now.minusMinutes(8));

        createSampleToken(drRohan, today, 1, "C-001", "Mahesh Kulkarni", "9876500006", 51, "Male",
                "Knee pain while climbing stairs", BookingType.ONLINE, TokenPriority.NORMAL, TokenStatus.WAITING, now.minusMinutes(12));
    }

    private void saveStaff(String username, String fullName, String rawPassword, StaffRole role, Long doctorId) {
        StaffUser user = new StaffUser();
        user.setUsername(username);
        user.setFullName(fullName);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setDoctorId(doctorId);
        staffUserRepository.save(user);
    }

    private void createSampleToken(
            Doctor doctor, LocalDate date, int seq, String tokenNumber,
            String name, String phone, int age, String gender, String symptoms,
            BookingType bookingType, TokenPriority priority, TokenStatus status, LocalDateTime bookedAt
    ) {
        QueueToken t = new QueueToken();
        t.setDoctor(doctor);
        t.setQueueDate(date);
        t.setSequenceNumber(seq);
        t.setTokenNumber(tokenNumber);
        t.setPatientName(name);
        t.setPatientPhone(phone);
        t.setPatientAge(age);
        t.setPatientGender(gender);
        t.setSymptoms(symptoms);
        t.setSlotWindow(bookingType == BookingType.WALK_IN ? "Immediate Walk-in" : "Morning OPD");
        t.setBookingType(bookingType);
        t.setPriority(priority);
        t.setStatus(status);
        t.setBookedAt(bookedAt);
        if (status == TokenStatus.CALLED || status == TokenStatus.IN_CONSULTATION) {
            t.setCalledAt(bookedAt.plusMinutes(10));
        }
        tokenRepository.save(t);
    }
}
