# Spring Data JPA

> ## Importante
- JPA são as regras (`@Entity`, `@Id`, `@ManyToOne`...), o Hibernate é quem executa (transforma as regras em SQL) e o Spring Data JPA tira o código repetitivo (repositories prontos, consultas pelo nome do método)
- O código Java e o banco podem ter nomes diferentes: quem faz a ponte são o `@Table` e o `@Column`
- No log do `show-sql`, os valores aparecem como `?`: o Hibernate manda os dados separados do comando (`PreparedStatement`), e é isso que protege contra SQL injection

> ## Mapeamento da entidade

### @Column
- Diz qual **coluna do banco** o atributo representa, e as regras dela (tamanho, se aceita nulo)
- Usado em cima do atributo da entidade
- Exemplo prático: no Java o atributo é `dataNascimento`, e no banco a coluna é `data_nascimento`. O `@Column` liga os dois

```java
@Column(name = "data_nascimento", nullable = false)
private LocalDate dataNascimento;
```

| Parte | O que faz |
|---|---|
| `name` | Nome da coluna no banco |
| `length` | Tamanho máximo do texto (igual ao `varchar(100)` do banco) |
| `nullable = false` | A coluna não aceita nulo (igual ao `not null` do banco) |
| `precision` e `scale` | Total de dígitos e casas decimais (igual ao `numeric(18,2)` do banco) |

#### Mesmo idioma no Java e no banco
- Se o Java e o banco usam o mesmo idioma, o `name` do `@Column` vira só uma **confirmação**, porque o Hibernate já encontra a coluna sozinho
- O Hibernate converte o camelCase do Java para o snake_case do banco: `dataNascimento` --> `data_nascimento`
- Mesmo assim, o `@Column` continua útil para as regras (`length`, `nullable`)

```java
@Column(name = "nome", length = 100, nullable = false)   // o name aqui só confirma
private String nome;
```

- Se o Java e o banco usam idiomas diferentes, o `name` é **obrigatório**: sem ele, o Hibernate procuraria uma coluna que não existe

```java
@Column(name = "data_nascimento")   // sem o name, procuraria a coluna birth_date
private LocalDate birthDate;
```

- O mesmo vale para o `@Table(name = "...")`: com nomes diferentes, sem ele o Hibernate procuraria uma tabela que não existe

### @Id e @GeneratedValue
- `@Id` marca a chave primária
- `@GeneratedValue` diz que quem gera o valor não sou eu
- Com `GenerationType.UUID`, o Hibernate gera o UUID no Java antes de salvar

```java
@Id
@GeneratedValue(strategy = GenerationType.UUID)
private UUID id;
```

### @Enumerated
- Diz como um `enum` é salvo no banco
- **Recomendado:** `EnumType.STRING`, que salva o nome (`FICCAO`)
- **Não recomendado:** `EnumType.ORDINAL` (o padrão), que salva a posição (0, 1, 2...). Se alguém mudar a ordem do enum ou colocar um valor no meio, os dados antigos passam a apontar para o valor errado

```java
@Enumerated(EnumType.STRING)
@Column(name = "genero", length = 30)
private GeneroLivro genero;
```

### BigDecimal no lugar de Double
- Para dinheiro, usar `BigDecimal` no Java e `numeric` no banco
- O `Double` guarda valores aproximados e pode gerar erros de arredondamento
- O `BigDecimal` guarda o valor exato

```java
// Não recomendado: valor aproximado
double total = 0.1 + 0.2;   // --> 0.30000000000000004

// Recomendado: valor exato
@Column(name = "preco", precision = 18, scale = 2)
private BigDecimal preco;
```

- Com `scale = 2`, o `BigDecimal.valueOf(100)` vai para o banco como `100.00`

> ## Relacionamentos

### @ManyToOne
- `@ManyToOne` --> Many (muitos) Livros To (para) One (um) Autor
- Usado no lado que tem a chave estrangeira no banco (a tabela `livro` tem a coluna `id_autor`)
- No Java, o livro não guarda só o id do autor: guarda o objeto `Autor` inteiro
- Exemplo prático: o Machado de Assis escreveu vários livros. Cada livro aponta para o mesmo autor

```text
tabela autor                         tabela livro
id  | nome                           id | titulo               | id_autor
----+-----------------               ---+----------------------+---------
a1  | Machado de Assis               l1 | Dom Casmurro         | a1
a2  | Clarice Lispector              l2 | Memórias Póstumas    | a1
                                     l3 | A Hora da Estrela    | a2
```

```java
public class Livro {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_autor", nullable = false)
    private Autor autor;
}

// livro.getAutor().getNome() --> "Machado de Assis"
```

#### LAZY e EAGER
- O `@ManyToOne` é **EAGER** por padrão: busca o autor toda vez que busca um livro, mesmo sem precisar
- Com uma lista de livros, isso pode virar uma consulta extra para cada livro (problema N+1)
- **Recomendado:** `fetch = FetchType.LAZY`, que só busca o autor quando `livro.getAutor()` for chamado
- **Funciona, mas não é o ideal:** deixar o padrão (EAGER), porque pesa com listas grandes

### @JoinColumn
- Diz **qual coluna** do banco guarda a ligação do relacionamento
- Usado junto com o `@ManyToOne`, em cima do atributo
- Exemplo prático: na tabela `livro`, quem aponta para o autor é a coluna `id_autor`

```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "id_autor", nullable = false)
private Autor autor;
```

- Para salvar, passo o objeto `Autor`, e o Hibernate grava o id dele na coluna:

```java
livro.setAutor(machado);
livroRepository.save(livro);   // --> grava "a1" na coluna id_autor
```

### @OneToMany
- O outro lado do relacionamento: One (um) Autor To (para) Many (muitos) Livros
- Fica na entidade que **não** tem a chave estrangeira (o `Autor`), como uma lista
- O `mappedBy` recebe o **nome do atributo** do outro lado (`autor`, em minúsculo, igual está no `Livro`), e não o nome da classe
- Já é LAZY por padrão: a lista só é buscada quando alguém usa

```java
public class Autor {

    @OneToMany(mappedBy = "autor")
    private List<Livro> livros;
}
```

- Erro comum: `mappedBy = "Autor"` (com maiúscula) ou a lista na classe errada. O Hibernate não acha o atributo e a aplicação não sobe

### Cascade
- O que eu fizer com um objeto, o Hibernate faz também com o objeto ligado a ele
- Exemplo prático: salvar um livro com um autor novo (que ainda não está no banco). Sem cascade, dá erro (`object references an unsaved transient instance`); com `PERSIST`, o autor é salvo junto

```java
@ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.PERSIST)
@JoinColumn(name = "id_autor", nullable = false)
private Autor autor;
```

| Tipo | Quando eu... | ...faz o mesmo com o ligado |
|---|---|---|
| `PERSIST` | salvo um objeto novo | salva o ligado também |
| `MERGE` | atualizo | atualiza o ligado |
| `REMOVE` | excluo | exclui o ligado também |
| `ALL` | qualquer operação | todas as acima |

- **Recomendado:** cascade do dono para as partes, no `@OneToMany` (ex: pedido --> itens do pedido, que não existem sem o pedido)
- **Funciona, mas não é o ideal:** `PERSIST` no `@ManyToOne` (livro --> autor), porque o autor existe sozinho
- **Não recomendado:** `ALL` ou `REMOVE` no `@ManyToOne`: excluir um livro tentaria excluir o autor (e afetaria os outros livros dele)

> ## Auditoria

### O que é
- O banco registrar sozinho **quando** cada registro foi criado e alterado, sem eu chamar `setDataCadastro(...)` em lugar nenhum
- Sem auditoria, as colunas de data vão como `null`: só o `id` é gerado automaticamente (pelo `@GeneratedValue`)

### As annotations

| Annotation | Onde | O que faz |
|---|---|---|
| `@EnableJpaAuditing` | Na classe `Application` | Liga a auditoria na aplicação inteira |
| `@EntityListeners(AuditingEntityListener.class)` | Na entidade | Coloca um "vigia" na entidade, que preenche os campos ao salvar e alterar |
| `@CreatedDate` | No campo da data de criação | Recebe a data e hora do primeiro `save` |
| `@LastModifiedDate` | No campo da data de alteração | Recebe a data e hora de cada `save` |

```java
@SpringBootApplication
@EnableJpaAuditing
public class Application { ... }
```

```java
@Entity
@EntityListeners(AuditingEntityListener.class)
public class Autor {

    @CreatedDate
    @Column(name = "data_cadastro", updatable = false)
    private LocalDateTime dataCadastro;

    @LastModifiedDate
    @Column(name = "data_atualizacao")
    private LocalDateTime dataAtualizacao;
}
```

```text
save(autor novo)       --> dataCadastro = agora, dataAtualizacao = agora
save(autor alterado)   --> dataCadastro fica igual, dataAtualizacao = agora
```

- Só as entidades com o `@EntityListeners` são auditadas
- O `updatable = false` impede que a data de cadastro seja sobrescrita num update (por exemplo, ao atualizar a partir de um DTO sem a data)
- Para registrar **quem** criou ou alterou, existem o `@CreatedBy` e o `@LastModifiedBy`, que dependem de saber o usuário logado (Spring Security)

### Outras formas de preencher as datas
- **Recomendado:** auditoria do Spring (`@CreatedDate`, `@LastModifiedDate`), porque também cobre o "quem" com o `@CreatedBy`
- **Recomendado:** `@CreationTimestamp` e `@UpdateTimestamp` do Hibernate, mais simples (sem listener nem `@EnableJpaAuditing`), mas só cuidam das datas
- **Funciona, mas não é o ideal:** `default current_timestamp` na coluna do banco, porque não atualiza a data de alteração sozinho e o Java só fica sabendo do valor ao buscar de novo

> ## Flyway

### O que é
- Ferramenta que cria e versiona as tabelas a partir de scripts SQL que eu escrevo
- Cada script roda **uma vez só**, na ordem da versão, quando a aplicação sobe
- Não preciso copiar e rodar os scripts no banco: o Flyway executa sozinho os que ainda não rodaram
- O Flyway registra o que já rodou na tabela `flyway_schema_history`
- Só roda se a dependência estiver no `pom.xml` (autoconfiguração do Spring Boot)

```text
src/main/resources/db/migration
├── V1__cria_tabelas_autor_e_livro.sql
└── V2__adiciona_colunas_de_auditoria.sql
```

- Nome do arquivo: `V` + versão + dois underlines + descrição (`V2__adiciona_coluna_email.sql`)

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-flyway</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
</dependency>
```

### Nunca editar um script que já rodou
- O Flyway guarda o checksum de cada script. Se o arquivo mudar, a validação falha e a aplicação não sobe
- Vale para qualquer mudança, **até um comentário**
- Para mudar o banco, criar um script novo com a próxima versão:

```sql
-- V2__adiciona_colunas_de_auditoria.sql
alter table autor
    add column data_cadastro timestamp,
    add column data_atualizacao timestamp,
    add column id_usuario uuid;
```

- Observações sobre os scripts ficam nas anotações, e não dentro dos scripts que já rodaram

### Recomeçar o banco do zero (só em ambiente local)
- Apagar as tabelas do projeto **e** a `flyway_schema_history`. Sem apagar a história, o Flyway acha que os scripts já rodaram e não recria nada
- A ordem importa por causa da chave estrangeira: primeiro quem aponta (`livro`), depois quem é apontado (`autor`)

```sql
drop table livro;
drop table autor;
drop table flyway_schema_history;
```

- Ao subir a aplicação, o Flyway roda todos os scripts de novo, em ordem. No log:

```text
Migrating schema "public" to version "1 - cria tabelas autor e livro"
Migrating schema "public" to version "2 - adiciona colunas de auditoria"
Successfully applied 2 migrations to schema "public", now at version v2
```

- Nunca fazer isso em produção: o banco real não é apagado, e toda mudança vira um script novo

### ddl-auto
- Diz o que o Hibernate faz com as tabelas quando a aplicação sobe

| Valor | O que faz |
|---|---|
| `none` | Não faz nada |
| `validate` | Confere se as entidades batem com as tabelas, e não sobe se não baterem |
| `update` | Altera as tabelas para ficarem iguais às entidades |
| `create` | Apaga e cria as tabelas toda vez que sobe |
| `create-drop` | Cria ao subir e apaga ao desligar |

- **Recomendado:** `validate` junto com o Flyway (o Flyway cria, o Hibernate só confere)
- **Funciona, mas não é o ideal:** `update` em desenvolvimento, porque não deixa histórico das mudanças
- **Não recomendado:** `create` ou `create-drop` com dados reais, porque apagam tudo

> ## Repository

### JpaRepository
- Interface que já vem com os métodos de acesso ao banco prontos, sem eu escrever implementação
- Recebe a entidade e o tipo do id

```java
public interface AutorRepository extends JpaRepository<Autor, UUID> {
}
```

| Método | O que faz |
|---|---|
| `save(objeto)` | Insere se o id for novo, atualiza se o id já existir |
| `saveAndFlush(objeto)` | Igual ao `save`, mas manda o SQL para o banco na hora |
| `findById(id)` | Busca pelo id e devolve um `Optional` |
| `findAll()` | Lista todos |
| `count()` | Quantidade de registros |
| `deleteById(id)` | Exclui pelo id |
| `delete(objeto)` | Exclui pelo objeto |

- O mesmo `save` serve para inserir e para atualizar

### Query methods
- Consultas criadas só pelo **nome do método**, sem escrever SQL: o Spring Data lê o nome e monta a consulta
- Começa com `findBy`, `existsBy` ou `countBy`, seguido dos atributos da entidade (com o nome do Java, não o da coluna)

```java
public interface AutorRepository extends JpaRepository<Autor, UUID> {

    List<Autor> findByNomeContainingIgnoreCase(String nome);

    List<Autor> findByNomeContainingIgnoreCaseAndNacionalidadeContainingIgnoreCase(String nome, String nacionalidade);

    Optional<Autor> findByNomeAndDataNascimentoAndNacionalidade(String nome, LocalDate dataNascimento, String nacionalidade);
}

public interface LivroRepository extends JpaRepository<Livro, UUID> {

    boolean existsByAutor(Autor autor);
}
```

| Parte | O que faz |
|---|---|
| `findBy` | Busca e devolve o registro (`Optional`) ou a lista (`List`) |
| `existsBy` | Só responde se existe (`boolean`), sem trazer o registro |
| `And` / `Or` | Junta duas condições |
| `Containing` | Contém o texto (igual ao `like '%texto%'`) |
| `IgnoreCase` | Ignora maiúsculas e minúsculas |

- O `Containing` e o `IgnoreCase` valem **só para o atributo logo antes deles**. Em `findByNomeAndNacionalidadeContainingIgnoreCase`, o nome é comparado exato e só a nacionalidade usa o `Containing`
- O `Containing` só funciona com texto (`String`). Com `LocalDate`, número ou UUID, a comparação tem que ser exata
- Os parâmetros vão na mesma ordem dos atributos no nome do método
- **Recomendado:** `existsBy` quando só preciso saber se existe, porque não carrega o objeto
- **Funciona, mas não é o ideal:** `findBy(...).isPresent()` para a mesma coisa
- Nome muito grande é sinal de que a consulta deveria ser um `@Query`

### Optional (orElse, orElseThrow, orElseGet)
- O `findById` devolve um `Optional`, porque o registro pode não existir
- `orElse(valor)`: se não achar, usa esse valor no lugar
- `orElseThrow()`: se não achar, lança exceção e para ali
- `orElseGet(() -> ...)`: igual ao `orElse`, mas só calcula o valor se o `Optional` estiver vazio

```java
// Recomendado quando o dado precisa existir (atualizar, excluir, ligar a outro objeto)
Autor autor = repository.findById(id).orElseThrow();

// Com a minha própria exceção
Autor autor = repository.findById(id)
        .orElseThrow(() -> new IllegalArgumentException("Autor não encontrado"));
```

- **Recomendado:** `orElseThrow` quando o dado é obrigatório, porque o erro aparece onde o problema nasceu
- **Funciona, mas não é o ideal:** `orElse(null)`, porque o `null` estoura mais à frente, longe da causa
- **Funciona, mas não é o ideal:** `.get()`, que faz o mesmo que o `orElseThrow()`, mas deixa a intenção menos clara
- O valor dentro do `orElse` é **sempre** calculado, mesmo quando acha o registro. Se for caro de gerar, usar `orElseGet`
- Na mensagem da exceção, não colocar detalhes internos (SQL, nome de tabela), porque podem ir parar na resposta da API

#### map no Optional
- Se o `Optional` tiver valor, aplica a função nele. Se estiver vazio, não faz nada e continua vazio
- Exemplo prático: atualizar um autor só se ele existir

```java
public Optional<Autor> atualizarAutor(UUID id, Autor dadosAtualizados) {
    return repository.findById(id).map(autor -> {
        autor.setNome(dadosAtualizados.getNome());
        return repository.save(autor);
    });
}
// achou --> Optional com o autor atualizado
// não achou --> Optional vazio (o controller responde 404)
```

> ## Transações

### @Transactional
- Transação é um pacote de operações no banco que vale tudo ou nada
- No final, ou faz **commit** (confirma tudo) ou **rollback** (desfaz tudo)
- Exemplo prático: um Pix. Sair o dinheiro de uma conta e entrar na outra precisa acontecer junto
- Import do Spring: `org.springframework.transaction.annotation.Transactional` (o do `jakarta` funciona, mas tem menos recursos)
- Na aplicação, faz commit no final do método
- Rollback automático só com `RuntimeException` (e filhas). Com exceção checada (`IOException`...), por padrão faz commit mesmo assim

```java
@Transactional(rollbackFor = Exception.class)   // faz rollback com qualquer exceção
public void transferir(...) { ... }
```

- Em regra crítica (pagamento, saldo), usar o `rollbackFor`, para o banco não ficar pela metade

### open-in-view
- Por padrão, o Spring deixa a conexão com o banco aberta até a resposta HTTP terminar, inclusive no controller (aparece um `WARN` no log avisando)
- Isso esconde erros de LAZY e segura conexões do banco por mais tempo
- **Recomendado:** desligar, e buscar tudo o que precisa dentro do service

```yaml
spring:
  jpa:
    open-in-view: false
```

### Dirty checking
- Dentro de uma transação, o Hibernate vigia os objetos que buscou
- Se eu alterar um atributo, ele gera o `update` sozinho no final, mesmo sem chamar `save`

```java
@Transactional
public void atualizarData(UUID id) {
    Autor autor = repository.findById(id).orElseThrow();
    autor.setDataNascimento(LocalDate.of(1975, 8, 15));   // vira update no commit
}
```

> ## API REST

### Arquitetura em camadas
- Cada camada tem uma responsabilidade só. A requisição passa por elas em ordem:

```text
cliente --> controller --> service --> validator / repository --> banco
```

| Camada | Para que serve |
|---|---|
| `controller` | Recebe a requisição HTTP, chama o service e devolve a resposta (status + body). Não tem regra de negócio |
| `controller/dto` | Os objetos que entram e saem da API |
| `service` | Regras de negócio. É quem decide o que pode e o que não pode |
| `validator` | Regras de negócio que precisam consultar o banco (ex: autor duplicado). Chamado pelo service |
| `repository` | Acesso ao banco |
| `exceptions` | As minhas exceções, que avisam que uma regra foi quebrada |
| `model` | As entidades |

- O controller conversa só com o service, nunca direto com o repository
- O service é um singleton (uma instância para a aplicação inteira): não guardar dados de usuário em atributos dele
- A injeção é pelo **tipo**: o nome da variável (`service`, `autorService`) é livre
- Padrão de mercado: arquitetura em camadas. A hexagonal e a clean architecture são versões mais rígidas da mesma ideia

### DTO
- Objeto que só carrega os dados que entram e saem da API (Data Transfer Object)
- Fica na fronteira: o controller recebe e devolve DTO, e do service para dentro trabalha a entidade
- Usado como `record`: imutável e sem getters/setters escritos
- Os dados de um record são lidos pelo nome do campo com parênteses: `dto.nome()`. Na entidade, pelo getter: `autor.getNome()`

```java
public record AutorDTO(UUID id, String nome, LocalDate dataNascimento, String nacionalidade) {

    public Autor mapearParaAutor() {
        Autor autor = new Autor();
        autor.setNome(this.nome);
        autor.setDataNascimento(this.dataNascimento);
        autor.setNacionalidade(this.nacionalidade);
        return autor;
    }
}
```

- O `mapearParaAutor` não copia o `id`: quem gera o id é o banco, e não o cliente
- Segurança: receber a entidade direto permite que o cliente mande campos que não deveria (id, datas de auditoria). Isso se chama mass assignment

### Annotations do controller

| Annotation | O que faz |
|---|---|
| `@RestController` | Marca a classe como controller REST (as respostas viram JSON) |
| `@RequestMapping("/autores")` | Caminho base de todos os métodos da classe |
| `@PostMapping`, `@GetMapping`, `@PutMapping`, `@DeleteMapping` | Qual método HTTP cada método Java atende |
| `@PathVariable` | Pega um valor do caminho: `/autores/{id}` |
| `@RequestParam` | Pega um valor da query string: `/autores?nome=Jose` |
| `@RequestBody` | Pega o JSON do corpo da requisição e transforma no DTO |

- `@PathVariable` diz **qual** registro, `@RequestParam` diz **como** filtrar
- `@RequestParam(required = false)`: o parâmetro é opcional e chega como `null` se não vier
- Dados sensíveis (senha, documento) vão no body, nunca na URL, porque a URL fica salva em logs e no histórico do navegador
- Endpoint é o método HTTP + o caminho (`GET /autores/{id}`). URL é o endereço completo (`http://localhost:8080/autores/123`)
- Dois métodos com o mesmo verbo e o mesmo caminho dão erro de `Ambiguous mapping` e a aplicação não sobe
- O navegador só faz `GET` pela barra de endereço. Abrir um endpoint de `POST` nele dá `405 Method Not Allowed`
- `@PathVariable UUID id` é melhor que `String` + `UUID.fromString`: um id inválido vira `400`, e não `500`

### ResponseEntity
- Representa a resposta HTTP inteira: status, cabeçalhos e body
- O tipo entre `< >` é o tipo do **body**. `ResponseEntity<Void>` é uma resposta sem body

| Método | Status | Quando usar |
|---|---|---|
| `ResponseEntity.ok(body)` | `200 OK` | Busca que achou |
| `ResponseEntity.created(location).build()` | `201 Created` | Cadastro feito |
| `ResponseEntity.noContent().build()` | `204 No Content` | Atualização ou exclusão feita, sem nada para devolver |
| `ResponseEntity.notFound().build()` | `404 Not Found` | O registro não existe |
| `ResponseEntity.status(409).body(erro)` | O que eu passar | Qualquer outro status, com body |

- O `.build()` fecha a resposta sem body. O `ok(body)` e o `.body(...)` já fecham com body

### Location no POST
- Depois de um cadastro, o cliente não sabe qual id o banco gerou
- O `201 Created` devolve no cabeçalho `Location` o endereço do registro novo, para o cliente poder buscá-lo

```java
URI location = ServletUriComponentsBuilder
        .fromCurrentRequest()                  // http://localhost:8080/autores
        .path("/{id}")                         // + /{id}
        .buildAndExpand(autorEntidade.getId()) // troca {id} pelo id gerado
        .toUri();

return ResponseEntity.created(location).build();
// Location: http://localhost:8080/autores/3f2a...
```

### map no Stream
- Transforma cada item de uma lista em outra coisa
- Exemplo prático: transformar a lista de entidades em uma lista de DTOs para devolver na API

```java
List<AutorDTO> lista = resultado.stream()
        .map(autor -> new AutorDTO(
                autor.getId(),
                autor.getNome(),
                autor.getDataNascimento(),
                autor.getNacionalidade()))
        .toList();
```

- `autor -> ...` é uma lambda: uma função curta, escrita no lugar onde vai ser usada
- **Recomendado:** `.toList()` (Java 16+), que devolve uma lista que não pode ser alterada
- **Funciona, mas não é o ideal:** `.collect(Collectors.toList())`, a forma antiga e mais longa

### Regra de negócio com validator e exceção
- Exemplo prático: não deixar cadastrar dois autores com o mesmo nome, data de nascimento e nacionalidade
- O validator detecta, a exceção avisa e o controller transforma o aviso em resposta HTTP

```text
validator detecta --> lança RegistroDuplicadoException --> controller captura --> 409
```

```java
public class RegistroDuplicadoException extends RuntimeException {
    public RegistroDuplicadoException(String message) {
        super(message);
    }
}
```

```java
@Component
@RequiredArgsConstructor
public class AutorValidador {

    private final AutorRepository repository;

    public void validar(Autor autor) {
        if (existeAutorCadastrado(autor)) {
            throw new RegistroDuplicadoException("Autor já cadastrado");
        }
    }

    private boolean existeAutorCadastrado(Autor autor) {
        Optional<Autor> autorEncontrado = repository.findByNomeAndDataNascimentoAndNacionalidade(
                autor.getNome(), autor.getDataNascimento(), autor.getNacionalidade());

        if (autor.getId() == null) {
            return autorEncontrado.isPresent();
        }
        return autorEncontrado.isPresent() && !autor.getId().equals(autorEncontrado.get().getId());
    }
}
```

- `id == null` --> é um cadastro: qualquer autor igual encontrado é duplicado
- `id` preenchido --> é uma atualização: só é duplicado se o autor encontrado for **outro** (id diferente). Sem isso, o autor seria duplicado dele mesmo
- Na condição com `&&`, a ordem importa: o `isPresent()` vem antes do `get()`. Se o primeiro lado for `false`, o segundo nem é executado (curto-circuito)
- O service chama o validator antes do `save`, no cadastro **e** na atualização

```java
try {
    service.salvar(autorEntidade);
    return ResponseEntity.created(location).build();
} catch (RegistroDuplicadoException e) {
    var erroDTO = ErroResposta.conflito(e.getMessage());
    return ResponseEntity.status(erroDTO.status()).body(erroDTO);
}
```

- Sem o validator, o duplicado é salvo sem erro nenhum (ou, com `unique` no banco, estoura um `500` genérico)
- Sem tratar a exceção, a resposta continua sendo `500`: quem transforma em `409` é o `catch` (ou o handler global)
- Segurança: um `500` de exceção não tratada pode mostrar detalhes internos (nome de tabela, constraint) para o cliente

#### Regra de exclusão
- Exemplo prático: não deixar excluir um autor que tem livros cadastrados

```java
public void deletar(Autor autor) {
    if (possuiLivro(autor)) {
        throw new OperacaoNaoPermitidaException("Não é permitido excluir um autor que possui livros cadastrados!");
    }
    repository.delete(autor);
}

private boolean possuiLivro(Autor autor) {
    return livroRepository.existsByAutor(autor);
}
```

- A regra fica no service, e o controller só captura a `OperacaoNaoPermitidaException` e responde `400`

### Resposta de erro padronizada
- Todo erro da API volta no mesmo formato, para o cliente saber sempre o que esperar

```java
public record ErroResposta(int status, String mensagem, List<ErroCampo> erros) {

    public static ErroResposta respostaPadrao(String mensagem) {
        return new ErroResposta(HttpStatus.BAD_REQUEST.value(), mensagem, List.of());
    }

    public static ErroResposta conflito(String mensagem) {
        return new ErroResposta(HttpStatus.CONFLICT.value(), mensagem, List.of());
    }
}

public record ErroCampo(String campo, String erro) {
}
```

### Status de erro

| Status | Significado | Exemplo |
|---|---|---|
| `400 Bad Request` | O cliente mandou algo inválido ou que a regra não permite | JSON mal formado, excluir autor com livros |
| `404 Not Found` | O registro não existe | Buscar um id que não está no banco |
| `405 Method Not Allowed` | O caminho existe, mas não com esse método HTTP | `GET` num endpoint que só aceita `POST` |
| `409 Conflict` | Conflito com o que já existe | Autor duplicado |
| `422 Unprocessable Content` | O JSON foi entendido, mas o conteúdo não passa nas regras de validação | Nome em branco, data de nascimento no futuro |
| `500 Internal Server Error` | O servidor quebrou | Exceção não tratada |

- `4xx` --> o erro é do cliente. `5xx` --> o erro é do servidor
- Um erro causado pelo cliente nunca deveria chegar como `500`
- Para erro de validação, o mercado usa `400` ou `422`. O `400` é mais comum, o `422` é mais preciso

### Nomes de exceções e classes
- Padrão de mercado: toda exceção termina com `Exception` (`RegistroDuplicadoException`, `OperacaoNaoPermitidaException`)
- Uma classe `public` precisa ter **o mesmo nome do arquivo**. Renomear só o arquivo (ou só a classe) quebra a compilação
- Para renomear, usar o Shift+F6 do IntelliJ, que atualiza a classe, o arquivo e todos os imports juntos

### Bean Validation
- Valida o **formato** dos dados que chegam na API antes de chegarem no service (campo vazio, tamanho, data no futuro)
- Regra de negócio que consulta o banco (autor duplicado) continua no validator
- Não precisa de `<version>`: o Spring Boot já gerencia a versão

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

- As annotations ficam no DTO, e o `@Valid` fica no controller. **Sem o `@Valid`, as annotations são ignoradas sem nenhum aviso**
- O `@Valid` precisa estar em todo endpoint que recebe o DTO (POST **e** PUT)

```java
public record AutorDTO(
        UUID id,
        @NotBlank(message = "Campo obrigatório")
        @Size(max = 100, message = "Máximo de 100 caracteres")
        String nome,
        @NotNull(message = "Campo obrigatório")
        @PastOrPresent(message = "Não pode ser uma data futura")
        LocalDate dataNascimento,
        @NotBlank(message = "Campo obrigatório")
        @Size(max = 50, message = "Máximo de 50 caracteres")
        String nacionalidade) {
}
```

```java
@PostMapping
public ResponseEntity<Object> salvar(@RequestBody @Valid AutorDTO autor) { ... }

@PutMapping("/{id}")
public ResponseEntity<Object> atualizarAutor(@PathVariable UUID id, @RequestBody @Valid AutorDTO dto) { ... }
```

| Annotation | Valida | Usar em |
|---|---|---|
| `@NotBlank` | Não pode ser nulo, vazio nem só espaços | Texto (`String`) |
| `@NotNull` | Não pode ser nulo | O que não é texto (`LocalDate`, `BigDecimal`, `UUID`, enum) |
| `@NotEmpty` | Não pode ser nulo nem vazio (espaços passam) | Listas |
| `@Size(max = 100)` | Tamanho do texto | Texto, com o mesmo tamanho da coluna do banco |
| `@Positive` | Maior que zero | Números (preço) |
| `@Past` | Antes de hoje | Data de nascimento |
| `@PastOrPresent` | Antes de hoje ou hoje | Data de publicação |
| `@Future` / `@FutureOrPresent` | Depois de hoje (ou hoje) | Vencimento, agendamento |

| Valor recebido | `@NotNull` | `@NotEmpty` | `@NotBlank` |
|---|---|---|---|
| `null` | barra | barra | barra |
| `""` | deixa passar | barra | barra |
| `"   "` | deixa passar | deixa passar | barra |

- `@NotBlank` só funciona em texto. Num `LocalDate`, o erro só aparece quando a validação roda
- `@Past`, `@Size` e as outras aceitam `null`: para o campo ser obrigatório, combinar com `@NotNull` ou `@NotBlank`
- O `@Size` igual ao tamanho da coluna evita que o banco recuse o valor e a resposta vire `500`
- Segurança: limitar o tamanho dos campos protege contra textos gigantes mandados para sobrecarregar o banco

#### Onde colocar as annotations
- Em classe, método e atributo de entidade: **em cima**, uma por linha
- Em parâmetro de método e componente de record: **do lado** (`@Valid AutorDTO dto`, `@NotBlank String nome`). Se ficar longa (com `message` ou várias juntas), **em cima**
- Usar o mesmo estilo no projeto inteiro

### Handler global de exceções
- Uma classe que trata os erros de **todos os controllers** num lugar só, sempre no mesmo formato
- Tira os `try/catch` dos controllers

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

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
}
```

| Parte | O que faz |
|---|---|
| `@RestControllerAdvice` | Transforma a classe numa central de erros para todos os controllers (retorno em JSON) |
| `@ExceptionHandler(X.class)` | Diz qual tipo de erro o método trata (e as filhas dele) |
| `@ResponseStatus` | Define o status HTTP **de verdade** da resposta |
| `MethodArgumentNotValidException` | Erro que o Spring lança quando o `@Valid` reprova o DTO |
| `getFieldErrors()` | Lista dos campos que falharam, com o nome e a mensagem do DTO |
| `.map(fe -> new ErroCampo(...))` | Converte o `FieldError` do Spring no meu `ErroCampo`, só com o necessário |

```text
POST com nome vazio --> @Valid reprova --> Spring lança MethodArgumentNotValidException
--> handler encontra o método --> converte os erros --> responde 422 + JSON
```

```json
{
  "status": 422,
  "mensagem": "Erro de validação",
  "erros": [
    { "campo": "nome", "erro": "Campo obrigatório" }
  ]
}
```

- Sem o `@ResponseStatus`, a resposta HTTP sai com `200`, e o `422` aparece só dentro do JSON. Quem vale é o status da resposta
- **Recomendado:** `@ResponseStatus` quando o status é sempre o mesmo; `ResponseEntity` quando o status varia
- No Spring 7 (Boot 4), `HttpStatus.UNPROCESSABLE_ENTITY` está depreciado: usar `HttpStatus.UNPROCESSABLE_CONTENT` (mesmo `422`, nome atualizado pela RFC 9110)
- Um `UUID` inválido no `@PathVariable` lança outro erro (`MethodArgumentTypeMismatchException`), que precisa de um `@ExceptionHandler` próprio
- Segurança: num handler genérico para `Exception.class`, nunca devolver o `e.getMessage()`. Mensagem genérica na resposta, detalhe só no log

> ## Conceitos de Java

### Literal de classe (.class)
- `Autor.class` se refere ao **tipo** Autor, e não a um objeto: não cria nada e não carrega dados
- `new Autor()` --> cria um objeto | `Autor.class` --> só diz "o tipo Autor"
- Vai no nome da classe. A partir de um objeto, usar `objeto.getClass()`
- Não guarda nada do que foi feito com um objeto: sabe quais métodos o tipo **tem**, não quais foram **chamados**

| Onde aparece | O que está dizendo |
|---|---|
| `SpringApplication.run(Application.class, args)` | Começa a aplicação por esta classe (lê as annotations dela e escaneia o pacote dela) |
| `@ExceptionHandler(MethodArgumentNotValidException.class)` | Este método trata esse tipo de erro |
| `@Transactional(rollbackFor = Exception.class)` | Faz rollback com esse tipo de exceção |
| `objectMapper.readValue(json, AutorDTO.class)` | Converte o JSON nesse tipo |
| `@EntityListeners(AuditingEntityListener.class)` | Usa essa classe como vigia da entidade |

- Uso mais comum: entregar um tipo para o framework trabalhar com ele
- Os frameworks (Hibernate, Jackson) usam o `.class` como mapa para ler os campos e preencher os objetos (reflection)

```java
Class<Autor> tipo = Autor.class;
tipo.getSimpleName();         // --> "Autor"
tipo.getDeclaredFields();     // --> os campos declarados (a descrição, não os valores)
```

> ## Testes

### @SpringBootTest
- Sobe a aplicação inteira no teste, com o mesmo `application.yaml` e o mesmo banco
- Sem ele, o Spring não participa do teste e o `@Autowired` fica `null`
- `@Autowired` no atributo é aceitável em teste, porque quem cria a classe é o JUnit
- No JUnit 5, a classe e os métodos de teste não precisam ser `public`

```java
@SpringBootTest
class AutorRepositoryTest {

    @Autowired
    AutorRepository repository;

    @Test
    @DisplayName("save: deve criar o autor")
    void salvarTest() {
        Autor autor = new Autor();
        autor.setNome("José");
        autor.setNacionalidade("Brasileiro");
        autor.setDataNascimento(LocalDate.of(1950, 1, 25));

        var autorSalvo = repository.save(autor);
        assertNotNull(autorSalvo.getId());
    }
}
```

- Como usa o banco de verdade, o `save` do teste salva de verdade

### @Transactional no teste
- Em teste, o `@Transactional` faz **rollback** automático no final de cada método, e o banco fica como estava
- Na classe vale para todos os métodos, mas também pode ir em um método só
- O Hibernate pode segurar o SQL até o commit. Como o teste não faz commit, o SQL pode nem aparecer no log. O `saveAndFlush` força o envio na hora
- `@Commit` (`org.springframework.test.annotation.Commit`) faz um teste específico salvar de verdade
- O rollback só desfaz o que está dentro daquela transação (código em outra thread ou em outra transação não é desfeito)
- Nunca apontar os testes para o banco de produção: um `@Commit` esquecido altera dados reais

### Teste de integração x teste unitário

| | Teste unitário | Teste de integração |
|---|---|---|
| Usa banco? | Não (usa mock) | Sim |
| Sobe o Spring? | Não | Sim (`@SpringBootTest`) |
| Velocidade | Milissegundos | Segundos |
| Testa | A lógica de uma classe | As peças funcionando juntas |

- `@DataJpaTest`: sobe só a parte de JPA (repositories e entidades), sem o resto da aplicação. Já vem com rollback automático (slice test)
- Pirâmide de testes: muitos unitários e menos de integração, porque os de integração são mais lentos
- Padrão de mercado: banco separado só para os testes (ex: Testcontainers, que sobe um PostgreSQL descartável no Docker)

### @DisplayName
- O que vem antes dos dois-pontos é o alvo do teste: o método no repository (`save:`, `findAll:`) e a rota no controller (`POST /products:`)
- Não usar verbo HTTP em teste de repository, porque o repository não trabalha com HTTP

> ## Lombok

### Lombok
- Biblioteca que gera getters, setters e construtores na compilação, a partir de annotations
- Os métodos existem, mas não aparecem no código
- Muito usado em projetos Spring, principalmente nas entidades

```java
@Entity
@Table(name = "autor")
@Getter
@Setter
@NoArgsConstructor
public class Autor { ... }
```

| Annotation | O que gera |
|---|---|
| `@Getter` | Os getters de todos os atributos |
| `@Setter` | Os setters de todos os atributos |
| `@NoArgsConstructor` | O construtor vazio (obrigatório para o JPA) |
| `@RequiredArgsConstructor` | O construtor com os atributos `final` (usado para a injeção de dependência) |
| `@ToString` | O `toString` com todos os atributos |
| `@Data` | Getters, setters, `equals`, `hashCode` e `toString` juntos |

- **Recomendado em entidades:** `@Getter` e `@Setter` separados
- **Não recomendado em entidades:** `@Data`, porque o `equals`, o `hashCode` e o `toString` usam todos os atributos. Com relacionamentos (Autor --> Livros --> Autor...), pode gerar consultas desnecessárias ou até um loop infinito (`StackOverflowError`)
- Nos DTOs, os `records` do Java estão substituindo o Lombok
- Precisa da dependência no `pom.xml` e do annotation processing ativado na IDE

### @RequiredArgsConstructor
- Gera o construtor com todos os atributos `final`, que é o construtor que o Spring usa para injetar as dependências

```java
// Sem Lombok
@Service
public class AutorService {

    private final AutorRepository repository;
    private final AutorValidador validator;

    public AutorService(AutorRepository repository, AutorValidador validator) {
        this.repository = repository;
        this.validator = validator;
    }
}

// Com Lombok: o mesmo construtor, gerado na compilação
@Service
@RequiredArgsConstructor
public class AutorService {

    private final AutorRepository repository;
    private final AutorValidador validator;
}
```

- Só entram no construtor os atributos `final`. Sem o `final`, o atributo fica `null`
- **Recomendado:** injeção pelo construtor (com ou sem Lombok), porque os atributos podem ser `final` e a classe é fácil de testar
- **Funciona, mas não é o ideal:** `@Autowired` no atributo, fora dos testes

### @ToString e @ToString.Exclude
- Sem `toString`, o Java imprime o padrão da classe `Object`: o nome da classe e um código de memória (`Autor@3f2a1b`)
- Em entidade com relacionamento, a lista precisa ficar de fora do `toString`, senão ele busca a lista no banco (ou dá `LazyInitializationException`) e pode entrar em loop com o outro lado

```java
@ToString
public class Autor {

    @OneToMany(mappedBy = "autor")
    @ToString.Exclude
    private List<Livro> livros;
}
```

- **Recomendado:** `@ToString.Exclude` em cima do atributo
- **Funciona, mas não é o ideal:** `@ToString(exclude = "livros")` na classe, porque o nome fica numa String e para de funcionar sem erro se o atributo for renomeado