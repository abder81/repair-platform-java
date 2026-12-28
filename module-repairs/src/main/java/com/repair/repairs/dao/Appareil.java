package com.repair.repairs.dao;

import com.repair.core.enums.EtatReparation;
import java.math.BigDecimal;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

@Entity
@Table(name = "appareils")
public class Appareil {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 50)
	private String type;

	@Column(nullable = false, length = 80)
	private String marque;

	@Column(nullable = false, length = 255)
	private String panne;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal prix = BigDecimal.ZERO;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private EtatReparation etat = EtatReparation.EN_COURS;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "reparation_id", nullable = false)
	private Reparation reparation;

	public Appareil() {
	}

	public Appareil(String type, String marque, String panne, BigDecimal prix, EtatReparation etat) {
		this.type = type;
		this.marque = marque;
		this.panne = panne;
		this.prix = prix != null ? prix : BigDecimal.ZERO;
		this.etat = etat != null ? etat : EtatReparation.EN_COURS;
	}

	public Long getId() {
		return id;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public String getMarque() {
		return marque;
	}

	public void setMarque(String marque) {
		this.marque = marque;
	}

	public String getPanne() {
		return panne;
	}

	public void setPanne(String panne) {
		this.panne = panne;
	}

	public BigDecimal getPrix() {
		return prix;
	}

	public void setPrix(BigDecimal prix) {
		this.prix = prix != null ? prix : BigDecimal.ZERO;
	}

	public EtatReparation getEtat() {
		return etat;
	}

	public void setEtat(EtatReparation etat) {
		this.etat = etat;
	}

	public Reparation getReparation() {
		return reparation;
	}

	public void setReparation(Reparation reparation) {
		this.reparation = reparation;
	}
}
