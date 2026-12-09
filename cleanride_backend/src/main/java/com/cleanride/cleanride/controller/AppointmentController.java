package com.cleanride.cleanride.controller;

import com.cleanride.cleanride.dto.response.WorkerOptionResponse;
import com.cleanride.cleanride.service.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    @GetMapping("/free-slots")
    public List<String> getFreeSlots(
            @RequestParam(required = false) Integer workerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam List<Integer> serviceIds) {

        return appointmentService.getFreeSlots(workerId, date, serviceIds);
    }
    @GetMapping("/workers")
    public List<WorkerOptionResponse> getWorkerOptions() {
        return appointmentService.getWorkerOptions();
    }
}