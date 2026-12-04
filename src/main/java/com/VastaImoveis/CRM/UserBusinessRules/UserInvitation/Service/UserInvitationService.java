
package com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Service;

import com.VastaImoveis.CRM.Exception.BusinessException;
import com.VastaImoveis.CRM.UserBusinessRules.Permissions.Entity.Domain.PermissionName;
import com.VastaImoveis.CRM.UserBusinessRules.Roles.Entity.Domain.Role;
import com.VastaImoveis.CRM.UserBusinessRules.Roles.Repository.RoleRepository;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Domain.InvitationStatus;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Domain.UserInvitation;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Request.ActivateInvitationDTO;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Request.CreateInvitationDTO;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Response.CreateInvitationResponseDTO;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Response.ValidateInvitationResponseDTO;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Mapper.UserInvitationMapper;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Repository.UserInvitationRepository;
import com.VastaImoveis.CRM.UserBusinessRules.Users.Entity.Domain.RoleUsers;
import com.VastaImoveis.CRM.UserBusinessRules.Users.Entity.Domain.User;
import com.VastaImoveis.CRM.UserBusinessRules.Users.Repository.UserRepository;
import com.VastaImoveis.CRM.shared.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;

@Service
public class UserInvitationService {

    private final UserInvitationRepository invitationRepository;
    private final UserRepository userRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public UserInvitationService(
            UserInvitationRepository invitationRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.invitationRepository = invitationRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private String buildInvitationLink(String rawToken) {

        String baseUrl = frontendUrl.replaceAll("/+$", "");

        return baseUrl
                + "/ativar-conta?token="
                + rawToken;
    }

    @Transactional
    public CreateInvitationResponseDTO createInvitation(CreateInvitationDTO dto) {

        // 1. Recupera usuário autenticado
        User usuarioAtual = SecurityUtils.getCurrentUser();

        if (usuarioAtual == null) {
            throw new BusinessException(
                    "Usuário autenticado não encontrado"
            );
        }

        // 2. Valida permissões
        validateInvitationPermission(usuarioAtual);

        // 3. Normaliza e valida o e-mail
        String email = dto.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(
                    "Já existe um usuário cadastrado com esse e-mail"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        // 4. Verifica convite pendente e ainda válido
        boolean invitationExists =
                invitationRepository
                        .existsByEmailIgnoreCaseAndInvitationStatusAndExpiresAtAfter(
                                email,
                                InvitationStatus.PENDING,
                                now
                        );

        if (invitationExists) {
            throw new BusinessException(
                    "Já existe um convite válido para esse e-mail"
            );
        }

        // 5. Valida região
        validateInvitationRegion(usuarioAtual, dto);

        // 6. Gera token e hash
        String rawToken = generateToken();
        String tokenHash = hashToken(rawToken);

        // 7. Cria entidade
        UserInvitation invitation =
                UserInvitationMapper.toEntity(dto);

        invitation.setEmail(email);
        invitation.setGerenteResponsavel(usuarioAtual);
        invitation.setTokenHash(tokenHash);
        invitation.setInvitationStatus(InvitationStatus.PENDING);
        invitation.setExpiresAt(now.plusHours(24));

        // 8. Persiste
        UserInvitation savedInvitation =
                invitationRepository.save(invitation);

        // 9. Monta link de ativação
        String invitationLink = buildInvitationLink(rawToken);

        // 10. Retorna dados do convite e link
        return new CreateInvitationResponseDTO(
                UserInvitationMapper.toDTO(savedInvitation),
                invitationLink
        );
    }

    private void validateInvitationPermission(User user) {

        if (!user.hasPermission(PermissionName.USER_CREATE)) {
            throw new BusinessException(
                    "Você não possui permissão para criar convites"
            );
        }
    }

    @Transactional(readOnly = true)
    public ValidateInvitationResponseDTO validateInvitation(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw new BusinessException("Token do convite não informado.");
        }

        String tokenHash = hashToken(rawToken);

        UserInvitation invitation = invitationRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException("Convite inválido."));

        if (invitation.getInvitationStatus() != InvitationStatus.PENDING) {
            throw new BusinessException("Este convite não está mais disponível.");
        }

        if (!invitation.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new BusinessException("Este convite expirou.");
        }

        return new ValidateInvitationResponseDTO(
                invitation.getNome(),
                invitation.getEmail(),
                invitation.getTelefone(),
                invitation.getExpiresAt()
        );
    }

    @Transactional
    public void activateInvitation(ActivateInvitationDTO dto) {

        if (dto.token() == null || dto.token().isBlank()) {
            throw new BusinessException("Token do convite não informado.");
        }

        if (!Objects.equals(dto.password(), dto.confirmPassword())) {
            throw new BusinessException("As senhas não coincidem.");
        }

        if (dto.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException("A senha ultrapassa o limite permitido.");
        }

        String tokenHash = hashToken(dto.token());

        UserInvitation invitation = invitationRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new BusinessException("Convite inválido."));

        LocalDateTime now = LocalDateTime.now();

        if (!invitation.getExpiresAt().isAfter(now)) {
            throw new BusinessException("Este convite expirou.");
        }

        if (invitation.getInvitationStatus() != InvitationStatus.PENDING) {
            throw new BusinessException("Este convite já foi utilizado ou não está disponível.");
        }

        if (!invitation.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new BusinessException("Este convite expirou.");
        }

        String email = invitation.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException("Já existe uma conta cadastrada com este e-mail.");
        }

        // Busca a função padrão dos corretores
        Role corretorRole = roleRepository.findByName("CORRETOR")
                .orElseThrow(() -> new BusinessException(
                        "A função CORRETOR não foi cadastrada no sistema."
                ));

        // Cria o usuário
        User user = new User();

        user.setNome(invitation.getNome());
        user.setEmail(email);
        user.setTelefone(invitation.getTelefone());
        user.setRegiao(invitation.getRegiaoCorretor());

        // Perfil novo: Role com permissões
        user.setRole(corretorRole);

        // Perfil legado: enumeração antiga
        user.setLegacyRole(RoleUsers.CORRETOR);

        // Senha protegida com BCrypt
        user.setPassword(passwordEncoder.encode(dto.password()));

        userRepository.save(user);

        // Consome o convite
        invitation.setInvitationStatus(InvitationStatus.ACCEPTED);
        invitation.setAcceptedAt(now);

        invitationRepository.save(invitation);
    }

    private void validateInvitationRegion(
            User user,
            CreateInvitationDTO dto
    ) {

        if (user.hasPermission(PermissionName.USER_CREATE_ANY_REGION)) {
            return;
        }

        if (user.getRegiao() != dto.regiaoCorretor()) {
            throw new BusinessException(
                    "Você só pode convidar corretores para sua própria região"
            );
        }
    }

    private String generateToken() {

        byte[] tokenBytes = new byte[32];

        secureRandom.nextBytes(tokenBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(tokenBytes);
    }

    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return Base64.getEncoder()
                    .encodeToString(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "Não foi possível gerar o hash do convite",
                    e
            );
        }
    }
}
