package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.IslemOnayAdimi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface IslemOnayAdimiRepository extends JpaRepository<IslemOnayAdimi, Long> {
    List<IslemOnayAdimi> findByTalepIdOrderByAdimNoAscIdAsc(Long talepId);
    List<IslemOnayAdimi> findByTalepIdInOrderByTalepIdAscAdimNoAsc(Collection<Long> talepIds);
    List<IslemOnayAdimi> findByOnaylayiciKullaniciIdAndDurumOrderByIdAsc(Long onaylayiciKullaniciId, String durum);
    void deleteByTalepId(Long talepId);
}
