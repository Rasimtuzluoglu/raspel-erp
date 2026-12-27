package com.raspel.erp.repository.tedarik;

import com.raspel.erp.entity.tedarik.RfqTedarikci;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RfqTedarikciRepository extends JpaRepository<RfqTedarikci, Long> {

    List<RfqTedarikci> findByRfqIdOrderByIdAsc(Long rfqId);

    List<RfqTedarikci> findByRfqIdIn(Collection<Long> rfqIds);

    Optional<RfqTedarikci> findByToken(String token);

    List<RfqTedarikci> findBySirketId(Long sirketId);

    void deleteByRfqId(Long rfqId);
}
