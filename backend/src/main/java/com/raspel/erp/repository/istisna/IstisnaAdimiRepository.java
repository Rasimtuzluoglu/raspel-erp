package com.raspel.erp.repository.istisna;

import com.raspel.erp.entity.istisna.IstisnaAdimi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IstisnaAdimiRepository extends JpaRepository<IstisnaAdimi, Long> {
    List<IstisnaAdimi> findByIstisnaIdOrderBySiraAscIdAsc(Long istisnaId);
    Optional<IstisnaAdimi> findByIdAndIstisnaId(Long id, Long istisnaId);
    void deleteByIstisnaId(Long istisnaId);
}
