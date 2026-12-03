package com.cleanride.cleanride.repository;

import com.cleanride.cleanride.entity.Worker;
import jakarta.persistence.EntityManager;
import jakarta.persistence.ParameterMode;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.StoredProcedureQuery;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
@SuppressWarnings("unchecked")
public class WorkerRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public boolean existsByEmail(String email) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("exists_by_worker_email");
        query.registerStoredProcedureParameter(1, String.class, ParameterMode.IN);
        query.setParameter(1, email);
        List<?> result = query.getResultList();
        return !result.isEmpty();
    }

    public boolean existsByPhone(String phone) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("exists_by_worker_phone");
        query.registerStoredProcedureParameter(1, String.class, ParameterMode.IN);
        query.setParameter(1, phone);
        List<?> result = query.getResultList();
        return !result.isEmpty();
    }

    public Worker createWorker(String firstName, String lastName, String phone, String email,
                               String passwordHash, LocalTime workStart, LocalTime workEnd) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("create_worker", Worker.class);
        query.registerStoredProcedureParameter(1, String.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(2, String.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(3, String.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(4, String.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(5, String.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(6, LocalTime.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(7, LocalTime.class, ParameterMode.IN);

        query.setParameter(1, firstName);
        query.setParameter(2, lastName);
        query.setParameter(3, phone);
        query.setParameter(4, email);
        query.setParameter(5, passwordHash);
        query.setParameter(6, workStart);
        query.setParameter(7, workEnd);

        List<Worker> result = query.getResultList();
        return result.getFirst();
    }

    public List<Worker> getAllWorkers() {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_all_workers", Worker.class);
        return query.getResultList();
    }

    public Optional<Worker> getWorkerById(Integer id) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_worker_by_id", Worker.class);
        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.setParameter(1, id);
        List<Worker> result = query.getResultList();
        return result.stream().findFirst();
    }

    public Optional<Worker> getWorkerByEmail(String email) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_worker_by_email", Worker.class);
        query.registerStoredProcedureParameter(1, String.class, ParameterMode.IN);
        query.setParameter(1, email);
        List<Worker> result = query.getResultList();
        return result.stream().findFirst();
    }

    public void updateWorker(Integer id, String firstName, String lastName, String phone,
                             String email, LocalTime workStart, LocalTime workEnd) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("update_worker");
        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(2, String.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(3, String.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(4, String.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(5, String.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(6, LocalTime.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(7, LocalTime.class, ParameterMode.IN);

        query.setParameter(1, id);
        query.setParameter(2, firstName);
        query.setParameter(3, lastName);
        query.setParameter(4, phone);
        query.setParameter(5, email);
        query.setParameter(6, workStart);
        query.setParameter(7, workEnd);

        query.execute();
        entityManager.clear();
    }

    public void updatePassword(Integer id, String passwordHash) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("update_worker_password");
        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.registerStoredProcedureParameter(2, String.class, ParameterMode.IN);
        query.setParameter(1, id);
        query.setParameter(2, passwordHash);
        query.execute();
        entityManager.clear();
    }

    public void deleteWorker(Integer id) {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("delete_worker");
        query.registerStoredProcedureParameter(1, Integer.class, ParameterMode.IN);
        query.setParameter(1, id);
        query.execute();
        entityManager.clear();
    }
}
