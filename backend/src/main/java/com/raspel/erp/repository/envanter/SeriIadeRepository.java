package com.raspel.erp.repository.envanter;

import com.raspel.erp.entity.envanter.SeriIade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SeriIadeRepository extends JpaRepository<SeriIade, Long> {
    List<SeriIade> findByIadeIdOrderByIdDesc(Long iadeId);

    void deleteByIadeId(Long iadeId);
}
