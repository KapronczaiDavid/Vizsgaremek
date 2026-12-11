package com.cleanride.cleanride.service;

import com.cleanride.cleanride.dto.request.CreateAppointmentRequest;
import com.cleanride.cleanride.dto.response.*;
import com.cleanride.cleanride.entity.Appointments;
import com.cleanride.cleanride.entity.Services;
import com.cleanride.cleanride.entity.Vehicle;
import com.cleanride.cleanride.entity.Worker;
import com.cleanride.cleanride.repository.AppointmentRepository;
import com.cleanride.cleanride.repository.ServiceRepository;
import com.cleanride.cleanride.repository.VehicleRepository;
import com.cleanride.cleanride.repository.WorkerRepository;
import com.cleanride.cleanride.repository.WorkerTimeOffRepository;
import com.cleanride.cleanride.security.AuthPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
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
    private final VehicleRepository vehicleRepository;
    private final WorkerRepository workerRepository;
    private final WorkerTimeOffRepository workerTimeOffRepository;
    private final ServiceService serviceService;
    private final ServiceRepository serviceRepository;
    private final ShopHoursService shopHoursService;
    private final UserService userService;

    @Transactional
    public AppointmentResponse createAppointment(Integer userId, CreateAppointmentRequest request) {

        // 1. lépés: olcsó ellenőrzések, még mielőtt az adatbázishoz nyúlunk
        LocalDateTime wantedTime = request.getAppointmentDateTime();
        LocalDateTime now = LocalDateTime.now(SHOP_ZONE);

        if (wantedTime == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kell időpontot megadni");
        }
        if (!wantedTime.isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Az időpontnak a jövőben kell lennie");
        }
        if (!(wantedTime.getSecond() == 0 && wantedTime.getNano() == 0
                && wantedTime.getMinute() % SLOT_MINUTES == 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Az időpont csak egész vagy fél órára eshet");
        }
        if (appointmentRepository.isClosedDay(wantedTime.toLocalDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ezen a napon zárva vagyunk, válassz légyszíves egy másik napot");
        }
        if (request.getServiceIds() == null || request.getServiceIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nincs szolgáltatás megadva");
        }

        // 2. lépés: a jármű és a szolgáltatások
        Vehicle vehicle = findOwnedVehicle(userId, request.getVehicleId());

        // a LinkedHashSet kiszűri a duplikált azonosítókat, de megtartja a sorrendet
        Set<Integer> uniqueServiceIds = new LinkedHashSet<>();
        for (Integer serviceId : request.getServiceIds()) {
            if (serviceId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Érvénytelen szolgáltatás");
            }
            uniqueServiceIds.add(serviceId);
        }

        List<ServiceResponse> services = new ArrayList<>();
        int totalPrice = 0;
        int totalMinutes = 0;
        for (Integer serviceId : uniqueServiceIds) {
            ServiceResponse service = serviceService.getServiceById(serviceId);
            services.add(service);
            totalPrice = totalPrice + service.getPrice();
            totalMinutes = totalMinutes + service.getDurationMinutes();
        }

        int slotCount = calculateSlotCount(totalMinutes);
        LocalDateTime end = wantedTime.plusMinutes((long) slotCount * SLOT_MINUTES);

        // 3. lépés: kiválasztjuk az első szabad munkatársat
        LocalDate date = wantedTime.toLocalDate();
        LocalTime startTime = wantedTime.toLocalTime();
        LocalTime opening = shopHoursService.getOpening();
        LocalTime closing = shopHoursService.getClosing();
        Map<Integer, Set<LocalTime>> takenSlots = appointmentRepository.getTakenSlots(date);

        Worker chosenWorker = null;
        for (Worker worker : findWorkers(request.getWorkerId())) {
            if (isWorkerOnTimeOff(worker, date)) {
                continue;
            }
            Set<LocalTime> taken = takenSlots.getOrDefault(worker.getId(), Set.of());
            if (isWorkerFreeAt(worker, startTime, slotCount, opening, closing, taken)) {
                chosenWorker = worker;
                break;
            }
        }

        if (chosenWorker == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Erre az időpontra nincs szabad munkatárs");
        }

        // 4. lépés: mentés
        Appointments saved = appointmentRepository.createAppointment(
                userId, vehicle.getId(), chosenWorker.getId(),
                wantedTime, end, request.getNotes(), totalPrice);

        for (ServiceResponse service : services) {
            appointmentRepository.addAppointmentService(saved.getId(), service.getId(), service.getPrice());
        }

        try {
            for (int i = 0; i < slotCount; i++) {
                LocalTime slotStart = startTime.plusMinutes((long) i * SLOT_MINUTES);
                appointmentRepository.addAppointmentSlot(saved.getId(), chosenWorker.getId(), vehicle.getId(), date, slotStart);
            }
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ezt az időpontot közben lefoglalták");
        }
        List<AppointmentServiceItemResponse> serviceItems = new ArrayList<>();
        for (ServiceResponse service : services) {
            AppointmentServiceItemResponse item = AppointmentServiceItemResponse.builder()
                    .name(service.getName())
                    .price(service.getPrice())
                    .build();
            serviceItems.add(item);
        }

        return toResponseDto(saved, chosenWorker.getFirstName(), vehicle.getLicensePlate(), serviceItems);
    }
    public List<AppointmentResponse> getAppointmentByUser(Integer userId) {
        userService.getById(userId);

        return appointmentRepository.getAppointmentByUser(userId).stream()
                .map(this::toResponseDto)
                .toList();
    }
    public List<AppointmentResponse> getAppointmentByWorker(Integer workerId) {
        return appointmentRepository.getAppointmentByWorker(workerId).stream()
                .map(this::toResponseDto)
                .toList();
    }

    public AppointmentResponse getAppointmentForCaller(Integer id, AuthPrincipal caller) {
        Appointments appointments = findAppointment(id);


        boolean isAdmin = caller.isAdmin();
        boolean isOwner = caller.isCustomer() && appointments.getUserId().equals(caller.id());
        boolean isAssignedWorker = caller.isWorker() && appointments.getWorkerId().equals(caller.id());

        if (!isAdmin && !isOwner && !isAssignedWorker) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment nem található");
        }
    }

    private AppointmentResponse getAppointmentById(Integer id) {
        return toResponseDto(findAppointment(id));
    }

    private Appointments findOwnedAppointment(Integer id, AuthPrincipal caller) {
        Appointments appointments = findAppointment(id);
        if (!caller.isCustomer() || !appointments.getUserId().equals(caller.id())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment nem található");
        }
        return appointments;
    }

    private Appointments findAppointment(Integer id) {
        return appointmentRepository.getAppointmentById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Nincs appointment ezzel az idval: " + id));
    }

    @Transactional(readOnly = true)
    public List<String> getFreeSlots(Integer workerId, LocalDate date, List<Integer> serviceIds) {

        if (date == null || serviceIds == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Hiányzó dátum vagy szolgáltatás");
        }


        // 1. lépés: összeadjuk a kiválasztott szolgáltatások perceit.
        // A getServiceById 404-es hibát ad, ha a szolgáltatás nem létezik.
        Set<Integer> uniqueServiceIds = new LinkedHashSet<>();
        for (Integer serviceId : serviceIds) {
            if (serviceId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Érvénytelen szolgáltatás");
            }
            uniqueServiceIds.add(serviceId);
        }

        int totalMinutes = 0;
        for (Integer serviceId : uniqueServiceIds) {
            totalMinutes = totalMinutes + serviceService.getServiceById(serviceId).getDurationMinutes();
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
            if (isWorkerOnTimeOff(worker, date)) {
                continue;
            }

            // a munkatárs már foglalt időpontjai (üres, ha nincs)
            Set<LocalTime> taken = takenByWorker.getOrDefault(worker.getId(), Set.of());

            // a műszakot és a nyitvatartást a findFreeStartTimes kezeli
            List<LocalTime> workerTimes = findFreeStartTimes(worker, opening, closing, taken, totalMinutes);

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

    // ---------------------------------------------------------------
    // Segédmetódusok
    // ---------------------------------------------------------------

    private List<Worker> findWorkers(Integer workerId) {

        if (workerId == null) {
            return workerRepository.getAllWorkers();
        }
        Optional<Worker> found = workerRepository.getWorkerById(workerId);
        if (found.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Munkatárs nem található");
        }
        List<Worker> workers = new ArrayList<>();
        workers.add(found.get());
        return workers;
    }

    /**
     * Megkeresi a vendég autóját. Ha nem létezik vagy nem az övé, 404-et ad.
     */
    private Vehicle findOwnedVehicle(Integer userId, Integer vehicleId) {
        Optional<Vehicle> found = vehicleRepository.getVehicleById(vehicleId);

        if (found.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Jármű nem található");
        }

        Vehicle vehicle = found.get();

        // nem mondjuk meg, hogy másé az autó, mert az elárulná, hogy létezik
        if (!vehicle.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Jármű nem található");
        }
        return vehicle;
    }

    private boolean isWorkerOnTimeOff(Worker worker, LocalDate date) {
        return workerTimeOffRepository.existsOverlap(worker.getId(), date, date);
    }

    private boolean isWorkerFreeAt(Worker worker, LocalTime start, int slotCount,
                                   LocalTime opening, LocalTime closing, Set<LocalTime> taken) {

        LocalTime shiftStart = getLaterTime(worker.getWorkStart(), opening);
        LocalTime shiftEnd = getEarlierTime(worker.getWorkEnd(), closing);
        return fitsInShift(shiftStart, shiftEnd, start, slotCount)
                && !hasTakenSlot(start, slotCount, taken);
    }

    /**
     * Végigmegy a műszakon 30 perces lépésekben (09:00, 09:30, 10:00 ...)
     * és megtartja azokat a kezdési időpontokat, ahol a foglalás belefér.
     */
    private List<LocalTime> findFreeStartTimes(Worker worker, LocalTime opening, LocalTime closing,
                                               Set<LocalTime> taken, int totalMinutes) {
        LocalTime shiftStart = getLaterTime(worker.getWorkStart(), opening);
        LocalTime shiftEnd = getEarlierTime(worker.getWorkEnd(), closing);
        List<LocalTime> freeStartTimes = new ArrayList<>();
        int slotCount = calculateSlotCount(totalMinutes);

        // a műszak végén kezdődő foglalás úgysem férne bele, ezért isBefore
        LocalTime start = shiftStart;
        while (start.isBefore(shiftEnd)) {

            if (isWorkerFreeAt(worker, start, slotCount, opening, closing, taken)) {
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
        return bookingMinutes <= minutesLeft;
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

    /**
     * Hány 30 perces darab kell, felfelé kerekítve (45 perc = 2 darab)
     */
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
    private AppointmentResponse toResponseDto(Appointments appointment) {

        //FONTOS!!!! A régi foglalásoknak meg kell maradniuk akkor is, ha a munkatársat,
        // az autót vagy a szolgáltatást azóta törölték. Ilyenkor tartalék szöveg kerül a helyükre.

        // munkatárs betöltése
        String workerFirstName = "Törölt munkatárs";
        Optional<Worker> foundWorker = workerRepository.getWorkerById(appointment.getWorkerId());
        if (foundWorker.isPresent()) {
            workerFirstName = foundWorker.get().getFirstName();
        }

        // jármű betöltése
        String licensePlate = "Törölt jármű";
        Optional<Vehicle> foundVehicle = vehicleRepository.getVehicleById(appointment.getVehicleId());
        if (foundVehicle.isPresent()) {
            licensePlate = foundVehicle.get().getLicensePlate();
        }

        // szolgáltatások: az id-ből és a foglaláskor mentett árból
        List<Object[]> rows = appointmentRepository.getServiceRowsByAppointmentId(appointment.getId());
        List<AppointmentServiceItemResponse> serviceItems = new ArrayList<>();

        for (Object[] row : rows) {
            Integer serviceId = ((Number) row[0]).intValue();
            Integer price = ((Number) row[1]).intValue();

            // getServiceByIdAll az inaktív szolgáltatást is megtalálja
            String serviceName = "Törölt szolgáltatás";
            Optional<Services> foundService = serviceRepository.getServiceByIdAll(serviceId);
            if (foundService.isPresent()) {
                serviceName = foundService.get().getName();
            }

            AppointmentServiceItemResponse item = AppointmentServiceItemResponse.builder()
                    .name(serviceName)
                    .price(price)
                    .build();
            serviceItems.add(item);
        }

        return toResponseDto(appointment, workerFirstName, licensePlate, serviceItems);
    }

    private AppointmentResponse toResponseDto(Appointments saved, String workerFirstName,
                                              String vehicleLicensePlate,
                                              List<AppointmentServiceItemResponse> serviceItems) {

        return AppointmentResponse.builder()
                .id(saved.getId())
                .appointmentDateTime(saved.getAppointmentDateTime())
                .endDateTime(saved.getEndDateTime())
                .status(saved.getStatus())
                .totalPrice(saved.getTotalPrice())
                .notes(saved.getNotes())
                .workerFirstName(workerFirstName)
                .vehicleLicensePlate(vehicleLicensePlate)
                .services(serviceItems)
                .build();
    }
}