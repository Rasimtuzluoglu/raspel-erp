package com.raspel.erp.repository.ebelge;

import com.raspel.erp.entity.ebelge.EBelgeAyar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EBelgeAyarRepository extends JpaRepository<EBelgeAyar, Long> {

    Optional<EBelgeAyar> findBySirketId(Long sirketId);
}
