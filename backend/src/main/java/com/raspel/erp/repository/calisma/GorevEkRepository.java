package com.raspel.erp.repository.calisma;

import com.raspel.erp.entity.calisma.GorevEk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GorevEkRepository extends JpaRepository<GorevEk, Long> {
    List<GorevEk> findBySirketIdAndGorevIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId, Long gorevId);
    Optional<GorevEk> findByIdAndSirketId(Long id, Long sirketId);
    void deleteBySirketIdAndGorevId(Long sirketId, Long gorevId);
}
