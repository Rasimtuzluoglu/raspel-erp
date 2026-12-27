package com.raspel.erp.repository.tedarik;

import com.raspel.erp.entity.tedarik.RfqTeklif;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RfqTeklifRepository extends JpaRepository<RfqTeklif, Long> {

    List<RfqTeklif> findByRfqIdOrderByIdAsc(Long rfqId);

    List<RfqTeklif> findByRfqIdAndDurumInOrderByIdAsc(Long rfqId, Collection<String> durumlar);

    List<RfqTeklif> findByRfqIdIn(Collection<Long> rfqIds);

    Optional<RfqTeklif> findByRfqTedarikciId(Long rfqTedarikciId);

    List<RfqTeklif> findByRfqTedarikciIdIn(Collection<Long> rfqTedarikciIds);
}
