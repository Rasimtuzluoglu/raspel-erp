package com.raspel.erp.repository.plm;

import com.raspel.erp.entity.plm.BomKalem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BomKalemRepository extends JpaRepository<BomKalem, Long> {

    List<BomKalem> findByRevizyonIdOrderBySiraAscIdAsc(Long revizyonId);

    void deleteByRevizyonId(Long revizyonId);

    long countByRevizyonId(Long revizyonId);
}
