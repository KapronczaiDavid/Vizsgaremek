package com.cleanride.cleanride.controller;

import com.cleanride.cleanride.dto.request.CreateTimeOffRequest;
import com.cleanride.cleanride.dto.response.TimeOffResponse;
import com.cleanride.cleanride.service.WorkerTimeOffService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// csak admin
@RestController
@RequestMapping("/api/workers/{workerId}/time-off")
@RequiredArgsConstructor
public class WorkerTimeOffController {

    private final WorkerTimeOffService timeOffService;

    @PostMapping
    public ResponseEntity<TimeOffResponse> createTimeOff(@PathVariable Integer workerId,
                                                  @Valid @RequestBody CreateTimeOffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(timeOffService.createTimeOff(workerId, request));
    }

    @GetMapping
    public List<TimeOffResponse> getByWorker(@PathVariable Integer workerId) {
        return timeOffService.getByWorker(workerId);
    }

    /** "a munkatárs visszajött": lezáródik a nyitott szabadság */
    @PutMapping("/{timeOffId}/end")
    public TimeOffResponse endTimeOff(@PathVariable Integer workerId,
                               @PathVariable Integer timeOffId) {
        return timeOffService.endTimeOff(workerId, timeOffId);
    }
}