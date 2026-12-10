package com.cleanride.cleanride.controller;

import com.cleanride.cleanride.dto.request.CreateAppointmentRequest;
import com.cleanride.cleanride.dto.response.AppointmentResponse;
import com.cleanride.cleanride.security.AuthPrincipal;
import com.cleanride.cleanride.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/me/appointments")
@RequiredArgsConstructor
public class AppointmentSelfController {

    private final AppointmentService appointmentService;

    @GetMapping
    public List<AppointmentResponse> getMyAppointments(@AuthenticationPrincipal AuthPrincipal principal) {
        return appointmentService.getAppointmentByUser(principal.id());
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> createMyAppointment(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody CreateAppointmentRequest request) {

        AppointmentResponse response = appointmentService.createAppointment(principal.id(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}