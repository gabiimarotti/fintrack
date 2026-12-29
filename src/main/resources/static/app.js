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
let goals = [];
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
    const result = await request("/api/dashboard" + query, options);
    if (current.signal.aborted) return;
    panel = result;
    items = [...panel.extrato].reverse();
    goals = panel.metas || [];
    $("#bell").disabled = $(".add").disabled = false;
    render();
  } catch (error) {
    if (!current.signal.aborted) $("#error").hidden = false;
  }
}
const labels = {
  recebido: "Recebido",
  pago: "Pago",
  aReceber: "A receber",
  aPagar: "A pagar",
  realizado: "Resultado realizado",
  previsto: "Resultado previsto",
  anterioresReceber: "A receber de meses anteriores",
  anterioresPagar: "A pagar de meses anteriores",
  receberAtrasado: "Receitas em atraso",
  pagarAtrasado: "Despesas em atraso",
};
function breakdown(label, value, rows) {
  $("#title").textContent = label;
  const header = node("div", "", "summary");
  header.append(
    node("strong", money(value)),
    node(
      "p",
      $("#period").textContent + " • " + rows.length + " lançamento(s)",
    ),
  );
  const list = node("div", "");
  showRows(list, rows);
  content.replaceChildren(header, list);
  dialog.showModal();
}
function openTotal(key) {
  const total = panel.indicadores[key];
  breakdown(labels[key], total.valor, total.itens);
}
document
  .querySelectorAll("[data-total]")
  .forEach((el) => (el.onclick = () => openTotal(el.dataset.total)));
function renderSummary() {
  const totals = panel.indicadores;
  $("#summaryPeriod").textContent = $("#period").textContent;
  $("#noMovements").hidden = totals.previsto.itens.length > 0;
  const metrics = $("#metrics");
  metrics.replaceChildren();
  for (const key of [
    "recebido",
    "pago",
    "aReceber",
    "aPagar",
    "realizado",
    "previsto",
  ]) {
    const button = node("button", "", "card metric");
    button.append(
      node("span", labels[key]),
      node("strong", money(totals[key].valor)),
    );
    button.onclick = () => openTotal(key);
    metrics.append(button);
  }
  const missing = panel.recorrenciasFaltantes;
  $("#missing").hidden = !missing.length;
  $("#missing").textContent =
    "Fora da previsão • Recorrências ainda não geradas — " + missing.join(", ");
  const due = panel.extrato.filter((i) => i.situacao === "PENDENTE");
  if (due.length) showRows($("#due"), due);
  else
    $("#due").replaceChildren(
      node("p", "Nenhum vencimento pendente neste mês."),
    );
  const earlier = $("#earlier");
  earlier.replaceChildren();
  for (const key of [
    "anterioresReceber",
    "anterioresPagar",
    "receberAtrasado",
    "pagarAtrasado",
  ]) {
    const total = totals[key];
    if (!total.itens.length) continue;
    const link = node("button", "", "row");
    link.append(
      node("span", labels[key]),
      node("b", money(total.valor) + " ›"),
    );
    link.onclick = () => openTotal(key);
    earlier.append(link);
  }
  if (totals.receberAtrasado.itens.length || totals.pagarAtrasado.itens.length)
    earlier.append(
      node(
        "p",
        "Atrasos incluem pendências vencidas antes de hoje até o fim do mês selecionado, inclusive de meses anteriores.",
      ),
    );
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
  const paid = panel.indicadores.pago.valor;
  $("#balance").textContent = money(panel.saldo);
  $("#expense").textContent = money(paid);
  $("#income").textContent = money(panel.indicadores.recebido.valor);
  $("#eye").ariaLabel = hidden ? "Mostrar valores" : "Ocultar valores";
  $("#period").textContent = new Date(
    month.value + "-01T12:00",
  ).toLocaleDateString("pt-BR", { month: "long", year: "numeric" });
  renderSummary();
  $("#bell").classList.toggle(
    "pending",
    items.some((item) => item.situacao === "PENDENTE"),
  );
  $("#legend").replaceChildren();
  let start = 0;
  const stops = expenses.map((item, index) => {
    const color = palette[index % palette.length];
    const percent = (item.total / paid) * 100;
    const row = node("button", "", "row categoryRow");
    row.onclick = () =>
      breakdown(
        category(item.categoria_id),
        item.total,
        panel.indicadores.pago.itens.filter(
          (entry) => entry.categoriaId === item.categoria_id,
        ),
      );
    const dot = node("span", "", "dot");
    dot.style.background = color;
    const info = node("div", category(item.categoria_id), "info");
    const bar = node("progress");
    bar.max = 100;
    bar.value = percent;
    bar.style.accentColor = color;
    info.append(node("small", money(item.total)), bar);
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
  syncFilterOptions();
  const typeFilter = $("#filter").value;
  const catFilter = $("#filterCategory").value;
  const accFilter = $("#filterAccount").value;
  const statusFilter = $("#filterStatus").value;
  const filtered = items.filter((item) => {
    if (typeFilter && item.tipo !== typeFilter) return false;
    if (catFilter && String(item.categoriaId) !== catFilter) return false;
    if (accFilter && String(item.contaId) !== accFilter) return false;
    if (statusFilter === "ATRASADO") {
      return item.situacao === "PENDENTE" && item.vencimento < panel.hoje;
    }
    if (statusFilter && item.situacao !== statusFilter) return false;
    return true;
  });
  showRows($("#rows"), full ? filtered : filtered.slice(0, 4));
}
function syncFilterOptions() {
  const fill = (select, label, rows) => {
    const prev = select.value;
    select.replaceChildren(new Option(label, ""));
    for (const row of rows) {
      select.add(new Option(row.nome + (row.ativa ? "" : " (arquivada)"), String(row.id)));
    }
    if ([...select.options].some((opt) => opt.value === prev)) select.value = prev;
  };
  fill($("#filterCategory"), "Todas as categorias", panel.categorias);
  fill($("#filterAccount"), "Todas as contas", panel.contas);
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
    const row = node("button", "", credit ? "row entry green" : "row entry");
    row.onclick = () => details(item);
    const late = item.situacao === "PENDENTE" && item.vencimento < panel.hoje;
    row.classList.toggle("late", late);
    row.classList.toggle("cancelled", item.situacao === "CANCELADO");
    const badge = node("i", "", "badge");
    badge.innerHTML = icon(credit ? "up" : "down");
    const info = node("div", item.descricao, "info");
    const status = {
      PENDENTE: late ? "Atrasado" : "Pendente",
      QUITADO: credit ? "Recebido" : "Pago",
      CANCELADO: "Cancelado",
    };
    info.append(
      node(
        "small",
        [
          category(item.categoriaId),
          "Venc. " + item.vencimento.split("-").reverse().join("/"),
          ...(item.dataLiquidacao
            ? [
                "Liquidação " +
                  item.dataLiquidacao.split("-").reverse().join("/"),
              ]
            : []),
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
    categorias: "Contas e categorias",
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
    setupCadastros();
  }
  if (key === "perfil") {
    form.elements.nome.value = $("#name").textContent;
    form.onsubmit = (event) => {
      event.preventDefault();
      const data = Object.fromEntries(new FormData(form));
      if (!data.nome.trim()) return form.elements.nome.focus();
      localStorage.ftName = data.nome.trim();
      profile();
      dialog.close();
    };
  }
  if (key === "metas") {
    showGoals($("#allGoals"), true);
    const editing = index !== undefined ? goals[index] : null;
    if (editing) {
      form.elements.nome.value = editing.nome;
      form.elements.alvo.value = editing.alvo;
      form.elements.atual.value = editing.atual;
      $("#title").textContent = "Editar meta";
      action(
        "Remover meta",
        async () => {
          try {
            await request("/api/metas/" + editing.id, { method: "DELETE" });
            await load();
            dialog.close();
            notify("Meta removida.");
          } catch (error) {
            form.querySelector("p[role=alert]").textContent = error.message;
          }
        },
        "danger",
      );
    }
    form.onsubmit = async (event) => {
      event.preventDefault();
      const btn = form.querySelector("button");
      const err = form.querySelector("p[role=alert]");
      err.textContent = "";
      const data = Object.fromEntries(new FormData(form));
      if (!data.nome.trim()) return form.elements.nome.focus();
      btn.disabled = true;
      try {
        await request("/api/metas" + (editing ? "/" + editing.id : ""), {
          method: editing ? "PUT" : "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            nome: data.nome.trim(),
            alvo: data.alvo,
            atual: data.atual,
          }),
        });
        await load();
        dialog.close();
        notify(editing ? "Meta atualizada." : "Meta salva.");
      } catch (error) {
        err.textContent = error.message;
      } finally {
        btn.disabled = false;
      }
    };
  }
  dialog.showModal();
}
function setupCadastros() {
  const catList = $("#catList");
  const accList = $("#accList");
  const catForm = $("#catForm");
  const accForm = $("#accForm");
  accForm.elements.dataReferencia.value = today;

  function renderLists() {
    catList.replaceChildren();
    for (const c of panel.categorias) {
      const row = node("div", "", "row");
      const info = node("div", c.nome, "info");
      info.append(
        node(
          "small",
          (c.tipo === "RECEITA" ? "Receita" : "Despesa") +
            (c.ativa ? "" : " • Arquivada"),
        ),
      );
      row.append(info);
      if (c.ativa) {
        const btn = node("button", "Arquivar", "danger");
        btn.type = "button";
        btn.onclick = async () => {
          btn.disabled = true;
          try {
            await request("/api/categorias/" + c.id, { method: "DELETE" });
            await load();
            renderLists();
            notify("Categoria arquivada.");
          } catch (error) {
            notify(error.message);
            btn.disabled = false;
          }
        };
        row.append(btn);
      }
      catList.append(row);
    }
    if (!panel.categorias.length)
      catList.append(node("p", "Nenhuma categoria cadastrada."));

    accList.replaceChildren();
    for (const a of panel.contas) {
      const row = node("div", "", "row");
      const info = node("div", a.nome, "info");
      const ref = a.data_referencia
        ? String(a.data_referencia).split("-").reverse().join("/")
        : "";
      info.append(
        node(
          "small",
          [
            a.saldo_inicial !== undefined
              ? "Inicial " + money(Number(a.saldo_inicial))
              : null,
            ref ? "Ref. " + ref : null,
            a.ativa ? null : "Arquivada",
          ]
            .filter(Boolean)
            .join(" • "),
        ),
      );
      row.append(info);
      if (a.ativa) {
        const btn = node("button", "Arquivar", "danger");
        btn.type = "button";
        btn.onclick = async () => {
          btn.disabled = true;
          try {
            await request("/api/contas/" + a.id, { method: "DELETE" });
            await load();
            renderLists();
            notify("Conta arquivada.");
          } catch (error) {
            notify(error.message);
            btn.disabled = false;
          }
        };
        row.append(btn);
      }
      accList.append(row);
    }
    if (!panel.contas.length)
      accList.append(node("p", "Nenhuma conta cadastrada."));
  }

  catForm.onsubmit = async (event) => {
    event.preventDefault();
    const btn = catForm.querySelector("button");
    const err = catForm.querySelector("p[role=alert]");
    err.textContent = "";
    btn.disabled = true;
    try {
      const data = Object.fromEntries(new FormData(catForm));
      await request("/api/categorias", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(data),
      });
      catForm.reset();
      await load();
      renderLists();
      notify("Categoria adicionada.");
    } catch (error) {
      err.textContent = error.message;
    } finally {
      btn.disabled = false;
    }
  };

  accForm.onsubmit = async (event) => {
    event.preventDefault();
    const btn = accForm.querySelector("button");
    const err = accForm.querySelector("p[role=alert]");
    err.textContent = "";
    btn.disabled = true;
    try {
      const data = Object.fromEntries(new FormData(accForm));
      data.saldoInicial = data.saldoInicial.replace(",", ".");
      await request("/api/contas", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(data),
      });
      accForm.reset();
      accForm.elements.saldoInicial.value = "0,00";
      accForm.elements.dataReferencia.value = today;
      await load();
      renderLists();
      notify("Conta adicionada.");
    } catch (error) {
      err.textContent = error.message;
    } finally {
      btn.disabled = false;
    }
  };

  renderLists();
}

function action(label, callback, css = "") {
  const button = node("button", label, css);
  button.type = "button";
  button.onclick = callback;
  content.append(button);
}

function details(item, created = false) {
  const credit = item.tipo === "RECEITA";
  const operation = credit ? "recebimento" : "pagamento";
  const date = (value) => value.split("-").reverse().join("/");
  const account = panel.contas.find((c) => c.id === item.contaId);
  $("#title").textContent = created
    ? "Lançamento salvo"
    : "Detalhes do lançamento";
  content.replaceChildren();
  const summary = node("div", "", "summary");
  summary.append(
    node("h3", item.descricao),
    node("strong", money(item.valor)),
    node("p", [account?.nome, category(item.categoriaId)].join(" • ")),
    node("p", "Vencimento em " + date(item.vencimento)),
  );
  content.append(summary);
  if (item.situacao === "PENDENTE") {
    if (created)
      content.append(node("p", "Deseja confirmar o " + operation + "?"));
    action(
      "Confirmar " + operation,
      () => confirmAction(item, "quitar"),
      "primary",
    );
    if (created) action("Manter pendente", () => dialog.close());
    else {
      action("Editar lançamento", () => {
        $("#title").textContent = "Editar lançamento";
        content.replaceChildren($("#novo").content.cloneNode(true));
        setupEntry($("dialog form"), item);
      });
      action(
        "Cancelar lançamento",
        () => confirmAction(item, "cancelar"),
        "danger",
      );
    }
  } else if (item.situacao === "QUITADO") {
    content.append(
      node(
        "p",
        (credit ? "Recebido em " : "Pago em ") + date(item.dataLiquidacao),
      ),
    );
    action("Reverter quitação", () => confirmAction(item, "reverter"));
  } else
    content.append(node("p", "Lançamento cancelado. Mantido no histórico."));
  if (!dialog.open) dialog.showModal();
}

function confirmAction(item, kind) {
  const paying = kind === "quitar";
  const cancel = kind === "cancelar";
  const operation = item.tipo === "RECEITA" ? "recebimento" : "pagamento";
  const label = paying
    ? "Confirmar " + operation
    : cancel
      ? "Confirmar cancelamento"
      : "Confirmar reversão";
  $("#title").textContent = label;
  content.replaceChildren($(".summary"));
  const form = node("form", "");
  if (paying) {
    const field = node("label", "Data real do " + operation);
    const input = node("input", "");
    input.type = "date";
    input.name = "dataLiquidacao";
    input.required = true;
    input.max = input.value = today;
    field.append(input);
    form.append(field);
  } else {
    form.append(
      node(
        "p",
        cancel
          ? "O lançamento ficará no histórico, fora dos totais. O cancelamento é definitivo."
          : "O lançamento voltará a pendente e sairá dos totais realizados. A reversão não movimenta dinheiro no banco.",
      ),
    );
  }
  const error = node("p", "");
  error.role = "alert";
  form.append(error, node("button", label, "primary"));
  content.append(form);
  action("Voltar", () => details(item));
  form.onsubmit = (event) => {
    event.preventDefault();
    save(
      form,
      "/" + item.id + (cancel ? "/cancelamento" : "/quitacao"),
      kind === "reverter" ? "DELETE" : "POST",
      paying ? Object.fromEntries(new FormData(form)) : undefined,
      paying
        ? "Quitação confirmada."
        : cancel
          ? "Lançamento cancelado."
          : "Quitação revertida.",
    );
  };
}

async function save(form, path, method, data, message) {
  if (form.querySelector("button").disabled) return;
  const buttons = dialog.querySelectorAll("button");
  buttons.forEach((button) => (button.disabled = true));
  dialog.oncancel = (e) => e.preventDefault();
  try {
    const item = await request("/api/lancamentos" + path, {
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(data),
    });
    month.value = item.vencimento.slice(0, 7);
    $("#filter").value = "";
    $("#filterCategory").value = "";
    $("#filterAccount").value = "";
    $("#filterStatus").value = "";
    location.hash = "extrato";
    await load();
    if (!path) details(item, true);
    else {
      dialog.close();
      notify(message);
    }
  } catch (error) {
    form.querySelector("p[role=alert]").textContent =
      error instanceof TypeError
        ? "Falha na conexão. Confira o extrato antes de tentar novamente."
        : error.message;
  } finally {
    buttons.forEach((button) => (button.disabled = false));
    dialog.oncancel = null;
  }
}

function schedule(form) {
  const fields = form.elements;
  const submit = form.querySelector("button");
  const preview = form.querySelector(".preview");
  const id = crypto.randomUUID();
  let approved;
  fields.inicio.value = month.value;
  fields.dia.value = Number(fields.vencimento.value.slice(-2));
  function refresh() {
    const mode = fields.modo.value;
    const monthly = mode === "mensal" || mode === "salario";
    const split = mode === "parcelado";
    if (split || mode === "salario") {
      fields.tipo.value = split ? "DESPESA" : "RECEITA";
      fields.tipo.onchange();
    }
    fields.tipo.disabled = split || mode === "salario";
    for (const [name, visible] of Object.entries({
      inicio: monthly,
      fim: monthly,
      dia: mode === "mensal",
      quantidade: split,
      vencimento: !monthly,
    })) {
      const field = fields[name];
      field.closest("label").hidden = !visible;
      field.required = visible && name !== "fim";
      field.disabled = !visible;
    }
    fields.valor.closest("label").firstChild.textContent = split
      ? "Valor integral (R$)"
      : "Valor (R$)";
    fields.vencimento.closest("label").firstChild.textContent = split
      ? "Primeiro vencimento"
      : "Vencimento";
    form.querySelector(".hint").textContent = split
      ? "Confira as parcelas antes de salvar. Todas serão criadas como pendentes."
      : monthly
        ? "Gera pendências do mês inicial até o atual, respeitando o fim. Meses futuros serão gerados ao começar." +
          (mode === "salario"
            ? " Sábados contam. Domingos e feriados cadastrados ficam de fora."
            : "")
        : "";
    submit.textContent = split ? "Ver prévia" : "Salvar";
  }
  fields.modo.onchange = refresh;
  form.oninput = () => {
    approved = null;
    preview.replaceChildren();
    if (fields.modo.value === "parcelado") submit.textContent = "Ver prévia";
  };
  refresh();
  return async (data) => {
    const mode = fields.modo.value;
    delete data.modo;
    if (mode === "unico") return false;
    const split = mode === "parcelado";
    data.id = id;
    if (split) {
      delete data.tipo;
      data.quantidade = Number(data.quantidade);
    } else {
      data.tipo = fields.tipo.value;
      data.fim ||= null;
      data.dia = mode === "salario" ? null : Number(data.dia);
    }
    const body = JSON.stringify(data);
    const showPreview = split && approved !== body;
    const path = split
      ? "contratos" + (showPreview ? "/previa" : "")
      : "recorrencias";
    const error = form.querySelector("[role=alert]");
    error.textContent = "";
    submit.disabled = $("#close").disabled = true;
    dialog.oncancel = (event) => event.preventDefault();
    const controls = Array.from(fields).filter((field) => !field.disabled);
    controls.forEach((field) => (field.disabled = true));
    try {
      const result = await request("/api/" + path, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body,
      });
      if (showPreview) {
        approved = body;
        preview.replaceChildren(
          ...result.map((p) =>
            node(
              "p",
              p.numero +
                " • " +
                p.vencimento.split("-").reverse().join("/") +
                " • " +
                brl.format(p.valor),
            ),
          ),
        );
        submit.textContent = "Confirmar parcelas";
        submit.scrollIntoView({ block: "nearest" });
      } else {
        dialog.close();
        month.value = split ? data.vencimento.slice(0, 7) : data.inicio;
        $("#filter").value = "";
        location.hash = "extrato";
        await load();
        notify(result + " lançamento(s) gerado(s).");
      }
    } catch (e) {
      error.textContent = e.message;
    } finally {
      controls.forEach((field) => (field.disabled = false));
      submit.disabled = $("#close").disabled = false;
      dialog.oncancel = null;
    }
    return true;
  };
}

async function manageRules() {
  $("#title").textContent = "Recorrências e feriados";
  content.replaceChildren(node("p", "Carregando…"));
  if (!dialog.open) dialog.showModal();
  const marker = content.firstChild;
  try {
    const [rules, dates] = await Promise.all([
      request("/api/recorrencias"),
      request("/api/feriados"),
    ]);
    if (content.firstChild !== marker) return;
    content.replaceChildren(node("h3", "Regras mensais"));
    async function change(path, method) {
      try {
        await request(path, { method });
        if (dialog.open && content.contains(calendar)) manageRules();
      } catch (e) {
        feedback.textContent = e.message;
      }
    }
    if (!rules.length)
      content.append(node("p", "Use + e selecione uma frequência mensal."));
    for (const rule of rules) {
      const row = node("div", "", "row");
      const info = node(
        "div",
        rule.descricao + " • " + money(rule.valor),
        "info",
      );
      info.append(
        node(
          "small",
          (rule.dia ? "Dia " + rule.dia : "5º dia útil") +
            " • " +
            rule.inicio.slice(0, 7) +
            " até " +
            (rule.fim?.slice(0, 7) || "sem término"),
        ),
      );
      const stop = node("button", "Encerrar", "danger");
      stop.onclick = () => {
        if (
          confirm(
            "Encerrar esta regra? Os lançamentos já gerados serão preservados.",
          )
        )
          change("/api/recorrencias/" + rule.id, "DELETE");
      };
      row.append(info, stop);
      content.append(row);
    }
    const calendar = node("form", "");
    const input = node("input", "");
    input.type = "date";
    input.required = true;
    input.ariaLabel = "Data do feriado";
    const feedback = node("p", "");
    feedback.role = "alert";
    calendar.append(
      node("h3", "Feriados locais"),
      node("p", "Mudanças afetam apenas novas previsões."),
      input,
      node("button", "Adicionar feriado", "primary"),
      feedback,
    );
    calendar.onsubmit = (e) => {
      e.preventDefault();
      change("/api/feriados/" + input.value, "PUT");
    };
    content.append(calendar);
    for (const date of dates) {
      const row = node("div", date.split("-").reverse().join("/"), "row");
      const remove = node("button", "Remover");
      remove.onclick = () => change("/api/feriados/" + date, "DELETE");
      row.append(remove);
      content.append(row);
    }
  } catch (e) {
    if (content.firstChild === marker) content.textContent = e.message;
  }
}
$("#rules").onclick = manageRules;

function setupEntry(form, item) {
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
  if (item) {
    fields.tipo.value = item.tipo;
    fields.descricao.value = item.descricao;
    fields.valor.value = item.valor.toFixed(2).replace(".", ",");
    fields.vencimento.value = item.vencimento;
    fields.contaId.value = item.contaId;
  }
  fields.tipo.onchange();
  if (item) fields.categoriaId.value = item.categoriaId;
  let submitSchedule;
  if (!item) {
    fields.tipo.closest("label").before($("#schedule").content.cloneNode(true));
    submitSchedule = schedule(form);
  }
  form.onsubmit = async (event) => {
    event.preventDefault();
    const button = form.querySelector("button");
    if (button.disabled) return;
    const data = Object.fromEntries(new FormData(form));
    data.valor = data.valor.replace(",", ".");
    data.contaId = Number(data.contaId);
    data.categoriaId = Number(data.categoriaId);
    if (submitSchedule && (await submitSchedule(data))) return;
    await save(
      form,
      item ? "/" + item.id : "",
      item ? "PUT" : "POST",
      data,
      "Lançamento atualizado.",
    );
  };
}
document
  .querySelectorAll("[data-open]")
  .forEach((el) => (el.onclick = () => openPanel(el.dataset.open)));
$("#close").onclick = () => dialog.close();
$("#retry").onclick = load;
$("#filter").onchange =
  $("#filterCategory").onchange =
  $("#filterAccount").onchange =
  $("#filterStatus").onchange =
    render;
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
