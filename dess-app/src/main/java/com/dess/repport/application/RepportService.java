package com.dess.repport.application;

import java.util.List;
import java.util.Optional;

import com.dess.repport.application.spi.RepportRepository;
import com.dess.repport.domain.Repport;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class RepportService {

    private final RepportRepository repportRepository;

    /** Required by CDI to create a client proxy for this application-scoped bean. */
    protected RepportService() {
        this(null);
    }

    @Inject
    public RepportService(RepportRepository repRep){
        this.repportRepository = repRep;
    }

    @Transactional
    public Repport createRepport(CreateRepportCommand command) {
        Repport newRepport = Repport.createNew(command.userId(), command.content());

        return repportRepository.save(newRepport);
    }
    
    public List<Repport> getAllRepports() {
        return repportRepository.findAll();
    }

    public Optional<Repport> getRepportById(String id) {
        return repportRepository.findById(id);
    }

    public List<Repport> getRepportsByUser(String userId) {
        return repportRepository.findByUserId(userId);
    }
}
