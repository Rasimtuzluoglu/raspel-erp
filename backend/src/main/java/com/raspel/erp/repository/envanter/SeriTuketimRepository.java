package com.raspel.erp.repository.envanter;

import com.raspel.erp.entity.envanter.SeriTuketim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface SeriTuketimRepository extends JpaRepository<SeriTuketim, Long> {
    List<SeriTuketim> findByStokHareketIdIn(Collection<Long> stokHareketIdleri);

    java.util.Optional<SeriTuketim> findByStokHareketIdAndSeriId(Long stokHareketId, Long seriId);
}
