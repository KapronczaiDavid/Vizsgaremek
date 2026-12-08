package com.cleanride.cleanride.service;

import com.cleanride.cleanride.entity.Worker;
import com.cleanride.cleanride.repository.AppointmentRepository;
import com.cleanride.cleanride.repository.WorkerRepository;
import com.cleanride.cleanride.repository.WorkerTimeOffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final ZoneId SHOP_ZONE = ZoneId.of("Europe/Budapest");
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");
    private static final int SLOT_MINUTES = 30;

    private final AppointmentRepository appointmentRepository;
    private final WorkerRepository workerRepository;
    private final WorkerTimeOffRepository workerTimeOffRepository;
    private final ServiceService serviceService;

    @Transactional(readOnly = true)
    public List<String> getFreeSlots(LocalDate date, List<Integer> serviceIds) {
        //  404 add vissza az unknown és az inactive serviceknek
        int duration = serviceIds.stream()
                .distinct()
                .mapToInt(id -> serviceService.getServiceById(id).getDurationMinutes())
                .sum();

        LocalDateTime now = LocalDateTime.now(SHOP_ZONE);
        if (duration == 0 || date.isBefore(now.toLocalDate())
                || appointmentRepository.isClosedDay(date)) {
            return List.of();
        }

        Map<Integer, Set<LocalTime>> taken = appointmentRepository.getTakenSlots(date);
        Set<LocalTime> freeTimes = new TreeSet<>();

        for (Worker worker : workerRepository.getAllWorkers()) {
            if (workerTimeOffRepository.existsOverlap(worker.getId(), date, date)) {
                continue;
            }
            Set<LocalTime> workerTaken = taken.getOrDefault(worker.getId(), Set.of());
            freeTimes.addAll(freeStarts(worker, workerTaken, duration));
        }

        return freeTimes.stream()
                .filter(time -> date.atTime(time).isAfter(now))
                .map(time -> time.format(HH_MM))
                .toList();
    }

    private List<LocalTime> freeStarts(Worker worker, Set<LocalTime> taken, int duration) {
        List<LocalTime> result = new ArrayList<>();
        int needed = (duration + SLOT_MINUTES - 1) / SLOT_MINUTES;

        for (LocalTime start = worker.getWorkStart();
             Duration.between(start, worker.getWorkEnd()).toMinutes() >= needed * SLOT_MINUTES;
             start = start.plusMinutes(SLOT_MINUTES)) {

            boolean free = true;
            for (int i = 0; i < needed; i++) {
                if (taken.contains(start.plusMinutes(i * SLOT_MINUTES))) {
                    free = false;
                }
            }
            if (free) {
                result.add(start);
            }
        }
        return result;
    }
}