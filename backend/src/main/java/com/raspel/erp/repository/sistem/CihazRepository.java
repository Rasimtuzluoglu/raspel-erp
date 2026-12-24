package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.Cihaz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CihazRepository extends JpaRepository<Cihaz, Long> {
    Optional<Cihaz> findFirstBySirketIdAndKullaniciIdAndCihazKimlik(Long sirketId, Long kullaniciId, String cihazKimlik);
    Optional<Cihaz> findByIdAndSirketId(Long id, Long sirketId);
    List<Cihaz> findBySirketIdOrderBySonGorulmeDesc(Long sirketId);
    List<Cihaz> findBySirketIdAndKullaniciIdOrderBySonGorulmeDesc(Long sirketId, Long kullaniciId);
    List<Cihaz> findBySirketIdAndCihazKimlikAndDurum(Long sirketId, String cihazKimlik, String durum);
}
