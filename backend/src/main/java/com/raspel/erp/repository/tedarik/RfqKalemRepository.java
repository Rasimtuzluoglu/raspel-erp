package com.raspel.erp.repository.tedarik;

import com.raspel.erp.entity.tedarik.RfqKalem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface RfqKalemRepository extends JpaRepository<RfqKalem, Long> {

    List<RfqKalem> findByRfqIdOrderByIdAsc(Long rfqId);

    List<RfqKalem> findByRfqIdIn(Collection<Long> rfqIds);

    void deleteByRfqId(Long rfqId);
}
