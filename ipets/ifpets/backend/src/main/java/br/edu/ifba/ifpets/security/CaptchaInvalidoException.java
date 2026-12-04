package br.edu.ifba.ifpets.security;

/** A mensagem já é própria para ser mostrada ao usuário. */
public class CaptchaInvalidoException extends RuntimeException {
    public CaptchaInvalidoException(String mensagem) {
        super(mensagem);
    }
}
