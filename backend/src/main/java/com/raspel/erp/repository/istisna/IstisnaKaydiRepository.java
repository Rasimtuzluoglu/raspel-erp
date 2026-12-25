package com.raspel.erp.repository.istisna;

import com.raspel.erp.entity.istisna.IstisnaKaydi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface IstisnaKaydiRepository extends JpaRepository<IstisnaKaydi, Long>, JpaSpecificationExecutor<IstisnaKaydi> {
    Optional<IstisnaKaydi> findByIdAndSirketId(Long id, Long sirketId);
    Optional<IstisnaKaydi> findBySirketIdAndAcikAnahtar(Long sirketId, String acikAnahtar);
    List<IstisnaKaydi> findBySirketIdAndDurumIn(Long sirketId, Collection<String> durumlar);
    List<IstisnaKaydi> findBySirketIdAndKuralKoduAndKaynakNoAndDurumIn(
            Long sirketId, String kuralKodu, String kaynakNo, Collection<String> durumlar);
    List<IstisnaKaydi> findTop200BySirketIdOrderByOlusturmaTarihiDescIdDesc(Long sirketId);
}
