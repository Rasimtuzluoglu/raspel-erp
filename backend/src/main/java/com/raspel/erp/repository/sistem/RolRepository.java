package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.Rol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Rol erişimi.
 *
 * <p>Roller tenant kapsamlıdır (V191): {@code sirketId == null} şablon rol,
 * dolu ise kiracıya ait roldür. Eski {@code findByAd(String)} <b>kaldırıldı</b>:
 * aynı ad birden fazla kiracıda bulunabildiği için bu sorgu
 * {@code IncorrectResultSizeDataAccessException} üretiyordu. Yerine açık
 * kapsamlı sorgular kullanılmalıdır.
 */
@Repository
public interface RolRepository extends JpaRepository<Rol, Long> {

    Optional<Rol> findByAdAndSirketId(String ad, Long sirketId);

    Optional<Rol> findByAdAndSirketIdIsNull(String ad);

    List<Rol> findBySirketId(Long sirketId);

    List<Rol> findBySirketIdIsNull();

    boolean existsBySirketIdAndAd(Long sirketId, String ad);

    long countBySirketId(Long sirketId);
}
