package com.repair.repairs.dao;

import com.repair.core.enums.EtatReparation;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.OneToMany;
import javax.persistence.PrePersist;
import javax.persistence.Table;

@Entity
@Table(name = "reparations")
public class Reparation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "code_reparation", nullable = false, unique = true, length = 30)
	private String codeReparation;

	@Column(name = "nom_client", nullable = false, length = 120)
	private String nomClient;

	@Column(name = "tel_client", nullable = false, length = 30)
	private String telClient;

	@Column(name = "montant_total", nullable = false, precision = 12, scale = 2)
	private BigDecimal montantTotal = BigDecimal.ZERO;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal avance = BigDecimal.ZERO;

	@Column(name = "solde_encaisse", nullable = false, precision = 12, scale = 2)
	private BigDecimal soldeEncaisse = BigDecimal.ZERO;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal restant = BigDecimal.ZERO;

	@Enumerated(EnumType.STRING)
	@Column(name = "etat_global", nullable = false, length = 20)
	private EtatReparation etatGlobal = EtatReparation.EN_COURS;

	@Column(name = "date_creation", nullable = false)
	private LocalDateTime dateCreation;

	@Column(name = "reparateur_id")
	private Long reparateurId;

	@OneToMany(mappedBy = "reparation", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Appareil> appareils = new ArrayList<>();

	public Reparation() {
	}

	@PrePersist
	protected void onCreate() {
		if (dateCreation == null) {
			dateCreation = LocalDateTime.now();
		}
	}

	public void addAppareil(Appareil appareil) {
		appareils.add(appareil);
		appareil.setReparation(this);
	}

	public void removeAppareil(Appareil appareil) {
		appareils.remove(appareil);
		appareil.setReparation(null);
	}

	public Long getId() {
		return id;
	}

	public String getCodeReparation() {
		return codeReparation;
	}

	public void setCodeReparation(String codeReparation) {
		this.codeReparation = codeReparation;
	}

	public String getNomClient() {
		return nomClient;
	}

	public void setNomClient(String nomClient) {
		this.nomClient = nomClient;
	}

	public String getTelClient() {
		return telClient;
	}

	public void setTelClient(String telClient) {
		this.telClient = telClient;
	}

	public BigDecimal getMontantTotal() {
		return montantTotal;
	}

	public void setMontantTotal(BigDecimal montantTotal) {
		this.montantTotal = montantTotal != null ? montantTotal : BigDecimal.ZERO;
	}

	public BigDecimal getAvance() {
		return avance;
	}

	public void setAvance(BigDecimal avance) {
		this.avance = avance != null ? avance : BigDecimal.ZERO;
	}

	public BigDecimal getSoldeEncaisse() {
		return soldeEncaisse;
	}

	public void setSoldeEncaisse(BigDecimal soldeEncaisse) {
		this.soldeEncaisse = soldeEncaisse != null ? soldeEncaisse : BigDecimal.ZERO;
	}

	public BigDecimal getRestant() {
		return restant;
	}

	public void setRestant(BigDecimal restant) {
		this.restant = restant != null ? restant : BigDecimal.ZERO;
	}

	public EtatReparation getEtatGlobal() {
		return etatGlobal;
	}

	public void setEtatGlobal(EtatReparation etatGlobal) {
		this.etatGlobal = etatGlobal;
	}

	public LocalDateTime getDateCreation() {
		return dateCreation;
	}

	public void setDateCreation(LocalDateTime dateCreation) {
		this.dateCreation = dateCreation;
	}

	public Long getReparateurId() {
		return reparateurId;
	}

	public void setReparateurId(Long reparateurId) {
		this.reparateurId = reparateurId;
	}

	public List<Appareil> getAppareils() {
		return appareils;
	}

	public void setAppareils(List<Appareil> appareils) {
		this.appareils = appareils;
	}
}
