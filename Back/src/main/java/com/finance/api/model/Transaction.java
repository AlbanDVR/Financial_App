package com.finance.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Représente une transaction en BDD,
 * avec le compte associé, possiblement une catégorie associé, une date, un libellé et un montant
 */
@Entity
@Table(name = "transactions")
@Data
@NoArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "compte_id", nullable = false)
    private Compte compte;

    @ManyToOne
    @JoinColumn(name = "categorie_id", nullable = true)
    private Categorie categorie;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private String libelle;

    @Column(nullable = false)
    private Double montant;

    @Column(nullable = true, length = 500)
    private String note;

    /**
     * Transaction « au black » (cochée à la main, null en base pour les anciennes = non)
     */
    @Column(nullable = true)
    private Boolean black;

    /**
     * Ajoutée à la main (pas par un import) : peut être supprimée (null en base pour les anciennes = non)
     */
    @Column(nullable = true)
    private Boolean manuelle;

    public Boolean getBlack() {
        return Boolean.TRUE.equals(black);
    }

    public Boolean getManuelle() {
        return Boolean.TRUE.equals(manuelle);
    }
}
