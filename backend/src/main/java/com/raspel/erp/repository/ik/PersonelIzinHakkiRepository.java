package com.raspel.erp.repository.ik;

import com.raspel.erp.entity.ik.PersonelIzinHakki;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PersonelIzinHakkiRepository extends JpaRepository<PersonelIzinHakki, Long> {
    Optional<PersonelIzinHakki> findByPersonelIdAndYil(Long personelId, Integer yil);
}
