package com.coderaah.medtrack.appointment.service;

import com.coderaah.medtrack.appointment.domain.Appointment;
import com.coderaah.medtrack.appointment.domain.AppointmentStatus;
import com.coderaah.medtrack.appointment.domain.AppointmentStatusHistory;
import com.coderaah.medtrack.appointment.dto.AppointmentRequest;
import com.coderaah.medtrack.appointment.dto.AppointmentResponse;
import com.coderaah.medtrack.appointment.dto.AppointmentStatusHistoryResponse;
import com.coderaah.medtrack.appointment.exception.AppointmentNotFoundException;
import com.coderaah.medtrack.appointment.exception.DoctorUnavailableException;
import com.coderaah.medtrack.appointment.repository.AppointmentRepository;
import com.coderaah.medtrack.appointment.repository.AppointmentStatusHistoryRepository;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.repository.DoctorProfileRepository;
import com.coderaah.medtrack.patient.domain.PatientProfile;
import com.coderaah.medtrack.doctor.domain.DoctorProfile;
import com.coderaah.medtrack.patient.exception.PatientNotFoundException;
import com.coderaah.medtrack.patient.repository.PatientProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AppointmentServiceImpl implements AppointmentService {

    // Repository dependencies
    private final AppointmentRepository appointmentRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final AppointmentStatusHistoryRepository historyRepository;
    private final DoctorAvailabilityService doctorAvailabilityService;

    // Constructor


    public AppointmentServiceImpl(
            AppointmentRepository appointmentRepository,
            PatientProfileRepository patientProfileRepository,
            DoctorProfileRepository doctorProfileRepository,
            AppointmentStatusHistoryRepository historyRepository,
            DoctorAvailabilityService doctorAvailabilityService
    ) {
        this.appointmentRepository = appointmentRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.historyRepository = historyRepository;
        this.doctorAvailabilityService = doctorAvailabilityService;
    }




    // Methods

    @Override
    @Transactional
    public AppointmentResponse createAppointment(AppointmentRequest request){

        validateAppointmentRequest(request);
        PatientProfile patient  = findPatientById(request.patientId());
        DoctorProfile doctor  = findDoctorById(request.doctorId());
        checkForOverlappingAppointments(doctor.getId(),request.scheduledStart(),request.scheduledEnd());

        boolean isAvailable = doctorAvailabilityService.isDoctorAvailable(
                doctor.getId(),
                request.scheduledStart(),
                request.scheduledEnd()
        );

        if (!isAvailable) {
            throw new DoctorUnavailableException();
        }

        Appointment appointment = new Appointment(
                patient,
                doctor,
                request.scheduledStart(),
                request.scheduledEnd(),
                request.appointmentType(),
                AppointmentStatus.SCHEDULED

        );
       appointment.setLocation(request.location());
       appointment.setReason(request.reason());

       Appointment savedAppointment = appointmentRepository.save(appointment);

       return toResponse(savedAppointment);
    }


    @Override
    public AppointmentResponse getAppointmentById(Long appointmentId) {

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment not found with id: " + appointmentId
                ));

        return toResponse(appointment);
    }

    @Override
    public List<AppointmentResponse> getAppointmentsForPatient(Long patientId) {

        List<Appointment> appointments =
                appointmentRepository.findByPatient_Id(patientId);

        return appointments.stream()
                .map(this::toResponse)
                .toList();
    }


    @Override
    public List<AppointmentResponse> getAppointmentsForDoctor(Long doctorId) {

        List<Appointment> appointments =
                appointmentRepository.findByDoctor_Id(doctorId);

        return appointments.stream()
                .map(this::toResponse)
                .toList();
    }


    @Override
    public List<AppointmentResponse> getAppointmentsForDoctorByDate(
            Long doctorId,
            LocalDate date
    ) {
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime startOfNextDay = date.plusDays(1).atStartOfDay();

        List<Appointment> appointments =
                appointmentRepository
                        .findByDoctor_IdAndScheduledStartGreaterThanEqualAndScheduledStartLessThan(
                                doctorId,
                                startOfDay,
                                startOfNextDay
                        );

        return appointments.stream()
                .map(this::toResponse)
                .toList();
    }




    @Override
    @Transactional
    public void cancelAppointment(Long appointmentId, String reason) {

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment not found with id: " + appointmentId
                ));

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED &&
                appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only scheduled or confirmed appointments can be cancelled."
            );
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Cancellation reason is required.");
        }

        appointment.setCancellationReason(reason.trim());
        AppointmentStatus oldStatus = appointment.getStatus();
        appointment.setStatus(AppointmentStatus.CANCELLED);
        saveStatusHistory(
                appointment,
                oldStatus,
                AppointmentStatus.CANCELLED,
                reason.trim()
        );

        appointmentRepository.save(appointment);
    }


    @Override
    @Transactional
    public void confirmAppointment(Long appointmentId) {

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment not found with id: " + appointmentId
                ));

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException(
                    "Only scheduled appointments can be confirmed."
            );
        }

        AppointmentStatus oldStatus = appointment.getStatus();

        appointment.setStatus(AppointmentStatus.CONFIRMED);
        saveStatusHistory(
                appointment,
                oldStatus,
                AppointmentStatus.CONFIRMED,
                null
        );

        appointmentRepository.save(appointment);
    }

    @Override
    @Transactional
    public void completeAppointment(Long appointmentId) {

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment not found with id: " + appointmentId
                ));

        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only confirmed appointments can be completed."
            );
        }

        AppointmentStatus oldStatus = appointment.getStatus();

        appointment.setStatus(AppointmentStatus.COMPLETED);

        saveStatusHistory(
                appointment,
                oldStatus,
                AppointmentStatus.COMPLETED,
                null
        );

        appointmentRepository.save(appointment);
    }

    @Override
    @Transactional
    public void markAppointmentAsNoShow(Long appointmentId) {

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment not found with id: " + appointmentId
                ));

        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only confirmed appointments can be marked as no-show."
            );
        }

        AppointmentStatus oldStatus = appointment.getStatus();

        appointment.setStatus(AppointmentStatus.NO_SHOW);
        saveStatusHistory(
                appointment,
                oldStatus,
                AppointmentStatus.NO_SHOW,
                null
        );


        appointmentRepository.save(appointment);
    }




    // -----------------------------------------
    // PRIVATE HELPER METHODS
    // -----------------------------------------

    private void checkForOverlappingAppointments(
            Long doctorId,
            LocalDateTime start,
            LocalDateTime end
    ) {

        List<AppointmentStatus> blockingStatuses = List.of(
                AppointmentStatus.SCHEDULED,
                AppointmentStatus.CONFIRMED
        );

        if (appointmentRepository.existsOverlappingAppointment(
                doctorId, start, end, blockingStatuses)) {
            throw new DoctorUnavailableException();
        }
    }




    private void validateAppointmentRequest(AppointmentRequest request) {
        // validation rules

        if (!request.scheduledStart().isBefore(request.scheduledEnd())) {
            throw new IllegalArgumentException("Start time must be before end time.");
        }

        if (!request.scheduledStart().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Appointment start time must be in the future.");
        }

    }

    private PatientProfile findPatientById(Long id) {

        return patientProfileRepository.findById(id)
                .orElseThrow(() -> new PatientNotFoundException(id));
    }


    private DoctorProfile findDoctorById(Long id) {

        return doctorProfileRepository.findById(id)
                .orElseThrow(() -> new DoctorNotFoundException(id));
    }


    private AppointmentResponse toResponse(Appointment appointment){

        List<AppointmentStatusHistoryResponse> statusHistory =
                historyRepository.findByAppointment_Id(appointment.getId())
                        .stream()
                        .map(history -> new AppointmentStatusHistoryResponse(
                                history.getId(),
                                history.getOldStatus(),
                                history.getNewStatus(),
                                history.getChangedByUser() == null
                                        ? null
                                        : history.getChangedByUser().getId(),
                                history.getReason(),
                                history.getChangedAt()
                        ))
                        .toList();

        return new AppointmentResponse(
                appointment.getId(),
                appointment.getPatient().getId(),
                appointment.getDoctor().getId(),
                appointment.getScheduledStart(),
                appointment.getScheduledEnd(),
                appointment.getAppointmentType(),
                appointment.getLocation(),
                appointment.getReason(),
                appointment.getStatus(),
                appointment.getCreatedAt(),
                appointment.getUpdatedAt(),
                statusHistory
        );

    }


    private void saveStatusHistory(
            Appointment appointment,
            AppointmentStatus oldStatus,
            AppointmentStatus newStatus,
            String reason) {

        AppointmentStatusHistory history = new AppointmentStatusHistory(
                appointment,
                oldStatus,
                newStatus,
                null,
                reason
        );

        historyRepository.save(history);
    }



}


