package com.raspel.erp.repository.bakim;

import com.raspel.erp.entity.bakim.Ariza;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ArizaRepository extends JpaRepository<Ariza, Long>, JpaSpecificationExecutor<Ariza> {

    Optional<Ariza> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsByEkipmanIdAndSirketIdAndDurumNotIn(Long ekipmanId, Long sirketId, Collection<String> durumlar);

    long countByEkipmanIdAndSirketIdAndDurumIn(Long ekipmanId, Long sirketId, Collection<String> durumlar);

    List<Ariza> findByEkipmanIdAndSirketIdOrderByBaslangicTarihiDescIdDesc(Long ekipmanId, Long sirketId);
}
