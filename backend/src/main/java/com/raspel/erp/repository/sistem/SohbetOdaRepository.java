package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.SohbetOda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SohbetOdaRepository extends JpaRepository<SohbetOda, Long> {
    List<SohbetOda> findBySirketIdOrderByAd(Long sirketId);

    List<SohbetOda> findBySirketIdAndTur(Long sirketId, String tur);

    Optional<SohbetOda> findBySirketIdAndBaglamTuruAndBaglamId(Long sirketId, String baglamTuru, Long baglamId);

    Optional<SohbetOda> findBySirketIdAndDepartmanKodu(Long sirketId, String departmanKodu);
}
