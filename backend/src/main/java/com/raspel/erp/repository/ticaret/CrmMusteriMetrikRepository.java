package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmMusteriMetrik;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrmMusteriMetrikRepository extends JpaRepository<CrmMusteriMetrik, Long> {
    List<CrmMusteriMetrik> findBySirketId(Long sirketId);

    Optional<CrmMusteriMetrik> findBySirketIdAndCariHesapId(Long sirketId, Long cariHesapId);
}
