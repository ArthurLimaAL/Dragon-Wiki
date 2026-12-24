// Endereço da API (back-end Spring Boot). Se a página for servida pela
// própria API (porta 8080), usa o mesmo endereço; senão, aponta para o
// back-end rodando no computador de quem está testando.
const API_BASE = location.port === "8080" ? "" : "http://localhost:8080";

// Dragões vindos da API (preenchido em carregar()).
let DRAGOES = [];

// Cor de cada elemento (usada no desenho e nas etiquetas)
const CORES = {
  "Terra": "#b5835a", "Fogo": "#e8552d", "Água": "#2f8fe0", "Natureza": "#4fae52", "Elétrico": "#f2c230",
  "Gelo": "#6fd0e8", "Metal": "#9aa5b8", "Trevas": "#7a55b8", "Luz": "#f5dc7a", "Guerra": "#c2414b",
  "Puro": "#e8ecff", "Lenda": "#8a7bff", "Primal": "#d9772b", "Vento": "#79d6b8", "Tempo": "#c9a45c",
  "Magia": "#c56be0", "Caos": "#b83280", "Felicidade": "#ff9f43", "Sonho": "#8fa8ff", "Beleza": "#f58fc0",
  "Alma": "#58c9c2", "Antigo": "#a89a6b"
};

const $ = (seletor) => document.querySelector(seletor);
const busca = $("#busca");
const filtros = $("#filtros");
const lista = $("#lista");

// "Água" e "agua" contam como a mesma coisa
const normalizar = (t) => t.normalize("NFD").replace(/\p{Diacritic}/gu, "").toLowerCase().trim();

function criar(tag, classe, texto) {
  const el = document.createElement(tag);
  if (classe) el.className = classe;
  if (texto) el.textContent = texto;
  return el;
}

function criarOpcoes(grupo, valores) {
  const alvo = $(`[data-grupo="${grupo}"]`);
  for (const valor of valores) {
    const rotulo = criar("label", "chip");
    const caixa = criar("input");
    caixa.type = "checkbox";
    caixa.name = grupo;
    caixa.value = valor;
    rotulo.append(caixa, criar("span", "", valor));
    alvo.append(rotulo);
  }
}

function criarDesenho() {
  const NS = "http://www.w3.org/2000/svg";
  const svg = document.createElementNS(NS, "svg");
  svg.setAttribute("viewBox", "0 0 200 200");
  svg.setAttribute("aria-hidden", "true");
  const uso = document.createElementNS(NS, "use");
  uso.setAttribute("href", "#dragao");
  svg.append(uso);
  return svg;
}

function criarImagem(dragao) {
  if (!dragao.imagem) return criarDesenho();
  const img = criar("img");
  img.referrerPolicy = "no-referrer";
  img.src = dragao.imagem;
  img.alt = "";
  // Se a foto ainda não existir, volta para o desenho colorido.
  img.addEventListener("error", () => img.replaceWith(criarDesenho()));
  return img;
}

// Define as cores do desenho conforme o primeiro elemento
function pintar(el, dragao) {
  const cor = CORES[dragao.elementos[0]] || "#8a93a8";
  el.style.setProperty("--pele", cor);
  el.style.setProperty("--sombra", `color-mix(in srgb, ${cor}, #000 35%)`);
  el.style.setProperty("--barriga", `color-mix(in srgb, ${cor}, #fff 55%)`);
  el.style.setProperty("--chifre", "#ffe9bd");
}

function criarEtiquetas(dragao) {
  return dragao.elementos.map((elemento) => {
    const etiqueta = criar("span", "", elemento);
    etiqueta.style.setProperty("--cor", CORES[elemento] || "#8a93a8");
    return etiqueta;
  });
}

function abrirDetalhe(dragao) {
  pintar($("#detalhe"), dragao);
  $("#detalhe-nome").textContent = dragao.nome;
  $("#detalhe-raridade").textContent = `Nº ${dragao.numero} · ${dragao.raridade}`;
  $("#detalhe-foto").replaceChildren(criarImagem(dragao));
  $("#detalhe-elementos").replaceChildren(...criarEtiquetas(dragao));
  $("#detalhe-fontes").textContent = dragao.fontes.join(" · ");
  $("#detalhe-descricao").textContent = dragao.descricao || "Ainda sem descrição.";
  $("#detalhe").showModal();
}

function criarCartao(dragao) {
  const item = criar("li", "cartao");
  pintar(item, dragao);

  const etiquetas = criar("p", "etiquetas");
  etiquetas.append(...criarEtiquetas(dragao));

  // Botão invisível que cobre o cartão inteiro
  const abrir = criar("button", "abrir");
  abrir.type = "button";
  abrir.setAttribute("aria-label", `Ver detalhes de ${dragao.nome}`);
  abrir.addEventListener("click", () => abrirDetalhe(dragao));

  item.append(
    criarImagem(dragao),
    criar("h2", "", dragao.nome),
    criar("p", "raridade", `Nº ${dragao.numero} · ${dragao.raridade}`),
    etiquetas,
    criar("p", "fontes", dragao.fontes.join(" · ")),
    abrir
  );
  return item;
}

function marcados(grupo) {
  return [...filtros.querySelectorAll(`input[name="${grupo}"]:checked`)].map((c) => c.value);
}

// Dentro do mesmo grupo vale "qualquer um"; entre grupos, todos precisam bater.
function atualizar() {
  const texto = normalizar(busca.value);
  const elementos = marcados("elementos");
  const raridades = marcados("raridades");
  const fontes = marcados("fontes");
  const algum = (escolhidos, valores) => !escolhidos.length || escolhidos.some((v) => valores.includes(v));

  const achados = DRAGOES.filter((d) =>
    normalizar(d.nome).includes(texto) &&
    algum(elementos, d.elementos) &&
    algum(raridades, [d.raridade]) &&
    algum(fontes, d.fontes)
  );

  lista.replaceChildren(...achados.map(criarCartao));
  $("#contagem").textContent = achados.length === 1 ? "1 dragão" : `${achados.length} dragões`;
  const vazio = $("#vazio");
  vazio.textContent = "Nenhum dragão encontrado. Tente outro nome ou limpe os filtros.";
  vazio.hidden = achados.length > 0;

  const total = elementos.length + raridades.length + fontes.length;
  $("#total-filtros").textContent = total ? `(${total})` : "";
  $("#limpar").hidden = !total && !busca.value;
}

// Clicar fora da janela também fecha
$("#detalhe").addEventListener("click", (e) => {
  if (e.target === e.currentTarget) e.currentTarget.close();
});


busca.addEventListener("input", atualizar);
filtros.addEventListener("change", atualizar);
$("#form-busca").addEventListener("submit", (e) => e.preventDefault());
$("#limpar").addEventListener("click", () => {
  busca.value = "";
  filtros.querySelectorAll("input:checked").forEach((c) => (c.checked = false));
  atualizar();
});

// Filtros abertos no computador e recolhidos no celular
const desktop = window.matchMedia("(min-width: 900px)");
const painel = $("#painel-filtros");
const ajustarPainel = () => (painel.open = desktop.matches);
desktop.addEventListener("change", ajustarPainel);
ajustarPainel();

// fotoPerfil pode ser uma URL, um caminho ("imagens/terra.webp") ou só o
// nome do arquivo ("Terra_Dragon_i1.webp"), que procuramos em imagens/.
function caminhoFoto(fotoPerfil) {
  if (!fotoPerfil) return null;
  // Só https ou nome/caminho relativo de imagem. Qualquer outra coisa
  // (javascript:, data:, ../, //outro-site) cai no desenho de exemplo.
  if (/^https:\/\/[^\s"'<>]+$/.test(fotoPerfil)) return fotoPerfil;
  if (/^[A-Za-z0-9._/-]+$/.test(fotoPerfil) && !fotoPerfil.includes("..")
      && !fotoPerfil.startsWith("/")) {
    return fotoPerfil.includes("/") ? fotoPerfil : `imagens/${fotoPerfil}`;
  }
  return null;
}

// Busca as opções de filtro e os dragões na API e monta a tela.
// A API devolve os valores em código (TERRA, COMUM, LOJA); o endpoint
// /opcoes diz o rótulo bonito de cada um (Terra, Comum, Loja).
async function carregar() {
  const vazio = $("#vazio");
  vazio.textContent = "Carregando dragões da API...";
  vazio.hidden = false;
  try {
    const [respOpcoes, respDragoes] = await Promise.all([
      fetch(`${API_BASE}/api/dragons/opcoes`),
      fetch(`${API_BASE}/api/dragons`),
    ]);
    if (!respOpcoes.ok || !respDragoes.ok) throw new Error("resposta da API não foi ok");
    const opcoes = await respOpcoes.json();
    const dragoes = await respDragoes.json();

    const rotulos = Object.fromEntries(
      [...opcoes.elementos, ...opcoes.raridades, ...opcoes.fontes].map((o) => [o.valor, o.rotulo]));
    const rotulo = (valor) => rotulos[valor] || valor;

    criarOpcoes("elementos", opcoes.elementos.map((o) => o.rotulo));
    criarOpcoes("raridades", opcoes.raridades.map((o) => o.rotulo));
    criarOpcoes("fontes", opcoes.fontes.map((o) => o.rotulo));

    DRAGOES = dragoes.map((d) => ({
      nome: d.nome,
      numero: d.numero,
      elementos: d.elementos.map(rotulo),
      raridade: rotulo(d.raridade),
      fontes: (d.fontes || []).map(rotulo),
      descricao: d.descricao,
      imagem: caminhoFoto(d.fotoPerfil),
    }));

    atualizar();
  } catch (erro) {
    console.error("Falha ao carregar da API:", erro);
    $("#contagem").textContent = "";
    vazio.textContent =
      "Não consegui falar com a API. Confira se o back-end está rodando " +
      "(.\mvnw.cmd spring-boot:run) e recarregue a página.";
    vazio.hidden = false;
  }
}

carregar();
