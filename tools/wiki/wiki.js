// The wiki is one page: this shows the part named after the # and runs the search. Without it everything is still there.
{
  const all = (selector, from = document) => [...from.querySelectorAll(selector)];
  const byId = id => document.getElementById(id);
  const pages = all(".page");
  const nav = byId("nav"), menu = byId("menu"), search = byId("search"), results = byId("results");

  function show() {
    const target = byId(location.hash.slice(1)) || byId("home");
    const page = target.closest(".page") || byId("home");
    pages.forEach(p => p.classList.toggle("on", p === page));
    document.title = page.id === "home" ? "FairyCraft player wiki" : page.dataset.title + " · FairyCraft wiki";
    all("a", nav).forEach(a => {
      const here = a.hash === "#" + page.id;
      if (here) a.setAttribute("aria-current", "page"); else a.removeAttribute("aria-current");
      if (here) a.closest("details").open = true;
    });
    all(".hit").forEach(e => e.classList.remove("hit"));
    openMenu(false);
    if (target === page) return scrollTo(0, 0);
    if (target.matches("tr")) {
      target.hidden = false;
      target.classList.add("hit");
    }
    if (target.matches("details")) target.open = true;
    target.scrollIntoView({block: target.matches("tr") ? "center" : "start"});
  }

  function openMenu(open) {
    nav.classList.toggle("open", open);
    menu.setAttribute("aria-expanded", open);
  }
  menu.addEventListener("click", () => openMenu(!nav.classList.contains("open")));
  addEventListener("hashchange", show);

  // ---- search: pages first, then what is on them
  const fold = text => text.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/[’']/g, "");
  const entries = [];
  const entry = (id, title, note, weight) => entries.push({id, title, note, weight, key: fold(title), more: fold(note)});
  for (const page of pages) {
    const title = page.dataset.title;
    if (page.id !== "home") entry(page.id, title, page.querySelector(".lead")?.textContent || "", 0);
    all("h2[id]", page).forEach(h => entry(h.id, h.textContent, title, 1));
    all(".spells tbody tr", page).forEach(r => entry(r.id, r.cells[0].textContent, title + " spell. " + r.cells[5].textContent, 2));
    all("details[id]", page).forEach(d => entry(d.id, d.querySelector("b").textContent, "Quest in " + title, 2));
    all("#armour tbody tr, #towns tbody tr, #vehicles tbody tr, #recipes tbody tr, .commands tbody tr", page).forEach((r, i) => {
      r.id = page.id + "-row-" + i;
      entry(r.id, r.cells[0].textContent, r.closest(".commands") ? r.cells[1].textContent : title, 2);
    });
  }

  function find() {
    const words = fold(search.value).split(/\s+/).filter(Boolean);
    results.hidden = !words.length;
    if (!words.length) return;
    const whole = words.join(" ");
    const score = e => (e.key === whole ? 0 : e.key.startsWith(whole) ? 10 : words.every(w => e.key.includes(w)) ? 20 : 30) + e.weight;
    const found = entries.filter(e => words.every(w => e.key.includes(w) || e.more.includes(w)))
      .map(e => [score(e), e]).sort((a, b) => a[0] - b[0]).slice(0, 30);
    results.replaceChildren(...found.map(([, e]) => {
      const a = document.createElement("a"), note = document.createElement("span");
      a.href = "#" + e.id;
      a.textContent = e.title;
      note.textContent = e.note.length > 110 ? e.note.slice(0, 107) + "..." : e.note;
      a.append(note);
      return a;
    }));
    if (!found.length) {
      const none = document.createElement("p");
      none.textContent = "Nothing found. Try a shorter word.";
      results.append(none);
    }
  }
  search.addEventListener("input", find);
  search.addEventListener("focus", find);
  search.addEventListener("keydown", e => {
    if (e.key === "Enter") results.querySelector("a")?.click();
    if (e.key === "Escape") results.hidden = true;
  });
  results.addEventListener("click", e => {
    const a = e.target.closest("a");
    if (!a) return;
    results.hidden = true;
    search.blur();
    if (a.hash === location.hash) show();
  });
  document.addEventListener("click", e => {
    if (!e.target.closest(".find")) results.hidden = true;
  });

  // ---- spell tables: sort by a heading, or show one kind
  for (const table of all(".spells")) {
    const body = table.tBodies[0], heads = [...table.tHead.rows[0].cells];
    heads.forEach((th, column) => th.firstChild.addEventListener("click", () => {
      const down = th.ariaSort === "ascending" || (!th.ariaSort && column > 1 && column < 5);
      heads.forEach(h => h.removeAttribute("aria-sort"));
      th.setAttribute("aria-sort", down ? "descending" : "ascending");
      const value = row => row.cells[column].dataset.v ?? row.cells[column].textContent;
      const rows = [...body.rows].sort((a, b) => value(a).localeCompare(value(b), "en", {numeric: true}));
      body.append(...(down ? rows.reverse() : rows));
    }));
    const chips = document.createElement("div");
    chips.className = "chips";
    ["All", "One foe", "Area", "Defense"].forEach((label, i) => {
      const b = document.createElement("button");
      b.type = "button";
      b.textContent = label;
      b.setAttribute("aria-pressed", i === 0);
      b.addEventListener("click", () => {
        [...chips.children].forEach(c => c.setAttribute("aria-pressed", c === b));
        [...body.rows].forEach(r => r.hidden = i > 0 && r.dataset.aim !== label);
      });
      chips.append(b);
    });
    table.before(chips);
  }
  show();
}
