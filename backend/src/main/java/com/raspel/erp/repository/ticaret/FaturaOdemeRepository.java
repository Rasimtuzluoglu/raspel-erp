package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.FaturaOdeme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface FaturaOdemeRepository extends JpaRepository<FaturaOdeme, Long> {

    List<FaturaOdeme> findByFaturaIdOrderBySiraAsc(Long faturaId);

    List<FaturaOdeme> findByFaturaIdInOrderByFaturaIdAscSiraAsc(Collection<Long> faturaIds);

    void deleteByFaturaId(Long faturaId);
}
