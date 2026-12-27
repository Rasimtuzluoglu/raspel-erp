package com.raspel.erp.repository.performans;

import com.raspel.erp.entity.performans.SablonKriter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SablonKriterRepository extends JpaRepository<SablonKriter, Long> {

    List<SablonKriter> findBySablonIdAndSirketIdOrderBySiraAscIdAsc(Long sablonId, Long sirketId);

    Optional<SablonKriter> findByIdAndSablonIdAndSirketId(Long id, Long sablonId, Long sirketId);

    void deleteBySablonIdAndSirketId(Long sablonId, Long sirketId);
}
