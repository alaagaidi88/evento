package com.evento.repository;

import com.evento.model.Identified;
import jakarta.persistence.*;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class EventoRepository {
    @PersistenceContext private EntityManager em;

    public <T extends Identified> T find(Class<T> type, long id) {
        return em.find(type, id);
    }

    public <T extends Identified> T lock(Class<T> type, long id) {
        T value = em.find(type, id, LockModeType.PESSIMISTIC_WRITE);
        if (value != null) em.refresh(value, LockModeType.PESSIMISTIC_WRITE);
        return value;
    }

    public <T extends Identified> T insert(T value) {
        em.persist(value);
        return value;
    }

    public void delete(Identified value) { em.remove(value); }
    public void flush() { em.flush(); }

    public <T> List<T> list(Class<T> type, String jpql, Object... params) {
        return query(type, jpql, params).getResultList();
    }

    public <T> List<T> page(Class<T> type, String jpql, int page, int size, Object... params) {
        return query(type, jpql, params).setFirstResult(Math.multiplyExact(page, size))
            .setMaxResults(size).getResultList();
    }

    public <T> T scalar(Class<T> type, String jpql, Object... params) {
        return query(type, jpql, params).getSingleResult();
    }

    private <T> TypedQuery<T> query(Class<T> type, String jpql, Object... params) {
        var query = em.createQuery(jpql, type);
        for (int i = 0; i < params.length; i++) query.setParameter(i + 1, params[i]);
        return query;
    }
}
