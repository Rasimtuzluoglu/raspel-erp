package com.raspel.erp.repository.calisma;

import com.raspel.erp.entity.calisma.GorevGecmis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GorevGecmisRepository extends JpaRepository<GorevGecmis, Long> {
    List<GorevGecmis> findBySirketIdAndGorevIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId, Long gorevId);

    void deleteBySirketIdAndGorevId(Long sirketId, Long gorevId);
}
