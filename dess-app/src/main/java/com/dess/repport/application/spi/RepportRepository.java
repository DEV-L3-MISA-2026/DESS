package com.dess.repport.application.spi;

import com.dess.repport.domain.Repport;
import java.util.List;
import java.util.Optional;

public interface RepportRepository {
    Repport save(Repport repport);
    Optional<Repport> findById(String id);
    List<Repport> findAll();
    List<Repport> findByUserId(String userId);
}
