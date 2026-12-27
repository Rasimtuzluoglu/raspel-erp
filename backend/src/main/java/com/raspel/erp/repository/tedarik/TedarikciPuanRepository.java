package com.raspel.erp.repository.tedarik;

import com.raspel.erp.entity.tedarik.TedarikciPuan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TedarikciPuanRepository extends JpaRepository<TedarikciPuan, Long> {

    Page<TedarikciPuan> findBySirketId(Long sirketId, Pageable pageable);

    Page<TedarikciPuan> findBySirketIdAndCariId(Long sirketId, Long cariId, Pageable pageable);

    List<TedarikciPuan> findBySirketId(Long sirketId);
}
