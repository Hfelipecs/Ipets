package br.edu.ifba.ifpets.web;

/** Erro de validação de um campo específico (vira HTTP 400 com { campos: { campo: mensagem } }). */
public class CampoInvalidoException extends RuntimeException {
    private final String campo;

    public CampoInvalidoException(String campo, String mensagem) {
        super(mensagem);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
