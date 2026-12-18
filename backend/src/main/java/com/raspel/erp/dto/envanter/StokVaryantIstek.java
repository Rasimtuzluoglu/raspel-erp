package com.raspel.erp.dto.envanter;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StokVaryantIstek {
    @NotEmpty(message = "En az bir varyant girilmelidir")
    @Valid
    private List<StokVaryantKalemDTO> varyantlar;
}
