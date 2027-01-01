package com.raspel.erp.repository.calisma;

import com.raspel.erp.entity.calisma.CalismaGorev;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CalismaGorevRepository extends JpaRepository<CalismaGorev, Long>,
        JpaSpecificationExecutor<CalismaGorev> {

    Optional<CalismaGorev> findByIdAndSirketId(Long id, Long sirketId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM CalismaGorev g WHERE g.id = :id")
    Optional<CalismaGorev> findByIdForUpdate(@Param("id") Long id);

    List<CalismaGorev> findBySirketId(Long sirketId);
    List<CalismaGorev> findBySirketIdAndUstGorevIdOrderByIdAsc(Long sirketId, Long ustGorevId);
    List<CalismaGorev> findBySirketIdAndOnayDurumuOrderBySonTeslimTarihiAscIdDesc(Long sirketId, String onayDurumu);
    List<CalismaGorev> findBySirketIdAndDurumInOrderBySonTeslimTarihiAscIdDesc(Long sirketId, java.util.Collection<String> durumlar);
    List<CalismaGorev> findBySirketIdAndTekrarKokTrueAndTekrarTipNotAndTekrarSonrakiTarihLessThanEqual(
            Long sirketId, String tekrarTip, LocalDate tarih);

    long countBySirketIdAndUstGorevId(Long sirketId, Long ustGorevId);
    long countBySirketIdAndTekrarKokId(Long sirketId, Long tekrarKokId);
    long countBySirketIdAndDurum(Long sirketId, String durum);
    long countBySirketIdAndSorumluKullaniciIdAndDurumNotIn(Long sirketId, Long sorumluKullaniciId, java.util.Collection<String> durumlar);
    long countBySirketIdAndOnayDurumu(Long sirketId, String onayDurumu);
    boolean existsBySirketIdAndTekrarKokIdAndTekrarSira(Long sirketId, Long tekrarKokId, Integer tekrarSira);
    List<CalismaGorev> findBySirketIdAndDurumNotInAndSonTeslimTarihiLessThanEqual(
            Long sirketId, java.util.Collection<String> durumlar, LocalDate tarih);

    /** Saklama suresi dolan kapanmis gorevler (retention job). */
    List<CalismaGorev> findTop200ByDurumInAndGuncellemeTarihiBeforeAndIdGreaterThanOrderByIdAsc(
            java.util.Collection<String> durumlar,
            java.time.LocalDateTime tarih,
            Long id);

    long countByDurumInAndGuncellemeTarihiBefore(
            java.util.Collection<String> durumlar,
            java.time.LocalDateTime tarih);
}
