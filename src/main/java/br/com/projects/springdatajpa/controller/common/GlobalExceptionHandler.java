package br.com.projects.springdatajpa.controller.common;

import br.com.projects.springdatajpa.controller.dto.ErroCampo;
import br.com.projects.springdatajpa.controller.dto.ErroResposta;
import br.com.projects.springdatajpa.exceptions.OperacaoNaoPermitidaException;
import br.com.projects.springdatajpa.exceptions.RegistroDuplicadoException;
import br.com.projects.springdatajpa.exceptions.RegistroNaoEncontradoException;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // 422: o @Valid reprovou o DTO (campo vazio, data futura...)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_CONTENT)
    public ErroResposta handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        List<FieldError> fieldErrors = e.getFieldErrors();
        List<ErroCampo> listaErros = fieldErrors
                .stream()
                .map(fe -> new ErroCampo(fe.getField(), fe.getDefaultMessage()))
                .toList();
        return new ErroResposta(
                HttpStatus.UNPROCESSABLE_CONTENT.value(),
                "Erro de validação",
                listaErros);
    }

    // 409: o validator encontrou um registro duplicado
    @ExceptionHandler(RegistroDuplicadoException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroResposta handleRegistroDuplicado(RegistroDuplicadoException e) {
        return ErroResposta.conflito(e.getMessage());
    }

    // 409: a constraint do banco barrou (ex: ISBN repetido)
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroResposta handleDataIntegrity(DataIntegrityViolationException e) {
        String mensagem = "Registro duplicado";
        if (e.getCause() instanceof ConstraintViolationException cve
                && "uk_livro_isbn".equals(cve.getConstraintName())) {
            mensagem = "ISBN já cadastrado";
        }
        return ErroResposta.conflito(mensagem);
    }

    // 404: o registro buscado não existe (ex: idAutor inválido)
    @ExceptionHandler(RegistroNaoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErroResposta handleRegistroNaoEncontrado(RegistroNaoEncontradoException e) {
        return new ErroResposta(HttpStatus.NOT_FOUND.value(), e.getMessage(), List.of());
    }

    // 400: a regra de negócio não permite a operação (ex: excluir autor com livros)
    @ExceptionHandler(OperacaoNaoPermitidaException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErroResposta handleOperacaoNaoPermitida(OperacaoNaoPermitidaException e) {
        return ErroResposta.respostaPadrao(e.getMessage());
    }

    // 500: qualquer erro não previsto, com mensagem genérica
    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErroResposta handleErrosNaoTratados(RuntimeException e) {
        return new ErroResposta(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Ocorreu um erro inesperado. Entre em contato com o suporte",
                List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErroResposta handleDataIntegrityViolation(DataIntegrityViolationException e) {
        if (e.getCause() instanceof org.hibernate.exception.ConstraintViolationException cve // --> a causa real vem do Hibernate
                && "uk_livro_isbn".equals(cve.getConstraintName())) { // --> qual constraint o banco reclamou
            return ErroResposta.conflito("ISBN já cadastrado");
        }
        return ErroResposta.conflito("Registro em conflito com dados existentes"); // --> outras constraints: mensagem genérica
    }
}
