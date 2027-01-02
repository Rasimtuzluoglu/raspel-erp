package com.raspel.erp.repository.ik;

import com.raspel.erp.entity.ik.ResmiIkBildirim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResmiIkBildirimRepository extends JpaRepository<ResmiIkBildirim, Long> {

    List<ResmiIkBildirim> findBySirketIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId);

    Optional<ResmiIkBildirim> findByIdAndSirketId(Long id, Long sirketId);

    boolean existsBySirketIdAndPersonelIdAndTur(Long sirketId, Long personelId, String tur);

    List<ResmiIkBildirim> findBySirketIdAndTurAndDonemAndAltTur(
            Long sirketId, String tur, String donem, String altTur);
}
