package br.com.projects.springdatajpa.controller.mappers;

import br.com.projects.springdatajpa.controller.dto.AutorDTO;
import br.com.projects.springdatajpa.model.Autor;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AutorMapper {

    @Mapping(target = "id", ignore = true)
    Autor toEntity(AutorDTO dto);
    AutorDTO toDTO(Autor autor);
}
