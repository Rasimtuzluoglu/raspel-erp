package com.raspel.erp.repository.plm;

import com.raspel.erp.entity.plm.UrunRevizyon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UrunRevizyonRepository extends JpaRepository<UrunRevizyon, Long>, JpaSpecificationExecutor<UrunRevizyon> {

    Optional<UrunRevizyon> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsBySirketIdAndUrunIdAndRevizyonKodu(Long sirketId, Long urunId, String revizyonKodu);

    boolean existsBySirketIdAndUrunIdAndRevizyonKoduAndIdNot(
            Long sirketId, Long urunId, String revizyonKodu, Long id);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    List<UrunRevizyon> findBySirketIdAndUrunIdAndDurum(Long sirketId, Long urunId, String durum);
}
