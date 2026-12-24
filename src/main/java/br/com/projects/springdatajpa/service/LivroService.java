package br.com.projects.springdatajpa.service;

import br.com.projects.springdatajpa.exceptions.RegistroNaoEncontradoException;
import br.com.projects.springdatajpa.model.Autor;
import br.com.projects.springdatajpa.model.GeneroLivro;
import br.com.projects.springdatajpa.model.Livro;
import br.com.projects.springdatajpa.repository.AutorRepository;
import br.com.projects.springdatajpa.repository.LivroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static br.com.projects.springdatajpa.repository.specs.LivroSpecs.*;

@Service
@RequiredArgsConstructor
public class LivroService {

    private final LivroRepository livroRepository;
    private final AutorRepository autorRepository;

    public Livro salvar(Livro livro, UUID idAutor) {
        Autor autor = autorRepository.findById(idAutor)
                .orElseThrow(() -> new RegistroNaoEncontradoException("Autor não encontrado"));
        livro.setAutor(autor);
        return livroRepository.save(livro);
    }

    public Optional<Livro> obterPorId(UUID id) {
        return livroRepository.findById(id);
    }

    public void deletar(Livro livro) {
        livroRepository.delete(livro);
    }

    public List<Livro> pesquisa(String isbn, String titulo, String nomeAutor,
                                GeneroLivro genero, Integer anoPublicacao) {

        // select * from livro where 0 = 0
        Specification<Livro> specs = Specification.unrestricted();

        if (isbn != null) {
            specs = specs.and(isbnEqual(isbn));
        }

        if (titulo != null) {
            specs = specs.and(tituloLike(titulo));
        }

        if (genero != null) {
            specs = specs.and(generoEqual(genero));
        }

        if (anoPublicacao != null) {
            specs = specs.and(anoPublicacaoEqual(anoPublicacao));
        }

        if (nomeAutor != null) {
            specs = specs.and(nomeAutorLike(nomeAutor));
        }

        return livroRepository.findAll(specs);
    }

    public void atualizar(Livro livro, UUID idAutor) {
        if (livro.getId() == null) {
            throw new IllegalArgumentException("Para atualizar, é necessário que o livro já esteja salvo na base!");
        }
        Autor autor = autorRepository.findById(idAutor)                                       // --> mesma busca do salvar
                .orElseThrow(() -> new RegistroNaoEncontradoException("Autor não encontrado"));   // --> autor inexistente vira 404 no handler
        livro.setAutor(autor);
        livroRepository.save(livro);
    }
}