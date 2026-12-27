package com.raspel.erp.repository.pazarlama;

import com.raspel.erp.entity.pazarlama.OtomasyonCalisma;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OtomasyonCalismaRepository extends JpaRepository<OtomasyonCalisma, Long> {
    boolean existsByAkisIdAndKayitTuruAndKayitId(Long akisId, String kayitTuru, Long kayitId);
    long countByAkisIdAndSirketId(Long akisId, Long sirketId);
    Optional<OtomasyonCalisma> findFirstByAkisIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(Long akisId, Long sirketId);
    Page<OtomasyonCalisma> findByAkisIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(Long akisId, Long sirketId, Pageable pageable);
    void deleteByAkisIdAndSirketId(Long akisId, Long sirketId);
}
