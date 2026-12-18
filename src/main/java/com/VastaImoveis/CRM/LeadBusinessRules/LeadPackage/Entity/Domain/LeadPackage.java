package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.Domain;

import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Entity.Domain.Lead;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.LeadPackageParticipant;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(
        name = "lead_pasta_documentos",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_lead_package_lead",
                        columnNames = "lead_id"
                )
        }
)
public class LeadPackage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "nome_lead", nullable = false)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "perfil_lead")
    private Perfil perfil;

    @Column(name = "empreendimento_interesse")
    private String empreendimento;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lead_id", nullable = false, unique = true)
    private Lead lead;

    @OneToMany(
            mappedBy = "leadPackage",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<LeadPackageParticipant> participants = new ArrayList<>();

    public LeadPackage() {
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public void setPerfil(Perfil perfil) {
        this.perfil = perfil;
    }

    public String getEmpreendimento() {
        return empreendimento;
    }

    public void setEmpreendimento(String empreendimento) {
        this.empreendimento = empreendimento;
    }

    public Lead getLead() {
        return lead;
    }

    public void setLead(Lead lead) {
        this.lead = lead;
    }

    public List<LeadPackageParticipant> getParticipants() {
        return participants;
    }

    public void addParticipant(LeadPackageParticipant participant) {
        participants.add(participant);
        participant.setLeadPackage(this);
    }

    public void removeParticipant(LeadPackageParticipant participant) {
        participants.remove(participant);
        participant.setLeadPackage(null);
    }
}