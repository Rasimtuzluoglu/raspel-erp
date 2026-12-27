package com.raspel.erp.repository.pazarlama;

import com.raspel.erp.entity.pazarlama.Kampanya;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface KampanyaRepository extends JpaRepository<Kampanya, Long>, JpaSpecificationExecutor<Kampanya> {
    Optional<Kampanya> findByIdAndSirketId(Long id, Long sirketId);
    long countBySirketIdAndSablonId(Long sirketId, Long sablonId);
    boolean existsBySirketIdAndSablonId(Long sirketId, Long sablonId);
    List<Kampanya> findBySirketIdAndDurumAndPlanlananTarihLessThanEqualOrderByPlanlananTarihAsc(
            Long sirketId, String durum, LocalDateTime simdi);
}
