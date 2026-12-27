package com.raspel.erp.repository.ozluk;

import com.raspel.erp.entity.ozluk.OzlukGorev;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OzlukGorevRepository extends JpaRepository<OzlukGorev, Long> {

    Optional<OzlukGorev> findByIdAndSirketId(Long id, Long sirketId);

    List<OzlukGorev> findByDosyaIdAndSirketIdOrderBySiraAscIdAsc(Long dosyaId, Long sirketId);

    void deleteByDosyaIdAndSirketId(Long dosyaId, Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    long countByDosyaIdAndSirketId(Long dosyaId, Long sirketId);

    long countByDosyaIdAndSirketIdAndDurum(Long dosyaId, Long sirketId, String durum);
}
