package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.KasaVardiya;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface KasaVardiyaRepository extends JpaRepository<KasaVardiya, Long> {

    List<KasaVardiya> findBySirketIdOrderByAcilisZamaniDesc(Long sirketId);

    List<KasaVardiya> findBySirketIdAndKasaIdOrderByAcilisZamaniDesc(Long sirketId, Long kasaId);

    List<KasaVardiya> findBySirketIdAndDurumOrderByAcilisZamaniDesc(Long sirketId, String durum);

    List<KasaVardiya> findBySirketIdAndKasaIdAndDurumOrderByAcilisZamaniDesc(Long sirketId, Long kasaId, String durum);

    Optional<KasaVardiya> findFirstByKasaIdAndDurumOrderByAcilisZamaniDesc(Long kasaId, String durum);

    boolean existsByKasaIdAndDurum(Long kasaId, String durum);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM KasaVardiya v WHERE v.id = :id")
    Optional<KasaVardiya> findByIdForUpdate(@Param("id") Long id);

    List<KasaVardiya> findTop100BySirketIdOrderByAcilisZamaniDesc(Long sirketId);

    List<KasaVardiya> findBySirketIdAndAcilisZamaniBetweenOrderByAcilisZamaniDesc(
            Long sirketId, LocalDateTime bas, LocalDateTime bit);
}
