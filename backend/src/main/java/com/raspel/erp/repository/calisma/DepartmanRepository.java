package com.raspel.erp.repository.calisma;

import com.raspel.erp.entity.calisma.Departman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DepartmanRepository extends JpaRepository<Departman, Long> {
    List<Departman> findBySirketIdOrderByAdAsc(Long sirketId);
    List<Departman> findBySirketIdAndAktifTrueOrderByAdAsc(Long sirketId);
    Optional<Departman> findByIdAndSirketId(Long id, Long sirketId);
    boolean existsBySirketIdAndAdIgnoreCase(Long sirketId, String ad);
}
