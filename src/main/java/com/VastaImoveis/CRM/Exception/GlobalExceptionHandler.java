
package com.VastaImoveis.CRM.Exception;

import com.VastaImoveis.CRM.shared.utils.ApiResponse;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private ResponseEntity<ApiResponse<Object>> buildResponse(
            HttpStatus status,
            String message,
            Object data
    ) {
        return ResponseEntity.status(status)
                .body(new ApiResponse<>(
                        false,
                        data,
                        message
                ));
    }

    private ResponseEntity<ApiResponse<Object>> buildResponse(
            HttpStatus status,
            String message,
            Object data,
            ErrorCode errorCode
    ) {
        return ResponseEntity.status(status)
                .body(new ApiResponse<>(
                        false,
                        data,
                        message,
                        errorCode.name()
                ));
    }

    // 404 - Recurso não encontrado
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request
    ) {
        return buildResponse(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                null,
                ErrorCode.RESOURCE_NOT_FOUND
        );
    }

    // 404 - Entidade não encontrada pelo JPA
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleEntityNotFound(
            EntityNotFoundException ex
    ) {
        return buildResponse(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                null,
                ErrorCode.RESOURCE_NOT_FOUND
        );
    }

    // Erros de regra de negócio
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Object>> handleBusiness(
            BusinessException ex,
            HttpServletRequest request
    ) {
        return buildResponse(
                ex.getHttpStatus(),
                ex.getMessage(),
                null,
                ex.getErrorCode()
        );
    }

    // 400 - Validação dos campos
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getFieldErrors()
                .forEach(err ->
                        errors.put(
                                err.getField(),
                                err.getDefaultMessage()
                        )
                );

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Verifique os campos informados.",
                errors,
                ErrorCode.VALIDATION_ERROR
        );
    }

    // 400 - Argumentos inválidos enviados à regra de negócio
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Object>> handleIllegalArgument(
            IllegalArgumentException ex
    ) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                null
        );
    }

    // 403 - Sem permissão
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Object>> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {
        log.warn("Acesso negado: {}", ex.getMessage());

        return buildResponse(
                HttpStatus.FORBIDDEN,
                "Você não possui permissão para realizar esta operação.",
                null,
                ErrorCode.ACCESS_DENIED
        );
    }

    // Mantém o status HTTP lançado pela aplicação, por exemplo 409
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Object>> handleResponseStatus(
            ResponseStatusException ex
    ) {
        HttpStatus status = HttpStatus.valueOf(
                ex.getStatusCode().value()
        );

        String message = ex.getReason() != null
                ? ex.getReason()
                : "Não foi possível realizar esta operação.";

        return buildResponse(
                status,
                message,
                null
        );
    }

    // 409 - Conflito de integridade no banco
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleDataIntegrity(
            DataIntegrityViolationException ex
    ) {
        log.warn("Conflito de integridade no banco: {}", ex.getMessage());

        return buildResponse(
                HttpStatus.CONFLICT,
                "Não foi possível concluir a operação devido a um conflito nos dados.",
                null
        );
    }

    // Credenciais inválidas
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiResponse<Object>> handleInvalidCredentials(
            InvalidCredentialsException ex
    ) {
        log.warn("Credenciais inválidas: {}", ex.getMessage());

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Credenciais inválidas.",
                null
        );
    }

    @ExceptionHandler(InvalidEmailException.class)
    public ResponseEntity<ApiResponse<Object>> handleInvalidEmail(
            InvalidEmailException ex
    ) {
        log.warn("Email não encontrado: {}", ex.getMessage());

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Email não encontrado.",
                null
        );
    }

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<ApiResponse<Object>> handleInvalidPassword(
            InvalidPasswordException ex
    ) {
        log.warn("Senha incorreta: {}", ex.getMessage());

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Senha incorreta.",
                null
        );
    }

    // 500 - Erro inesperado
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleGeneric(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error(
                "Erro interno na rota {}",
                request.getRequestURI(),
                ex
        );

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro inesperado. Tente novamente.",
                null,
                ErrorCode.INTERNAL_SERVER_ERROR
        );
    }
}
