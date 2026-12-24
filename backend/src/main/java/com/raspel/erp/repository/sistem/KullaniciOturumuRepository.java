package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.KullaniciOturumu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface KullaniciOturumuRepository extends JpaRepository<KullaniciOturumu, Long> {
    Optional<KullaniciOturumu> findByJti(String jti);
    List<KullaniciOturumu> findTop200BySirketIdOrderByGirisTarihiDesc(Long sirketId);
    List<KullaniciOturumu> findTop200BySirketIdAndKullaniciIdOrderByGirisTarihiDesc(Long sirketId, Long kullaniciId);
    List<KullaniciOturumu> findBySirketIdAndAktifTrueOrderBySonAktiviteDesc(Long sirketId);
    List<KullaniciOturumu> findBySirketIdAndCihazIdAndAktifTrue(Long sirketId, Long cihazId);
    long countBySirketIdAndAktifTrue(Long sirketId);
    long countByAktifTrue();
    List<KullaniciOturumu> findByAktifTrueAndBitisTarihiBefore(LocalDateTime tarih);
    long deleteByGirisTarihiBefore(LocalDateTime tarih);
}
