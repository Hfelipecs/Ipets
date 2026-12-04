package br.edu.ifba.ifpets.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "animal_fotos")
@Getter @Setter @NoArgsConstructor
public class AnimalFoto {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "animal_id")
    private Animal animal;

    @Column(nullable = false)
    private String url;

    @Column(nullable = false)
    private boolean principal;

    /** dHash de 64 bits da imagem (null nas fotos de demonstração). Usado para achar fotos repetidas. */
    @Column(name = "hash_visual")
    private Long hashVisual;
}
