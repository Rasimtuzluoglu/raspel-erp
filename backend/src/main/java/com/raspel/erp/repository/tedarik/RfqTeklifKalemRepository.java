package com.raspel.erp.repository.tedarik;

import com.raspel.erp.entity.tedarik.RfqTeklifKalem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface RfqTeklifKalemRepository extends JpaRepository<RfqTeklifKalem, Long> {

    List<RfqTeklifKalem> findByTeklifIdOrderByIdAsc(Long teklifId);

    List<RfqTeklifKalem> findByTeklifIdIn(Collection<Long> teklifIds);

    void deleteByTeklifId(Long teklifId);
}
