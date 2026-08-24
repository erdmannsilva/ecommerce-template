# 🚀 Aula 10 - Deploy e Ambientes com CI/CD para Projeto Spring Boot + MySQL

Nesta aula prática integradora, consolidamos os conceitos de **Arquitetura de Sistemas**, **Containerização com Docker Multi-Stage**, **Orquestração com Docker Compose**, **Observabilidade com Spring Boot Actuator e Prometheus**, e **Automação de Pipelines CI/CD com GitHub Actions** para publicação em servidores de produção (VPS/EC2).

---

## 📑 Sumário
1. [Objetivos de Aprendizagem](#1-objetivos-de-aprendizagem)
2. [Arquitetura da Solução](#2-arquitetura-da-solução)
3. [Containerização Eficiente (Dockerfile Multi-Stage)](#3-containerização-eficiente-dockerfile-multi-stage)
4. [Orquestração com Docker Compose](#4-orquestração-com-docker-compose)
5. [Observabilidade: Actuator, Prometheus e Grafana](#5-observabilidade-actuator-prometheus-e-grafana)
6. [Pipeline de CI/CD com GitHub Actions](#6-pipeline-de-cicd-com-github-actions)
7. [Provisionamento e Preparação do Servidor VPS/EC2](#7-provisionamento-e-preparação-do-servidor-vpsec2)
8. [Matriz de Decisão Arquitetural & Trade-offs](#8-matriz-de-decisão-arquitetural--trade-offs)
9. [Checklist de Pré-Produção](#9-checklist-de-pré-produção)
10. [Estratégias de Rollback & Troubleshooting](#10-estratégias-de-rollback--troubleshooting)

---

## 1. Objetivos de Aprendizagem
- **Containerização:** Criar imagens Docker multi-stage enxutas e seguras para aplicações Spring Boot com JVM otimizada.
- **Orquestração Local & Produção:** Configurar serviços interdependentes (`app`, `mysql`, `prometheus`, `grafana`) com *Health Checks* e volumes persistentes.
- **Observabilidade:** Monitorar integridade da aplicação via `/actuator/health` e coletar métricas no `/actuator/prometheus`.
- **Pipeline CI/CD:** Automatizar compilação, testes unitários, publicação de imagem no GHCR e deploy automático via SSH no servidor de produção.

---

## 2. Arquitetura da Solução

```mermaid
flowchart TD
    subgraph Desenvolvedor & Git
        DEV[💻 Desenvolvedor] -->|git push origin main| GH[🐙 GitHub Repository]
    end

    subgraph GitHub Actions Pipeline
        GH --> TST[🧪 Job 1: Testes Maven<br/>mvn clean test]
        TST --> BLD[📦 Job 2: Docker Build & Push<br/>Multi-Stage -> ghcr.io]
        BLD --> DPL[🚀 Job 3: SSH Deploy Action]
    end

    subgraph Servidor de Produção VPS / EC2
        DPL -->|SSH Script| DKR[🐳 Docker Compose Engine]
        DKR --> APP[☕ Container Spring Boot App :8080]
        DKR --> DB[(🛢️ Container MySQL 8 :3306)]
        DKR --> PROM[📊 Container Prometheus :9090]
        DKR --> GRAF[📈 Container Grafana :3000]

        APP -->|JDBC Pool| DB
        PROM -->|Scrape /actuator/prometheus| APP
        GRAF -->|Dashboards| PROM
    end
```

---

## 3. Containerização Eficiente (Dockerfile Multi-Stage)

O build multi-stage separa o ambiente pesado de compilação (Maven + JDK completo) do ambiente enxuto de execução (JRE leve).

### 📂 `ecommerce/Dockerfile`
```dockerfile
# Estágio 1: Builder (Compilação)
FROM maven:3.9.6-eclipse-temurin-21-jammy AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

# Estágio 2: Runner (Execução Segura)
FROM eclipse-temurin:21-jre-jammy AS runner
RUN groupadd -r spring && useradd -r -g spring spring
WORKDIR /app
COPY --from=builder --chown=spring:spring /app/target/*.jar app.jar
USER spring:spring
ENV SPRING_PROFILES_ACTIVE=prod SERVER_PORT=8080
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD java -version || exit 1

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
```

### 💡 Boas Práticas Aplicadas:
- **Cache de Camadas:** `COPY pom.xml` antes do código-fonte para reaproveitar download de dependências.
- **JRE vs JDK:** Economia de ~200MB por imagem final.
- **Non-Root User:** Execução sob o usuário restrito `spring:spring` mitigando riscos de escape de container.
- **JVM Container Support:** `-XX:+UseContainerSupport` e `-XX:MaxRAMPercentage=75.0` para ajuste dinâmico à memória do container.

---

## 4. Orquestração com Docker Compose

O arquivo [`docker-compose.yml`](file:///c:/Projetos/ecommerce-template/docker-compose.yml) centraliza toda a pilha de serviços.

### Comandos Essenciais:
```bash
# Subir todo o ambiente em segundo plano
docker compose up -d

# Reconstruir imagens após alterações de código
docker compose up -d --build

# Visualizar logs em tempo real da aplicação
docker compose logs -f app

# Verificar status e integridade dos serviços
docker compose ps

# Parar serviços e remover volumes
docker compose down -v
```

---

## 5. Observabilidade: Actuator, Prometheus e Grafana

### Endpoints Expostos pelo Spring Boot:
- **Status de Saúde (Health Check):** `http://localhost:8080/actuator/health`
- **Informações Gerais:** `http://localhost:8080/actuator/info`
- **Métricas Gerais:** `http://localhost:8080/actuator/metrics`
- **Métricas Prometheus:** `http://localhost:8080/actuator/prometheus`

### Painéis de Observabilidade:
- **Prometheus:** `http://localhost:9090` (raspagem a cada 5s da rota `/actuator/prometheus`).
- **Grafana:** `http://localhost:3000` (Usuário: `admin`, Senha configurada no `.env`).

---

## 6. Pipeline de CI/CD com GitHub Actions

O arquivo [`.github/workflows/deploy.yml`](file:///c:/Projetos/ecommerce-template/.github/workflows/deploy.yml) é acionado a cada `push` na branch `main`.

### Segredos Necessários no GitHub:
Acesse: `Settings` ➡️ `Secrets and variables` ➡️ `Actions` ➡️ `New repository secret`

| Secret | Descrição | Exemplo |
|---|---|---|
| `SSH_HOST` | Endereço IP público ou domínio da VPS/EC2 | `198.51.100.25` |
| `SSH_USER` | Nome do usuário de deploy no servidor | `deploy` |
| `SSH_KEY` | Chave privada SSH gerada sem passphrase | `-----BEGIN OPENSSH PRIVATE KEY----- ...` |

---

## 7. Provisionamento e Preparação do Servidor VPS/EC2

Passo a passo para preparar um servidor Ubuntu 22.04 LTS:

```bash
# 1. Conectar como root
ssh root@SEU_IP_SERVIDOR

# 2. Atualizar pacotes do sistema operacional
apt update && apt upgrade -y

# 3. Instalar o Docker Engine oficial
curl -fsSL https://get.docker.com -o get-docker.sh
sh get-docker.sh

# 4. Instalar o Docker Compose Plugin
apt install docker-compose-plugin -y

# 5. Criar usuário não-root dedicado para deploys
adduser deploy
usermod -aG docker deploy
usermod -aG sudo deploy

# 6. Configurar Firewall básico com UFW
ufw allow OpenSSH
ufw allow 80/tcp
ufw allow 443/tcp
ufw allow 8080/tcp
ufw enable

# 7. Configurar par de chaves SSH
# (Na máquina local / CI): ssh-copy-id -i ~/.ssh/id_ed25519.pub deploy@SEU_IP_SERVIDOR
```

---

## 8. Matriz de Decisão Arquitetural & Trade-offs

| Critério | Docker Compose + VPS | Kubernetes (K8s) | Plataformas PaaS (Render / Railway) |
|---|---|---|---|
| **Custo Inicial** | Baixo ($5 - $20/mês) | Alto ($50 - $500+/mês) | Gratuito a Médio ($0 - $30/mês) |
| **Complexidade** | Baixa | Muito Alta | Praticamente Nula |
| **Controle de Infra** | Total | Total | Limitado |
| **Escalabilidade** | Vertical (Resize de VPS) | Automática Horizontal (HPA) | Automática / Slider |
| **Tempo de Setup** | 1 a 2 horas | 1 a 2 semanas | 10 a 20 minutos |
| **Manutenção** | Atualizações manuais | Gestão de nós e cluster | Zero manutenção de SO |
| **Cenário Recomendado** | MVPs, Monólitos e Cursos | Grandes empresas e microsserviços | Protótipos rápidos e Hackathons |

---

## 9. Checklist de Pré-Produção

- [x] **Segurança:** Chaves e senhas isoladas em variáveis de ambiente (`.env` e GitHub Secrets).
- [x] **Testes Automatizados:** Suíte de testes unitários e de concorrência com 100% de sucesso.
- [x] **Health Check:** Endpoint `/actuator/health` liberado no Spring Security e testado.
- [x] **Conexão Resiliente:** HikariCP configurado com `initialization-fail-timeout` e retry.
- [x] **Persistência de Dados:** Volume Docker nomeado (`mysql_data`) para o MySQL.
- [x] **Logs Estruturados:** Formatação de logs com data/hora, thread e nível de severidade.
- [x] **Rollback Planejado:** Imagens versionadas por commit SHA no GHCR.

---

## 10. Estratégias de Rollback & Troubleshooting

### 🔄 Como realizar Rollback imediato no servidor:
```bash
# 1. Conectar no servidor
ssh deploy@SEU_IP_SERVIDOR
cd ~/ecommerce-app

# 2. Alterar a imagem no docker-compose.yml para a tag/SHA anterior estável
# Exemplo: image: ghcr.io/usuario/ecommerce:abc1234

# 3. Subir novamente
docker compose up -d app
docker compose logs -f app
```

### 🛠️ Problemas Frequentes:
1. **Erro `Connection Refused` ao MySQL:** O container da aplicação iniciou antes do MySQL finalizar a carga.
   * *Solução:* O `docker-compose.yml` utiliza `condition: service_healthy` no `depends_on`.
2. **Erro `401 / 403 Forbidden` no Actuator:** O Spring Security bloqueou a rota.
   * *Solução:* Configurado `.requestMatchers("/actuator/**").permitAll()` no `SecurityConfig.java`.
3. **Falha na autenticação SSH no GitHub Actions:** Quebra de linha na chave privada copiada.
   * *Solução:* Copiar a chave inteira usando `cat ~/.ssh/id_ed25519` diretamente para o secret `SSH_KEY`.
