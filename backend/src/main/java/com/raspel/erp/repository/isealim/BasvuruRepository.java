package com.raspel.erp.repository.isealim;

import com.raspel.erp.entity.isealim.Basvuru;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BasvuruRepository extends JpaRepository<Basvuru, Long>, JpaSpecificationExecutor<Basvuru> {

    Optional<Basvuru> findByIdAndSirketId(Long id, Long sirketId);

    List<Basvuru> findByIlanIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(Long ilanId, Long sirketId);

    long countBySirketId(Long sirketId);

    long countBySirketIdAndDurum(Long sirketId, String durum);

    long countByIlanIdAndSirketId(Long ilanId, Long sirketId);

    long countByIlanIdAndSirketIdAndDurum(Long ilanId, Long sirketId, String durum);

    boolean existsByIlanIdAndSirketId(Long ilanId, Long sirketId);
}
