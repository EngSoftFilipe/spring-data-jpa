package br.com.projects.springdatajpa.service;

import br.com.projects.springdatajpa.exceptions.OperacaoNaoPermitidaException;
import br.com.projects.springdatajpa.model.Autor;
import br.com.projects.springdatajpa.repository.AutorRepository;
import br.com.projects.springdatajpa.repository.LivroRepository;
import br.com.projects.springdatajpa.validator.AutorValidador;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AutorService {

    private final AutorRepository repository;
    private final AutorValidador validator;
    private final LivroRepository livroRepository;

    public AutorService(
            AutorRepository repository,
            AutorValidador validator,
            LivroRepository livroRepository){
        this.repository = repository;
        this.validator = validator;
        this.livroRepository = livroRepository;
    }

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
        if(nome != null && nacionalidade != null){
            return repository.findByNomeContainingIgnoreCaseAndNacionalidadeContainingIgnoreCase(nome, nacionalidade);
        }
        if(nome != null){
            return repository.findByNomeContainingIgnoreCase(nome);
        }
        if(nacionalidade != null){
            return repository.findByNacionalidadeContainingIgnoreCase(nacionalidade);
        }
        return repository.findAll();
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