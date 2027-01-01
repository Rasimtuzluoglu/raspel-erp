package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.DosyaYedekAyar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DosyaYedekAyarRepository extends JpaRepository<DosyaYedekAyar, Long> {
}
