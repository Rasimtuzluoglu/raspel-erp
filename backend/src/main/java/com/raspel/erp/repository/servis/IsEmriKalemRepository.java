package com.raspel.erp.repository.servis;

import com.raspel.erp.entity.servis.IsEmriKalem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IsEmriKalemRepository extends JpaRepository<IsEmriKalem, Long> {

    List<IsEmriKalem> findByIsEmriIdOrderByIdAsc(Long isEmriId);

    Optional<IsEmriKalem> findByIdAndIsEmriIdAndSirketId(Long id, Long isEmriId, Long sirketId);
}
