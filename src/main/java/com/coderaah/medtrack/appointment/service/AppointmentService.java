package com.coderaah.medtrack.appointment.service;

import com.coderaah.medtrack.appointment.domain.Appointment;
import com.coderaah.medtrack.appointment.dto.AppointmentRequest;
import com.coderaah.medtrack.appointment.dto.AppointmentResponse;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentService {

    AppointmentResponse createAppointment(AppointmentRequest request);
    AppointmentResponse getAppointmentById(Long appointmentId);
    List<AppointmentResponse> getAppointmentsForPatient(Long patientId);
    List<AppointmentResponse> getAppointmentsForDoctor(Long doctorId);

    List<AppointmentResponse> getAppointmentsForDoctorByDate(
            Long doctorId,
            LocalDate date
    );


    void cancelAppointment(Long appointmentId, String reason);
    void confirmAppointment(Long appointmentId);
    void completeAppointment(Long appointmentId);
    void markAppointmentAsNoShow(Long appointmentId);

 }
