package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.HataGrubu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HataGrubuRepository extends JpaRepository<HataGrubu, Long>, JpaSpecificationExecutor<HataGrubu> {
    Optional<HataGrubu> findFirstBySirketIdAndParmakIzi(Long sirketId, String parmakIzi);
    Optional<HataGrubu> findByIdAndSirketId(Long id, Long sirketId);
}
