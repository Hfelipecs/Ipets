package br.edu.ifba.ifpets.web;

import br.edu.ifba.ifpets.security.CaptchaInvalidoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

/** Padroniza os erros: { "mensagem": "...", "campos": { "campo": "motivo" } } */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> validacao(MethodArgumentNotValidException ex) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e -> campos.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return ResponseEntity.badRequest().body(Map.of("mensagem", "Verifique os campos informados.", "campos", campos));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, Object>> status(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(Map.of("mensagem", String.valueOf(ex.getReason())));
    }

    /** Campo específico reprovado nas regras do serviço (nome, raça, telefone, cidade...). */
    @ExceptionHandler(CampoInvalidoException.class)
    ResponseEntity<Map<String, Object>> campo(CampoInvalidoException ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "mensagem", "Verifique os campos informados.",
                "campos", Map.of(ex.getCampo(), ex.getMessage())));
    }

    /** Pergunta de segurança errada, expirada ou reutilizada: o front-end sempre pede outra. */
    @ExceptionHandler(CaptchaInvalidoException.class)
    ResponseEntity<Map<String, Object>> captcha(CaptchaInvalidoException ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "mensagem", ex.getMessage(),
                "campos", Map.of("captchaResposta", ex.getMessage())));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ResponseEntity<Map<String, Object>> parteFaltando(MissingServletRequestPartException ex) {
        return ResponseEntity.badRequest().body(Map.of("mensagem", "Envie os dados do animal e de 1 a "
                + br.edu.ifba.ifpets.service.AnimalService.MAX_FOTOS + " fotos."));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<Map<String, Object>> tamanho(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Map.of("mensagem", "Cada foto pode ter no máximo 5 MB."));
    }

    /** JSON malformado ou valor inválido (ex.: espécie que não existe). */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<Map<String, Object>> requisicaoInvalida(Exception ex) {
        return ResponseEntity.badRequest().body(Map.of("mensagem", "Requisição inválida. Confira os dados enviados."));
    }

    /** Rede de segurança: nunca devolve stack trace ao visitante. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String, Object>> inesperado(Exception ex) {
        // Erros HTTP "normais" do Spring (404, 405, 415...) mantêm o próprio status.
        if (ex instanceof ErrorResponse er) {
            return ResponseEntity.status(er.getStatusCode())
                    .body(Map.of("mensagem", "Não foi possível atender a requisição."));
        }
        log.error("Erro inesperado", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("mensagem", "Ocorreu um erro inesperado. Tente novamente em instantes."));
    }
}
