package com.raspel.erp.repository.ozluk;

import com.raspel.erp.entity.ozluk.OzlukBelge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OzlukBelgeRepository extends JpaRepository<OzlukBelge, Long> {

    Optional<OzlukBelge> findByIdAndSirketId(Long id, Long sirketId);

    List<OzlukBelge> findByDosyaIdAndSirketIdOrderByOlusturmaTarihiAscIdAsc(Long dosyaId, Long sirketId);

    List<OzlukBelge> findBySirketId(Long sirketId);

    void deleteByDosyaIdAndSirketId(Long dosyaId, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    long countByDosyaIdAndSirketId(Long dosyaId, Long sirketId);

    long countByDosyaIdAndSirketIdAndDurum(Long dosyaId, Long sirketId, String durum);
}
