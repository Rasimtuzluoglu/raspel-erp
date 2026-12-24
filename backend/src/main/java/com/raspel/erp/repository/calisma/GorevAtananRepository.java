package com.raspel.erp.repository.calisma;

import com.raspel.erp.entity.calisma.GorevAtanan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface GorevAtananRepository extends JpaRepository<GorevAtanan, Long> {
    List<GorevAtanan> findBySirketIdAndGorevIdOrderByIdAsc(Long sirketId, Long gorevId);
    List<GorevAtanan> findBySirketIdAndGorevIdIn(Long sirketId, Collection<Long> gorevIds);
    List<GorevAtanan> findBySirketIdAndKullaniciId(Long sirketId, Long kullaniciId);
    Optional<GorevAtanan> findByGorevIdAndKullaniciId(Long gorevId, Long kullaniciId);
    boolean existsByGorevIdAndKullaniciId(Long gorevId, Long kullaniciId);
    void deleteBySirketIdAndGorevId(Long sirketId, Long gorevId);
}
