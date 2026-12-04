package br.edu.ifba.ifpets.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Só dados do animal. Nenhum dado pessoal e nenhum texto livre, a não ser o nome. */
@Entity
@Table(name = "animais")
@Getter @Setter @NoArgsConstructor
public class Animal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nome;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Especie especie;

    @Column(nullable = false, length = 80)
    private String raca;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private Sexo sexo;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    private Porte porte;

    @Column(name = "idade_meses", nullable = false)
    private Integer idadeMeses;

    private boolean castrado;
    private boolean vacinado;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15)
    private StatusAnimal status = StatusAnimal.DISPONIVEL;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "animal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("principal DESC, id ASC")
    private List<AnimalFoto> fotos = new ArrayList<>();

    public void addFoto(AnimalFoto foto) {
        foto.setAnimal(this);
        fotos.add(foto);
    }
}
