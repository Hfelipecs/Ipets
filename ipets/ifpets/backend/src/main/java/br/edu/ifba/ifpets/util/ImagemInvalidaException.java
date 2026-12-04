package br.edu.ifba.ifpets.util;

/** A mensagem já é própria para ser mostrada ao usuário. */
public class ImagemInvalidaException extends Exception {
    public ImagemInvalidaException(String mensagem) {
        super(mensagem);
    }
}
