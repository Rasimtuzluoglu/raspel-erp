package com.raspel.erp.repository.calisma;

import com.raspel.erp.entity.calisma.GorevKontrolMaddesi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GorevKontrolMaddesiRepository extends JpaRepository<GorevKontrolMaddesi, Long> {
    List<GorevKontrolMaddesi> findBySirketIdAndGorevIdOrderBySiraAscIdAsc(Long sirketId, Long gorevId);
    Optional<GorevKontrolMaddesi> findByIdAndSirketId(Long id, Long sirketId);
    long countBySirketIdAndGorevId(Long sirketId, Long gorevId);
    long countBySirketIdAndGorevIdAndTamamlandiTrue(Long sirketId, Long gorevId);
    void deleteBySirketIdAndGorevId(Long sirketId, Long gorevId);
}
