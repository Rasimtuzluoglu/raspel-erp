package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.AjandaGorev;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AjandaGorevRepository extends JpaRepository<AjandaGorev, Long> {
    List<AjandaGorev> findByKullaniciIdOrderByBitisTarihiAsc(Long kullaniciId);
    List<AjandaGorev> findByKullaniciIdAndBitisTarihiBetweenOrderByBitisTarihiAsc(
            Long kullaniciId, LocalDate baslangic, LocalDate bitis);

    /** KPI: kullanıcının belirli durumdaki görev sayısı. */
    boolean existsBySirketIdAndKaynakTurAndKaynakIdAndOlusturmaTarihiGreaterThanEqual(
            Long sirketId, String kaynakTur, Long kaynakId, LocalDateTime tarih);

    List<AjandaGorev> findBySirketIdAndKaynakTurAndKaynakIdAndDurum(
            Long sirketId, String kaynakTur, Long kaynakId, String durum);

    List<AjandaGorev> findBySirketIdAndKaynakTurAndKaynakIdOrderByOlusturmaTarihiDesc(
            Long sirketId, String kaynakTur, Long kaynakId);

    List<AjandaGorev> findBySirketIdAndKullaniciIdAndDurum(Long sirketId, Long kullaniciId, String durum);

    List<AjandaGorev> findBySirketIdAndKaynakTur(Long sirketId, String kaynakTur);

    long countBySirketIdAndKaynakTurAndDurum(Long sirketId, String kaynakTur, String durum);

    long countByKullaniciIdAndDurum(Long kullaniciId, String durum);

    /** KPI: bitiş tarihi geçmiş, hâlâ bekleyen görev sayısı. */
    long countByKullaniciIdAndDurumAndBitisTarihiBefore(Long kullaniciId, String durum, LocalDate tarih);
}
