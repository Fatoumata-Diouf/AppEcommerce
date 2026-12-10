package sn.isi.iaservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecommandationDTO {

    private Long clientId;

    private List<ProduitRecommandeDTO> produits;

    private Source source;
}

