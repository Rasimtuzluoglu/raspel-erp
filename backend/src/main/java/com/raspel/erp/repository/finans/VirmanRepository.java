package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.Virman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VirmanRepository extends JpaRepository<Virman, Long>, JpaSpecificationExecutor<Virman> {

    Optional<Virman> findBySirketIdAndReferansTipAndReferansId(Long sirketId, String referansTip, Long referansId);

    Optional<Virman> findByIdAndSirketId(Long id, Long sirketId);

    List<Virman> findBySirketId(Long sirketId);
}
