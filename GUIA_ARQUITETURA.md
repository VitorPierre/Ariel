# Guia de Arquitetura — Ariel · Conto de Fadas

> Documento feito para ajudar qualquer integrante da equipe a entender rapidamente **como as telas são montadas**, **como a interface conversa com os controllers**, **quais regras existem no model** e **como os dados são salvos no banco via DAO**.

---

## 1. Visão Geral: Como o sistema está organizado

O sistema segue o padrão **MVC (Model – View – Controller)** combinado com o padrão **DAO (Data Access Object)** para acesso aos dados.

```mermaid
flowchart LR
    MAIN["app/Main.java<br/>(Inicia o app)"] --> VIEW["view/<br/>(Telas Swing)"]
    VIEW -->|"Ações do usuário"| CTRL["controller/<br/>(Regras de negócio)"]
    CTRL -->|"Notifica mudanças / Exceções"| VIEW
    CTRL <-->|"Lê e atualiza objetos"| MODEL["model/<br/>(Dados e cálculos)"]
    CTRL -->|"Chama interface DAO"| DAO["dao/<br/>(Persistência)"]
    DAO -->|"modo=mysql"| MYSQL[("MySQL<br/>(banco ariel)")]
    DAO -->|"modo=memoria"| MEM[("Listas em<br/>Memória")]
```

### A regra de ouro do projeto
Cada pasta tem uma responsabilidade clara — evitar misturar responsabilidades mantém o código fácil de manter:

| Camada | Pasta | O que faz | O que **NÃO** faz |
| :--- | :--- | :--- | :--- |
| **App** | `ariel/src/app/` | Inicia o Swing, carrega `UsuarioController`, abre `TelaLogin` e depois `TelaPrincipal`. | Não contém regras de negócio nem SQL. |
| **View** | `ariel/src/view/` | Desenha as telas, aplica tema claro/escuro (`Tema.java`), coleta cliques/textos e exibe mensagens. | Não valida regras de negócio e não acessa o banco diretamente. |
| **Controller** | `ariel/src/controller/` | Valida todas as regras de negócio, coordena operações, aciona os DAOs e avisa as telas quando algo muda. | Não cria botões, janelas ou componentes Swing. |
| **Model** | `ariel/src/model/` | Representa os dados do domínio (`Cliente`, `Locacao`, `Catalogo`, `Pagamento`...) e cálculos simples (totais, saldos). | Não depende de Swing nem de SQL. |
| **DAO** | `ariel/src/dao/` | Traduz objetos do `model` para tabelas MySQL (JDBC) ou listas em memória. | Não decide regras de negócio. |
| **Util** | `ariel/src/util/` | Ferramentas auxiliares independentes: `Cpf` (validação), `Senha` (hash PBKDF2) e `Pdf` (gerador de PDF com logo, tabelas e gráficos). | — |

---

## 2. Layouts criados nas Telas (`view/`)

No Java Swing, um **Layout Manager** é o responsável por posicionar e redimensionar os componentes na tela. Em vez de usar posições fixas em pixels (que quebram quando a janela muda de tamanho), o Ariel combina layouts responsivos e helpers centralizados em `view/Ui.java`.

### 2.1. Os tipos de layout usados no sistema

| Layout / Componente | Como funciona na prática | Onde é mais usado no Ariel |
| :--- | :--- | :--- |
| **`BorderLayout`** | Divide a área em 5 regiões: `NORTH` (topo), `SOUTH` (rodapé), `WEST` (esquerda), `EAST` (direita) e `CENTER` (ocupa todo o espaço restante). | Estrutura principal de quase todas as telas (barra de título, menu lateral, cabeçalho, conteúdo central e rodapé). |
| **`GridLayout`** | Divide o espaço em linhas e colunas de **tamanhos exatamente iguais**. | Colunas do Kanban (`1 × 4`), cartões de KPI (`1 × 4` ou `1 × 3`), tela de Login (`1 × 2`), grade de dias do calendário (`7 × 7`), modo duplo de gráficos (`1 × 2` ou `2 × 1`). |
| **`BoxLayout` (`Y_AXIS`)** | Empilha componentes um abaixo do outro na vertical, respeitando a altura de cada item. | Menu lateral (`sidebar`), formulários (`Ui.pilha(...)`), cartões (`Card`) dentro das colunas do Kanban e painel de resumo de orçamentos. |
| **`CardLayout`** | Funciona como um **baralho de cartas**: vários painéis ocupam o mesmo espaço e apenas um fica visível por vez. | Troca de páginas do menu lateral na `TelaPrincipal`; alternância **Lista ↔ Formulário** em `TelaOrcamentos`, **Lista ↔ Detalhe** em `TelaLocacoes`, abas de `TelaCatalogo` e **Tabela ↔ Gráfico** em `TelaRelatorios`. |
| **`Ui.WrapLayout`** *(customizado)* | Extensão do `FlowLayout` criada em `Ui.java`: alinha itens lado a lado e **quebra automaticamente para a linha de baixo** quando a janela fica menor. | Cabeçalhos com busca, filtros e botões (Painel, Clientes, Catálogo, Orçamentos, Relatórios), impedindo que botões sejam cortados fora da tela cheia. |
| **`GridBagLayout`** | Centraliza componentes perfeitamente na horizontal e na vertical dentro de uma área. | Centralização da logo na coluna esquerda e do formulário na coluna direita da `TelaLogin`. |
| **`Ui.divisor` (`JSplitPane`)** | Divide uma área horizontalmente com uma **barra arrastável** estilizada no tema do sistema. | Tela de Clientes (lista × ficha), Catálogo (lista × formulário), Orçamentos (formulário × resumo), Devoluções (conferência × ocorrências), Locações (detalhe × ações) e Ajuda (tópicos × manual). |
| **`JScrollPane` + `PainelRolavel`** | Adiciona rolagem vertical (e horizontal em tabelas largas) travando a largura interna ao viewport para evitar quebra lateral. | Colunas do Kanban (`TelaPrincipal`), listas/fichas (`TelaClientes`), área de gráficos (`TelaRelatorios`) e detalhes (`DetalhesReserva`). |
| **`JDialog` / `JPopupMenu`** | Janelas modais e popups flutuantes ancorados a um componente. | `DetalhesReserva` (`JDialog` modal estruturado com KPIs e HTML) e `CalendarioPopup` (`JPopupMenu` nos campos de data e na caixa "HOJE"). |

### 2.2. Mapa de layouts tela por tela

| Tela | Arquivo | Estrutura principal de layout |
| :--- | :--- | :--- |
| **Login** | `view/TelaLogin.java` | `BorderLayout` (barra superior + centro) → `GridLayout(1, 2)` dividindo marca à esquerda e formulário à direita, ambos centralizados com `GridBagLayout` e campos empilhados com `Ui.pilha` (`BoxLayout`). |
| **Janela Principal e Painel (Kanban)** | `view/TelaPrincipal.java` | `BorderLayout` com barra de título (`NORTH`), menu lateral recolhível em `BoxLayout` (`WEST`) e área de páginas em `CardLayout` (`CENTER`). Na página **Painel**: cabeçalho com `Ui.WrapLayout`, 4 KPIs em `GridLayout(1, 4)` e 4 colunas Kanban (`ORÇAMENTO`, `AGENDADOS`, `LOCADO`, `DEVOLVIDO`) em `GridLayout(1, 4)`, cada uma com `JScrollPane` + `PainelRolavel` contendo `Card`s em `BoxLayout`/`BorderLayout`. |
| **Detalhes da Reserva** | `view/DetalhesReserva.java` | `JDialog` modal com `BorderLayout`: cabeçalho + 3 cartões financeiros (`GridLayout(1, 3)`) no topo, conteúdo estruturado em HTML (`JEditorPane` + `JScrollPane`) no centro e barra de ações (`BorderLayout` + `Ui.WrapLayout`) no rodapé. |
| **Clientes** | `view/TelaClientes.java` | `BorderLayout` com cabeçalho + 4 KPIs (`GridLayout(1, 4)`) no topo e `Ui.divisor` (`JSplitPane`) no centro separando a tabela (com `JScrollPane`) da ficha rolável do cliente + tabela de pessoas autorizadas. |
| **Catálogo** | `view/TelaCatalogo.java` | `BorderLayout` com barra de abas (`Produtos`, `Pacotes`, `Temas e categorias`, `Serviços`) alternando um `CardLayout`. Cada aba usa `Ui.divisor` (`JSplitPane`) para separar tabela/KPIs à esquerda e formulário à direita. |
| **Orçamentos** | `view/TelaOrcamentos.java` | `CardLayout` com 2 telas: **Lista** (`BorderLayout` + 4 KPIs em `GridLayout(1, 4)` + tabela) e **Formulário** (`Ui.divisor` com cliente/datas/itens à esquerda e resumo + entrada opcional à direita). |
| **Locações** | `view/TelaLocacoes.java` | `CardLayout` com 2 telas: **Lista** em largura total (KPIs + tabela clicável) e **Detalhe** (`Ui.divisor` com resumo HTML à esquerda e grupos de botões de ação à direita). |
| **Devoluções e Ocorrências** | `view/TelaDevolucoes.java` | `BorderLayout` com filtro e seletor de locação (`Ui.WrapLayout`) no topo e `Ui.divisor` no centro: tabela de conferência + campos à esquerda e resumo de ocorrências/pendências à direita. |
| **Relatórios e Gráficos** | `view/TelaRelatorios.java` | `BorderLayout` com barra de filtros (`Ui.WrapLayout`) no topo e `CardLayout` no centro alternando **Tabela** e **Gráfico**. Na aba Gráfico, um `JScrollPane` exibe 1 gráfico (`BorderLayout`) ou 2 gráficos (`GridLayout(1, 2)` em telas largas e `GridLayout(2, 1)` empilhado em janelas menores). |
| **Configurações** | `view/TelaConfiguracoes.java` | `BorderLayout` com `GridLayout(1, 2)` para Administrador (`Meus dados + Aparência` à esquerda e `Gestão de Usuários` à direita) ou `GridLayout(1, 1)` para Funcionário, dentro de um `JScrollPane`. |
| **Ajuda (Manual)** | `view/ManualUsuario.java` | `Ui.divisor` (`JSplitPane`) com lista clicável de tópicos (`JList`) à esquerda e leitor em HTML (`JEditorPane`) à direita. |

### 2.3. Padronização visual (`Tema.java` e `Ui.java`)
- **`Tema.java`**: centraliza **todas** as cores, fontes (`Inter` e `Outfit`), bordas arredondadas, botões customizados (`Tema.Botao`), selos (`Tema.Selo`) e a alternância entre **modo claro** e **modo escuro** (salva automaticamente em `java.util.prefs.Preferences` e ativada por `Ctrl+Shift+D`).
- **`Ui.java`**: fornece blocos prontos reutilizados por todas as telas (`Ui.caixa`, `Ui.bloco`, `Ui.pilha`, `Ui.divisor`, `Ui.WrapLayout`, máscaras de data e botões padronizados).

---

## 3. Como as Telas (`view`) se comunicam com os `controller`s

### 3.1. Ciclo de vida a partir do `Main.java`
1. `app/Main.java` cria o `UsuarioController` (que já carrega os usuários do MySQL ou cria os usuários padrão em memória).
2. Abre a `TelaLogin`, passando um `LoginController` e um callback (`Main::abrirPrincipal`).
3. Quando o login é válido, `Main` cria o `PainelController(usuario)` (no modo MySQL) ou reutiliza o `PainelController` em memória, e abre a `TelaPrincipal`.
4. Dentro da `TelaPrincipal`, são instanciados os demais controllers ligados ao mesmo `PainelController`:
   - `ClienteController` (clientes e pessoas autorizadas)
   - `CatalogoController` (produtos, pacotes, temas, categorias e serviços)
   - `RelatorioController` (8 tipos de relatório + exportação CSV/PDF)
   - `DocumentoController` (contratos e recibos em PDF com versionamento, acessível via `ctrl.documentos`)

### 3.2. Os 3 mecanismos de comunicação View ↔ Controller

```mermaid
sequenceDiagram
    actor Usuario as Usuário
    participant View as View (ex: TelaOrcamentos)
    participant Ctrl as PainelController
    participant DAO as LocacaoDAO
    participant Outras as Outras Telas (Ouvintes)

    Usuario->>View: Clica em "Salvar orçamento"
    View->>Ctrl: criarOrcamento(cliente, datas, itens, ...)
    alt Regra violada (ex: sem produtos)
        Ctrl-->>View: lança RegraNegocioException
        View-->>Usuario: Exibe mensagem de erro
    else Tudo válido
        Ctrl->>DAO: salvar(locacao)
        Ctrl->>Outras: notificar() -> chama atualizarTudo()
        Ctrl-->>View: retorna Locacao criada
        View-->>Usuario: Exibe confirmação e volta à lista
    end
```

1. **Chamadas diretas (Ação e Consulta):**
   - A View nunca altera regras sozinha: quando o usuário clica em um botão (ex.: salvar cliente, registrar entrada, arrastar um card no Kanban), a View envia os dados brutos para um método do Controller (ex.: `ctrl.criarOrcamento(...)`, `ctrl.registrarRetirada(...)`, `clientesCtrl.salvar(...)`).
   - Para exibir dados, a View consulta métodos prontos do Controller (ex.: `ctrl.orcamentosSemEntrada(filtro)`, `ctrl.agendados(filtro)`, `ctrl.aviso(locacao)`, `ctrl.resumo()`).

2. **Padrão Observador — Ouvintes (`addOuvinte` / `notificar`):**
   - A `TelaPrincipal` se registra no `PainelController` com `ctrl.addOuvinte(this::atualizarTudo)`.
   - Sempre que **qualquer** controller altera dados (um cliente editado no `ClienteController`, um produto alterado no `CatalogoController` ou um pagamento registrado no `PainelController`), ele chama `painel.notificar()`.
   - Esse aviso dispara `atualizarTudo()` na `TelaPrincipal`, que redesenha automaticamente o Painel Kanban, os KPIs e a aba aberta — mantendo todas as telas sempre sincronizadas!
   - Ao sair/fechar a janela (`dispose()`), o ouvinte é removido com `ctrl.removeOuvinte(...)` para não vazar memória.

3. **Exceções tipadas para feedback inteligente na UI:**
   Em vez de retornar `true/false`, os controllers lançam exceções específicas do pacote `model` que orientam a View sobre o que fazer:
   - **`RegraNegocioException`**: erro geral de negócio (ex.: data inválida, orçamento sem produto, estoque insuficiente). A tela captura e exibe a mensagem ao usuário.
   - **`ValidacaoException`** *(estende `RegraNegocioException`)*: usada no `ClienteController` — carrega o **nome do campo** com erro (`cpf`, `nome`, `whatsapp`, `endereco`) para a `TelaClientes` destacar e colocar o cursor direto no campo certo.
   - **`PendenciaException`** *(estende `RegraNegocioException`)*: usada na retirada — indica **onde** está a pendência (`CLIENTE`, `PRODUTO` ou `RESERVA`), permitindo à `TelaPrincipal` oferecer atalho direto para abrir o cadastro do cliente ou o produto sem estoque.
   - **`ExigeAutorizacaoException`** *(estende `RegraNegocioException`)*: lançada ao tentar confirmar reserva de cliente marcado como inadimplente. A tela pergunta *"Você autoriza esta nova locação?"*; se sim, repete a chamada informando o usuário responsável.

---

## 4. Entidades e Regras de Negócio (`model/` e `controller/`)

### 4.1. Principais classes do `model`

| Classe | O que representa | Principais cálculos / comportamentos no model |
| :--- | :--- | :--- |
| **`Locacao`** | O coração do sistema: representa tanto o **orçamento** quanto a **locação** e a **devolução** (o que muda é o campo `etapa`). | Calcula `totalProdutos()`, `totalDescontos()`, `totalServicos()`, `totalItens()`, `totalOcorrencias()`, `total()`, `pagoItens()`, `pagoCobrancas()`, `saldo()`, `temEntrada()`, `temSaldo()`, `finalizada()` e `pendentesDe(produto)`. |
| **`Etapa`** | Enum com as 3 etapas salvas no banco: `ORCAMENTO`, `LOCADO` e `DEVOLVIDO`. | No Painel Principal, `ORCAMENTO` se divide visualmente em duas colunas: **Orçamento** (`!temEntrada()`) e **Agendados** (`temEntrada()`). |
| **`Cliente`** | Dados cadastrais (CPF, nome, RG, WhatsApp, Instagram, endereço, observações), status `ativo`, `inadimplenteManual` e lista de `Autorizada`. | `Autorizada` registra terceiros com permissão `"Retira"`, `"Devolve"` ou `"Retira/Devolve"`. |
| **`Catalogo`** | Agrupa `Categoria`, `Tema`, `Servico`, `Item` (`PRODUTO` ou `PACOTE`) e `Linha` (item + quantidade + desconto %). | `Item.estoqueUtil()` (`estoque - indisponivel`), `Item.consumo(produto)` e `Item.produtos()` (desmembra pacotes nos produtos físicos). |
| **`Pagamento`** | `record` imutável com `data`, `valor`, `Forma` (`PIX`, `DINHEIRO`, `CARTAO_CREDITO`) e `Tipo` (`ENTRADA`, `SALDO`, `COBRANCA`). | Garante histórico consistente de cada valor recebido. |
| **`Devolucao`** | Estrutura montada para conferência **por produto** na devolução (`OK`, `DANIFICADO`, `PERDIDO`, `NAO_DEVOLVIDO`). | Desmembra automaticamente os pacotes em produtos físicos e desconta itens já resolvidos em devoluções parciais. |
| **`Ocorrencia`** | Registro de `ATRASO`, `DANO` ou `PERDA` com descrição, valor manual, data e usuário responsável. | Soma-se ao saldo total da locação. |
| **`Documento`** | Metadados de Contrato ou Recibo PDF gerado (tipo, versão, data, caminho do arquivo e assinatura para controle de versão). | Permite gerar nova versão só quando algo na locação realmente muda. |
| **`Usuario` / `Perfil`** | Login, nome, hash da senha e perfil (`ADMIN` ou `FUNCIONARIO`). | `ehAdmin()` define permissões administrativas. |
| **`Regras`** | Constantes centralizadas das regras de negócio (validade 30 dias, sinal mínimo 10%, tamanho mínimo de senha, bloqueio de login). | Ponto único para ajustar parâmetros do negócio. |
| **`Mensagens`** | Dicionário oficial `MSG001` a `MSG020` baseado na Documentação de Requisitos. | Padroniza avisos de erro e sucesso em todo o sistema. |

### 4.2. Resumo das Regras de Negócio implementadas

- **Fluxo de etapas e Painel Principal (`PainelController`):**
  - Uma reserva só avança para frente: **Orçamento → Agendados → Locado → Devolvido**.
  - **Orçamento** sem entrada não reserva estoque e **expira automaticamente após 30 dias** (`arquivarVencidos()`), indo para o arquivo/histórico.
  - **Agendados** são orçamentos com `entrada > 0`: a data e o estoque ficam reservados.
  - **Devolvidos nunca somem do painel** (exclusão bloqueada no controller e removida da UI) — são apenas filtrados por período (**Todos**, **Hoje**, **Esta semana**, **Este mês**), filtro que atua nas 4 colunas do painel.

- **Orçamentos e Entradas (`PainelController` + `TelaOrcamentos`):**
  - **Obrigatório** informar cliente ativo, datas válidas (`hoje ≤ retirada ≤ evento ≤ devolução`) e **ao menos um produto ou pacote ativo** (não permite criar/confirmar apenas com serviços ou com pacote vazio).
  - Na criação, a **entrada é opcional**: sem entrada cria na coluna **Orçamento**; com entrada (`10%`, `20%`, `50%` ou valor manual ≥ **10%** do total) já confirma e envia para **Agendados**, validando estoque e gerando contrato PDF.

- **Estoque e Disponibilidade (`PainelController` + `CatalogoController`):**
  - Estoque controlado **por quantidade**, onde `estoqueUtil = estoque - indisponivel`.
  - Pacotes consomem o **mesmo estoque** dos produtos avulsos que os compõem.
  - Ao alterar o estoque de um produto, o sistema impede reduzir abaixo do que já está comprometido em reservas confirmadas ou locadas.
  - Em devoluções com dano/perda, o sistema calcula previamente (`reservasAfetadas`) se alguma reserva futura ficará sem estoque e exibe aviso.

- **Retirada e Devolução (`PainelController`):**
  - Para passar a **Locado** (`exigirRetiravel`): precisa ter **itens vinculados**, **entrada paga**, **saldo dos itens 100% quitado**, **CPF e endereço completos do cliente**, **estoque disponível** e retirada feita pelo **titular ou terceiro autorizado**.
  - Na **Devolução**: qualquer pessoa identificada pode devolver; aceita **devolução parcial** (`NAO_DEVOLVIDO`) e conferência por produto. Multas de atraso e valores de dano/perda são sempre **digitados manualmente** (o sistema nunca calcula multa automática).

- **Clientes, Exclusão e Inadimplência (`ClienteController`):**
  - CPF validado matematicamente (`util/Cpf.java`) e único no sistema.
  - **Exclusão segura:** cliente ou item de catálogo **sem vínculos** pode ser excluído (`MSG005`); **com vínculos** (orçamentos, locações, pagamentos) é apenas **desativado** (`ativo = false`, `MSG006`), preservando o histórico.
  - **Inadimplência é manual**: não bloqueia definitivamente; permite prosseguir se um responsável autorizar (a autorização fica registrada na locação).

- **Perfis de Acesso e Segurança (`UsuarioController` + `LoginController`):**
  - **Administrador (`ADMIN`):** acesso total — único perfil que pode registrar pagamentos, gerar contratos/recibos PDF, emitir relatórios/gráficos e gerenciar usuários.
  - **Funcionário (`FUNCIONARIO`):** cadastra clientes e catálogo, cria orçamentos sem entrada, acompanha retiradas/devoluções e edita os próprios dados.
  - Senhas nunca ficam em texto puro: usam hash **PBKDF2** (`util/Senha.java`). Após **5 tentativas erradas**, o login bloqueia por **30 segundos**.

---

## 5. Como funciona a conexão com o `DAO` e o MySQL (`dao/`)

### 5.1. Estratégia: Interface + 2 Implementações (Memória ou MySQL)
O sistema consegue rodar **sem banco nenhum** (modo demonstração em memória) ou **conectado ao MySQL**, sem mudar uma única linha das telas! Isso funciona porque cada entidade tem uma **interface DAO** e duas implementações:

```text
dao/
├── ConexaoFabrica.java       → Lê ariel.properties e abre Connection JDBC
├── ModoPersistencia.java     → Enum: MEMORIA ou MYSQL
├── RepositorioException.java → Exceção lançada em falhas de SQL/conexão
│
├── UsuarioDAO   (interface)  → UsuarioDAOMemoria  |  UsuarioDAOJdbc
├── ClienteDAO   (interface)  → ClienteDAOMemoria  |  ClienteDAOJdbc
├── CatalogoDAO  (interface)  → CatalogoDAOMemoria |  CatalogoDAOJdbc
└── LocacaoDAO   (interface)  → LocacaoDAOMemoria  |  LocacaoDAOJdbc
```

### 5.2. Configuração da conexão (`ariel.properties` e `ConexaoFabrica`)
O arquivo `ariel/src/ariel.properties` define onde o sistema vai salvar os dados:

```properties
modo=mysql
mysql.host=localhost
mysql.porta=3306
mysql.banco=ariel
mysql.usuario=root
mysql.senha=123456
```

- **`ConexaoFabrica.modo()`** lê `modo` (`mysql` ou `memoria`; se o arquivo não existir, cai automaticamente em `MEMORIA`).
- **`ConexaoFabrica.abrir()`** carrega o driver `com.mysql.cj.jdbc.Driver` (presente em `lib/mysql-connector-j-*.jar`) e abre uma `Connection` JDBC usando `UTF-8` e fuso `America/Sao_Paulo`.
- Todos os DAOs usam **`try-with-resources`** (fechando `Connection`, `PreparedStatement` e `ResultSet` automaticamente) e **`PreparedStatement` com `?`** (evitando SQL Injection).

### 5.3. Como os Controllers usam os DAOs
1. No **`UsuarioController`**:
   - Se `modo == MYSQL`, instancia `UsuarioDAOJdbc`, lista os usuários do banco e, se a tabela estiver vazia, cria automaticamente `admin` e `funcionario` iniciais.
2. No **`PainelController(Usuario usuarioAtual)`**:
   - Se `modo == MYSQL` e `usuarioAtual` tem `idUsuario`, instancia `ClienteDAOJdbc`, `CatalogoDAOJdbc` e `LocacaoDAOJdbc` passando o `usuarioAtual` (pois as chaves primárias compostas do schema MySQL incluem `Usuario_idUsuario`).
   - Carrega os dados na ordem certa para reconstruir referências em memória:
     1. `clienteDAO.listar()` → popula `clientes`
     2. `carregarCatalogoDoBanco()` → popula categorias, temas, serviços, produtos e pacotes em `Catalogo` (conectando cada produto à sua categoria e cada pacote aos seus componentes)
     3. `locacaoDAO.listar()` → carrega locações já vinculadas aos `Cliente`s e `Catalogo.Item`s carregados nos passos anteriores!
3. O **`ClienteController`** e o **`CatalogoController`** não abrem conexão própria: chamam `painel.clienteDAO()` e `painel.catalogoDAO()` após validar as regras.

### 5.4. Mapeamento DAO ↔ Tabelas MySQL e Transações

| DAO JDBC | Tabelas MySQL manipuladas | Detalhes importantes |
| :--- | :--- | :--- |
| **`UsuarioDAOJdbc`** | `Usuario` | Salva `Perfil.name()` (`ADMIN`/`FUNCIONARIO`) e captura `idUsuario` gerado via `RETURN_GENERATED_KEYS`. |
| **`ClienteDAOJdbc`** | `Cliente` | Filtra por `Usuario_idUsuario`. `salvar()` faz `INSERT` se `idCliente == null` ou `UPDATE` se já existe. |
| **`CatalogoDAOJdbc`** | `Categoria`, `Tema`, `Serviço`, `Produto`, `Pacote`, `Pacote_has_Produto`, `Tema_has_Pacote` | Ao salvar um **Pacote**, usa **transação manual** (`setAutoCommit(false)` → grava pacote + tema + componentes → `commit()`, ou `rollback()` em caso de erro). |
| **`LocacaoDAOJdbc`** | `Orçamento`, `Locação`, `Produto_has_Orçamento`, `Pacote_has_Orçamento`, `Orçamento_has_Serviço`, `Pagamento` | Como o schema separa `Orçamento` e `Locação` (e o Java usa um único objeto `Locacao`), `salvar()` executa tudo em **uma única transação atômica**: mantém `Orçamento`, `Locação`, itens (com `quantidade` e `desconto`), serviços (com `valor`) e `Pagamento` sempre sincronizados. |

### 5.5. Scripts SQL e o que ainda fica apenas em memória
- **Scripts do banco** (em `ariel/src/dao/sql/`):
  1. `Ariel_corrigido_fks.sql` — cria o banco `ariel` e todas as tabelas base com chaves estrangeiras corrigidas.
  2. `Ariel_alteracoes_dao.sql` — adiciona as colunas complementares usadas pelo Java (ex.: `endereco`, `whatsapp`, `ativo` em `Cliente`; `etapa`, `retirada`, `devolucao` em `Locação`; `quantidade` e `desconto` em `Produto_has_Orçamento` e `Pacote_has_Orçamento`; `valor` em `Orçamento_has_Serviço`; `dataPagamento` e `forma` em `Pagamento`).
- **Observação para a equipe (o que ainda não tem tabela dedicada no schema atual):**
  - Pessoas autorizadas do cliente (`Cliente.autorizadas`) e por locação (`Locacao.autorizados`), ocorrências (`Locacao.ocorrencias`), controle de devolução parcial (`resolvidos`/`devolucoesParciais`) e histórico em lista de `Documento` (os arquivos PDF em si são gravados em disco na pasta `documentos/`). Tudo isso funciona normalmente durante a sessão em memória.

---

## 6. Guia Rápido: "Preciso alterar algo — onde mexer?"

| O que você quer fazer | Onde mexer |
| :--- | :--- |
| Mudar cores, fontes, modo claro/escuro ou visual de botões | `ariel/src/view/Tema.java` e `ariel/src/view/BotaoUI.java` |
| Ajustar um componente reutilizável (caixas, divisor, WrapLayout) | `ariel/src/view/Ui.java` |
| Alterar uma tela específica | `ariel/src/view/Tela*.java` (ou `DetalhesReserva.java`, `CalendarioPopup.java`, `GraficosRelatorio.java`) |
| Alterar uma regra de negócio (sinal, validade, bloqueio, retirada) | `ariel/src/model/Regras.java` e o controller correspondente (`PainelController`, `ClienteController`, `CatalogoController`, `UsuarioController`, `LoginController`) |
| Alterar texto de mensagens padrão (`MSG001`–`MSG020`) | `ariel/src/model/Mensagens.java` |
| Mudar SQL, salvar novos campos no MySQL ou alterar credenciais | `ariel/src/dao/*DAOJdbc.java`, `ariel/src/dao/sql/Ariel_alteracoes_dao.sql` e `ariel/src/ariel.properties` |
| Personalizar layout de PDFs (relatórios, contratos e recibos) | `ariel/src/util/Pdf.java`, `RelatorioController.java` e `DocumentoController.java` |
