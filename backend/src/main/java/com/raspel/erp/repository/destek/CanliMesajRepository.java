package com.raspel.erp.repository.destek;

import com.raspel.erp.entity.destek.CanliMesaj;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface CanliMesajRepository extends JpaRepository<CanliMesaj, Long> {
    List<CanliMesaj> findByOturumIdOrderByOlusturmaTarihiAscIdAsc(Long oturumId);
    List<CanliMesaj> findByOturumIdInOrderByOlusturmaTarihiAscIdAsc(Collection<Long> oturumIdler);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE CanliMesaj m SET m.okundu = true " +
            "WHERE m.oturumId = :oturumId AND m.gonderen = 'ZIYARETCI' AND (m.okundu = false OR m.okundu IS NULL)")
    int ziyaretciMesajlariniOkunduYap(@Param("oturumId") Long oturumId);
}
