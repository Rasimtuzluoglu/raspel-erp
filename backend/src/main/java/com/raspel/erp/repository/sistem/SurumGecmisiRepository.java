package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.SurumGecmisi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SurumGecmisiRepository extends JpaRepository<SurumGecmisi, Long> {
    List<SurumGecmisi> findTop100ByOrderByYayinTarihiDescIdDesc();
    Optional<SurumGecmisi> findFirstBySurumAndCommitShaOrderByIdDesc(String surum, String commitSha);
}
