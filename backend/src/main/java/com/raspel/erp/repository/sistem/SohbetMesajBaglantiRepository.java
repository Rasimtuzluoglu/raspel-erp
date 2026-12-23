package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.SohbetMesajBaglanti;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SohbetMesajBaglantiRepository extends JpaRepository<SohbetMesajBaglanti, Long> {
    List<SohbetMesajBaglanti> findBySirketIdAndOdaIdIsNullOrderByOlusturmaTarihiAsc(Long sirketId);

    List<SohbetMesajBaglanti> findBySirketIdAndOdaIdOrderByOlusturmaTarihiAsc(Long sirketId, Long odaId);

    List<SohbetMesajBaglanti> findByMesajIdOrderByOlusturmaTarihiAsc(Long mesajId);

    Optional<SohbetMesajBaglanti> findFirstBySirketIdAndTurAndHedefIdOrderByIdDesc(
            Long sirketId, String tur, Long hedefId);

    void deleteByMesajId(Long mesajId);

    void deleteByOdaId(Long odaId);
}
