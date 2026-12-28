package com.raspel.erp.repository.voip;

import com.raspel.erp.entity.voip.VoipAyar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface VoipAyarRepository extends JpaRepository<VoipAyar, Long> {

    Optional<VoipAyar> findBySirketId(Long sirketId);

    Optional<VoipAyar> findByGelenWebhookAnahtari(String gelenWebhookAnahtari);
}
