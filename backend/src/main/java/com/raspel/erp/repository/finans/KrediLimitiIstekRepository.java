package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.KrediLimitiIstek;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface KrediLimitiIstekRepository extends JpaRepository<KrediLimitiIstek, Long> {
    List<KrediLimitiIstek> findBySirketIdAndDurumOrderByOlusturmaTarihiDesc(Long sirketId, String durum);
    List<KrediLimitiIstek> findBySirketIdAndCariIdOrderByOlusturmaTarihiDesc(Long sirketId, Long cariId);
    Optional<KrediLimitiIstek> findByIdAndSirketId(Long id, Long sirketId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT k FROM KrediLimitiIstek k WHERE k.id = :id")
    Optional<KrediLimitiIstek> findByIdForUpdate(@Param("id") Long id);
}
