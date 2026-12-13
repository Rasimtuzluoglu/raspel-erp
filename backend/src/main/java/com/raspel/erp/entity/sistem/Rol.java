package com.raspel.erp.entity.sistem;

import jakarta.persistence.*;
import lombok.*;
import java.util.HashSet;
import java.util.Set;
import com.raspel.erp.entity.sube.Depo;
import com.raspel.erp.entity.ik.Personel;

/**
 * Rol tanımı.
 *
 * <p>Tenant kapsamı (V191): {@code sirketId == null} satırlar <b>şablon</b>
 * roldür (eski global davranış) ve yeni şirketler için kaynak olarak kullanılır.
 * {@code sirketId != null} satırlar yalnızca o kiracıya aittir; kullanıcı rolü
 * hâlâ {@link Kullanici#getRole()} içindeki <b>ad</b> değeridir.
 */
@Entity
@Table(name = "rol", schema = "sistem",
        uniqueConstraints = @UniqueConstraint(name = "uk_rol_sirket_ad", columnNames = {"sirket_id", "ad"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Rol {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ad", nullable = false, length = 50)
    private String ad; // ADMIN, MUHASEBE, SATIS, DEPO, PERSONEL

    @Column(name = "aciklama", length = 150)
    private String aciklama;

    /**
     * Kiracı kimliği. {@code null} → global şablon rol (tüm şirketler için
     * varsayılan). Dolu → yalnızca o şirkete ait rol. Benzersizlik DB'de kısmi
     * indekslerle sağlanır: {@code (ad) WHERE sirket_id IS NULL} ve
     * {@code (sirket_id, ad) WHERE sirket_id IS NOT NULL}.
     */
    @Column(name = "sirket_id")
    private Long sirketId;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "rol_yetki",
        schema = "sistem",
        joinColumns = @JoinColumn(name = "rol_id"),
        inverseJoinColumns = @JoinColumn(name = "yetki_id")
    )
    @Builder.Default
    private Set<Yetki> yetkiler = new HashSet<>();
}
