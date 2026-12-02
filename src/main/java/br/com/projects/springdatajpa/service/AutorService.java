package br.com.projects.springdatajpa.service;

import br.com.projects.springdatajpa.exceptions.OperacaoNaoPermitidaException;
import br.com.projects.springdatajpa.model.Autor;
import br.com.projects.springdatajpa.repository.AutorRepository;
import br.com.projects.springdatajpa.repository.LivroRepository;
import br.com.projects.springdatajpa.validator.AutorValidador;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AutorService {

    private final AutorRepository repository;
    private final AutorValidador validator;
    private final LivroRepository livroRepository;

    public Autor salvar(Autor autor){
        validator.validar(autor);
        return repository.save(autor);
    }

    public Optional<Autor> obterPorId(UUID id){
        return repository.findById(id);
    }

    public void deletar(Autor autor){
        if(possuiLivro(autor)){
            throw new OperacaoNaoPermitidaException("Não é permitido excluir um autor que possui livros cadastrados!");
        }
        repository.delete(autor);
    }

    public List<Autor> pesquisaDetalhada(String nome, String nacionalidade){
        var autor = new Autor();
        autor.setNome(nome);
        autor.setNacionalidade(nacionalidade);
        ExampleMatcher matcher = ExampleMatcher
                .matching()
                .withIgnoreNullValues()
                .withIgnoreCase()
                .withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING);
        Example<Autor> autorExample = Example.of(autor, matcher);
        return repository.findAll(autorExample);
    }

    public Optional<Autor> atualizarAutor(UUID id, Autor dadosAtualizados){
        return repository.findById(id).map(autor -> {
            autor.setNome(dadosAtualizados.getNome());
            autor.setDataNascimento(dadosAtualizados.getDataNascimento());
            autor.setNacionalidade(dadosAtualizados.getNacionalidade());
            validator.validar(autor);
            return repository.save(autor);
        });
    }

    public boolean possuiLivro(Autor autor){
        return livroRepository.existsByAutor(autor);
    }
}