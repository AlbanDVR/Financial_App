package com.finance.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * Représente une catégorie de dépense ou de recette en BDD,
 * avec un budget alloué (facultatif, dépenses uniquement) et une position d'affichage
 */
@Entity
@Table(name = "categories")
@Data
@NoArgsConstructor
public class Categorie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = true)
    private Double budgetMensuel;

    /**
     * Dépense ou recette (null en base pour les catégories créées avant = dépense)
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = true)
    private TypeCategorie type;

    /**
     * Position d'affichage (null pour les catégories créées avant = à la fin)
     */
    @Column(nullable = true)
    private Integer ordre;

    /**
     * Propriétaire (null pour les données créées avant l'authentification, voir InitialisationUtilisateurs)
     */
    @JsonIgnore
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = true)
    private Utilisateur utilisateur;

    public TypeCategorie getType() {
        return type == null ? TypeCategorie.DEPENSE : type;
    }
}