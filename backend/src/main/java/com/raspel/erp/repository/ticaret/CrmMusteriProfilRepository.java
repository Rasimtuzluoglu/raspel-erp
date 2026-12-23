package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.CrmMusteriProfil;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrmMusteriProfilRepository extends JpaRepository<CrmMusteriProfil, Long> {
    Optional<CrmMusteriProfil> findBySirketIdAndCariHesapId(Long sirketId, Long cariHesapId);

    List<CrmMusteriProfil> findBySirketId(Long sirketId);
}
