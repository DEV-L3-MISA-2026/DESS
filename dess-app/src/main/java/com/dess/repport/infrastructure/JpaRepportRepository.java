package com.dess.repport.infrastructure;

import java.util.List;
import java.util.Optional;

import com.dess.repport.application.spi.RepportRepository;
import com.dess.repport.domain.Repport;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

@ApplicationScoped
public class JpaRepportRepository implements RepportRepository {

    @PersistenceContext(unitName = "dessPU")
    private EntityManager entityManager;

    public JpaRepportRepository() {
    }

    public JpaRepportRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Repport save(Repport repport) {
        RepportUserEntity entity = new RepportUserEntity();
        entity.setId(repport.id());
        entity.setUserId(repport.userId());
        entity.setContent(repport.content());

        entityManager.persist(entity);
        entityManager.flush();

        return repport;
    }

    @Override
    public List<Repport> findAll() {
        TypedQuery<RepportUserEntity> query = entityManager.createQuery(
                "select r from RepportUserEntity r", RepportUserEntity.class);

        return query.getResultStream()
                .map(entity -> new Repport(entity.getId(), entity.getUserId(), entity.getContent()))
                .toList();
    }

    @Override
    public Optional<Repport> findById(String id) {
        // Pour chercher par clé primaire (@Id), entityManager.find() est plus simple et rapide
        RepportUserEntity entity = entityManager.find(RepportUserEntity.class, id);
        return Optional.ofNullable(entity)
                .map(found -> new Repport(found.getId(), found.getUserId(), found.getContent()));
    }

    @Override
    public List<Repport> findByUserId(String userId) {
        TypedQuery<RepportUserEntity> query = entityManager.createQuery(
                "select r from RepportUserEntity r where r.userId = :userId", RepportUserEntity.class);
        query.setParameter("userId", userId);

        return query.getResultStream()
                .map(entity -> new Repport(entity.getId(), entity.getUserId(), entity.getContent()))
                .toList();
    }
}
