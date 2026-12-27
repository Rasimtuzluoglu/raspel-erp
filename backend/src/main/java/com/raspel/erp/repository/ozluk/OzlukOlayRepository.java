package com.raspel.erp.repository.ozluk;

import com.raspel.erp.entity.ozluk.OzlukOlay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OzlukOlayRepository extends JpaRepository<OzlukOlay, Long> {

    List<OzlukOlay> findByDosyaIdAndSirketIdOrderByOlusturmaTarihiDescIdDesc(Long dosyaId, Long sirketId);

    void deleteByDosyaIdAndSirketId(Long dosyaId, Long sirketId);
}
