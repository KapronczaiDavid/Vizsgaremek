package com.cleanride.cleanride.controller;

import com.cleanride.cleanride.dto.request.CreateWorkerRequest;
import com.cleanride.cleanride.dto.request.ResetWorkerPasswordRequest;
import com.cleanride.cleanride.dto.request.UpdateWorkerRequest;
import com.cleanride.cleanride.dto.response.WorkerResponse;
import com.cleanride.cleanride.service.WorkerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workers")
@RequiredArgsConstructor
public class WorkerController {

    private final WorkerService workerService;

    @PostMapping
    public ResponseEntity<WorkerResponse> create(@Valid @RequestBody CreateWorkerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workerService.createWorker(request));
    }

    @GetMapping
    public List<WorkerResponse> getAll() {
        return workerService.getAll();
    }

    @GetMapping("/{id}")
    public WorkerResponse getById(@PathVariable Integer id) {
        return workerService.getById(id);
    }

    @PutMapping("/{id}")
    public WorkerResponse update(@PathVariable Integer id,
                                 @Valid @RequestBody UpdateWorkerRequest request) {
        return workerService.updateWorker(id, request);
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> resetPassword(@PathVariable Integer id,
                                              @Valid @RequestBody ResetWorkerPasswordRequest request) {
        workerService.resetPassword(id, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        workerService.deleteWorker(id);
        return ResponseEntity.noContent().build();
    }
}
