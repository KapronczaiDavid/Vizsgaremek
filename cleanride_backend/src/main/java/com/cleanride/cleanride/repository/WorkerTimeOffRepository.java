package com.cleanride.cleanride.repository;

import com.cleanride.cleanride.entity.WorkerTimeOff;
import jakarta.persistence.EntityManager;
import jakarta.persistence.ParameterMode;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.StoredProcedureQuery;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
@SuppressWarnings("unchecked")
public class WorkerTimeOffRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public WorkerTimeOff createTimeOff(Integer workerId, LocalDate startDate,
                                       LocalDate endDate, String reason) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("create_worker_time_off", WorkerTimeOff.class);
        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(2, LocalDate.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(3, LocalDate.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(4, String.class, ParameterMode.IN);

        query.setParameter(1, workerId);
        query.setParameter(2, startDate);
        query.setParameter(3, endDate);
        query.setParameter(4, reason);

        List<WorkerTimeOff> result = query.getResultList();
        return result.getFirst();
    }

    public boolean existsOverlap(Integer workerId, LocalDate startDate, LocalDate endDate) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("exists_time_off_overlap");
        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(2, LocalDate.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(3, LocalDate.class, ParameterMode.IN);

        query.setParameter(1, workerId);
        query.setParameter(2, startDate);
        query.setParameter(3, endDate);

        List<?> result = query.getResultList();
        return !result.isEmpty();
    }

    /** @return true, ha lezártunk egy nyitott szabadságot, false, ha nem volt egyező sor */
    public boolean endTimeOff(Integer id, LocalDate endDate) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("end_worker_time_off");
        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(2, LocalDate.class, ParameterMode.IN);

        query.setParameter(1, id);
        query.setParameter(2, endDate);

        boolean changed = firstScalarAsLong(query.getResultList()) > 0;
        entityManager.clear();
        return changed;
    }

    public Optional<WorkerTimeOff> getTimeOffById(Integer id) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_time_off_by_id", WorkerTimeOff.class);
        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.setParameter(1, id);

        List<WorkerTimeOff> result = query.getResultList();
        return result.stream().findFirst();
    }

    public List<WorkerTimeOff> getTimeOffByWorker(Integer workerId) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_time_off_by_worker", WorkerTimeOff.class);
        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.setParameter(1, workerId);
        return query.getResultList();
    }

    private long firstScalarAsLong(List<?> rows) {
        if (rows.isEmpty()) {
            return 0;
        }
        Object first = rows.getFirst();
        if (first instanceof Object[] arr) {
            first = arr[0];
        }
        return ((Number) first).longValue();
    }
}