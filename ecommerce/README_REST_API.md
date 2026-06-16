# 🚀 Aula 5: API RESTful com Spring Boot — Guia Didático e Prático

Este guia foi elaborado para explicar de forma **clara, didática e aprofundada** todas as mudanças realizadas no projeto para atender e exemplificar os conceitos ensinados na **Aula 5: API RESTful com Spring Boot**.

---

## 📖 1. Resumo dos Conceitos Teóricos Aplicados (Aula 5)

A transição de uma aplicação web tradicional baseada em templates (Thymeleaf/Spring MVC) para uma **API RESTful** envolve mudanças cruciais de paradigma de desenvolvimento. Abaixo, detalhamos como os slides teóricos foram materializados em código real no projeto:

### 1.1 REST x MVC (Slide 34)
*   **O que era (MVC tradicional - Thymeleaf):** Nossos controladores em `br.com.ecommerce.ecommerce.controller` utilizavam a anotação `@Controller`. Eles interceptavam a requisição HTTP do navegador, buscavam dados do banco, injetavam esses dados em um `Model` e retornavam uma String com o nome da view HTML (ex: `"produtos"`), fazendo com que o servidor renderizasse a página (Server-Side Rendering) e devolvesse HTML puro para o browser.
*   **O que criamos (REST API):** Introduzimos a anotação `@RestController` sob o pacote `br.com.ecommerce.ecommerce.api`. Nesses novos controladores, o servidor **não renderiza HTML**. Ele retorna **dados puros** (geralmente serializados no formato **JSON**), permitindo que qualquer cliente HTTP (aplicativos móveis, Single Page Applications com React/Vue/Angular, ou outros servidores) consuma esses dados de forma independente da interface (Slide 35).

### 1.2 O uso de DTOs com Java Records (Slides 23, 24 e 25)
*   **O problema de expor Entidades:** Expor a entidade JPA de banco de dados (`Categoria` ou `Produto`) diretamente na API expõe detalhes de infraestrutura (como senhas, colunas internas de controle ou relacionamentos recursivos que podem gerar loops infinitos na serialização JSON).
*   **A Solução (DTO):** Criamos a camada de **Data Transfer Objects (DTO)** usando **Java Records** (introduzidos no Java 16+ e recomendados no Slide 24). Os records são perfeitos para isso porque:
    1.  São **imutáveis** por padrão (campos `private final`).
    2.  São extremamente **concisos**: uma única linha de código gera o construtor, os métodos getters (`nome()`, `preco()`), `equals()`, `hashCode()` e `toString()`.
    3.  Desacoplam a estrutura de banco de dados do contrato de comunicação da API (Slide 23).
*   **Conversão Entidade ➡️ DTO (Slide 25):** Utilizamos a API de `Streams` do Java 8+ com expressões lambda e mapeamento funcional para transformar coleções de entidades do banco de dados em listas de DTOs de forma limpa e performática.

### 1.3 Injeção de Dependência via Construtor (Slide 11)
Substituímos o uso antigo do `@Autowired` diretamente nos campos (injeção por campo) pela **injeção via construtor**, recomendada formalmente pela equipe do Spring Boot pelas seguintes razões:
*   **Imutabilidade:** Os campos injetados podem ser declarados como `private final`.
*   **Obrigatoriedade:** Impede a inicialização da classe com dependências nulas (evitando `NullPointerException`).
*   **Testabilidade:** Permite injetar facilmente instâncias mockadas (simuladas) em testes unitários sem a necessidade de levantar o contexto do Spring.

### 1.4 Bean Validation (Slides 26 e 27)
Incorporamos validações declarativas na camada de DTOs utilizando a especificação do Jakarta Bean Validation (JSR 380):
*   `@NotBlank`: Garante que o campo não seja nulo, vazio ou composto apenas por espaços.
*   `@Size`: Limita o número de caracteres de strings.
*   `@DecimalMin` e `@Min`: Garantem que preços e estoques não possam receber valores negativos.
*   No controlador, ativamos a validação automática marcando o DTO recebido com a anotação `@Valid` (Slide 27).

### 1.5 Tratamento Global de Erros (Slide 30)
Para evitar que o cliente receba telas de erro padrão do Spring (Whitelabel Error Pages) ou o stacktrace do Java (o que é uma falha grave de segurança), implementamos a classe `GlobalExceptionHandler` utilizando a anotação `@RestControllerAdvice`.
*   Ela intercepta exceções em tempo de execução e monta uma resposta JSON legível, acompanhada do código de status HTTP correto.
*   Erros de validação (Bean Validation) devolvem uma lista detalhada de quais campos falharam na validação, com suas respectivas mensagens didáticas (HTTP 400 Bad Request).

---

## 🛠️ 2. Estrutura de Arquivos e Mudanças Realizadas

Seguindo à risca a arquitetura recomendada (Slide 9 e 33), as pastas do projeto agora estão organizadas da seguinte forma:

```
ecommerce/src/main/java/br/com/ecommerce/ecommerce/
 ├── api/                          <- [NOVO] Pacote para APIs RESTful (Slide 33)
 │    ├── CategoryRestController.java  <- [NOVO] Exercício final da Aula 5 (Slide 44)
 │    ├── ProductRestController.java   <- [NOVO] CRUD de Produtos completo
 │    └── exception/               <- [NOVO] Camada de tratamento de erros
 │         └── GlobalExceptionHandler.java <- [NOVO] Handler Global da API (Slide 30)
 ├── dto/
 │    ├── CategoriaDTO.java        <- [ATUALIZADO] Convertido de classe clássica para Record + Validação
 │    └── ProdutoDTO.java          <- [NOVO] Record para tráfego seguro de Produtos
 ├── model/                        <- Entidades JPA (Categoria, Produto, etc.)
 ├── repository/                   <- Interfaces de acesso a dados (Spring Data)
 ├── service/                      <- Regras de negócio da aplicação
 └── controller/                   <- Controladores MVC tradicionais (Thymeleaf)
```

### Arquivos Adicionais Criados na Raiz do Projeto:
*   `test.http`: Arquivo interativo contendo todas as requisições HTTP prontas para testar a API no VSCode através do REST Client (Slide 22).

---

## 🔌 3. Detalhes das Rotas da API Rest

### 3.1 Endpoints de Categorias (`/api/categories`)
| Método | Endpoint | Descrição | Status HTTP de Sucesso | Status de Erro Comum |
| :--- | :--- | :--- | :--- | :--- |
| **GET** | `/api/categories` | Listagem paginada e ordenada de categorias. | `200 OK` | `500 Internal Error` |
| **GET** | `/api/categories/{id}` | Busca de uma categoria específica por ID. | `200 OK` | `404 Not Found` |
| **POST** | `/api/categories` | Cria uma categoria. Valida nome obrigatório. | `201 Created` | `400 Bad Request` |
| **PUT** | `/api/categories/{id}` | Atualiza uma categoria existente por completo. | `200 OK` | `404 Not Found`, `400 Bad Request` |
| **DELETE**| `/api/categories/{id}` | Remove uma categoria. Valida dependências. | `204 No Content` | `404 Not Found`, `400 Bad Request` (caso tenha produtos) |

> [!TIP]
> **Paginação em Categorias:** Ao fazer um GET `/api/categories?page=0&size=2&sort=nome,asc`, o Spring injeta automaticamente o objeto `Pageable` e executa um select paginado eficiente no banco de dados, devolvendo além dos registros um metadado rico sobre a paginação (total de páginas, registros totais, se é a primeira ou última página, etc.).

### 3.2 Endpoints de Produtos (`/api/products`)
| Método | Endpoint | Descrição | Status HTTP de Sucesso | Status de Erro Comum |
| :--- | :--- | :--- | :--- | :--- |
| **GET** | `/api/products` | Listagem paginada e ordenada de produtos. | `200 OK` | `500 Internal Error` |
| **GET** | `/api/products/{id}` | Busca de um produto por ID. | `200 OK` | `404 Not Found` |
| **POST** | `/api/products` | Cria um produto. Valida campos e Categoria. | `201 Created` | `400 Bad Request` |
| **PUT** | `/api/products/{id}` | Atualiza um produto. Valida campos e Categoria.| `200 OK` | `404 Not Found`, `400 Bad Request` |
| **DELETE**| `/api/products/{id}` | Remove um produto do catálogo. | `204 No Content` | `404 Not Found` |

---

## 🧪 4. Como Executar e Testar o Projeto

### Passo 1: Executar a Aplicação Spring Boot
Na pasta raiz do projeto (`c:\Projetos\ecommerce-template\ecommerce`), execute o comando para subir a aplicação:
```powershell
.\mvnw.cmd spring-boot:run
```
O servidor iniciará na porta padrão `8080` com o banco de dados em memória **H2** habilitado e populado automaticamente pela classe `DataLoader.java`.

### Passo 2: Executar as Requisições no VSCode
1.  Abra a pasta do projeto no VSCode.
2.  Instale a extensão **REST Client** (ID da extensão: `humao.rest-client`), caso ainda não a tenha (Slide 21).
3.  Abra o arquivo `test.http` localizado na pasta raiz `ecommerce/test.http` (Slide 22).
4.  Clique no link azul **"Send Request"** que aparece logo acima de qualquer requisição.
5.  O VSCode abrirá uma aba à direita exibindo a resposta HTTP real enviada pela nossa API, incluindo Headers (`Content-Type`, `Location`, etc.), Status HTTP (`200`, `201`, `204`, `400`, `404`) e o payload JSON formatado.
