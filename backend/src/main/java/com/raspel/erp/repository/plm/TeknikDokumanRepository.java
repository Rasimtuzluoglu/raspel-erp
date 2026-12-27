package com.raspel.erp.repository.plm;

import com.raspel.erp.entity.plm.TeknikDokuman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeknikDokumanRepository extends JpaRepository<TeknikDokuman, Long>, JpaSpecificationExecutor<TeknikDokuman> {

    Optional<TeknikDokuman> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsBySirketIdAndUrunIdAndKodAndVersiyon(Long sirketId, Long urunId, String kod, Integer versiyon);

    Optional<TeknikDokuman> findFirstBySirketIdAndUrunIdAndKodOrderByVersiyonDesc(Long sirketId, Long urunId, String kod);

    List<TeknikDokuman> findBySirketIdAndUrunIdAndKodOrderByVersiyonDesc(Long sirketId, Long urunId, String kod);

    List<TeknikDokuman> findBySirketIdAndUrunIdAndKodAndDurum(
            Long sirketId, Long urunId, String kod, String durum);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);
}
