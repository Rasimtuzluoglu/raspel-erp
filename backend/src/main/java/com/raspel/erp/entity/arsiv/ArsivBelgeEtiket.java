package com.raspel.erp.entity.arsiv;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "belge_etiket", schema = "arsiv")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArsivBelgeEtiket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "belge_id", nullable = false) private Long belgeId;
    @Column(name = "etiket_id", nullable = false) private Long etiketId;
}
