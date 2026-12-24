package com.raspel.erp.repository.calisma;

import com.raspel.erp.entity.calisma.GorevBagimliligi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GorevBagimliligiRepository extends JpaRepository<GorevBagimliligi, Long> {
    List<GorevBagimliligi> findBySirketIdAndGorevId(Long sirketId, Long gorevId);
    List<GorevBagimliligi> findBySirketIdAndOncesiGorevId(Long sirketId, Long oncesiGorevId);
    boolean existsBySirketIdAndGorevIdAndOncesiGorevId(Long sirketId, Long gorevId, Long oncesiGorevId);
    void deleteBySirketIdAndGorevId(Long sirketId, Long gorevId);
    void deleteBySirketIdAndOncesiGorevId(Long sirketId, Long oncesiGorevId);
}
