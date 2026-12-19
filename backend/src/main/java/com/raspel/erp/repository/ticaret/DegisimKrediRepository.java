package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.DegisimKredi;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface DegisimKrediRepository extends JpaRepository<DegisimKredi, Long> {

    Optional<DegisimKredi> findByIadeId(Long iadeId);

    List<DegisimKredi> findBySirketIdAndCariHesapIdAndDurumAndKalanTutarGreaterThanOrderByOlusturmaTarihiAscIdAsc(
            Long sirketId, Long cariHesapId, String durum, BigDecimal kalan);

    List<DegisimKredi> findBySirketIdAndDurumOrderByOlusturmaTarihiAscIdAsc(Long sirketId, String durum);

    List<DegisimKredi> findBySirketIdAndCariHesapIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId, Long cariHesapId);

    List<DegisimKredi> findBySirketIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DegisimKredi d WHERE d.id = :id")
    Optional<DegisimKredi> findByIdForUpdate(@Param("id") Long id);
}
