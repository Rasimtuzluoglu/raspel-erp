package com.raspel.erp.repository.pazarlama;

import com.raspel.erp.entity.pazarlama.IletisimIzni;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IletisimIzniRepository extends JpaRepository<IletisimIzni, Long> {
    Optional<IletisimIzni> findBySirketIdAndCariId(Long sirketId, Long cariId);
    List<IletisimIzni> findBySirketId(Long sirketId);
}
