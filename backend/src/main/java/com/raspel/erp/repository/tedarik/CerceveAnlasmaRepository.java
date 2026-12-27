package com.raspel.erp.repository.tedarik;

import com.raspel.erp.entity.tedarik.CerceveAnlasma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CerceveAnlasmaRepository extends JpaRepository<CerceveAnlasma, Long>, JpaSpecificationExecutor<CerceveAnlasma> {

    Optional<CerceveAnlasma> findByIdAndSirketId(Long id, Long sirketId);

    @Query("SELECT c.anlasmaNo FROM CerceveAnlasma c WHERE c.sirketId = :sirketId AND c.anlasmaNo LIKE CONCAT(:prefix, '%')")
    List<String> findAnlasmaNoByPrefix(@Param("prefix") String prefix, @Param("sirketId") Long sirketId);
}
