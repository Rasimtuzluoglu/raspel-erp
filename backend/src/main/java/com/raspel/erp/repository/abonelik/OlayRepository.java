package com.raspel.erp.repository.abonelik;

import com.raspel.erp.entity.abonelik.Olay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OlayRepository extends JpaRepository<Olay, Long> {
    List<Olay> findBySirketIdAndAbonelikIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId, Long abonelikId);
}
