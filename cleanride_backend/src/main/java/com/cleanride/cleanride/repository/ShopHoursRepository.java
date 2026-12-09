package com.cleanride.cleanride.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.StoredProcedureQuery;
import org.springframework.stereotype.Repository;

import java.sql.Time;
import java.time.LocalTime;
import java.util.List;

@Repository
public class ShopHoursRepository {

    @PersistenceContext
    private EntityManager entityManager;

    /** @return [opening, closing] */
    public LocalTime[] getShopHours() {
        StoredProcedureQuery query =
                entityManager.createStoredProcedureQuery("get_shop_hours");

        List<Object[]> result = query.getResultList();
        Object[] row = result.getFirst();
        return new LocalTime[]{toLocalTime(row[0]), toLocalTime(row[1])};
    }

    private LocalTime toLocalTime(Object value) {
        if (value instanceof Time time) {
            return time.toLocalTime();
        }
        return (LocalTime) value;
    }
}
