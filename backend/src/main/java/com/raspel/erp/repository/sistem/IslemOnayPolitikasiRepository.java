package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.IslemOnayPolitikasi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IslemOnayPolitikasiRepository extends JpaRepository<IslemOnayPolitikasi, Long> {
    List<IslemOnayPolitikasi> findBySirketIdOrderByAdAsc(Long sirketId);
    Optional<IslemOnayPolitikasi> findByIdAndSirketId(Long id, Long sirketId);
    Optional<IslemOnayPolitikasi> findBySirketIdAndIslemKodu(Long sirketId, String islemKodu);
}
