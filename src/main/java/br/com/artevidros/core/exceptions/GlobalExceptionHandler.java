package br.com.artevidros.core.exceptions;

import br.com.artevidros.config.LimiteCorpoFilter;
import br.com.artevidros.core.controllers.response.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Único ponto de tratamento de erros da API. */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({NegocioException.class, BusinessException.class})
    public ResponseEntity<ApiResponse<Void>> handleNegocio(BaseException e) {
        return resposta(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    }

    @ExceptionHandler(EntidadeNaoEncontradaException.class)
    public ResponseEntity<ApiResponse<Void>> handleNaoEncontrada(EntidadeNaoEncontradaException e) {
        return resposta(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(FieldValidationException.class)
    public ResponseEntity<ErrorResponse> handleCampo(FieldValidationException e) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse("[" + e.getField() + "] " + e.getMessage(), Severity.WARNING, 400));
    }

    @ExceptionHandler(RuleValidationException.class)
    public ResponseEntity<ErrorResponse> handleRegra(RuleValidationException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(new ErrorResponse(e.getMessage(), Severity.WARNING, 422));
    }

    @ExceptionHandler(CamposInvalidosException.class)
    public ResponseEntity<ApiResponse<Void>> handleCampos(CamposInvalidosException e) {
        return ResponseEntity.badRequest().body(ApiResponse.erro(e.getMessage(), e.getErros()));
    }

    @ExceptionHandler(RegraComCamposException.class)
    public ResponseEntity<ApiResponse<Void>> handleRegraComCampos(RegraComCamposException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(ApiResponse.erro(e.getMessage(), e.getErros()));
    }

    @ExceptionHandler(HttpException.class)
    public ResponseEntity<ApiResponse<Object>> handleHttp(HttpException e) {
        ResponseEntity.BodyBuilder b = ResponseEntity.status(e.getStatus());
        e.getCabecalhos().forEach(b::header);
        return b.body(new ApiResponse<>(false, e.getMessage(), e.getDados(), List.of(e.getMessage())));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleNaoAutenticado(AuthenticationException e) {
        return resposta(HttpStatus.UNAUTHORIZED, "Sessão expirada. Entre novamente.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAcessoNegado(AccessDeniedException e) {
        return resposta(HttpStatus.FORBIDDEN, "Acesso negado.");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiResponse<Void>> handleRequisicaoInvalida(Exception e) {
        if (corpoGrande(e)) {
            return resposta(HttpStatus.CONTENT_TOO_LARGE, LimiteCorpoFilter.MENSAGEM);
        }
        return resposta(HttpStatus.BAD_REQUEST, "Requisição inválida");
    }

    /**
     * Erro de banco (HU-32, FR-015): a mensagem do driver traz o SQL e o DETAIL com o valor que violou a restrição
     * (por exemplo, um e-mail ou telefone). Nada disso vai para o log nem para a resposta: só o tipo e o SQLState.
     */
    @ExceptionHandler(org.springframework.dao.DataAccessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBanco(org.springframework.dao.DataAccessException e) {
        String estado = "?";
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof java.sql.SQLException sql && sql.getSQLState() != null) {
                estado = sql.getSQLState();
                break;
            }
        }
        LOG.error("Erro de banco de dados: tipo={} sqlstate={}", e.getClass().getSimpleName(), estado);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno. Tente novamente mais tarde.");
    }

    /** Erros do próprio Spring (rota inexistente, método não permitido) mantêm o seu status. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenerico(Exception e) {
        if (corpoGrande(e)) {
            return resposta(HttpStatus.CONTENT_TOO_LARGE, LimiteCorpoFilter.MENSAGEM);
        }
        if (e instanceof org.springframework.web.ErrorResponse erro && erro.getStatusCode().is4xxClientError()) {
            return resposta(erro.getStatusCode(), "Requisição não atendida");
        }
        LOG.error("Erro não tratado", e);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno. Tente novamente mais tarde.");
    }

    /** Leitura cortada pelo limite de corpo (filtro): vira 413, sem ecoar nada do que foi enviado. */
    private static boolean corpoGrande(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause() == t ? null : t.getCause()) {
            if (t instanceof LimiteCorpoFilter.CorpoGrandeException
                    || t instanceof org.springframework.web.multipart.MaxUploadSizeExceededException) {
                return true;
            }
        }
        return false;
    }

    private ResponseEntity<ApiResponse<Void>> resposta(HttpStatusCode status, String mensagem) {
        return ResponseEntity.status(status).body(ApiResponse.erro(mensagem));
    }
}
