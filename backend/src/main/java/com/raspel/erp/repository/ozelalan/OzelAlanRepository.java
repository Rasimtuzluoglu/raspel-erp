package com.raspel.erp.repository.ozelalan;

import com.raspel.erp.entity.ozelalan.OzelAlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OzelAlanRepository extends JpaRepository<OzelAlan, Long>, JpaSpecificationExecutor<OzelAlan> {

    Optional<OzelAlan> findByIdAndSirketId(Long id, Long sirketId);

    List<OzelAlan> findBySirketIdAndVarlikTuruOrderBySiraAscEtiketAscIdAsc(Long sirketId, String varlikTuru);

    List<OzelAlan> findBySirketIdAndVarlikTuruAndAktifTrueOrderBySiraAscEtiketAscIdAsc(Long sirketId, String varlikTuru);

    Optional<OzelAlan> findBySirketIdAndVarlikTuruAndAlanKodu(Long sirketId, String varlikTuru, String alanKodu);

    Optional<OzelAlan> findBySirketIdAndVarlikTuruAndAlanKoduAndAktifTrue(Long sirketId, String varlikTuru, String alanKodu);

    boolean existsBySirketIdAndVarlikTuruAndAlanKodu(Long sirketId, String varlikTuru, String alanKodu);

    boolean existsBySirketIdAndVarlikTuruAndAlanKoduAndIdNot(Long sirketId, String varlikTuru, String alanKodu, Long id);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndAktifTrue(Long sirketId);

    @Query("SELECT COUNT(DISTINCT a.varlikTuru) FROM OzelAlan a WHERE a.sirketId = :sirketId")
    long varlikTuruSayisi(@Param("sirketId") Long sirketId);
}
