package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.BankaTransferi;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BankaTransferiRepository extends JpaRepository<BankaTransferi, Long> {
    List<BankaTransferi> findBySirketIdOrderByOlusturmaTarihiDesc(Long sirketId);
    List<BankaTransferi> findBySirketIdAndDurumOrderByOlusturmaTarihiDesc(Long sirketId, String durum);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM BankaTransferi t WHERE t.id = :id")
    Optional<BankaTransferi> findByIdForUpdate(@Param("id") Long id);
    Optional<BankaTransferi> findByIdAndSirketId(Long id, Long sirketId);
}
