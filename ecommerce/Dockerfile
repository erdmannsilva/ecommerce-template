# ==========================================
# ESTÁGIO 1: Compilação (Builder)
# ==========================================
# Usamos a imagem oficial do Maven com JDK 21 (Eclipse Temurin) para compilar
FROM maven:3.9.6-eclipse-temurin-21-jammy AS builder

# Define o diretório de trabalho no container
WORKDIR /app

# Copia o pom.xml para resolver as dependências
COPY pom.xml .

# Baixa as dependências em cache (agiliza os próximos builds se o pom não mudar)
RUN mvn dependency:go-offline -B

# Copia a pasta com o código-fonte da aplicação
COPY src ./src

# Compila a aplicação e gera o JAR executável, pulando os testes para fins de build rápido
RUN mvn clean package -DskipTests

# ==========================================
# ESTÁGIO 2: Execução (Runner)
# ==========================================
# Usamos uma imagem JRE leve baseada no Ubuntu Jammy, contendo apenas o runtime do Java 21
FROM eclipse-temurin:21-jre-jammy AS runner

WORKDIR /app

# Copia apenas o arquivo JAR compilado do estágio anterior para o ambiente final
COPY --from=builder /app/target/ecommerce-0.0.1-SNAPSHOT.jar app.jar

# Variáveis de ambiente configuráveis em tempo de execução
ENV SPRING_PROFILES_ACTIVE=prod
ENV DB_HOST=mysql
ENV DB_USER=root
ENV DB_PASSWORD=root

# Expõe a porta padrão da aplicação Spring Boot
EXPOSE 8080

# Comando executado ao iniciar o container
ENTRYPOINT ["java", "-jar", "app.jar"]
