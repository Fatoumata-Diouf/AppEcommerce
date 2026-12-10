package sn.isi.iaservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DescriptionDTO {

    private Long produitId;

    private String texte;

    private String modele;
}
