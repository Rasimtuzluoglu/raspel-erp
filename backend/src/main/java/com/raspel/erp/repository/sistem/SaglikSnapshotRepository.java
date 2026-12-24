package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.SaglikSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SaglikSnapshotRepository extends JpaRepository<SaglikSnapshot, Long> {
    List<SaglikSnapshot> findTop200ByOrderByOlusturmaTarihiDescIdDesc();
    List<SaglikSnapshot> findByOlusturmaTarihiAfterOrderByOlusturmaTarihiAsc(LocalDateTime tarih);
    long deleteByOlusturmaTarihiBefore(LocalDateTime tarih);
}
