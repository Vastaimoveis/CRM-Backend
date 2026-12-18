package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain;

import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Entity.Domain.Lead;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Domain.LeadDocument;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.Domain.LeadPackage;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "lead_package_participants",
        indexes = {
                @Index(
                        name = "idx_participants_package",
                        columnList = "lead_package_id"
                )
        }
)
public class LeadPackageParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(length = 14)
    private String cpf;

    @Column(length = 150)
    private String email;

    @Column(length = 20)
    private String telefone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoParticipante tipo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_package_id", nullable = false)
    private LeadPackage leadPackage;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lead_id", unique = true)
    private Lead lead;

    @OneToMany(
            mappedBy = "participant",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<LeadDocument> documents = new ArrayList<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public TipoParticipante getTipo() {
        return tipo;
    }

    public void setTipo(TipoParticipante tipo) {
        this.tipo = tipo;
    }

    public LeadPackage getLeadPackage() {
        return leadPackage;
    }

    public void setLeadPackage(LeadPackage leadPackage) {
        this.leadPackage = leadPackage;
    }

    public Lead getLead() {
        return lead;
    }

    public void setLead(Lead lead) {
        this.lead = lead;
    }

    public List<LeadDocument> getDocuments() {
        return documents;
    }

    public void addDocument(LeadDocument document) {
        documents.add(document);
        document.setParticipant(this);
    }

    public void removeDocument(LeadDocument document) {
        documents.remove(document);
        document.setParticipant(null);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}