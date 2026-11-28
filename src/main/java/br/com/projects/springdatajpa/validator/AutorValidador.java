package br.com.projects.springdatajpa.validator;

import br.com.projects.springdatajpa.exceptions.RegistroDuplicadoException;
import br.com.projects.springdatajpa.model.Autor;
import br.com.projects.springdatajpa.repository.AutorRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AutorValidador {

    private final AutorRepository repository;

    public AutorValidador(AutorRepository repository) {
        this.repository = repository;
    }

    public void validar(Autor autor){
        if(existeAutorCadastrado(autor)){
            throw new RegistroDuplicadoException("Autor já cadastrado");
        }
    }

    private boolean existeAutorCadastrado(Autor autor){
        Optional<Autor> autorEncontrado = repository.findByNomeAndDataNascimentoAndNacionalidade(
                autor.getNome(), autor.getDataNascimento(), autor.getNacionalidade()
        );
        if(autor.getId() == null){
            return autorEncontrado.isPresent();
        }
        return autorEncontrado.isPresent() && !autor.getId().equals(autorEncontrado.get().getId());
    }
}