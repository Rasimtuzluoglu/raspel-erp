package com.raspel.erp.repository.voip;

import com.raspel.erp.entity.voip.VoipOlay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VoipOlayRepository extends JpaRepository<VoipOlay, Long> {

    List<VoipOlay> findBySirketIdAndCagriIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId, Long cagriId);
}
