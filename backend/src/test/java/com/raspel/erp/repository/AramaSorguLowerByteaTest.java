package com.raspel.erp.repository;

import com.raspel.erp.repository.finans.MasrafRepository;
import com.raspel.erp.repository.finans.TaksitRepository;
import com.raspel.erp.repository.ik.MaasBordroRepository;
import com.raspel.erp.repository.ik.PersonelIzinRepository;
import com.raspel.erp.repository.ik.PersonelPuantajRepository;
import com.raspel.erp.repository.ik.VardiyaRepository;
import com.raspel.erp.repository.sistem.AdresDefteriRepository;
import com.raspel.erp.repository.sistem.KitaplikRepository;
import com.raspel.erp.repository.sistem.SifreKasaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JPQL düzeyinde PostgreSQL uyumluluk nöbetçisi.
 *
 * <p>H2, {@code LOWER(CONCAT('%', :q, '%'))} kalıbındaki {@code lower(bytea)}
 * hatasını <b>tolere eder</b>; bu yüzden hata yalnızca PostgreSQL'de çalışma
 * anında ortaya çıkar. Bu test, etkilenen repository'lerin JPQL metnini
 * yansıtma ile okuyup yasaklı kalıbın geri dönmesini ve {@code :q} aramalarının
 * {@code ESCAPE '\\'} direktifini kaybetmesini engeller.
 *
 * <p>Not: JPQL'in gerçekten ayrıştırıldığı/derlendiği doğrulama, test paketindeki
 * {@code @SpringBootTest} bağlamlarının açılışında Spring Data JPA tarafından
 * yapılır (tüm {@code @Query} metotları bootstrap sırasında parse edilir).
 */
class AramaSorguLowerByteaTest {

    private static final List<Class<?>> ARAMA_REPOSITORYLERI = List.of(
            MasrafRepository.class,
            TaksitRepository.class,
            PersonelIzinRepository.class,
            PersonelPuantajRepository.class,
            VardiyaRepository.class,
            MaasBordroRepository.class,
            AdresDefteriRepository.class,
            KitaplikRepository.class,
            SifreKasaRepository.class);

    @Test
    void lowerConcatParametreKalibiKullanilmaz() {
        for (Class<?> repository : ARAMA_REPOSITORYLERI) {
            for (Method method : repository.getDeclaredMethods()) {
                Query query = method.getAnnotation(Query.class);
                if (query == null) {
                    continue;
                }
                String jpql = query.value().toLowerCase(Locale.ROOT);
                assertFalse(jpql.contains("lower(concat('%'"),
                        () -> repository.getSimpleName() + "." + method.getName()
                                + " PostgreSQL'de lower(bytea) veren "
                                + "LOWER(CONCAT('%', :q, '%')) kalibini kullaniyor");
            }
        }
    }

    @Test
    void qAramasiEscapeDirektifiKullanir() {
        assertEscapeKullanir(MasrafRepository.class, "filtrele");
        assertEscapeKullanir(TaksitRepository.class, "planOzetleri");
        assertEscapeKullanir(PersonelIzinRepository.class, "filtrele");
        assertEscapeKullanir(PersonelPuantajRepository.class, "filtrele");
        assertEscapeKullanir(VardiyaRepository.class, "filtrele");
    }

    private void assertEscapeKullanir(Class<?> repository, String methodAdi) {
        Method method = Arrays.stream(repository.getDeclaredMethods())
                .filter(aday -> aday.getName().equals(methodAdi))
                .findFirst()
                .orElseThrow(() -> new AssertionError(
                        repository.getSimpleName() + "." + methodAdi + " bulunamadi"));

        Query query = method.getAnnotation(Query.class);
        assertNotNull(query, repository.getSimpleName() + "." + methodAdi + " @Query icermeli");

        String jpql = query.value();
        assertTrue(jpql.contains("LIKE CAST(:q AS string) ESCAPE '\\'"),
                repository.getSimpleName() + "." + methodAdi
                        + " `LIKE CAST(:q AS string) ESCAPE '\\'` kullanmali");
        assertFalse(jpql.contains("LOWER(CONCAT('%'"),
                repository.getSimpleName() + "." + methodAdi
                        + " parametre uzerinde LOWER(CONCAT(...)) kullanmamali");
    }
}
