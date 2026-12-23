package com.raspel.erp.repository.envanter;

import com.raspel.erp.entity.envanter.StokSayimOturum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StokSayimOturumRepository extends JpaRepository<StokSayimOturum, Long> {
    List<StokSayimOturum> findBySirketIdOrderByBaslangicTarihiDesc(Long sirketId);
    Optional<StokSayimOturum> findByIdAndSirketId(Long id, Long sirketId);
    List<StokSayimOturum> findBySirketIdAndDurum(Long sirketId, String durum);
}
