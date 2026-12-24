package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.YedekKaydi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface YedekKaydiRepository extends JpaRepository<YedekKaydi, Long> {
    List<YedekKaydi> findTop100ByOrderByBaslangicTarihiDescIdDesc();
}
