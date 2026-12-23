package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.StokRezervasyon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface StokRezervasyonRepository extends JpaRepository<StokRezervasyon, Long> {
    List<StokRezervasyon> findBySirketIdAndSiparisId(Long sirketId, Long siparisId);
    List<StokRezervasyon> findBySirketIdAndSiparisIdAndDurumIn(
            Long sirketId, Long siparisId, java.util.Collection<String> durumlar);
    List<StokRezervasyon> findBySirketIdAndStokIdAndDurumIn(
            Long sirketId, Long stokId, java.util.Collection<String> durumlar);
    List<StokRezervasyon> findBySirketIdAndStokIdAndSeriIdAndDurumIn(
            Long sirketId, Long stokId, Long seriId, java.util.Collection<String> durumlar);
    List<StokRezervasyon> findBySirketIdAndDurumIn(Long sirketId, java.util.Collection<String> durumlar);
}
