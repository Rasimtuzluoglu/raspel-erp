package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.HediyeCeki;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HediyeCekiRepository extends JpaRepository<HediyeCeki, Long> {

    List<HediyeCeki> findBySirketIdOrderByOlusturmaTarihiDesc(Long sirketId);

    Optional<HediyeCeki> findByIdAndSirketId(Long id, Long sirketId);

    Optional<HediyeCeki> findBySirketIdAndKodIgnoreCase(Long sirketId, String kod);

    boolean existsBySirketIdAndKodIgnoreCase(Long sirketId, String kod);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM HediyeCeki h WHERE h.sirketId = :sirketId AND UPPER(h.kod) = UPPER(:kod)")
    Optional<HediyeCeki> findBySirketIdAndKodForUpdate(@Param("sirketId") Long sirketId,
                                                       @Param("kod") String kod);
}
