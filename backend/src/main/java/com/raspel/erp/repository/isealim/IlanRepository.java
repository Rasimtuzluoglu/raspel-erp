package com.raspel.erp.repository.isealim;

import com.raspel.erp.entity.isealim.Ilan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IlanRepository extends JpaRepository<Ilan, Long>, JpaSpecificationExecutor<Ilan> {

    Optional<Ilan> findByIdAndSirketId(Long id, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    @Query("SELECT i.ilanNo FROM Ilan i WHERE i.sirketId = :sirketId AND i.ilanNo LIKE CONCAT(:prefix, '%')")
    List<String> findIlanNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
