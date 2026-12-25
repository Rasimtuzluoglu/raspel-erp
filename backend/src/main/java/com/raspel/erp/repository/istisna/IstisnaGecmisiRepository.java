package com.raspel.erp.repository.istisna;

import com.raspel.erp.entity.istisna.IstisnaGecmisi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IstisnaGecmisiRepository extends JpaRepository<IstisnaGecmisi, Long> {
    List<IstisnaGecmisi> findByIstisnaIdOrderByOlusturmaTarihiDescIdDesc(Long istisnaId);
    List<IstisnaGecmisi> findByIstisnaIdInOrderByOlusturmaTarihiDescIdDesc(java.util.Collection<Long> istisnaIdler);
    void deleteByIstisnaId(Long istisnaId);
}
