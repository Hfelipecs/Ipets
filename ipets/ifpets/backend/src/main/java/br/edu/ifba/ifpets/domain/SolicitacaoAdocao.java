package br.edu.ifba.ifpets.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Único lugar com dados pessoais: nome, contato, cidade e moradia (sem CPF). */
@Entity
@Table(name = "solicitacoes_adocao")
@Getter @Setter @NoArgsConstructor
public class SolicitacaoAdocao {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "animal_id")
    private Animal animal;

    @Column(nullable = false, length = 120)
    private String nome;

    /** Só os dígitos, com DDD (ex.: 77981234567). */
    @Column(nullable = false, length = 20)
    private String telefone;

    /** Opcional. */
    @Column(length = 160)
    private String email;

    @Column(nullable = false, length = 80)
    private String cidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_moradia", nullable = false, length = 15)
    private TipoMoradia tipoMoradia;

    @Column(name = "aceite_termo", nullable = false)
    private boolean aceiteTermo;

    @Column(name = "aceite_lgpd", nullable = false)
    private boolean aceiteLgpd;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15)
    private StatusSolicitacao status = StatusSolicitacao.RECEBIDA;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Preenchida quando a solicitação é aprovada ou recusada (base do prazo de retenção). */
    @Column(name = "decidida_em")
    private LocalDateTime decididaEm;
}
