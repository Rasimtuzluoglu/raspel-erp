package com.raspel.erp.repository.istisna;

import com.raspel.erp.entity.istisna.IstisnaEskalasyonSeviyesi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IstisnaEskalasyonSeviyesiRepository extends JpaRepository<IstisnaEskalasyonSeviyesi, Long> {
    List<IstisnaEskalasyonSeviyesi> findByPolitikaIdOrderBySeviyeAscIdAsc(Long politikaId);
    void deleteByPolitikaId(Long politikaId);
}
