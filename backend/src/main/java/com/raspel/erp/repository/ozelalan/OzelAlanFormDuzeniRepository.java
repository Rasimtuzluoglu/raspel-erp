package com.raspel.erp.repository.ozelalan;

import com.raspel.erp.entity.ozelalan.OzelAlanFormDuzeni;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OzelAlanFormDuzeniRepository extends JpaRepository<OzelAlanFormDuzeni, Long> {

    Optional<OzelAlanFormDuzeni> findBySirketIdAndVarlikTuru(Long sirketId, String varlikTuru);

    long countBySirketId(Long sirketId);
}
