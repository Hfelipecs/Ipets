package br.edu.ifba.ifpets.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "mensagens_suporte")
@Getter @Setter @NoArgsConstructor
public class MensagemSuporte {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120) private String nome;
    @Column(nullable = false, length = 160) private String email;
    @Column(nullable = false, length = 120) private String assunto;
    @Column(nullable = false, length = 2000) private String mensagem;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
