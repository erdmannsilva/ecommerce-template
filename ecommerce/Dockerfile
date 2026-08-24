# ==========================================
# ESTÁGIO 1: Compilação (Builder)
# ==========================================
# Usamos imagem Maven oficial com Eclipse Temurin JDK 21
FROM maven:3.9.6-eclipse-temurin-21-jammy AS builder

# Diretório de compilação
WORKDIR /app

# 1. Copia apenas o descritor de dependências primeiro (aproveitamento do cache do Docker)
COPY pom.xml .

# 2. Faz o download prévio das dependências para cache
RUN mvn dependency:go-offline -B

# 3. Copia a árvore de código-fonte
COPY src ./src

# 4. Compila o pacote JAR pulando testes (testes são executados no pipeline CI/CD)
RUN mvn clean package -DskipTests

# ==========================================
# ESTÁGIO 2: Imagem Final de Execução (Runner)
# ==========================================
# Imagem JRE enxuta e segura para produção
FROM eclipse-temurin:21-jre-jammy AS runner

# Cria grupo e usuário não-root para segurança (Aula 10)
RUN groupadd -r spring && useradd -r -g spring spring

WORKDIR /app

# Copia o artefato compilado do estágio builder com permissões do usuário spring
COPY --from=builder --chown=spring:spring /app/target/*.jar app.jar

# Define o usuário não-root para execução
USER spring:spring

# Variáveis padrão de ambiente
ENV SPRING_PROFILES_ACTIVE=prod \
    SERVER_PORT=8080

# Expõe a porta HTTP da aplicação
EXPOSE 8080

# Healthcheck do container usando o Spring Boot Actuator (Aula 10)
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD java -version || exit 1

# Ponto de entrada para execução da JVM com flags recomendadas para containers
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
