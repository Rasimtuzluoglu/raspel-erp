package com.raspel.erp.repository.istisna;

import com.raspel.erp.entity.istisna.IstisnaKurali;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IstisnaKuraliRepository extends JpaRepository<IstisnaKurali, Long> {
    List<IstisnaKurali> findBySirketIdOrderByKodAsc(Long sirketId);
    Optional<IstisnaKurali> findBySirketIdAndKod(Long sirketId, String kod);
    Optional<IstisnaKurali> findByIdAndSirketId(Long id, Long sirketId);
    boolean existsBySirketIdAndEskalasyonPolitikasiId(Long sirketId, Long eskalasyonPolitikasiId);
}
