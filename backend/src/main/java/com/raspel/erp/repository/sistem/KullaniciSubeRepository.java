package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.KullaniciSube;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KullaniciSubeRepository extends JpaRepository<KullaniciSube, Long> {
    List<KullaniciSube> findByKullaniciIdOrderByVarsayilanDescIdAsc(Long kullaniciId);

    List<KullaniciSube> findByKullaniciIdAndSirketIdOrderByVarsayilanDescIdAsc(Long kullaniciId, Long sirketId);

    void deleteByKullaniciIdAndSirketId(Long kullaniciId, Long sirketId);
}
