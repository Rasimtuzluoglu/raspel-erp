package com.raspel.erp.repository.destek;

import com.raspel.erp.entity.destek.Mesaj;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface MesajRepository extends JpaRepository<Mesaj, Long> {
    List<Mesaj> findByTalepIdOrderByOlusturmaTarihiAscIdAsc(Long talepId);
    List<Mesaj> findByTalepIdAndYonInOrderByOlusturmaTarihiAscIdAsc(Long talepId, Collection<String> yonler);
    void deleteByTalepId(Long talepId);
}
