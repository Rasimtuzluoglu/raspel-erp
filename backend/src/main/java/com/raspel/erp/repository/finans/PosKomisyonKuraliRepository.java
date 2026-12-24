package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.PosKomisyonKurali;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface PosKomisyonKuraliRepository extends JpaRepository<PosKomisyonKurali, Long> {
    List<PosKomisyonKurali> findBySirketIdOrderByOncelikAscIdAsc(Long sirketId);
    List<PosKomisyonKurali> findBySirketIdAndAktifTrueOrderByOncelikAscIdAsc(Long sirketId);
    Optional<PosKomisyonKurali> findByIdAndSirketId(Long id, Long sirketId);
}
