package com.raspel.erp.repository.sube;

import com.raspel.erp.entity.sube.SubeTransfer;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubeTransferRepository extends JpaRepository<SubeTransfer, Long> {

    List<SubeTransfer> findBySirketIdOrderByIdDesc(Long sirketId);

    List<SubeTransfer> findBySirketIdAndDurumInOrderByIdDesc(Long sirketId, Collection<String> durumlar);

    boolean existsBySirketIdAndTransferNo(Long sirketId, String transferNo);

    long countBySirketId(Long sirketId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM SubeTransfer t WHERE t.id = :id")
    Optional<SubeTransfer> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT t.id FROM SubeTransfer t WHERE t.sirketId = :sirketId AND t.durum = 'TASLAK'")
    List<Long> taslakIdleri(@Param("sirketId") Long sirketId);
}
