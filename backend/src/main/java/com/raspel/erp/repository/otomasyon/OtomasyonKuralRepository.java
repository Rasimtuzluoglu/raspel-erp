package com.raspel.erp.repository.otomasyon;

import com.raspel.erp.entity.otomasyon.OtomasyonKural;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OtomasyonKuralRepository extends JpaRepository<OtomasyonKural, Long>, JpaSpecificationExecutor<OtomasyonKural> {

    Optional<OtomasyonKural> findByIdAndSirketId(Long id, Long sirketId);

    List<OtomasyonKural> findBySirketIdAndVarlikTuruAndOlayAndDurumOrderByOncelikAscIdAsc(
            Long sirketId, String varlikTuru, String olay, String durum);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    @Query("SELECT k.kuralNo FROM OtomasyonKural k WHERE k.sirketId = :sirketId AND k.kuralNo LIKE CONCAT(:prefix, '%')")
    List<String> findKuralNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
