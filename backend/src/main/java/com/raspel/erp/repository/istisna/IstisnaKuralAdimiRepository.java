package com.raspel.erp.repository.istisna;

import com.raspel.erp.entity.istisna.IstisnaKuralAdimi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IstisnaKuralAdimiRepository extends JpaRepository<IstisnaKuralAdimi, Long> {
    List<IstisnaKuralAdimi> findByKuralIdOrderBySiraAscIdAsc(Long kuralId);
    void deleteByKuralId(Long kuralId);
}
