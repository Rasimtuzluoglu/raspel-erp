package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.PosKampanya;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PosKampanyaRepository extends JpaRepository<PosKampanya, Long> {

    List<PosKampanya> findBySirketIdOrderByOncelikDescIdAsc(Long sirketId);

    List<PosKampanya> findBySirketIdAndAktifTrueOrderByOncelikDescIdAsc(Long sirketId);

    Optional<PosKampanya> findByIdAndSirketId(Long id, Long sirketId);

    Optional<PosKampanya> findBySirketIdAndKuponKoduIgnoreCase(Long sirketId, String kuponKodu);
}
