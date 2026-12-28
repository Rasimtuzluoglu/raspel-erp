package com.raspel.erp.repository.ebelge;

import com.raspel.erp.entity.ebelge.EBelgeGonderim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EBelgeGonderimRepository extends JpaRepository<EBelgeGonderim, Long>,
        JpaSpecificationExecutor<EBelgeGonderim> {

    List<EBelgeGonderim> findBySirketIdAndBelgeTuruAndBelgeIdOrderByOlusturmaTarihiDescIdDesc(
            Long sirketId, String belgeTuru, Long belgeId);

    long deleteBySirketIdAndBelgeTuruAndBelgeId(Long sirketId, String belgeTuru, Long belgeId);

    long countBySirketIdAndDurum(Long sirketId, String durum);
}
