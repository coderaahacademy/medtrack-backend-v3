package com.coderaah.medtrack.appointment.service;

import com.coderaah.medtrack.appointment.dto.AppointmentRequest;
import com.coderaah.medtrack.appointment.dto.AppointmentResponse;

import java.util.List;

public interface AppointmentService {

    AppointmentResponse createAppointment(AppointmentRequest request);

    void cancelAppointment(Long appointmentId, String reason);
    void confirmAppointment(Long appointmentId);
    void completeAppointment(Long appointmentId);
    void markAppointmentAsNoShow(Long appointmentId);




 }
