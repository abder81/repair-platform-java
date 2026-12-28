package com.repair.finance.dao;

import com.repair.core.enums.TypeMouvement;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import javax.persistence.*;

@Entity
@Table(name = "mouvement_caisse")
public class MouvementCaisse {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "caisse_id")
    private Caisse caisse;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_mouvement", nullable = false, length = 20)
    private TypeMouvement typeMouvement;

    @Column(name = "date_mouvement", nullable = false)
    private LocalDateTime dateMouvement;

    @Column(name = "reference_code")
    private String referenceCode;

    protected MouvementCaisse() { }
    public MouvementCaisse(Caisse caisse, BigDecimal montant, TypeMouvement type,
                           LocalDateTime date, String referenceCode) {
        this.caisse = caisse;
        this.montant = montant;
        this.typeMouvement = type;
        this.dateMouvement = date;
        this.referenceCode = referenceCode;
    }

    public Long getId() { return id; }
    public BigDecimal getMontant() { return montant; }
    public TypeMouvement getTypeMouvement() { return typeMouvement; }
    public LocalDateTime getDateMouvement() { return dateMouvement; }
    public String getReferenceCode() { return referenceCode; }
}
