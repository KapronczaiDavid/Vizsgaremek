package com.cleanride.cleanride.service;

import com.cleanride.cleanride.dto.request.CreateWorkerRequest;
import com.cleanride.cleanride.dto.request.LoginRequest;
import com.cleanride.cleanride.dto.request.ResetWorkerPasswordRequest;
import com.cleanride.cleanride.dto.request.UpdateWorkerRequest;
import com.cleanride.cleanride.dto.response.WorkerResponse;
import com.cleanride.cleanride.entity.Users;
import com.cleanride.cleanride.entity.Worker;
import com.cleanride.cleanride.repository.AdminRepository;
import com.cleanride.cleanride.repository.WorkerRepository;
import com.cleanride.cleanride.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;


import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class WorkerService {

    private final LoginAttemptService loginAttemptService;
    private static final LocalTime OPENING = LocalTime.of(9, 0);
    private static final LocalTime CLOSING = LocalTime.of(20, 0);
    private static final int SLOT_MINUTES = 30;
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final WorkerRepository workerRepository;
    private final AdminRepository adminRepository;
    private final JwtService jwtService;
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

        return toResponseDto(saved);
    }

    public List<WorkerResponse> getAll() {
        return workerRepository.getAllWorkers().stream()
                .map(this::toResponseDto)
                .toList();
    }

    public WorkerResponse getById(Integer id) {
        return toResponseDto(findActiveWorker(id));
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

        return toResponseDto(findActiveWorker(id));
    }

    /**Minden admin only nagyrészt*/
    @Transactional
    public void resetPassword(Integer id, ResetWorkerPasswordRequest request) {
        findActiveWorker(id);
        workerRepository.updatePassword(id, passwordEncoder.encode(request.getPassword()));
        // the old password's logins end now
        authTokenService.revokeWorkerSessions(id);
    }

    @Transactional
    public void deleteWorker(Integer id) {
        findActiveWorker(id);
        workerRepository.deleteWorker(id);
        authTokenService.revokeWorkerSessions(id);
    }

    private Worker findActiveWorker(Integer id) {
        return workerRepository.getWorkerById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Munkatárs nem található"));
    }

    private void assertEmailFree(String email) {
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

    public WorkerResponse login(LoginRequest request, String clientIp) {
        String attemptKey = "worker|" + clientIp + "|" + request.getEmail().toLowerCase(Locale.ROOT);
        loginAttemptService.checkAllowed(attemptKey);

        Worker worker = workerRepository.getWorkerByEmail(request.getEmail()).orElse(null);
        if (worker == null || !passwordEncoder.matches(request.getPassword(), worker.getPasswordHash())) {
            loginAttemptService.recordFailure(attemptKey);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Hibás email vagy jelszó");
        }
        loginAttemptService.reset(attemptKey);
        String token = jwtService.generateToken(worker.getId(), "WORKER");
        authTokenService.saveWorkerSession(token, worker.getId());
        return toResponseDto(worker, token);
    }

    private boolean onSlotGrid(LocalTime time) {
        return time.getSecond() == 0 && time.getNano() == 0 && time.getMinute() % SLOT_MINUTES == 0;
    }

    private WorkerResponse toResponseDto(Worker worker) {
        return toResponseDto(worker, null);
    }

    private WorkerResponse toResponseDto(Worker worker, String token) {
        return WorkerResponse.builder()
                .id(worker.getId())
                .firstName(worker.getFirstName())
                .lastName(worker.getLastName())
                .phone(worker.getPhone())
                .email(worker.getEmail())
                .workStart(worker.getWorkStart().format(HH_MM))
                .workEnd(worker.getWorkEnd().format(HH_MM))
                .token(token)
                .build();
    }
}
