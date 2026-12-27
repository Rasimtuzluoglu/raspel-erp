package com.raspel.erp.repository.otomasyon;

import com.raspel.erp.entity.otomasyon.OtomasyonKuralCalismaLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OtomasyonKuralCalismaLogRepository extends JpaRepository<OtomasyonKuralCalismaLog, Long> {

    List<OtomasyonKuralCalismaLog> findByCalismaIdOrderByOlusturmaTarihiAscIdAsc(Long calismaId);
}

