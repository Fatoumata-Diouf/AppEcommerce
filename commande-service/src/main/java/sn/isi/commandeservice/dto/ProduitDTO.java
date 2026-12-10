package sn.isi.commandeservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProduitDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long id;

    private String nom;

    private String description;

    private Double prix;
}

