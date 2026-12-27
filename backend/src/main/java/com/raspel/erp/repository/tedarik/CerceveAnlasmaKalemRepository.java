package com.raspel.erp.repository.tedarik;

import com.raspel.erp.entity.tedarik.CerceveAnlasmaKalem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface CerceveAnlasmaKalemRepository extends JpaRepository<CerceveAnlasmaKalem, Long> {

    List<CerceveAnlasmaKalem> findByAnlasmaIdOrderByIdAsc(Long anlasmaId);

    List<CerceveAnlasmaKalem> findByAnlasmaIdIn(Collection<Long> anlasmaIds);

    Optional<CerceveAnlasmaKalem> findByIdAndAnlasmaIdAndSirketId(Long id, Long anlasmaId, Long sirketId);
}
