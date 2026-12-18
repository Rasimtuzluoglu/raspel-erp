package com.raspel.erp.repository.envanter;

import com.raspel.erp.entity.envanter.StokBarkod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StokBarkodRepository extends JpaRepository<StokBarkod, Long> {

    List<StokBarkod> findBySirketIdAndStokIdOrderByIdAsc(Long sirketId, Long stokId);

    Optional<StokBarkod> findBySirketIdAndBarkod(Long sirketId, String barkod);

    boolean existsBySirketIdAndBarkod(Long sirketId, String barkod);

    Optional<StokBarkod> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsBySirketIdAndStokIdAndBarkod(Long sirketId, Long stokId, String barkod);
}
