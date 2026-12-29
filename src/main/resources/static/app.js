const $ = (selector) => document.querySelector(selector);
const paths = {
  plus: "M12 3v18M3 12h18",
  bell: "M3 18h18l-2-4V9a7 7 0 0 0-14 0v5zM10 21q2 3 4 0",
  eye: "M1 12Q12 -4 23 12Q12 28 1 12ZM15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0",
  home: "M2 11 12 2l10 9M5 9v12h5v-7h4v7h5V9",
  card: "M2 5h20v15H2zM2 10h20M6 16h4",
  chart: "M3 3v18h18M8 16v-5m5 5V7m5 9V3",
  user: "M17 7a5 5 0 1 1-10 0a5 5 0 1 1 10 0M3 22a9 8 0 0 1 18 0",
  pig: "M4 13Q3 5 14 6l5-3v5l3 3v5l-3 1-2 4h-2v-2H9v2H7l-1-4Q1 14 2 10M10 9h3m4 2h.2",
  tag: "M3 3h9l10 10-9 9L3 12zM9 8a1 1 0 1 1-2 0a1 1 0 1 1 2 0",
  up: "M12 21V3M5 10l7-7 7 7",
  down: "M12 3v18M5 14l7 7 7-7",
};
function icon(key) {
  return (
    '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="' +
    paths[key] +
    '"/></svg>'
  );
}
document
  .querySelectorAll("[data-icon]")
  .forEach((el) => (el.innerHTML = icon(el.dataset.icon)));
$("#eye").innerHTML = icon("eye");
$("#bell").innerHTML = icon("bell");
function node(tag, text, css) {
  const el = document.createElement(tag);
  el.textContent = text;
  if (css) el.className = css;
  return el;
}
const brl = new Intl.NumberFormat("pt-BR", {
  style: "currency",
  currency: "BRL",
});
const month = $("#month");
const dialog = $("dialog");
const content = $("#content");
const now = new Date();
const today = [
  now.getFullYear(),
  String(now.getMonth() + 1).padStart(2, "0"),
  String(now.getDate()).padStart(2, "0"),
].join("-");
month.value = today.slice(0, 7);
let panel,
  items = [],
  loading,
  timer;
let hidden = localStorage.ftHidden === "true";
let goals = JSON.parse(localStorage.ftGoals || "[]");
const money = (value) => (hidden ? "••••" : brl.format(value));
const palette = [
  "#f47f50",
  "#315da2",
  "#229ea9",
  "#9864cb",
  "#f4bc43",
  "#34976e",
];
function notify(message) {
  clearTimeout(timer);
  $("#notice").textContent = message;
  $("#notice").hidden = false;
  timer = setTimeout(() => ($("#notice").hidden = true), 4000);
}
async function request(url, options) {
  const response = await fetch(url, options);
  const data = await response.json();
  if (!response.ok)
    throw new Error(data.erro || "Falha ao consultar o servidor.");
  return data;
}
async function load() {
  if (!month.value || !month.validity.valid) month.value = today.slice(0, 7);
  const query = "?mes=" + month.value;
  loading?.abort();
  const current = new AbortController();
  loading = current;
  $("#error").hidden = true;
  $("#dashboard").hidden = $("#extrato").hidden = true;
  $("#bell").disabled = $(".add").disabled = true;
  try {
    const options = { signal: current.signal };
    const result = await Promise.all([
      request("/api/dashboard" + query, options),
      request("/api/lancamentos" + query, options),
    ]);
    if (current.signal.aborted) return;
    [panel, items] = result;
    items.reverse();
    $("#bell").disabled = $(".add").disabled = false;
    render();
  } catch (error) {
    if (!current.signal.aborted) $("#error").hidden = false;
  }
}
function render() {
  const full = location.hash === "#extrato";
  $("#dashboard").hidden = full;
  $("#extrato").hidden = false;
  $("#more").hidden = full;
  $("#listTitle").textContent = full ? "Extrato" : "Últimas transações";
  document
    .querySelectorAll("nav a")
    .forEach((a) =>
      a.classList.toggle("active", a.hash === (location.hash || "#inicio")),
    );
  const expenses = panel.totais.filter((t) => t.tipo === "DESPESA");
  const sum = (rows) =>
    rows.reduce((total, row) => total + Math.round(row.total * 100), 0) / 100;
  const paid = sum(expenses);
  $("#balance").textContent = money(panel.saldo);
  $("#expense").textContent = money(paid);
  $("#income").textContent = money(
    sum(panel.totais.filter((t) => t.tipo === "RECEITA")),
  );
  $("#eye").ariaLabel = hidden ? "Mostrar valores" : "Ocultar valores";
  $("#period").textContent = new Date(
    month.value + "-01T12:00",
  ).toLocaleDateString("pt-BR", { month: "long", year: "numeric" });
  $("#bell").classList.toggle(
    "pending",
    items.some((item) => item.situacao === "PENDENTE"),
  );
  $("#legend").replaceChildren();
  let start = 0;
  const stops = expenses.map((item, index) => {
    const color = palette[index % palette.length];
    const percent = (item.total / paid) * 100;
    const row = node("div", "", "row");
    const dot = node("span", "", "dot");
    dot.style.background = color;
    const info = node("div", category(item.categoria_id), "info");
    info.append(node("small", money(item.total)));
    row.append(dot, info, node("b", Math.round(percent) + "%"));
    $("#legend").append(row);
    const stop = color + " " + start + "% " + (start + percent) + "%";
    start += percent;
    return stop;
  });
  $("#donut").style.background = paid
    ? "conic-gradient(" + stops.join(",") + ")"
    : "";
  if (!paid) $("#legend").append(node("p", "Nenhuma despesa paga neste mês."));
  showGoals($("#goals"), false);
  const filtered = items.filter(
    (item) => !$("#filter").value || item.tipo === $("#filter").value,
  );
  showRows($("#rows"), full ? filtered : filtered.slice(0, 4));
}
function category(id) {
  return panel.categorias.find((c) => c.id === id)?.nome || "Sem categoria";
}
function showRows(target, rows) {
  target.replaceChildren();
  if (!rows.length)
    target.append(
      node("p", "Nenhum lançamento encontrado neste mês.", "empty"),
    );
  for (const item of rows) {
    const credit = item.tipo === "RECEITA";
    const row = node("div", "", credit ? "row green" : "row");
    const badge = node("i", "", "badge");
    badge.innerHTML = icon(credit ? "up" : "down");
    const info = node("div", item.descricao, "info");
    const status = {
      PENDENTE: "Pendente",
      QUITADO: credit ? "Recebido" : "Pago",
      CANCELADO: "Cancelado",
    };
    info.append(
      node(
        "small",
        [
          category(item.categoriaId),
          item.vencimento.split("-").reverse().join("/"),
          status[item.situacao],
        ].join(" • "),
      ),
    );
    row.append(
      badge,
      info,
      node("b", (credit ? "+ " : "− ") + money(item.valor)),
    );
    target.append(row);
  }
}
function showGoals(target, all) {
  target.replaceChildren();
  if (!goals.length && !all) {
    const empty = node("div", "Defina quanto quer guardar.", "empty");
    const button = node("button", "Criar meta", "primary");
    button.onclick = () => openPanel("metas");
    empty.append(button);
    target.append(empty);
  }
  goals.slice(0, all ? goals.length : 2).forEach((goal, index) => {
    const button = node("button", "", "goal");
    const line = node("div", "", "line");
    const pct = Math.round((goal.atual / goal.alvo) * 100);
    line.append(node("b", goal.nome), node("span", pct + "%"));
    const progress = node("progress");
    progress.value = Math.min(pct, 100);
    progress.max = 100;
    button.append(
      line,
      node("small", money(goal.atual) + " / " + money(goal.alvo)),
      progress,
    );
    button.onclick = () => openPanel("metas", index);
    target.append(button);
  });
}
function profile() {
  const name = localStorage.ftName || "Gabi";
  $("#name").textContent = name;
  $(".avatar").textContent = name[0].toUpperCase();
}
function openPanel(key, index) {
  const titles = {
    novo: "Novo lançamento",
    perfil: "Meu perfil",
    metas: "Metas de economia",
    avisos: "Pendências do mês",
    categorias: "Categorias",
  };
  $("#title").textContent = titles[key];
  content.replaceChildren();
  if ($("#" + key)) content.append($("#" + key).content.cloneNode(true));
  const form = $("dialog form");
  if (key === "novo") setupEntry(form);
  if (key === "avisos")
    showRows(
      content,
      items.filter((item) => item.situacao === "PENDENTE"),
    );
  if (key === "categorias") {
    for (const c of panel.categorias) {
      const row = node("div", c.nome, "row");
      row.append(
        node(
          "small",
          (c.tipo === "RECEITA" ? "Receita" : "Despesa") +
            (c.ativa ? "" : " • Arquivada"),
        ),
      );
      content.append(row);
    }
    if (!panel.categorias.length)
      content.append(node("p", "Nenhuma categoria cadastrada."));
  }
  if (key === "perfil" || key === "metas") {
    if (key === "perfil") form.elements.nome.value = $("#name").textContent;
    else {
      showGoals($("#allGoals"), true);
      if (index !== undefined) {
        for (const [field, value] of Object.entries(goals[index]))
          form.elements[field].value = value;
        $("#title").textContent = "Editar meta";
      }
    }
    form.onsubmit = (event) => {
      event.preventDefault();
      const data = Object.fromEntries(new FormData(form));
      if (!data.nome.trim()) return form.elements.nome.focus();
      if (key === "perfil") {
        localStorage.ftName = data.nome.trim();
        profile();
      } else {
        goals[index ?? goals.length] = data;
        localStorage.ftGoals = JSON.stringify(goals);
        showGoals($("#goals"), false);
      }
      dialog.close();
    };
  }
  dialog.showModal();
}
function setupEntry(form) {
  const fields = form.elements;
  fields.vencimento.value =
    month.value === today.slice(0, 7) ? today : month.value + "-01";
  function options(select, rows) {
    select.replaceChildren(
      ...rows
        .filter((row) => row.ativa)
        .map((row) => new Option(row.nome, row.id)),
    );
    if (!select.length) select.add(new Option("Sem opções ativas", ""));
  }
  options(fields.contaId, panel.contas);
  fields.tipo.onchange = () =>
    options(
      fields.categoriaId,
      panel.categorias.filter((c) => c.tipo === fields.tipo.value),
    );
  fields.tipo.onchange();
  form.onsubmit = async (event) => {
    event.preventDefault();
    const button = form.querySelector("button");
    if (button.disabled) return;
    const data = Object.fromEntries(new FormData(form));
    data.valor = data.valor.replace(",", ".");
    data.contaId = Number(data.contaId);
    data.categoriaId = Number(data.categoriaId);
    button.disabled = $("#close").disabled = true;
    dialog.oncancel = (e) => e.preventDefault();
    try {
      await request("/api/lancamentos", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(data),
      });
      dialog.close();
      month.value = data.vencimento.slice(0, 7);
      $("#filter").value = "";
      location.hash = "extrato";
      notify("Lançamento salvo como pendente.");
      await load();
    } catch (error) {
      form.querySelector("p").textContent =
        error instanceof TypeError
          ? "Falha na conexão. Confira o extrato antes de tentar novamente."
          : error.message;
    } finally {
      button.disabled = $("#close").disabled = false;
      dialog.oncancel = null;
    }
  };
}
document
  .querySelectorAll("[data-open]")
  .forEach((el) => (el.onclick = () => openPanel(el.dataset.open)));
$("#close").onclick = () => dialog.close();
$("#retry").onclick = load;
$("#filter").onchange = render;
$("#eye").onclick = () => {
  hidden = !hidden;
  localStorage.ftHidden = hidden;
  render();
};
month.onchange = load;
window.onhashchange = () => {
  if (panel && $("#error").hidden && !$(".add").disabled) render();
  if (location.hash === "#graficos") $("#graficos").scrollIntoView();
  else window.scrollTo(0, 0);
};
profile();
load();
