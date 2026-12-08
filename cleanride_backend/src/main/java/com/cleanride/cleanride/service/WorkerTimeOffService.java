package com.cleanride.cleanride.service;

import com.cleanride.cleanride.dto.request.CreateTimeOffRequest;
import com.cleanride.cleanride.dto.response.TimeOffResponse;
import com.cleanride.cleanride.entity.WorkerTimeOff;
import com.cleanride.cleanride.repository.WorkerRepository;
import com.cleanride.cleanride.repository.WorkerTimeOffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkerTimeOffService {

    // a szabadságot a telephely naptári napjaiban számoljuk, nem UTC-napokban
    private static final ZoneId SHOP_ZONE = ZoneId.of("Europe/Budapest");

    private final WorkerTimeOffRepository timeOffRepository;
    private final WorkerRepository workerRepository;

    @Transactional
    public TimeOffResponse createTimeOff(Integer workerId, CreateTimeOffRequest request) {
        assertWorkerExists(workerId);

        LocalDate start = request.getStartDate();
        LocalDate end = request.getEndDate(); // null = open-ended

        if (end != null && end.isBefore(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A szabadság vége nem lehet a kezdete előtt");
        }
        if (timeOffRepository.existsOverlap(workerId, start, end)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A munkatársnak ebben az időszakban már van szabadsága");
        }

        String reason = request.getReason() == null ? null : request.getReason().trim();
        WorkerTimeOff saved = timeOffRepository.createTimeOff(workerId, start, end, reason);
        return toResponseDto(saved);
    }

    public List<TimeOffResponse> getByWorker(Integer workerId) {
        assertWorkerExists(workerId);
        return timeOffRepository.getTimeOffByWorker(workerId).stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Transactional
    public TimeOffResponse endTimeOff(Integer workerId, Integer timeOffId) {
        assertWorkerExists(workerId);

        WorkerTimeOff entry = timeOffRepository.getTimeOffById(timeOffId)
                .filter(t -> t.getWorkerId().equals(workerId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Szabadság nem található"));

        if (entry.getEndDate() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Csak a nyitott szabadság zárható le, ennek már van vége");
        }

        // end_date = ezen a napon még nem dolgozik csak szól hogy holnap jön
        // ha szabadságnál a jövöben kezdödik a timeoff akkoe se lehet az end date a start date elött
        LocalDate today = LocalDate.now(SHOP_ZONE);
        LocalDate endDate = today.isBefore(entry.getStartDate()) ? entry.getStartDate() : today;

        if (!timeOffRepository.endTimeOff(timeOffId, endDate)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A szabadságot nem sikerült lezárni");
        }

        return timeOffRepository.getTimeOffById(timeOffId)
                .map(this::toResponseDto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Szabadság nem található"));
    }

    private void assertWorkerExists(Integer workerId) {
        workerRepository.getWorkerById(workerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Munkatárs nem található"));
    }

    private TimeOffResponse toResponseDto(WorkerTimeOff t) {
        return TimeOffResponse.builder()
                .id(t.getId())
                .workerId(t.getWorkerId())
                .startDate(t.getStartDate())
                .endDate(t.getEndDate())
                .noEndDate(t.getEndDate() == null)
                .reason(t.getReason())
                .build();
    }
}

