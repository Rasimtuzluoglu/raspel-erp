package com.raspel.erp.repository.isealim;

import com.raspel.erp.entity.isealim.Mulakat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MulakatRepository extends JpaRepository<Mulakat, Long> {

    Optional<Mulakat> findByIdAndSirketId(Long id, Long sirketId);

    List<Mulakat> findByBasvuruIdAndSirketIdOrderByPlanlananTarihAscIdAsc(Long basvuruId, Long sirketId);

    List<Mulakat> findByBasvuruIdInAndSirketId(List<Long> basvuruIdler, Long sirketId);

    void deleteByBasvuruIdAndSirketId(Long basvuruId, Long sirketId);

    long countBySirketId(Long sirketId);

    long countByBasvuruIdAndSirketId(Long basvuruId, Long sirketId);
}
