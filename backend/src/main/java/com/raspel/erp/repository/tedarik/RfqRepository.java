package com.raspel.erp.repository.tedarik;

import com.raspel.erp.entity.tedarik.Rfq;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RfqRepository extends JpaRepository<Rfq, Long>, JpaSpecificationExecutor<Rfq> {

    Optional<Rfq> findByIdAndSirketId(Long id, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    @Query("SELECT r.rfqNo FROM Rfq r WHERE r.sirketId = :sirketId AND r.rfqNo LIKE CONCAT(:prefix, '%')")
    List<String> findRfqNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
