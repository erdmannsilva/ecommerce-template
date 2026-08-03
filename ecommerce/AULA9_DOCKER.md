# 🐳 Aula 9: Dockerização e Containerização com Spring Boot & MySQL

Bem-vindo ao guia prático da **Aula 9**. Hoje aprenderemos como empacotar a nossa API RESTful do e-commerce utilizando **Docker** e gerenciar múltiplos containers de forma coordenada via **Docker Compose**.

---

## 📖 1. Conceitos Teóricos Básicos

### O que é o Docker?
O Docker é uma plataforma que permite isolar a aplicação e suas dependências (banco de dados, bibliotecas, runtime, etc.) dentro de unidades chamadas **Containers**. Isso elimina o famoso problema do *"na minha máquina funciona"*, garantindo que o sistema rode da mesma forma em qualquer computador, servidor ou nuvem.

### O que é um Dockerfile Multi-stage?
Construir imagens Docker eficientes é crucial. Se usarmos a mesma imagem do Maven (que contém compiladores e ferramentas pesadas) para rodar o app em produção, teremos uma imagem final gigantesca (cerca de 800MB a 1GB).
*   **O Multi-stage Build** nos permite dividir o processo em etapas (stages).
*   No **Estágio 1 (builder)**, usamos o JDK completo + Maven para baixar dependências e compilar o código gerando o arquivo JAR.
*   No **Estágio 2 (runner)**, copiamos *apenas* o arquivo JAR compilado para dentro de uma imagem ultra leve contendo apenas o JRE (Java Runtime Environment).
*   **Resultado:** Uma imagem final limpa de aproximadamente **250MB**, mais segura (menos ferramentas para hackers usarem) e muito mais rápida para transferir na rede (deploy).

### O que é o Docker Compose?
O Docker Compose é uma ferramenta para definir e rodar aplicações multi-container. No nosso e-commerce, precisamos de dois serviços rodando ao mesmo tempo:
1.  A nossa aplicação Spring Boot (`app`).
2.  O banco de dados relacional (`mysql`).
O Compose nos permite declarar ambos em um único arquivo YAML (`docker-compose.yml`), configurar redes virtuais compartilhadas para que eles conversem entre si, declarar volumes para não perder dados, e definir regras de inicialização inteligente.

---

## 🛠️ 2. Entendendo os Arquivos de Configuração

### 2.1 O Dockerfile (`ecommerce/Dockerfile`)
Abra o arquivo [`Dockerfile`](file:///c:/Projetos/ecommerce-template/ecommerce/Dockerfile) e observe a estrutura:

```dockerfile
# ESTÁGIO 1: Compilação (Builder)
FROM maven:3.9.6-eclipse-temurin-21-jammy AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

# ESTÁGIO 2: Execução (Runner)
FROM eclipse-temurin:21-jre-jammy AS runner
WORKDIR /app
COPY --from=builder /app/target/ecommerce-0.0.1-SNAPSHOT.jar app.jar

ENV SPRING_PROFILES_ACTIVE=prod
ENV DB_HOST=mysql
ENV DB_USER=root
ENV DB_PASSWORD=root

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

*   `AS builder` e `AS runner` definem as etapas independentes do build.
*   `RUN mvn dependency:go-offline -B` pré-carrega as dependências em uma camada de cache do Docker. Se o arquivo `pom.xml` não mudar, o Docker pula esse passo nos próximos builds, economizando tempo e banda de internet.
*   `COPY --from=builder` copia o JAR construído na etapa anterior para o container atual.
*   `ENV` define variáveis que sobrescrevem as configurações do Spring Boot (como conexões de banco), permitindo rodar a imagem com diferentes credenciais em produção sem alterar o código Java.

### 2.2 O Docker Compose (`docker-compose.yml`)
Abra o arquivo [`docker-compose.yml`](file:///c:/Projetos/ecommerce-template/docker-compose.yml) na raiz do projeto:

```yaml
version: '3.9'

services:
  mysql:
    image: mysql:8
    container_name: ecommerce_mysql
    restart: unless-stopped
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: ecommerce_db
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost", "-u", "root", "-proot"]
      interval: 10s
      timeout: 5s
      retries: 5

  app:
    build:
      context: ./ecommerce
      dockerfile: Dockerfile
    container_name: ecommerce_app
    restart: always
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - DB_HOST=mysql
      - DB_USER=root
      - DB_PASSWORD=root
    depends_on:
      mysql:
        condition: service_healthy

volumes:
  mysql_data:
```

*   `volumes`: Mapeia a pasta interna do MySQL `/var/lib/mysql` para um volume persistente do Docker no seu HD chamado `mysql_data`. Se o container for recriado, os seus registros de produtos e categorias não serão apagados.
*   `healthcheck`: O MySQL demora alguns segundos para inicializar as tabelas e aceitar conexões. Esse script faz um ping no banco a cada 10 segundos.
*   `depends_on`: Diz que o container da aplicação Java (`app`) deve aguardar a inicialização do `mysql` e **somente iniciar** quando o banco estiver no estado `service_healthy`. Isso evita erros clássicos de conexão recusada na inicialização do Spring Boot.

---

## 🚀 3. Guia de Comandos do Laboratório (Passo a Passo)

### Passo 1: Construir a imagem da aplicação
Abra um terminal PowerShell na raiz do projeto (`c:\Projetos\ecommerce-template`) e execute:
```powershell
docker compose build
```
O Docker irá executar o build multi-stage. Observe o download das dependências do Maven no primeiro estágio e o empacotamento enxuto no segundo estágio.

### Passo 2: Subir os containers em segundo plano
Inicie os serviços do banco e da aplicação com o comando:
```powershell
docker compose up -d
```
*A flag `-d` (detached) roda os containers em segundo plano, liberando o terminal.*

### Passo 3: Verificar o status dos containers
Execute o comando abaixo para validar se ambos os containers estão saudáveis e rodando:
```powershell
docker compose ps
```
Você deverá ver algo similar a:
```
NAME              IMAGE       COMMAND                  SERVICE   CREATED         STATUS                   PORTS
ecommerce_app     app         "java -jar app.jar"      app       2 minutes ago   Up 2 minutes             0.0.0.0:8080->8080/tcp
ecommerce_mysql   mysql:8     "docker-entrypoint.s…"   mysql     2 minutes ago   Up 2 minutes (healthy)   0.0.0.0:3306->3306/tcp
```

### Passo 4: Monitorar os logs da Aplicação
Para acompanhar o carregamento do Spring Boot no Docker e ver mensagens do console, use:
```powershell
docker compose logs -f app
```
*Pressione `Ctrl + C` no terminal para parar de seguir os logs.*

---

## 🧪 4. Verificação Prática das APIs

Com os containers rodando no Docker, a porta `8080` de seu localhost está mapeada para a aplicação no container. Vamos realizar os testes de integração reais no banco MySQL:

1.  Abra o arquivo [`test.http`](file:///c:/Projetos/ecommerce-template/ecommerce/test.http) no VSCode.
2.  Faça login no endpoint `/api/auth/login` (Slide de credenciais).
3.  Crie uma nova categoria enviando um POST no endpoint `/api/categories` com o JSON:
    ```json
    {
      "nome": "Decoração de Interiores"
    }
    ```
4.  Consulte o banco fazendo um GET em `/api/categories` para garantir que o registro foi persistido no banco MySQL de produção!

### Testando a Persistência de Dados (Volumes):
1.  Pare os containers e delete-os executando:
    ```powershell
    docker compose down
    ```
2.  Suba tudo novamente com `docker compose up -d`.
3.  Faça um GET novamente na rota `/api/categories` e confirme que a categoria `"Decoração de Interiores"` criada anteriormente **continua cadastrada**, provando o sucesso do volume persistente `mysql_data` configurado no Docker Compose!

### Finalizar o Laboratório:
Quando terminar seus testes e quiser derrubar todo o ambiente de containers, execute:
```powershell
docker compose down
```

---

## 🧪 5. Testes Unitários de Negócio com Mockito (Aprofundamento)

Para complementar a containerização em produção, a **Aula 9** aborda a criação de **Testes Unitários Rápidos e Isolados** utilizando o Mockito.

### Testes de Integração vs. Testes Unitários com Mocks
*   **Testes de Integração (`@SpringBootTest`):** Inicializam todo o contexto do Spring Boot, conectam ao banco H2/MySQL e sobem todas as dependências. Eles validam se a aplicação funciona em conjunto de ponta a ponta, mas são lentos (demoram segundos ou minutos para rodar).
*   **Testes Unitários (Mockito):** Não inicializam o Spring Boot nem dependem de banco de dados. Eles isolam a classe que estamos testando (por exemplo, `ClienteService`) e utilizam "dublês de teste" (Mocks) para simular o comportamento de suas dependências (como `ClienteRepository`). Eles rodam instantaneamente (milissegundos).

### Estrutura do Teste (`ClienteServiceTest.java`)
Abra a classe de teste criada em [`ClienteServiceTest.java`](file:///c:/Projetos/ecommerce-template/ecommerce/src/test/java/br/com/ecommerce/ecommerce/ClienteServiceTest.java) para entender a estrutura didática:

*   `@ExtendWith(MockitoExtension.class)`: Habilita o Mockito no JUnit 5.
*   `@Mock`: Indica que o repositório `ClienteRepository` é um mock (simulação).
*   `@InjectMocks`: Cria a classe de serviço real e injeta nela o repositório simulado.
*   `when(...).thenReturn(...)`: Define as regras do mock. E.g., *"Quando chamarem findByEmail com o email X, retorne um objeto vazio (e-mail disponível)"*.
*   `assertThrows(...)`: Garante que o método lança uma exceção de validação de negócios correta em caso de e-mail ou CPF duplicados.
*   `verify(repository, times(1)).save(...)`: Confirma se o método de salvar foi invocado a quantidade correta de vezes.

### Comando para Executar Apenas os Testes Unitários
No terminal, execute o comando abaixo para rodar apenas os testes do `ClienteServiceTest`:
```powershell
.\mvnw.cmd test -Dtest=ClienteServiceTest
```
Você verá que a suíte roda em frações de segundos, confirmando o sucesso de todas as regras de negócios estruturadas!
```
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.985 s -- in br.com.ecommerce.ecommerce.ClienteServiceTest
[INFO] BUILD SUCCESS
```

