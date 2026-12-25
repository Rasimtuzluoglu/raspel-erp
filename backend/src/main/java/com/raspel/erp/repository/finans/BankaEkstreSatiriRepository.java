package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.BankaEkstreSatiri;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BankaEkstreSatiriRepository extends JpaRepository<BankaEkstreSatiri, Long> {
    List<BankaEkstreSatiri> findByEkstreIdOrderByIdAsc(Long ekstreId);
    long countByEkstreIdAndEslesmeDurumu(Long ekstreId, String eslesmeDurumu);

    List<BankaEkstreSatiri> findBySirketIdAndEslesmeDurumuAndTarihBefore(
            Long sirketId, String eslesmeDurumu, java.time.LocalDate tarih);
}
