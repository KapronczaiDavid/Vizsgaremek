package com.cleanride.cleanride.service;

import com.cleanride.cleanride.dto.response.WorkerOptionResponse;
import com.cleanride.cleanride.entity.Worker;
import com.cleanride.cleanride.repository.AppointmentRepository;
import com.cleanride.cleanride.repository.WorkerRepository;
import com.cleanride.cleanride.repository.WorkerTimeOffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final ZoneId SHOP_ZONE = ZoneId.of("Europe/Budapest");
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    // minden foglalás 30 perces darabokból áll
    private static final int SLOT_MINUTES = 30;

    private final AppointmentRepository appointmentRepository;
    private final WorkerRepository workerRepository;
    private final WorkerTimeOffRepository workerTimeOffRepository;
    private final ServiceService serviceService;
    private final ShopHoursService shopHoursService;

    /**
     * Visszaadja azokat a kezdési időpontokat (pl. "10:30"), amelyekre a vendég
     * az adott napon, a kiválasztott szolgáltatásokkal foglalhat.
     */

    @Transactional(readOnly = true)
    public List<String> getFreeSlots(Integer workerId, LocalDate date, List<Integer> serviceIds) {

        // 1. lépés: összeadjuk a kiválasztott szolgáltatások perceit.
        // A getServiceById 404-es hibát ad, ha a szolgáltatás nem létezik.
        int totalMinutes = 0;
        List<Integer> alreadyCounted = new ArrayList<>();
        for (Integer serviceId : serviceIds) {
            if (!alreadyCounted.contains(serviceId)) {
                alreadyCounted.add(serviceId);
                totalMinutes = totalMinutes + serviceService.getServiceById(serviceId).getDurationMinutes();
            }
        }

        // 2. lépés: korán leállunk, ha a kérésnek nincs értelme
        LocalDateTime now = LocalDateTime.now(SHOP_ZONE);
        LocalDate today = now.toLocalDate();

        if (totalMinutes == 0) {
            return new ArrayList<>();
        }
        if (date.isBefore(today)) {
            return new ArrayList<>();
        }
        if (appointmentRepository.isClosedDay(date)) {
            return new ArrayList<>();
        }

        // 3. lépés: beolvassuk a nyitvatartást és a már foglalt időpontokat
        LocalTime opening = shopHoursService.getOpening();
        LocalTime closing = shopHoursService.getClosing();
        Map<Integer, Set<LocalTime>> takenByWorker = appointmentRepository.getTakenSlots(date);

        // 4. lépés: összegyűjtjük minden munkatárs szabad kezdési időpontjait
        List<LocalTime> freeTimes = new ArrayList<>();

        for (Worker worker : findWorkers(workerId)) {

            // aki szabadságon van, az egyáltalán nem elérhető
            if (workerTimeOffRepository.existsOverlap(worker.getId(), date, date)) {
                continue;
            }

            // a munkatárs már foglalt időpontjai (üres, ha nincs)
            Set<LocalTime> taken = takenByWorker.get(worker.getId());
            if (taken == null) {
                taken = Set.of();
            }

            // a munkatárs műszakja, de soha nem a nyitvatartáson kívül
            LocalTime shiftStart = getLaterTime(worker.getWorkStart(), opening);
            LocalTime shiftEnd = getEarlierTime(worker.getWorkEnd(), closing);

            List<LocalTime> workerTimes = findFreeStartTimes(shiftStart, shiftEnd, taken, totalMinutes);

            // minden időpontot csak egyszer adunk hozzá, akkor is, ha több munkatársnak szabad
            for (LocalTime time : workerTimes) {
                if (!freeTimes.contains(time)) {
                    freeTimes.add(time);
                }
            }
        }

        // 5. lépés: sorba rendezzük, kivesszük a már elmúlt időpontokat, szöveggé alakítjuk
        Collections.sort(freeTimes);

        List<String> result = new ArrayList<>();
        for (LocalTime time : freeTimes) {
            LocalDateTime startMoment = date.atTime(time);
            if (startMoment.isAfter(now)) {
                result.add(time.format(HH_MM));
            }
        }
        return result;
    }
    private List<Worker> findWorkers(Integer workerId) {

            if (workerId == null) {
                return workerRepository.getAllWorkers();
            }
        Optional<Worker> found = workerRepository.getWorkerById(workerId);
        if (found.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Munkatárs nem található");
        }
        Worker worker = found.get();
        List<Worker> workers = new ArrayList<>();
        workers.add(worker);
        return workers;
        }
        public List<WorkerOptionResponse> getWorkerOptions() {
            List<WorkerOptionResponse> options = new ArrayList<>();
            for (Worker worker : workerRepository.getAllWorkers()) {
                WorkerOptionResponse option = WorkerOptionResponse.builder()
                        .id(worker.getId())
                        .firstName(worker.getFirstName())
                        .build();
                options.add(option);
            }
            return options;
        }


/**
     * Végigmegy a műszakon 30 perces lépésekben (09:00, 09:30, 10:00 ...)
     * és megtartja azokat a kezdési időpontokat, ahol a foglalás belefér.
     */
    private List<LocalTime> findFreeStartTimes(LocalTime shiftStart, LocalTime shiftEnd,
                                               Set<LocalTime> taken, int totalMinutes) {
        List<LocalTime> freeStartTimes = new ArrayList<>();
        int slotCount = calculateSlotCount(totalMinutes);

        LocalTime start = shiftStart;
        while (!start.isAfter(shiftEnd)) {

            boolean fits = fitsInShift(shiftStart, shiftEnd, start, slotCount);
            boolean free = !hasTakenSlot(start, slotCount, taken);

            if (fits && free) {
                freeStartTimes.add(start);
            }

            // továbblépünk a következő 30 perces lépésre
            start = start.plusMinutes(SLOT_MINUTES);
        }
        return freeStartTimes;
    }

    /**
     * Igaz, ha a foglalás a műszakon belül kezdődik,
     * és a műszak vége előtt befejeződik.
     */
    private boolean fitsInShift(LocalTime shiftStart, LocalTime shiftEnd,
                                LocalTime start, int slotCount) {
        // ennyi ideig tart a foglalás
        long bookingMinutes = (long) slotCount * SLOT_MINUTES;

        // ennyi perc van hátra a műszakból a kezdési időponttól
        long minutesLeft = Duration.between(start, shiftEnd).toMinutes();

        if (start.isBefore(shiftStart)) {
            return false;
        }
        if (bookingMinutes > minutesLeft) {
            return false;
        }
        return true;
    }

    /**
     * Igaz, ha a foglalás 30 perces darabjai közül legalább egy már foglalt.
     * Egy 90 perces foglalásnak 3 darabja van, ezért 3-szor ellenőrzi.
     */
    private boolean hasTakenSlot(LocalTime start, int slotCount, Set<LocalTime> taken) {
        for (int i = 0; i < slotCount; i++) {
            LocalTime piece = start.plusMinutes((long) i * SLOT_MINUTES);
            if (taken.contains(piece)) {
                return true;
            }
        }
        return false;
    }

    /** Hány 30 perces darab kell, felfelé kerekítve (45 perc = 2 darab) */
    private int calculateSlotCount(int totalMinutes) {
        int pieces = totalMinutes / SLOT_MINUTES;
        int remainder = totalMinutes % SLOT_MINUTES;

        if (remainder > 0) {
            pieces = pieces + 1;
        }
        return pieces;
    }

    // a két időpont közül a későbbit adja vissza
    private LocalTime getLaterTime(LocalTime first, LocalTime second) {
        if (first.isAfter(second)) {
            return first;
        }
        return second;
    }

    // a két időpont közül a korábbit adja vissza
    private LocalTime getEarlierTime(LocalTime first, LocalTime second) {
        if (first.isBefore(second)) {
            return first;
        }
        return second;
    }
}