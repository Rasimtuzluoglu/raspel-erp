package com.raspel.erp.repository.destek;

import com.raspel.erp.entity.destek.CanliAyar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CanliAyarRepository extends JpaRepository<CanliAyar, Long> {
    Optional<CanliAyar> findBySirketId(Long sirketId);
    Optional<CanliAyar> findByWidgetAnahtari(String widgetAnahtari);
    Optional<CanliAyar> findByWidgetAnahtariAndAktifTrue(String widgetAnahtari);
}
