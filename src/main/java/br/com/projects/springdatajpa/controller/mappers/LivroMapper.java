package br.com.projects.springdatajpa.controller.mappers;

import br.com.projects.springdatajpa.controller.dto.CadastroLivroDTO;
import br.com.projects.springdatajpa.model.Livro;
import br.com.projects.springdatajpa.repository.AutorRepository;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(componentModel = "spring")
public abstract class LivroMapper {

    @Autowired
    AutorRepository autorRepository;

    @Mapping(target = "autor", ignore = true)
    public abstract Livro toEntity(CadastroLivroDTO dto);
}
