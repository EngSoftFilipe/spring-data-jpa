package br.com.projects.springdatajpa.service;

import br.com.projects.springdatajpa.exceptions.RegistroNaoEncontradoException;
import br.com.projects.springdatajpa.model.Autor;
import br.com.projects.springdatajpa.model.Livro;
import br.com.projects.springdatajpa.repository.AutorRepository;
import br.com.projects.springdatajpa.repository.LivroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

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

    public Optional<Livro> obterPorId(UUID id){
        return livroRepository.findById(id);
    }

    public void deletar(Livro livro){
        livroRepository.delete(livro);
    }
}
