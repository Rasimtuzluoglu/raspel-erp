package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.IslemOnayTalebi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IslemOnayTalebiRepository extends JpaRepository<IslemOnayTalebi, Long> {
    List<IslemOnayTalebi> findTop200BySirketIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId);
    List<IslemOnayTalebi> findTop200BySirketIdAndDurumOrderByOlusturmaTarihiDescIdDesc(Long sirketId, String durum);
    List<IslemOnayTalebi> findBySirketIdAndIslemKoduAndDurum(Long sirketId, String islemKodu, String durum);
    Optional<IslemOnayTalebi> findByIdAndSirketId(Long id, Long sirketId);
}
