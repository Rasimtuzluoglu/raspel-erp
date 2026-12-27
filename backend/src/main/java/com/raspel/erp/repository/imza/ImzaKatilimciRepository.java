package com.raspel.erp.repository.imza;

import com.raspel.erp.entity.imza.ImzaKatilimci;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ImzaKatilimciRepository extends JpaRepository<ImzaKatilimci, Long> {
    List<ImzaKatilimci> findByZarfIdOrderBySiraAscIdAsc(Long zarfId);
    List<ImzaKatilimci> findByZarfIdAndSirketIdOrderBySiraAscIdAsc(Long zarfId, Long sirketId);
    Optional<ImzaKatilimci> findByToken(String token);
    Optional<ImzaKatilimci> findByIdAndSirketId(Long id, Long sirketId);
    long countByZarfId(Long zarfId);
    long countByZarfIdAndDurum(Long zarfId, String durum);
    void deleteByZarfId(Long zarfId);
}
