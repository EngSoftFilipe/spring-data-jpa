package br.com.projects.springdatajpa.controller.dto;

import br.com.projects.springdatajpa.model.GeneroLivro;
import br.com.projects.springdatajpa.model.Livro;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.ISBN;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CadastroLivroDTO(
        @ISBN(message = "ISBN inválido")
        @NotBlank(message = "Campo obrigatório")
        @Size(max = 20, message = "Máximo de 20 caracteres")
        String isbn,
        @NotBlank(message = "Campo obrigatório")
        @Size(max = 150, message = "Máximo de 150 caracteres")
        String titulo,
        @NotNull(message = "Campo obrigatório")
        @PastOrPresent(message = "Não pode ser uma data futura")
        LocalDate dataPublicacao,
        @NotNull(message = "Campo obrigatório")
        GeneroLivro genero,
        @Positive(message = "O preço deve ser maior que zero")
        BigDecimal preco,
        @NotNull(message = "Campo obrigatório")
        UUID idAutor) {

    public Livro mapearParaLivro() {
        Livro livro = new Livro();
        livro.setIsbn(this.isbn);
        livro.setTitulo(this.titulo);
        livro.setDataPublicacao(this.dataPublicacao);
        livro.setGenero(this.genero);
        livro.setPreco(this.preco);
        return livro;
    }
}
