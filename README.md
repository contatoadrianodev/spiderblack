# 🕷 SpiderBlack — Te peguei!

> Sistema de Gerenciamento Forense Digital integrado ao IPED

![Java](https://img.shields.io/badge/Java-17-blue)
![JavaFX](https://img.shields.io/badge/JavaFX-21-green)
![SQLite](https://img.shields.io/badge/SQLite-3.45-lightgrey)
![IPED](https://img.shields.io/badge/IPED-Integrado-orange)

---

## 📋 Sobre

**SpiderBlack** é uma interface desktop em Java/JavaFX para gerenciar casos de investigação forense digital, integrada nativamente ao [IPED](https://github.com/sepinf-inc/IPED) (Indexador e Processador de Evidências Digitais da Polícia Federal Brasileira).

### Módulos

| Módulo | Função |
|--------|--------|
| 🏠 Dashboard | Visão geral de casos, estatísticas e atividade recente |
| 📁 Gestão de Casos | Criar, editar e gerenciar casos de investigação |
| 🔍 Gerenciador de Evidências | Catalogar arquivos com MD5/SHA-256 automático |
| ⚙ Lançador IPED | Configurar e executar o IPED com log em tempo real |
| 📊 Resultados | Explorar resultados do processamento IPED |

---

## ⚙ Pré-requisitos

| Requisito | Versão mínima | Download |
|-----------|---------------|---------|
| **Java JDK** (com JavaFX) | 17 | [Liberica Full JDK 17+](https://bell-sw.com/pages/downloads/) |
| **Maven** | 3.8+ | [maven.apache.org](https://maven.apache.org) |
| **IPED** | 4.x | [github.com/sepinf-inc/IPED](https://github.com/sepinf-inc/IPED) |
| **Git** | qualquer | [git-scm.com](https://git-scm.com) |

> ⚠️ Use o **Liberica Full JDK** (ou outro JDK com JavaFX incluído). O OpenJDK padrão não inclui JavaFX.

---

## 🚀 Passo a Passo para Usar

### 1. Clonar o repositório

```bash
git clone https://github.com/SEU_USUARIO/spiderblack.git
cd spiderblack
```

### 2. Compilar o projeto

```bash
mvn clean package -DskipTests
```

O JAR executável será gerado em:
```
target/spiderblack-1.0.0.jar
```

### 3. Executar

```bash
java -jar target/spiderblack-1.0.0.jar
```

Ou via Maven (para desenvolvimento):

```bash
mvn javafx:run
```

### 4. Primeiro uso

1. **Criar um Caso**: Clique em `📁 Casos` → `＋ Novo Caso`
   - Preencha o número (ex: `2024/001`), nome e responsável

2. **Adicionar Evidências**: Clique em `🔍 Evidências`
   - Selecione o caso criado
   - Clique em `＋ Adicionar Evidência` e selecione o arquivo de imagem forense
   - O hash MD5/SHA-256 será calculado automaticamente em background

3. **Processar com IPED**: Clique em `⚙ IPED`
   - Selecione o caso
   - Informe o caminho do arquivo `iped.jar`
   - Informe o arquivo de evidência e a pasta de saída
   - Clique em `🚀 Processar com IPED`
   - Acompanhe o log em tempo real

4. **Ver Resultados**: Clique em `📊 Resultados`
   - Selecione o caso e a execução
   - Explore os arquivos gerados pelo IPED
   - Clique em `📂 Abrir Pasta` para abrir no explorador de arquivos

---

## 🗂 Estrutura do Projeto

```
spiderblack/
├── src/main/java/com/spiderblack/
│   ├── SpiderBlackApp.java          # Entry point JavaFX
│   ├── SpiderBlackLauncher.java     # Launcher para Fat JAR
│   ├── db/
│   │   ├── Database.java            # Conexão SQLite
│   │   └── DatabaseInitializer.java # Schema SQL
│   ├── model/
│   │   ├── Case.java                # Modelo de Caso
│   │   ├── Evidence.java            # Modelo de Evidência
│   │   └── IpedJob.java             # Modelo de Job IPED
│   ├── dao/
│   │   ├── CaseDAO.java             # CRUD de Casos
│   │   ├── EvidenceDAO.java         # CRUD de Evidências
│   │   └── IpedJobDAO.java          # CRUD de Jobs
│   ├── service/
│   │   ├── HashService.java         # Cálculo MD5/SHA-256
│   │   └── IpedService.java         # Integração IPED via CLI
│   └── ui/
│       ├── MainWindow.java          # Janela principal + navegação
│       ├── DashboardView.java       # Dashboard
│       ├── CasesView.java           # Gestão de casos
│       ├── EvidenceView.java        # Gerenciador de evidências
│       ├── IpedLauncherView.java    # Lançador IPED
│       └── ResultsView.java         # Visualizador de resultados
├── src/main/resources/
│   └── styles/
│       └── dark-theme.css           # Tema escuro "Te peguei!"
└── pom.xml                          # Maven build
```

---

## 🗃 Banco de Dados

O SpiderBlack usa **SQLite** local, armazenado em:
- **Linux/Mac**: `~/.spiderblack/spiderblack.db`
- **Windows**: `C:\Users\USUARIO\.spiderblack\spiderblack.db`

Nenhuma configuração necessária — o banco é criado automaticamente na primeira execução.

---

## 🔗 Integração com IPED

O SpiderBlack integra com o IPED via **linha de comando**, construindo automaticamente o comando:

```bash
java -jar /caminho/iped.jar -d /caminho/evidencia.dd -o /caminho/saida [args extras]
```

O log de execução é capturado em tempo real e salvo no banco de dados para consulta posterior.

---

## 🛡 Segurança

- Evidências nunca são movidas ou copiadas — o SpiderBlack apenas **registra o caminho**
- Hashes MD5/SHA-256 são calculados localmente para garantir integridade
- O banco de dados é **local** — nenhum dado é transmitido pela rede
- `.gitignore` configurado para **nunca subir evidências** ao GitHub

---

## 📦 Build para Distribuição

```bash
# Gera o fat JAR com todas as dependências
mvn clean package

# Executa o JAR final
java -jar target/spiderblack-1.0.0.jar
```

---

## 🤝 Contribuindo

1. Fork o repositório
2. Crie uma branch: `git checkout -b feature/nova-funcionalidade`
3. Commit: `git commit -m "feat: adiciona nova funcionalidade"`
4. Push: `git push origin feature/nova-funcionalidade`
5. Abra um Pull Request

---

## 📄 Licença

MIT License — Veja [LICENSE](LICENSE) para detalhes.

---

> 🕷 **SpiderBlack** — *"Te peguei!"*
