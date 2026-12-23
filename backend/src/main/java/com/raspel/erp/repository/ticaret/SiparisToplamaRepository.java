package com.raspel.erp.repository.ticaret;

import com.raspel.erp.entity.ticaret.SiparisToplama;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SiparisToplamaRepository extends JpaRepository<SiparisToplama, Long> {
    List<SiparisToplama> findBySirketIdOrderByOlusturmaTarihiDesc(Long sirketId);
    List<SiparisToplama> findBySirketIdAndDurumInOrderByOlusturmaTarihiDesc(
            Long sirketId, Collection<String> durumlar);
    List<SiparisToplama> findBySirketIdAndSiparisIdOrderByOlusturmaTarihiDesc(Long sirketId, Long siparisId);
    Optional<SiparisToplama> findByIdAndSirketId(Long id, Long sirketId);
}
