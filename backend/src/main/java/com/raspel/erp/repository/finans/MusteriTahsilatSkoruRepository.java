package com.raspel.erp.repository.finans;

import com.raspel.erp.entity.finans.MusteriTahsilatSkoru;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface MusteriTahsilatSkoruRepository extends JpaRepository<MusteriTahsilatSkoru, Long> {
    List<MusteriTahsilatSkoru> findBySirketIdOrderBySkorAsc(Long sirketId);
    Optional<MusteriTahsilatSkoru> findBySirketIdAndCariId(Long sirketId, Long cariId);
}
