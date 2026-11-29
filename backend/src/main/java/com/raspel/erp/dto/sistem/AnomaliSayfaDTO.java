package com.raspel.erp.dto.sistem;

import lombok.*;

import java.util.List;

/** Sunucu tarafli anomali sayfasi + global ozet. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnomaliSayfaDTO {
    private List<AnomaliDTO> content;
    private long totalElements;
    private int page;
    private int size;
    private int totalPages;
    private AnomaliOzetDTO ozet;
}
