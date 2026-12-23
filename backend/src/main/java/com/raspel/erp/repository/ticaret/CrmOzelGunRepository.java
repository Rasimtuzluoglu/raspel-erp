package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmOzelGun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrmOzelGunRepository extends JpaRepository<CrmOzelGun, Long> {
    List<CrmOzelGun> findBySirketIdAndCariHesapIdOrderByAyAscGunAsc(Long sirketId, Long cariHesapId);

    List<CrmOzelGun> findBySirketIdAndAktifTrue(Long sirketId);

    Optional<CrmOzelGun> findByIdAndSirketId(Long id, Long sirketId);
}
