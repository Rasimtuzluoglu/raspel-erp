package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.KasaVardiyaKupur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KasaVardiyaKupurRepository extends JpaRepository<KasaVardiyaKupur, Long> {

    List<KasaVardiyaKupur> findByVardiyaIdOrderByKupurDesc(Long vardiyaId);

    List<KasaVardiyaKupur> findByVardiyaIdAndYonOrderByKupurDesc(Long vardiyaId, String yon);

    void deleteByVardiyaId(Long vardiyaId);
}
