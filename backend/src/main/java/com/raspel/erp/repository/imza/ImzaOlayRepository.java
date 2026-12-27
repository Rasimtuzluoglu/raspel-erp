package com.raspel.erp.repository.imza;

import com.raspel.erp.entity.imza.ImzaOlay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ImzaOlayRepository extends JpaRepository<ImzaOlay, Long> {
    List<ImzaOlay> findByZarfIdAndSirketIdOrderByOlusturmaTarihiAscIdAsc(Long zarfId, Long sirketId);
    void deleteByZarfIdAndSirketId(Long zarfId, Long sirketId);
}
