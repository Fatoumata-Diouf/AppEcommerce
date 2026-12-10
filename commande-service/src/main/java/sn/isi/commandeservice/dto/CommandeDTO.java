package sn.isi.commandeservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CommandeDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long clientId;

    private Long produitId;

    private Integer quantite;

    private Double montant;

    private ClientDTO client;

    private ProduitDTO produit;
}
