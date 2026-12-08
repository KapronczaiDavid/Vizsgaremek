package com.cleanride.cleanride.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.ParameterMode;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.StoredProcedureQuery;
import org.springframework.stereotype.Repository;

import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Repository
@SuppressWarnings("unchecked")
public class AppointmentRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public boolean isClosedDay(LocalDate date) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("is_closed_day");
        query.registerStoredProcedureParameter(1, LocalDate.class, ParameterMode.IN);
        query.setParameter(1, date);

        List<?> result = query.getResultList();
        return !result.isEmpty();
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