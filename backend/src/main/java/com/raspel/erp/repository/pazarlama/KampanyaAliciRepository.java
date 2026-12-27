package com.raspel.erp.repository.pazarlama;

import com.raspel.erp.entity.pazarlama.KampanyaAlici;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface KampanyaAliciRepository extends JpaRepository<KampanyaAlici, Long> {
    List<KampanyaAlici> findByKampanyaIdAndSirketIdOrderByIdAsc(Long kampanyaId, Long sirketId);
    Optional<KampanyaAlici> findByToken(String token);
    void deleteByKampanyaIdAndSirketId(Long kampanyaId, Long sirketId);
}
