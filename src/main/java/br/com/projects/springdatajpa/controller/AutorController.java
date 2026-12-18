package br.com.projects.springdatajpa.controller;

import br.com.projects.springdatajpa.controller.dto.AutorDTO;
import br.com.projects.springdatajpa.controller.dto.ErroResposta;
import br.com.projects.springdatajpa.controller.mappers.AutorMapper;
import br.com.projects.springdatajpa.exceptions.OperacaoNaoPermitidaException;
import br.com.projects.springdatajpa.exceptions.RegistroDuplicadoException;
import br.com.projects.springdatajpa.model.Autor;
import br.com.projects.springdatajpa.service.AutorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/autores")
@RequiredArgsConstructor
public class AutorController {
    private final AutorService service;
    private final AutorMapper mapper;

    @PostMapping
    public ResponseEntity<Object> salvar(@RequestBody @Valid AutorDTO dto){
        try {
            Autor autor = mapper.toEntity(dto);
            service.salvar(autor);

            URI location = ServletUriComponentsBuilder
                    .fromCurrentRequest()
                    .path("/{id}")
                    .buildAndExpand(autor.getId())
                    .toUri();

            return ResponseEntity.created(location).build();
        } catch (RegistroDuplicadoException e){
            var erroDTO = ErroResposta.conflito(e.getMessage());
            return ResponseEntity.status(erroDTO.status()).body(erroDTO);
        }
    }

    @GetMapping("{id}")
    public ResponseEntity<AutorDTO> obterDados(@PathVariable("id") String id) {
        var idAutor = UUID.fromString(id);

        return service.obterPorId(idAutor)
                .map(autor -> ResponseEntity.ok(mapper.toDTO(autor)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<AutorDTO>> pesquisaDetalhada(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String nacionalidade){
        List<Autor> resultado = service.pesquisaDetalhada(nome, nacionalidade);
        List<AutorDTO> lista = resultado.stream().map(mapper::toDTO).toList();
        return ResponseEntity.ok(lista);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> deletarAutor(@PathVariable String id){
        try {
            var idAutor = UUID.fromString(id);
            Optional<Autor> autorOptional = service.obterPorId(idAutor);
            if (autorOptional.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            service.deletar(autorOptional.get());
            return ResponseEntity.noContent().build();
        } catch (OperacaoNaoPermitidaException e){
            var erroResposta = ErroResposta.respostaPadrao(e.getMessage());
            return ResponseEntity.status(erroResposta.status()).body(erroResposta);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> atualizarAutor(@PathVariable UUID id, @RequestBody @Valid AutorDTO dto){
        try {
            Autor autor = mapper.toEntity(dto);
            autor.setId(id);
            Optional<Autor> atualizado = service.atualizarAutor(id, autor);
            if (atualizado.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.noContent().build();
        } catch (RegistroDuplicadoException e){
            var erroDTO = ErroResposta.conflito(e.getMessage());
            return ResponseEntity.status(erroDTO.status()).body(erroDTO);
        }
    }
}