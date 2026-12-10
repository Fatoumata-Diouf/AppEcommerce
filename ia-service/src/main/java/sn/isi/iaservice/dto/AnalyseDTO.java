package sn.isi.iaservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalyseDTO {

    private Long commandeId;

    private Niveau niveau;

    private String justification;
}
