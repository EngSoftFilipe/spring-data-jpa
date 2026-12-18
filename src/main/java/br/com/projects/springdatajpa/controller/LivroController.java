package br.com.projects.springdatajpa.controller;

import br.com.projects.springdatajpa.controller.dto.CadastroLivroDTO;
import br.com.projects.springdatajpa.controller.dto.ErroResposta;
import br.com.projects.springdatajpa.controller.mappers.LivroMapper;
import br.com.projects.springdatajpa.exceptions.RegistroDuplicadoException;
import br.com.projects.springdatajpa.model.Livro;
import br.com.projects.springdatajpa.service.LivroService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/livros")
@RequiredArgsConstructor
public class LivroController implements GenericController{

    private final LivroService livroService;
    private final LivroMapper mapper;

    @PostMapping
    public ResponseEntity<Object> salvar(@RequestBody @Valid CadastroLivroDTO dto) {
        try {
            Livro livro = mapper.toEntity(dto);
            livroService.salvar(livro, dto.idAutor());
            var location = gerarHeaderLocation(livro.getId());
            return ResponseEntity.created(location).build();
        } catch (RegistroDuplicadoException e) {
            var erroDTO = ErroResposta.conflito(e.getMessage());
            return ResponseEntity.status(erroDTO.status()).body(erroDTO);
        }
    }
}
