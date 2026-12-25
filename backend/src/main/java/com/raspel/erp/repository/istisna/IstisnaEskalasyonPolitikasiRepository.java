package com.raspel.erp.repository.istisna;

import com.raspel.erp.entity.istisna.IstisnaEskalasyonPolitikasi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IstisnaEskalasyonPolitikasiRepository extends JpaRepository<IstisnaEskalasyonPolitikasi, Long> {
    List<IstisnaEskalasyonPolitikasi> findBySirketIdOrderByVarsayilanDescIdAsc(Long sirketId);
    Optional<IstisnaEskalasyonPolitikasi> findBySirketIdAndVarsayilanTrue(Long sirketId);
    Optional<IstisnaEskalasyonPolitikasi> findByIdAndSirketId(Long id, Long sirketId);
    Optional<IstisnaEskalasyonPolitikasi> findBySirketIdAndAd(Long sirketId, String ad);
}
