package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.BankaEkstre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface BankaEkstreRepository extends JpaRepository<BankaEkstre, Long> {
    List<BankaEkstre> findBySirketIdAndBankaIdOrderByOlusturmaTarihiDesc(Long sirketId, Long bankaId);
    List<BankaEkstre> findBySirketIdOrderByOlusturmaTarihiDesc(Long sirketId);
    Optional<BankaEkstre> findByIdAndSirketId(Long id, Long sirketId);
    Optional<BankaEkstre> findFirstBySirketIdAndBankaIdAndDosyaHashOrderByIdDesc(Long sirketId, Long bankaId, String dosyaHash);
}
