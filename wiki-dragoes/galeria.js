// Galeria da tela inicial: mostra alguns dragões sorteados do banco,
// alternando entre eles com a mesma animação de fade do CSS.
// Se a API não responder, ficam os desenhos de exemplo escritos no HTML.

// Endereço da API (mesma regra do busca.js).
const API_BASE = location.port === "8080" ? "" : "http://localhost:8080";

// Quantos dragões aparecem na galeria e quanto tempo cada um fica em cena.
const QUANTOS = 3;
const SEGUNDOS_POR_DRAGAO = 4;

// Cor de cada elemento (mesma paleta usada no busca.js).
const CORES = {
  "Terra": "#b5835a", "Fogo": "#e8552d", "Água": "#2f8fe0", "Natureza": "#4fae52", "Elétrico": "#f2c230",
  "Gelo": "#6fd0e8", "Metal": "#9aa5b8", "Trevas": "#7a55b8", "Luz": "#f5dc7a", "Guerra": "#c2414b",
  "Puro": "#e8ecff", "Lenda": "#8a7bff", "Primal": "#d9772b", "Vento": "#79d6b8", "Tempo": "#c9a45c",
  "Magia": "#c56be0", "Caos": "#b83280", "Felicidade": "#ff9f43", "Sonho": "#8fa8ff", "Beleza": "#f58fc0",
  "Alma": "#58c9c2", "Antigo": "#a89a6b"
};

const galeria = document.querySelector(".galeria");

// A API devolve o elemento em código (FOGO, AGUA); comparamos sem acento
// nem maiúsculas para achar a cor certa.
const normalizar = (t) => t.normalize("NFD").replace(/\p{Diacritic}/gu, "").toLowerCase().trim();
const CORES_POR_NOME = Object.fromEntries(Object.entries(CORES).map(([nome, cor]) => [normalizar(nome), cor]));

// fotoPerfil pode ser uma URL, um caminho ("imagens/terra.webp") ou só o
// nome do arquivo, que procuramos em imagens/.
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

function criarDesenho() {
  const NS = "http://www.w3.org/2000/svg";
  const svg = document.createElementNS(NS, "svg");
  svg.setAttribute("viewBox", "0 0 200 200");
  svg.setAttribute("preserveAspectRatio", "xMidYMax meet");
  svg.setAttribute("aria-hidden", "true");
  const uso = document.createElementNS(NS, "use");
  uso.setAttribute("href", "#dragao");
  svg.append(uso);
  return svg;
}

function criarImagem(dragao) {
  const src = caminhoFoto(dragao.fotoPerfil);
  if (!src) return criarDesenho();
  const img = document.createElement("img");
  img.alt = "";
  // Se a foto ainda não existir, volta para o desenho colorido.
  img.addEventListener("error", () => img.replaceWith(criarDesenho()));
  img.referrerPolicy = "no-referrer";
  img.src = src;
  return img;
}

function criarSlide(dragao, indice) {
  const cor = CORES_POR_NOME[normalizar(dragao.elementos?.[0] || "")] || "#8a93a8";

  const figura = document.createElement("figure");
  figura.className = "dragao";
  figura.style.setProperty("--ordem", indice);
  figura.style.background = `color-mix(in srgb, ${cor} 22%, var(--fundo))`;
  figura.style.setProperty("--pele", cor);
  figura.style.setProperty("--sombra", `color-mix(in srgb, ${cor}, #000 35%)`);
  figura.style.setProperty("--barriga", `color-mix(in srgb, ${cor}, #fff 55%)`);
  figura.style.setProperty("--chifre", "#ffe9bd");

  const legenda = document.createElement("figcaption");
  legenda.textContent = dragao.nome;

  figura.append(criarImagem(dragao), legenda);
  return figura;
}

// Cria os quadros de animação para a quantidade de dragões escolhida.
// Cada dragão ocupa 4s: 1s de entrada, 2s visível e 1s de saída.
function injetarAnimacao(total) {
  const estilo = document.createElement("style");

  if (total === 1) {
    estilo.textContent = `.galeria[data-total] .dragao { animation: none; opacity: 1; }`;
  } else {
    const fatia = 100 / total;
    const fade = fatia / 4;
    estilo.textContent = `
      @keyframes trocar-${total} {
        0% { opacity: 0; }
        ${fade}%, ${fatia}% { opacity: 1; }
        ${fatia + fade}%, 100% { opacity: 0; }
      }
      .galeria[data-total="${total}"] .dragao {
        animation-name: trocar-${total};
        animation-duration: ${total * SEGUNDOS_POR_DRAGAO}s;
        animation-delay: calc(var(--ordem, 0) * ${SEGUNDOS_POR_DRAGAO}s);
      }`;
  }

  // O pause ao passar o mouse (.galeria:hover no style.css) só vale depois que
  // o primeiro dragão já apareceu; antes disso a galeria ficaria em branco.
  estilo.textContent += `
    .galeria[data-total]:not(.pausavel):hover .dragao { animation-play-state: running; }`;

  // O estilo acima tem prioridade sobre a regra de movimento reduzido do
  // style.css, então repetimos a regra aqui.
  estilo.textContent += `
    @media (prefers-reduced-motion: reduce) {
      .galeria[data-total] .dragao { animation: none; opacity: 0; }
      .galeria[data-total] .dragao:first-child { opacity: 1; }
    }`;

  document.head.append(estilo);
}

function sortear(lista, quantos) {
  const copia = [...lista];
  const escolhidos = [];
  while (escolhidos.length < quantos && copia.length) {
    escolhidos.push(copia.splice(Math.floor(Math.random() * copia.length), 1)[0]);
  }
  return escolhidos;
}

async function carregarGaleria() {
  try {
    const resposta = await fetch(`${API_BASE}/api/dragons`);
    if (!resposta.ok) throw new Error("resposta da API não foi ok");
    const dragoes = await resposta.json();
    if (!dragoes.length) return;

    const escolhidos = sortear(dragoes, QUANTOS);
    injetarAnimacao(escolhidos.length);
    galeria.dataset.total = escolhidos.length;
    galeria.replaceChildren(...escolhidos.map(criarSlide));

    // Só libera o pause ao passar o mouse depois do fade-in do primeiro dragão.
    setTimeout(() => galeria.classList.add("pausavel"), 1100);
  } catch (erro) {
    console.error("Falha ao carregar a galeria da API:", erro);
  }
}

carregarGaleria();
