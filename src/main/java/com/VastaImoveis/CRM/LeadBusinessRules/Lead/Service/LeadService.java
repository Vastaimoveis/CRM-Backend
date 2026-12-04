package com.VastaImoveis.CRM.LeadBusinessRules.Lead.Service;

import com.VastaImoveis.CRM.Exception.BusinessException;
import com.VastaImoveis.CRM.Exception.ErrorCode;
import com.VastaImoveis.CRM.LeadBusinessRules.FollowUp.Service.FollowUpService;
import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Entity.Domain.Lead;
import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Entity.Domain.StatusLead;
import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Entity.dto.*;
import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Repository.LeadRepository;
import com.VastaImoveis.CRM.LeadBusinessRules.Lead.mapper.LeadMapper;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadNotes.repository.LeadNoteRepository;
import com.VastaImoveis.CRM.UserBusinessRules.Permissions.Entity.Domain.PermissionName;
import com.VastaImoveis.CRM.UserBusinessRules.Users.Repository.UserRepository;
import com.VastaImoveis.CRM.shared.utils.SecurityUtils;
import com.VastaImoveis.CRM.UserBusinessRules.Users.Entity.Domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class LeadService {

    private final LeadRepository repository;
    private final LeadNoteRepository leadNoteRepository;
    private final UserRepository userRepository;
    private final FollowUpService followUpService;

    public LeadService(
            LeadRepository repository,
            LeadNoteRepository leadNoteRepository,
            UserRepository userRepository,
            FollowUpService followUpService
    ) {
        this.repository = repository;
        this.leadNoteRepository = leadNoteRepository;
        this.userRepository = userRepository;
        this.followUpService = followUpService;
    }

    @Transactional
    public LeadResponseDTO create(LeadRequestDTO dto) {

        // 1. Validar duplicidade de email
        if (dto.getEmail() != null && !dto.getEmail().isBlank()) {
            if (repository.existsByEmail(dto.getEmail())) {
                throw new BusinessException(
                        "Este email já está cadastrado.",
                        ErrorCode.LEAD_EMAIL_DUPLICATE
                );
            }
        }


        // 2. Validar duplicidade de telefone
        if (repository.existsByTelefone(dto.getTelefone())) {
            Lead leadBuscado = repository.findByTelefone(dto.getTelefone())
                    .orElseThrow(() ->
                            new BusinessException("Telefone já cadastrado mas lead não encontrado, chamar gerente"));
            User currentUser = SecurityUtils.getCurrentUser();

            if (leadBuscado.getUser().equals(currentUser)) {
                throw new BusinessException(
                        "Este telefone já está cadastrado no seu CRM.",
                        ErrorCode.LEAD_PHONE_DUPLICATE
                );
            } else {
                throw new BusinessException(
                        "Este telefone já está cadastrado, Chamar gerente.",
                        ErrorCode.LEAD_PHONE_DUPLICATE
                );
            }
        }

        // 3. Identificar usuário autenticado
        User currentUser = SecurityUtils.getCurrentUser();

        if (currentUser == null) {
            throw new BusinessException(
                    "Não foi possível identificar o usuário autenticado.",
                    ErrorCode.AUTH_USER_NOT_FOUND,
                    HttpStatus.UNAUTHORIZED
            );
        }

        // 4. Atribuição padrão
        User responsibleUser = currentUser;

        // 5. Atribuição manual
        if (dto.getUserId() != null) {

            if (!currentUser.hasPermission(PermissionName.LEAD_ASSIGN)) {
                throw new BusinessException(
                        "Você não possui permissão para atribuir leads.",
                        ErrorCode.LEAD_ASSIGN_FORBIDDEN,
                        HttpStatus.FORBIDDEN
                );
            }

            User selectedUser = userRepository
                    .findById(dto.getUserId())
                    .orElseThrow(() ->
                            new BusinessException(
                                    "O corretor selecionado não foi encontrado.",
                                    ErrorCode.LEAD_CORRETOR_NOT_FOUND,
                                    HttpStatus.NOT_FOUND
                            )
                    );

            if (!"CORRETOR".equals(selectedUser.getRole().getName())) {
                throw new BusinessException(
                        "O usuário selecionado não é um corretor.",
                        ErrorCode.LEAD_USER_NOT_CORRETOR
                );
            }

            responsibleUser = selectedUser;
        }

        // 6. Criar Lead
        Lead lead = LeadMapper.toEntity(dto);

        lead.setUser(responsibleUser);

        Lead saved = repository.save(lead);
        followUpService.createInitialFollowUp(saved);

        return LeadMapper.toDTO(saved);
    }

    public Page<LeadResponseDTO> findAllWithPage(Pageable pageable) {

        User user = SecurityUtils.getCurrentUser();

        if (user.getRole().getName().equals("GERENTE")) {
            Page<Lead> page = repository.findAll(pageable);
            List<UUID> leadIds = page.getContent()
                    .stream().map(Lead::getId).toList();
            Set<UUID> leadsWithNotes = new HashSet<>(leadNoteRepository.findLeadIdsWithNotes(leadIds));
            return page.map(lead -> {
                LeadResponseDTO dto = LeadMapper.toDTO(lead);
                dto.setHasNotes(leadsWithNotes.contains(lead.getId()));
                return dto;
            });
        }
        Page<Lead> page = repository.findByUser(user, pageable);
        List<UUID> leadIds = page.getContent()
                .stream().map(Lead::getId).toList();
        Set<UUID> leadsWithNotes = new HashSet<>(leadNoteRepository.findLeadIdsWithNotes(leadIds));
        return page.map(lead -> {
            LeadResponseDTO dto = LeadMapper.toDTO(lead);
            dto.setHasNotes(leadsWithNotes.contains(lead.getId()));
            return dto;
        });
    }

    ;

    public Page<LeadResponseDTO> findByStatus(Pageable pageable, StatusLead status) {
        User user = SecurityUtils.getCurrentUser();

        if (!user.hasPermission(PermissionName.LEAD_ASSIGN)) {
            throw new BusinessException("Você não tem acesso a essa chamada");
        }
        Page<Lead> page = repository.findByStatus(status, pageable);
        List<UUID> leadIds = page.getContent()
                .stream().map(Lead::getId).toList();
        Set<UUID> leadsWithNotes = new HashSet<>(leadNoteRepository.findLeadIdsWithNotes(leadIds));
        return page.map(lead -> {
            LeadResponseDTO dto = LeadMapper.toDTO(lead);
            dto.setHasNotes(leadsWithNotes.contains(lead.getId()));
            return dto;
        });
    }

    public Page<LeadResponseDTO> findAllNotEncerrado(Pageable pageable) {
        Page<Lead> page = repository.findByStatusNot(StatusLead.ENCERRADO, pageable);
        List<UUID> leadIds = page.getContent()
                .stream().map(Lead::getId).toList();
        Set<UUID> leadsWithNotes = new HashSet<>(leadNoteRepository.findLeadIdsWithNotes(leadIds));
        return page.map(lead -> {
            LeadResponseDTO dto = LeadMapper.toDTO(lead);
            dto.setHasNotes(leadsWithNotes.contains(lead.getId()));
            return dto;
        });
    }

    public Page<LeadResponseDTO> findAllNotEncerradoByUser(UUID userId, Pageable pageable) {
        Page<Lead> page = repository.findByStatusNotAndUser_Id(
                StatusLead.ENCERRADO,
                userId,
                pageable
        );

        List<UUID> leadIds = page.getContent()
                .stream()
                .map(Lead::getId)
                .toList();

        Set<UUID> leadsWithNotes = new HashSet<>(
                leadNoteRepository.findLeadIdsWithNotes(leadIds)
        );

        return page.map(lead -> {
            LeadResponseDTO dto = LeadMapper.toDTO(lead);
            dto.setHasNotes(leadsWithNotes.contains(lead.getId()));
            return dto;
        });
    }

    public Page<LeadResponseDTO> filter(
            String search,
            StatusLead status,
            UUID userId,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    ) {
        LocalDateTime start =
                startDate != null
                        ? startDate.atStartOfDay()
                        : LocalDateTime.of(1900, 1, 1, 0, 0);

        LocalDateTime end =
                endDate != null
                        ? endDate.plusDays(1).atStartOfDay()
                        : LocalDateTime.of(2999, 12, 31, 23, 59);


        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException("Usuário autenticado não encontrado");
        }

        boolean canViewAllLeads = currentUser.getRole()
                .getPermissions()
                .stream()
                .anyMatch(permission ->
                        permission.getName() == PermissionName.LEAD_ASSIGN
                );

        UUID effectiveUserId = canViewAllLeads
                ? userId
                : currentUser.getId();
        Page<Lead> page = repository
                .filter(search, status, effectiveUserId, start, end, pageable);
        List<UUID> listIds = page.getContent()
                .stream()
                .map(Lead::getId)
                .toList();
        Set<UUID> leadsWithNotes =
                new HashSet<>(leadNoteRepository.findLeadIdsWithNotes(listIds));

        return page.map(lead -> {
                    LeadResponseDTO dto = LeadMapper.toDTO(lead);
                    dto.setHasNotes(
                            leadsWithNotes.contains(lead.getId())
                    );
                    return dto;
                }
        );
    }

    public List<LeadResponseDTO> findOportunidades(UUID id) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Usuário não encontrado em findOportunidades"));
        List<StatusLead> statusPermitidos = List.of(
                StatusLead.ATENDIMENTO,
                StatusLead.AGUARDANDO,
                StatusLead.VISITA,
                StatusLead.NEGOCIACAO,
                StatusLead.VENDA
        );

        List<Lead> leads;

        if (user.getRole().getName().equals("GERENTE") || user.getRole().getName().equals("ADMIN")) {
            leads = repository.findByStatusIn(statusPermitidos);
        } else {
            leads = repository.findByStatusInAndUserId(
                    statusPermitidos,
                    user.getId()
            );
        }

        return leads.stream()
                .map(LeadMapper::toDTO)
                .toList();
    }

    public Page<LeadResponseDTO> findBySearch(Pageable pageable, String search) {
        return repository.search(search, pageable).map(LeadMapper::toDTO);
    }

    public List<LeadResponseDTO> findAllByUserIdList(UUID id) {
        return repository.findByUserId(id).stream().map(LeadMapper::toDTO).toList();
    }

    public Page<LeadResponseDTO> findAllByUser(UUID userId, Pageable pageable) {
        User user = SecurityUtils.getCurrentUser();
        if (!user.getRole().getName().equals("GERENTE") || !user.getRole().getName().equals("ADMIN")) {
            throw new BusinessException("Você não tem permissão para essa chamada");
        }
        return repository.findByUserId(userId, pageable).map(LeadMapper::toDTO);
    }

    public LeadResponseDTO findById(UUID id) {
        User user = SecurityUtils.getCurrentUser();
        Lead lead = repository.findById(id)
                .orElseThrow(() -> new BusinessException("Lead não encontrado"));
        if (user.getRole().getName().equals("CORRETOR") &&
                !lead.getUser().getId().equals(user.getId())) {
            throw new BusinessException("Você não pode acessar este lead");
        }

        return LeadMapper.toDTO(lead);

    }

    public LeadResponseDTO update(UUID id, LeadRequestDTO dto) {

        User user = SecurityUtils.getCurrentUser();

        Lead lead = repository.findById(id)
                .orElseThrow(() -> new BusinessException("Lead não encontrado"));

        if (user.getRole().getName().equals("CORRETOR") &&
                !lead.getUser().getId().equals(user.getId())) {
            throw new BusinessException("Você não pode editar este Lead");
        }

        String telefoneAtual = lead.getTelefone();
        String emailAtual = lead.getEmail();

        boolean podeEditarTelefone =
                user.hasPermission(PermissionName.LEAD_EDIT_PHONE);

        // Validação de e-mail
        if (!Objects.equals(emailAtual, dto.getEmail())
                && dto.getEmail() != null
                && repository.existsByEmail(dto.getEmail())) {
            throw new BusinessException("Email já cadastrado");
        }

        // Validação de telefone somente para quem pode alterá-lo
        if (podeEditarTelefone
                && !Objects.equals(telefoneAtual, dto.getTelefone())
                && dto.getTelefone() != null
                && repository.existsByTelefone(dto.getTelefone())) {
            throw new BusinessException("Telefone já cadastrado");
        }

        Lead updated = LeadMapper.updateEntity(lead, dto);

        // Preserva o telefone para usuários sem permissão
        if (!podeEditarTelefone) {
            updated.setTelefone(telefoneAtual);
        }

        Lead saved = repository.save(updated);

        return LeadMapper.toDTO(saved);
    }
    
    public LeadResponseDTO patchLeadStatus(UUID id, StatusLead status) {
        Lead lead = repository.findById(id)
                .orElseThrow(() -> new BusinessException("Lead não encontrado em patch Status"));
        lead.setStatus(status);
        Lead patched = repository.save(lead);
        return LeadMapper.toDTO(patched);
    }


    public LeadResponseDTO patchLeadCorretor(
            UUID leadId,
            UUID userId
    ) {

        User currentUser = SecurityUtils.getCurrentUser();

        if (currentUser == null ||
                !currentUser.hasPermission(PermissionName.LEAD_ASSIGN)) {

            throw new BusinessException(
                    "Você não possui permissão para atribuir Leads"
            );
        }

        Lead lead = repository.findById(leadId)
                .orElseThrow(() ->
                        new BusinessException("Lead não encontrado")
                );

        User selectedUser = userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessException("Corretor não encontrado")
                );

        if (!"CORRETOR".equals(selectedUser.getRole().getName())) {
            throw new BusinessException(
                    "O usuário selecionado não é um corretor"
            );
        }

        lead.setUser(selectedUser);

        Lead patched = repository.save(lead);

        return LeadMapper.toDTO(patched);
    }


    public void delete(UUID id) {
        User user = SecurityUtils.getCurrentUser();

        if (user.getRole().getName().equals("CORRETOR")) {
            throw new BusinessException("Apenas gerentes podem deletar leads");
        }

        Lead lead = repository.findById(id)
                .orElseThrow(() -> new BusinessException("Lead não encontrado"));


        repository.delete(lead);
    }


    public LeadDashboardDTO getDashboard(UUID id) {

        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("User não encontrado no dashboard"));
        ;

        boolean isGerente = user.getRole().getName().equals("GERENTE") || user.getRole().getName().equals("ADMIN");
        // 👇 null = todos os leads
        List<StatusCount> result = repository.countByStatus(isGerente ? null : user);

        Map<String, Long> porStatus = new HashMap<>();
        long total = 0;

        for (StatusCount row : result) {
            porStatus.put(row.getStatus().name(), row.getCount());
            total += row.getCount();
        }

        return new LeadDashboardDTO(total, porStatus);
    }

    public LeadDashboardDTO getDashboardByUser(UUID userId) {

        User user = SecurityUtils.getCurrentUser();

        boolean isGerente = user.getRole().getName().equals("GERENTE") || user.getRole().getName().equals("ADMIN");

        // 👇 null = todos os leads
        List<StatusCount> result = repository.countByStatusByUser(userId);

        Map<String, Long> porStatus = new HashMap<>();
        long total = 0;

        for (StatusCount row : result) {
            porStatus.put(row.getStatus().name(), row.getCount());
            total += row.getCount();
        }

        return new LeadDashboardDTO(total, porStatus);
    }

    public List<LeadPorCorretorCount> buscarLeadsPorCorretor(
            LocalDate startDate,
            LocalDate endDate,
            UUID userId
    ) {
        User currentUser = SecurityUtils.getCurrentUser();

        if (currentUser == null) {
            throw new BusinessException(
                    "Usuário autenticado não encontrado"
            );
        }

        boolean isManager =
                "GERENTE".equals(currentUser.getRole().getName()) ||
                        "ADMIN".equals(currentUser.getRole().getName());

        // Corretor só pode consultar os próprios leads.
        UUID effectiveUserId = isManager
                ? userId
                : currentUser.getId();

        // Datas padrão: início e fim do mês atual.
        LocalDate hoje = LocalDate.now();

        LocalDate inicio = startDate != null
                ? startDate
                : hoje.withDayOfMonth(1);

        LocalDate fim = endDate != null
                ? endDate
                : hoje;

        if (inicio.isAfter(fim)) {
            throw new BusinessException(
                    "A data inicial não pode ser posterior à data final"
            );
        }

        LocalDateTime inicioDateTime = inicio.atStartOfDay();

        LocalDateTime fimDateTime = fim
                .plusDays(1)
                .atStartOfDay();

        return repository.countLeadsByCorretorAndCreatedAt(
                inicioDateTime,
                fimDateTime,
                effectiveUserId
        );
    }

}
