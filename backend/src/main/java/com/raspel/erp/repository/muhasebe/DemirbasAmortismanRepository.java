package com.raspel.erp.repository.muhasebe;

import com.raspel.erp.entity.muhasebe.DemirbasAmortisman;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DemirbasAmortismanRepository extends JpaRepository<DemirbasAmortisman, Long> {

    List<DemirbasAmortisman> findByDemirbasIdOrderByYilAscAyAsc(Long demirbasId);

    Optional<DemirbasAmortisman> findByDemirbasIdAndYilAndAy(Long demirbasId, Integer yil, Integer ay);

    boolean existsByDemirbasIdAndYilAndAy(Long demirbasId, Integer yil, Integer ay);

    List<DemirbasAmortisman> findBySirketIdAndYilAndAyOrderByDemirbasIdAsc(Long sirketId, Integer yil, Integer ay);

    List<DemirbasAmortisman> findBySirketIdAndYilOrderByDemirbasIdAscYilAscAyAsc(Long sirketId, Integer yil);

    long countByDemirbasId(Long demirbasId);
}
