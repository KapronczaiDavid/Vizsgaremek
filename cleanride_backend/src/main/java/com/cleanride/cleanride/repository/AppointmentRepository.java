package com.cleanride.cleanride.repository;

import com.cleanride.cleanride.entity.Appointments;
import com.cleanride.cleanride.entity.Vehicle;
import com.cleanride.cleanride.entity.enums.VehicleBrand;
import com.cleanride.cleanride.entity.enums.VehicleType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.ParameterMode;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.StoredProcedureQuery;
import org.springframework.stereotype.Repository;

import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Repository
@SuppressWarnings("unchecked")
public class AppointmentRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public boolean isClosedDay(LocalDate date) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("is_closed_days");
        query.registerStoredProcedureParameter(1, LocalDate.class, ParameterMode.IN);
        query.setParameter(1, date);

        List<?> result = query.getResultList();
        return !result.isEmpty();
    }
    public Appointments createAppointment(Integer userId, Integer vehicleId,
                                          Integer workerId, LocalDateTime start, LocalDateTime end,
    String notes, Integer totalPrice) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("create_appointment", Appointments.class);

        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(2, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(3, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(4, LocalDateTime.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(5, LocalDateTime.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(6, String.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(7, Integer.class, ParameterMode.IN);

        query.setParameter(1, userId);
        query.setParameter(2, vehicleId);
        query.setParameter(3, workerId);
        query.setParameter(4, start);
        query.setParameter(5, end);
        query.setParameter(6, notes);
        query.setParameter(7, totalPrice);

        List<Appointments> result = query.getResultList();
        return result.getFirst();
    }
    public List<Appointments> getAppointmentByWorker(Integer workerId) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_appointment_by_worker", Appointments.class);

        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.setParameter(1, workerId);

        return query.getResultList();
    }
    public void addAppointmentSlot(Integer appointmentId, Integer workerId,
                                      Integer vehicleId, LocalDate date, LocalTime slotStart
                                      ) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("add_appointment_slot");

        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(2, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(3, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(4, LocalDate.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(5, LocalTime.class, ParameterMode.IN);

        query.setParameter(1, appointmentId);
        query.setParameter(2, workerId);
        query.setParameter(3, vehicleId);
        query.setParameter(4, date);
        query.setParameter(5, slotStart);

        query.execute();
    }
    public List<Object[]> getServiceRowsByAppointmentId(Integer appointmentId) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_services_by_appointment");
        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.setParameter(1, appointmentId);

        List<Object[]> rows = query.getResultList();
        return rows;
    }

    public void addAppointmentService(Integer appointmentId, Integer serviceId,
                                      Integer price) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("add_appointment_service");

        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(2, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(3, Integer.class, ParameterMode.IN);

        query.setParameter(1, appointmentId);
        query.setParameter(2, serviceId);
        query.setParameter(3, price);

        query.execute();
    }
    public List<Appointments> getAppointmentByUser(Integer userId) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_appointment_by_user", Appointments.class);

        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.setParameter(1, userId);

        return query.getResultList();
    }
    public Optional<Appointments> getAppointmentById(Integer id) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_appointment_by_id", Appointments.class);

        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.setParameter(1, id);

        List<Appointments> result = query.getResultList();
        return result.stream().findFirst();
    }

    /** Munkatárs id -> a foglalt időpontjai az adott napon */
    public Map<Integer, Set<LocalTime>> getTakenSlots(LocalDate date) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_taken_slots");
        query.registerStoredProcedureParameter(1, LocalDate.class, ParameterMode.IN);
        query.setParameter(1, date);

        List<Object[]> rows = query.getResultList();
        Map<Integer, Set<LocalTime>> takenSlots = new HashMap<>();

        for (Object[] row : rows) {
            Integer workerId = ((Number) row[0]).intValue();
            LocalTime slotStart = toLocalTime(row[1]);

            takenSlots.putIfAbsent(workerId, new HashSet<>());
            takenSlots.get(workerId).add(slotStart);
        }
        return takenSlots;
    }


    private LocalTime toLocalTime(Object value) {
        if (value instanceof Time time) {
            return time.toLocalTime();
        }
        return (LocalTime) value;
    }
}