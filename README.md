# Dragon-Wiki

Wiki de dragões feita de duas partes: uma **API em Java (Spring Boot)** conectada ao PostgreSQL do Supabase e um **front-end em HTML/CSS/JS** na pasta `wiki-dragoes/`.

Dá para pesquisar dragões por **nome**, **elemento**, **raridade**, **número** ou **fonte** e receber **nome, elementos, fontes, raridade, foto de perfil e descrição**.

## Como rodar

### Sem banco (jeito mais rápido de testar)

Usa um banco H2 em memória, que já vem com dragões de exemplo. Os dados somem quando a aplicação para.

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

No Linux/macOS: `./mvnw spring-boot:run -Dspring-boot.run.profiles=local`

### Conectado ao Supabase

1. Copie `.env.example` para um arquivo chamado `.env` na raiz do projeto (ao lado do `pom.xml`). Confira que o nome é exatamente `.env` (não `.env.txt`).
2. Abra o [painel do Supabase](https://supabase.com/dashboard), clique em **Connect** → **Session pooler** (porta `5432`) → aba **JDBC**.
   - Não use o Transaction pooler (porta `6543`): o Hibernate precisa de prepared statements.
3. Cole a URL JDBC **inteira** no `.env`. O host muda de projeto para projeto (`aws-0-...`, `aws-1-...`, outra região...), então não monte a URL na mão: substitua só a senha e garanta `&sslmode=require` no final.
4. Rode:

```powershell
.\mvnw.cmd spring-boot:run
```

No Linux/macOS: `./mvnw spring-boot:run`

Se a conexão não estiver configurada, a aplicação para na hora e explica o que corrigir.

### Onde ficam as configurações

- O `.env` guarda as variáveis `SUPABASE_DB_URL` (senha do banco) e `DRAGON_API_KEY` (chave de cadastro) e está no `.gitignore`, então nenhuma das duas vai para o GitHub.
- Em deploy, cadastre `SUPABASE_DB_URL`, `DRAGON_API_KEY` e `CORS_ALLOWED_ORIGINS` (o domínio exato do site publicado) nas variáveis de ambiente do serviço, em vez de enviar o `.env`.
- A porta é `8080` localmente; em serviços como o Render vale a variável `PORT`. O `Dockerfile` já está pronto para isso.

## API

Base: `http://localhost:8080/api/dragons`

| Método | Caminho | O que faz |
| --- | --- | --- |
| `GET` | `/api/dragons` | Busca dragões. Todos os filtros são opcionais e combináveis. |
| `GET` | `/api/dragons/opcoes` | Lista elementos, raridades e fontes aceitos (para montar os filtros no front). |
| `GET` | `/api/dragons/{id}` | Busca um dragão pelo id. |
| `POST` | `/api/dragons` | Cadastra um dragão. Exige o cabeçalho `X-API-Key`. |
| `PUT` | `/api/dragons/{id}` | Atualiza um dragão. Exige o cabeçalho `X-API-Key`. |
| `DELETE` | `/api/dragons/{id}` | Remove um dragão. Exige o cabeçalho `X-API-Key`. |

### Filtros da busca

| Parâmetro | Exemplo | Observação |
| --- | --- | --- |
| `nome` | `?nome=ign` | Trecho do nome, ignora maiúsculas/minúsculas. |
| `elemento` | `?elemento=fogo` | Aceita `fogo`, `Fogo`, `FOGO` ou `agua` (sem acento). |
| `raridade` | `?raridade=lendario` | Aceita `lendario`, `Lendário`, `LENDARIO`... |
| `fonte` | `?fonte=loja` | Aceita `loja`, `evento`, `procriacao`... |
| `numero` | `?numero=3` | Número exato do dragão no livro. |

```bash
# todos os dragões
curl http://localhost:8080/api/dragons

# busca combinando filtros
curl "http://localhost:8080/api/dragons?elemento=agua&raridade=raro"

# cadastro (a chave é a DRAGON_API_KEY do seu .env; nunca coloque ela no front-end)
curl -X POST http://localhost:8080/api/dragons \
  -H "Content-Type: application/json" \
  -H "X-API-Key: SUA-CHAVE" \
  -d '{"nome":"Fumarel","elementos":["FOGO","AR"],"fontes":["LOJA","PROCRIACAO"],"raridade":"epico","numero":10,"fotoPerfil":"https://exemplo.com/fumarel.png","descricao":"Dragão feito de fumaça."}'
```

Resposta da busca (lista, ordenada por `numero`):

```json
[
  {
    "id": 1,
    "nome": "Ignis",
    "elementos": ["FOGO"],
    "fontes": ["LOJA"],
    "raridade": "COMUM",
    "numero": 1,
    "fotoPerfil": "https://exemplo.com/ignis.png",
    "descricao": "Filhote agitado que vive perto de vulcões."
  }
]
```

### Erros

Todos os erros seguem o mesmo formato, com mensagem em português:

```json
{
  "momento": "2026-12-13T13:00:02Z",
  "status": 400,
  "mensagem": "Elemento inválido: 'fumaca'. Valores aceitos: Fogo, Água, Terra, Ar, ...",
  "caminho": "/api/dragons"
}
```

- `400` dados inválidos (campos vazios ou elemento/raridade/fonte desconhecidos)
- `401` chave de API ausente ou errada num cadastro/edição/exclusão
- `404` dragão não encontrado
- `409` número de dragão repetido
- `503` `DRAGON_API_KEY` não configurada no servidor (escritas bloqueadas por segurança)

## Dados de exemplo

Para ver a API com dados no Supabase, suba com o seed ligado (só cadastra se a tabela estiver vazia):

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.seed.enabled=true
```

## Valores aceitos

- **Elementos:** Fogo, Água, Terra, Ar, Gelo, Metal, Natureza, Magia, Luz, Trevas, Guerra, Sonho, Felicidade, Beleza, Caos
- **Raridades:** Comum, Raro, Épico, Lendário, Mítico
- **Fontes:** Loja, Evento, Procriação

Eles ficam em `Elemento.java`, `Raridade.java` e `Fonte.java`. Para acrescentar um valor novo, basta adicionar uma constante (ex.: `VENENO("Veneno")`): validação, busca e `/opcoes` passam a aceitá-lo automaticamente.

## Banco de dados

O `spring.jpa.hibernate.ddl-auto=update` cria e mantém as tabelas sozinho:

- `dragons` — `id`, `nome`, `raridade`, `numero` (único), `foto_perfil`, `descricao`
- `dragon_elementos` — `dragon_id`, `elemento`, `elemento_2`
- `dragon_fontes` — `dragon_id`, `fonte`, `fonte_2`

## Front-end (`wiki-dragoes/`)

HTML, CSS e JavaScript puros, sem build. Ele busca dragões e opções de filtro direto na API (`/api/dragons` e `/api/dragons/opcoes`), então não há lista fixa no código: cadastrou no banco, aparece na wiki.

A animação da tela inicial também busca dragões na API (`galeria.js`): ela sorteia até 3 dragões do banco e alterna entre eles. Se a API não responder, ficam os desenhos de exemplo do HTML.

1. Suba o back-end e deixe rodando na porta 8080.
2. Abra `wiki-dragoes/index.html` no navegador (ou use a extensão Live Server do VS Code na pasta `wiki-dragoes/`).
3. Clique em COMEÇAR.

Se a página dizer que não conseguiu falar com a API, provavelmente o back-end está parado. A foto vem de `wiki-dragoes/imagens/` pelo nome em `fotoPerfil` (ou da URL completa, se for um endereço); enquanto a imagem não existir, aparece um desenho colorido no lugar.

## Testes

Os testes usam H2 em memória e não tocam no Supabase:

```bash
./mvnw test
```

## Segurança

- A leitura (`GET`) é pública, como uma wiki. Criar, editar e apagar dragões exige a chave `DRAGON_API_KEY` no cabeçalho `X-API-Key`; sem a chave configurada no servidor, as escritas ficam bloqueadas.
- Nunca coloque a `DRAGON_API_KEY`, a senha do banco ou chaves do Supabase no código, no front-end ou em prints. Elas vivem só no `.env` local e nas variáveis de ambiente do deploy.
- Em produção, defina `CORS_ALLOWED_ORIGINS` com o domínio exato do site publicado.
- No Supabase, mantenha o Row Level Security (RLS) ligado nas tabelas `dragons`, `dragon_elementos` e `dragon_fontes`, sem políticas públicas: a API conecta direto no PostgreSQL e continua funcionando, mas a API pública de dados do Supabase não expõe as tabelas. O bucket `photos` é público de propósito (são as imagens da wiki); não guarde arquivos privados nele.
