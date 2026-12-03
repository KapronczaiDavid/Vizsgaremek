package com.cleanride.cleanride.service;

import com.cleanride.cleanride.dto.request.CreateWorkerRequest;
import com.cleanride.cleanride.dto.request.UpdateWorkerRequest;
import com.cleanride.cleanride.dto.response.WorkerResponse;
import com.cleanride.cleanride.entity.Worker;
import com.cleanride.cleanride.repository.AdminRepository;
import com.cleanride.cleanride.repository.WorkerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkerService {

    // Opening hours and slot size. Move these into the booking settings (app.booking.*) when those exist.
    private static final LocalTime OPENING = LocalTime.of(9, 0);
    private static final LocalTime CLOSING = LocalTime.of(20, 0);
    private static final int SLOT_MINUTES = 30;
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final WorkerRepository workerRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthTokenService authTokenService;

    @Transactional
    public WorkerResponse createWorker(CreateWorkerRequest request) {
        validateWorkWindow(request.getWorkStart(), request.getWorkEnd());

        String email = request.getEmail().trim();
        String phone = request.getPhone().trim();
        assertEmailFree(email);
        assertPhoneFree(phone);

        Worker saved = workerRepository.createWorker(
                request.getFirstName().trim(),
                request.getLastName().trim(),
                phone,
                email,
                passwordEncoder.encode(request.getPassword()),
                request.getWorkStart(),
                request.getWorkEnd());

        return toResponse(saved);
    }

    public List<WorkerResponse> getAll() {
        return workerRepository.getAllWorkers().stream()
                .map(this::toResponse)
                .toList();
    }

    public WorkerResponse getById(Integer id) {
        return toResponse(findActiveWorker(id));
    }

    @Transactional
    public WorkerResponse updateWorker(Integer id, UpdateWorkerRequest request) {
        Worker worker = findActiveWorker(id);
        validateWorkWindow(request.getWorkStart(), request.getWorkEnd());

        String email = request.getEmail().trim();
        String phone = request.getPhone().trim();
        if (!worker.getEmail().equalsIgnoreCase(email)) {
            assertEmailFree(email);
        }
        if (!worker.getPhone().equals(phone)) {
            assertPhoneFree(phone);
        }

        workerRepository.updateWorker(id,
                request.getFirstName().trim(),
                request.getLastName().trim(),
                phone,
                email,
                request.getWorkStart(),
                request.getWorkEnd());

        // TODO (appointments): if the work window changed, future appointments of this worker that no longer
        // fit must be moved to other workers or cancelled by the admin (rules W4 and W5).

        if (request.getPassword() != null) {
            workerRepository.updatePassword(id, passwordEncoder.encode(request.getPassword()));
            // a new password logs the worker out everywhere
            authTokenService.revokeWorkerSessions(id);
        }

        return toResponse(findActiveWorker(id));
    }

    @Transactional
    public void deleteWorker(Integer id) {
        findActiveWorker(id);

        // TODO (appointments): refuse while one of this worker's appointments is in progress (rule W6),
        // then move the future ones to other workers or let the admin cancel them (rules W4 and W5).

        // no session revoke needed: the session check rejects deleted workers immediately
        workerRepository.deleteWorker(id);
    }

    private Worker findActiveWorker(Integer id) {
        return workerRepository.getWorkerById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Munkatárs nem található"));
    }

    private void assertEmailFree(String email) {
        // staff log in with their e-mail, so it must be unique across workers AND admins
        if (workerRepository.existsByEmail(email) || adminRepository.getAdminByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ez az email cím már foglalt");
        }
    }

    private void assertPhoneFree(String phone) {
        if (workerRepository.existsByPhone(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ez a telefonszám már foglalt");
        }
    }

    private void validateWorkWindow(LocalTime start, LocalTime end) {
        if (!start.isBefore(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A műszak kezdete a végénél korábbi legyen");
        }
        if (start.isBefore(OPENING) || end.isAfter(CLOSING)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A műszaknak a nyitvatartáson belül kell lennie (09:00-20:00)");
        }
        if (!onSlotGrid(start) || !onSlotGrid(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A műszak kezdete és vége 30 perces egységre essen");
        }
    }

    private boolean onSlotGrid(LocalTime time) {
        return time.getSecond() == 0 && time.getNano() == 0 && time.getMinute() % SLOT_MINUTES == 0;
    }

    private WorkerResponse toResponse(Worker worker) {
        return WorkerResponse.builder()
                .id(worker.getId())
                .firstName(worker.getFirstName())
                .lastName(worker.getLastName())
                .phone(worker.getPhone())
                .email(worker.getEmail())
                .workStart(worker.getWorkStart().format(HH_MM))
                .workEnd(worker.getWorkEnd().format(HH_MM))
                .build();
    }
}
