package com.raspel.erp.dto.sistem;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SohbetBaglantilariDTO {
    @Builder.Default
    private List<SohbetGorevDTO> gorevler = new ArrayList<>();
    @Builder.Default
    private List<SohbetHatirlaticiDTO> hatirlaticilar = new ArrayList<>();
}
