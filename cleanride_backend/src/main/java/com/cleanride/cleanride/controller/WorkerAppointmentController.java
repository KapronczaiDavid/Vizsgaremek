package com.cleanride.cleanride.controller;

import com.cleanride.cleanride.dto.response.AppointmentResponse;
import com.cleanride.cleanride.security.AuthPrincipal;
import com.cleanride.cleanride.service.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/workers/me/appointments")
@RequiredArgsConstructor
public class WorkerAppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping
    public List<AppointmentResponse> getMyAppointments(@AuthenticationPrincipal AuthPrincipal principal) {
        return appointmentService.getAppointmentByWorker(principal.id());
    }
}