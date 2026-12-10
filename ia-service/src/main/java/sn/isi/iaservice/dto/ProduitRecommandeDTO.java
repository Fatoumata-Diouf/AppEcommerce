package sn.isi.iaservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProduitRecommandeDTO {

    private Long id;

    private String nom;

    private String raison;
}
