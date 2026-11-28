package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.AnomaliAtama;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnomaliAtamaRepository extends JpaRepository<AnomaliAtama, Long> {

    List<AnomaliAtama> findBySirketId(Long sirketId);

    Optional<AnomaliAtama> findBySirketIdAndAnahtar(Long sirketId, String anahtar);

    void deleteBySirketIdAndAnahtar(Long sirketId, String anahtar);
}
