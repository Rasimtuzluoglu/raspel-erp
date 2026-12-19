package com.raspel.erp.repository.sube;

import com.raspel.erp.entity.sube.SubeTransferKalem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubeTransferKalemRepository extends JpaRepository<SubeTransferKalem, Long> {
    List<SubeTransferKalem> findByTransferIdOrderByIdAsc(Long transferId);
    List<SubeTransferKalem> findByTransferIdInOrderByTransferIdAscIdAsc(java.util.Collection<Long> transferIdler);
    void deleteByTransferId(Long transferId);
}
