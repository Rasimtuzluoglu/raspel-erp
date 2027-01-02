package com.raspel.erp.repository.sistem;

import com.raspel.erp.entity.sistem.SahaKonum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SahaKonumRepository extends JpaRepository<SahaKonum, Long> {

    Optional<SahaKonum> findTop1BySirketIdAndPersonelIdOrderByOlusturmaTarihiDescIdDesc(
            Long sirketId, Long personelId);

    /**
     * Sirketteki her personel icin verilen andan sonraki en son konum kaydi.
     * Postgres'e ozel DISTINCT ON kullanmadan (H2 uyumlu) MAX(id) ile secilir.
     */
    @Query("SELECT k FROM SahaKonum k WHERE k.sirketId = :sirketId AND k.id IN ("
            + "SELECT MAX(k2.id) FROM SahaKonum k2 WHERE k2.sirketId = :sirketId "
            + "AND k2.olusturmaTarihi >= :baslangic GROUP BY k2.personelId)")
    List<SahaKonum> findSonKonumlarBySirketIdSince(
            @Param("sirketId") Long sirketId, @Param("baslangic") LocalDateTime baslangic);

    List<SahaKonum> findBySirketIdAndPersonelIdAndOlusturmaTarihiBetweenOrderByOlusturmaTarihiAscIdAsc(
            Long sirketId, Long personelId, LocalDateTime baslangic, LocalDateTime bitis);

    @Modifying
    @Query("DELETE FROM SahaKonum k WHERE k.olusturmaTarihi < :sinir")
    int deleteByOlusturmaTarihiBefore(@Param("sinir") LocalDateTime sinir);
}
