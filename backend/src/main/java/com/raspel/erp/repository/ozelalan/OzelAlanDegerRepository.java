package com.raspel.erp.repository.ozelalan;

import com.raspel.erp.entity.ozelalan.OzelAlanDeger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OzelAlanDegerRepository extends JpaRepository<OzelAlanDeger, Long> {

    Optional<OzelAlanDeger> findByAlanIdAndKayitId(Long alanId, String kayitId);

    Optional<OzelAlanDeger> findBySirketIdAndAlanIdAndKayitId(Long sirketId, Long alanId, String kayitId);

    List<OzelAlanDeger> findBySirketIdAndVarlikTuruAndKayitId(Long sirketId, String varlikTuru, String kayitId);

    boolean existsByAlanId(Long alanId);

    boolean existsByAlanIdAndSirketId(Long alanId, Long sirketId);

    long countBySirketId(Long sirketId);
}
