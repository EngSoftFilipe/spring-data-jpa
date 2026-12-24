package br.com.projects.springdatajpa.repository.specs;

import br.com.projects.springdatajpa.model.GeneroLivro;
import br.com.projects.springdatajpa.model.Livro;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public final class LivroSpecs {

    private LivroSpecs() {
    }

    public static Specification<Livro> isbnEqual(String isbn) {
        return (root, query, cb) -> cb.equal(root.get("isbn"), isbn);
    }

    public static Specification<Livro> tituloLike(String titulo) {
        // upper(livro.titulo) like (%:param%)
        return (root, query, cb) ->
                cb.like(cb.upper(root.get("titulo")), "%" + titulo.toUpperCase() + "%");
    }

    public static Specification<Livro> generoEqual(GeneroLivro genero) {
        return (root, query, cb) -> cb.equal(root.get("genero"), genero);
    }

    public static Specification<Livro> anoPublicacaoEqual(Integer anoPublicacao) {
        // data_publicacao between 'ano-01-01' and 'ano-12-31'
        LocalDate inicio = LocalDate.of(anoPublicacao, 1, 1);
        LocalDate fim = LocalDate.of(anoPublicacao, 12, 31);
        return (root, query, cb) -> cb.between(root.get("dataPublicacao"), inicio, fim);
    }

    public static Specification<Livro> nomeAutorLike(String nome){
        return (root, query, cb) -> {
            Join<Object, Object> joinAutor = root.join("autor", JoinType.LEFT);
            return cb.like( cb.upper(joinAutor.get("nome")), "%" + nome.toUpperCase() + "%" );
        };
    }
}