"""Planeamento da versão de 06/12: diagrama da estrutura e design (wireframe) e alojamento da BD, em PDF.

    python3 docs/entrega-12-06/gerar.py           # wireframe.pdf e alojamento-bd.pdf
    python3 docs/entrega-12-06/gerar.py --html    # só os HTML, para rever no browser

Os ecrãs do wireframe estão escritos neste ficheiro, uma página por função (pagina_1 a pagina_7).
O texto do alojamento está em alojamento-bd.md. Os PDF saem do Edge sem janela, como em
docs/report/exportar.py, e correm no WSL e no Windows.
"""
import shutil
import subprocess
import sys
from pathlib import Path

import markdown

HERE = Path(__file__).resolve().parent

BROWSERS = [
    "/mnt/c/Program Files (x86)/Microsoft/Edge/Application/msedge.exe",  # WSL
    "/mnt/c/Program Files/Microsoft/Edge/Application/msedge.exe",
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",     # Windows
    r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
]


def browser():
    for candidate in BROWSERS:
        if Path(candidate).exists():
            return candidate
    for name in ("msedge", "chromium", "chromium-browser", "google-chrome"):
        if shutil.which(name):
            return shutil.which(name)
    return None


def print_pdf(exe, src, out):
    # a Windows browser started from WSL needs Windows paths
    on_windows = exe.startswith("/mnt/")

    def path(p):
        if not on_windows:
            return str(p)
        return subprocess.run(["wslpath", "-w", str(p)], capture_output=True, text=True, check=True).stdout.strip()

    # its own profile: with a browser window already open, the job would go to it and print nothing
    profile = HERE / ".perfil-browser"
    url = "file:///" + path(src).replace("\\", "/").lstrip("/")
    before = out.stat().st_mtime if out.exists() else 0
    subprocess.run(
        [exe, "--headless", "--disable-gpu", "--no-first-run", "--no-pdf-header-footer",
         "--print-to-pdf-no-header", f"--user-data-dir={path(profile)}", f"--print-to-pdf={path(out)}", url],
        capture_output=True, timeout=180,
    )
    shutil.rmtree(profile, ignore_errors=True)
    return out.exists() and out.stat().st_mtime > before


# --------------------------------------------------------------------------------------------
# Wireframe: peças
# --------------------------------------------------------------------------------------------

ICONS = {
    "qr": '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/>'
          '<rect x="3" y="14" width="7" height="7" rx="1"/><path d="M14 14h3v3h-3zM18 18h3v3h-3zM18 14h3M14 18v3"/>',
    "map": '<path d="M12 21s-6.5-5.6-6.5-11a6.5 6.5 0 0 1 13 0c0 5.4-6.5 11-6.5 11z"/><circle cx="12" cy="10" r="2.3"/>',
    "list": '<path d="M9 6h11M9 12h11M9 18h11"/><path d="M4.5 6h.01M4.5 12h.01M4.5 18h.01" stroke-width="3"/>',
    "alert": '<path d="M12 3.5l9.5 16.5h-19z"/><path d="M12 10v4.5M12 17.4v.1"/>',
    "machine": '<rect x="3.5" y="5" width="17" height="11" rx="1.5"/><path d="M7 16v3M17 16v3M7 9h6M7 12h3"/>'
               '<circle cx="16.5" cy="10.5" r="1.8"/>',
    "user": '<circle cx="12" cy="8" r="3.8"/><path d="M4.5 20c1.2-3.6 4.2-5 7.5-5s6.3 1.4 7.5 5"/>',
    "org": '<path d="M4 20V7.5l8-4 8 4V20M3 20h18M9.5 20v-4h5v4"/>'
           '<path d="M8 10h.01M12 10h.01M16 10h.01M8 13.5h.01M12 13.5h.01M16 13.5h.01" stroke-width="2.6"/>',
    "camera": '<rect x="3" y="7" width="18" height="13" rx="2"/><circle cx="12" cy="13.5" r="3.5"/>'
              '<path d="M8.5 7l1.6-3h3.8l1.6 3"/>',
    "mic": '<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21"/>',
    "locate": '<circle cx="12" cy="12" r="6.5"/><circle cx="12" cy="12" r="2" fill="currentColor"/>'
              '<path d="M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3"/>',
    "nav": '<path d="M3.5 11.2L20.5 3.5 12.8 20.5l-1.9-7.4z"/>',
    "back": '<path d="M20 12H5M11 5.5L4.5 12l6.5 6.5"/>',
    "search": '<circle cx="10.5" cy="10.5" r="6.5"/><path d="M15.5 15.5l5 5"/>',
    "cloud": '<path d="M7 18.5h10.5a4 4 0 0 0 .6-7.95A6.5 6.5 0 0 0 5.6 10 4.3 4.3 0 0 0 7 18.5z"/>'
             '<path d="M12 16v-5M9.8 13.1l2.2-2.2 2.2 2.2"/>',
    "cloudoff": '<path d="M7 18.5h10.5a4 4 0 0 0 .6-7.95A6.5 6.5 0 0 0 5.6 10 4.3 4.3 0 0 0 7 18.5z"/>'
                '<path d="M3.5 3.5l17 17"/>',
    "edit": '<path d="M4 20h4.2L19.5 8.7l-4.2-4.2L4 15.8z"/><path d="M13.5 6.3l4.2 4.2"/>',
    "trash": '<path d="M4 7h16M9.5 7V4.5h5V7M6.5 7l1 13h9l1-13"/>',
    "plus": '<path d="M12 5v14M5 12h14"/>',
}


def ic(name, cls=""):
    return (f'<svg class="ic {cls}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" '
            f'stroke-linecap="round" stroke-linejoin="round">{ICONS[name]}</svg>')


def mk(k, left, top):
    """Número sobre o ecrã, em % da moldura; a nota com o mesmo número, por baixo, explica-o."""
    return f'<span class="n abs" style="left:{left}%;top:{top}%">{k}</span>'


def phone(num, title, content, size="p45", sub="", new=False, marks="", dark=False):
    tag = ' <span class="tag">NOVO</span>' if new else ""
    sub = f"<small>{sub}</small>" if sub else ""
    frame = "frame dark" if dark else "frame"
    return (f'<div class="ph {size}"><div class="{frame}">'
            f'<div class="sb"><span>10:25</span><span class="sbr"><i class="sig"></i><i class="bat"></i></span></div>'
            f'{content}{marks}</div><div class="cap"><b>{num}</b> {title}{tag}{sub}</div></div>')


def appbar(title, back=False, action=None, icon=None):
    b = ic("back") if back else ""
    i = ic(icon) if icon else ""
    a = f'<span class="act">{action}</span>' if action else ""
    return f'<div class="ab">{b}<b>{title}</b>{i}{a}</div>'


def sync(left="Sem ligação", right="1 por enviar"):
    return f'<div class="sl"><span>{left}</span><span>{right}</span></div>'


def body(content, cls=""):
    return f'<div class="bd {cls}">{content}</div>'


def nav(items, on):
    """Com mais de 3 destinos só o ativo mostra o nome, como na app (Material 3)."""
    out = []
    for k, (icon, label, new) in enumerate(items):
        cls = " ".join(c for c in ("on" if k == on else "", "nw" if new else "") if c)
        text = label if (k == on or len(items) <= 3) else ""
        out.append(f'<div class="{cls}">{ic(icon)}<span>{text}&nbsp;</span></div>')
    return f'<div class="bn">{"".join(out)}</div>'


NAV_CIDADAO = [("map", "Mapa", True), ("list", "As minhas", True)]
NAV_OPERADOR = [("alert", "Ocorrências", False), ("map", "Mapa", True), ("machine", "Máquinas", False)]
NAV_TECNICO = [("alert", "Ocorrências", False), ("map", "Mapa", True), ("machine", "Máquinas", False)]
NAV_ENTIDADE = [("alert", "Ocorrências", False), ("map", "Mapa", True), ("machine", "Máquinas", False),
                ("user", "Membros", False)]
NAV_FABRICANTE = NAV_ENTIDADE + [("org", "Organizações", False)]
NAV_CLIENTE = NAV_ENTIDADE


def mapa(spec, extra="", cls="", style=""):
    """spec: (tipo, x %, y %[, texto]); tipo é a classe do marcador, "me" (posição atual), "cl" (grupo) ou "lab"."""
    out = []
    for s in spec:
        kind, x, y = s[0], s[1], s[2]
        pos = f"left:{x}%;top:{y}%"
        if kind == "me":
            out.append(f'<i class="me" style="{pos}"></i>')
        elif kind == "cl":
            out.append(f'<i class="cl" style="{pos}">{s[3]}</i>')
        elif kind == "lab":
            out.append(f'<i class="plab" style="{pos}">{s[3]}</i>')
        else:
            out.append(f'<i class="pin {kind}" style="{pos}"></i>')
    return (f'<div class="map {cls}" style="{style}">'
            '<i class="str v" style="left:30%;width:3%"></i><i class="str v" style="left:71%;width:1.6%"></i>'
            '<i class="str h" style="top:41%;height:3%"></i><i class="str h" style="top:77%;height:1.6%"></i>'
            '<i class="str h" style="top:18%;height:1.4%"></i>'
            '<i class="road" style="left:50%;top:-20%;height:140%"></i>'
            '<i class="park" style="left:57%;top:6%;width:32%;height:19%"></i>'
            f'<i class="water" style="left:-12%;top:66%;width:46%;height:13%"></i>{"".join(out)}{extra}</div>')


def arrow(label, left=False):
    cls = "arr l" if left else "arr"
    return (f'<div class="{cls}"><span>{label}</span>'
            f'<svg viewBox="0 0 32 10"><path d="M1.5 5h27M24 1.2L29 5l-5 3.8"/></svg></div>')


def sep():
    return '<div class="sep"></div>'


def notes(items, cols=3):
    ps = "".join(f'<p><span class="n">{k}</span><span>{t}</span></p>' for k, t in items)
    return f'<div class="notes" style="grid-template-columns:repeat({cols},1fr)">{ps}</div>'


def page(title, intro, content, new=False):
    tag = ' <span class="tag">NOVO</span>' if new else ""
    return (f'<section class="page"><div class="head"><h1>{title}{tag}</h1><p>{intro}</p></div>'
            f'{content}</section>')


def entry(content, foot="FixTag v0.3"):
    return (f'<div class="entry"><div class="logo">{ic("qr")}</div><div class="brand">FixTag</div>'
            f'<div class="tagl">Avarias em equipamentos e espaços públicos</div>{content}'
            f'<div class="foot">{foot}</div></div>')


def field(label, value="", hint="", err=None, extra=""):
    v = f'<div class="in v">{value}{extra}</div>' if value else f'<div class="in">{hint}{extra}</div>'
    e = f'<div class="er">{err}</div>' if err else ""
    cls = "fl err" if err else "fl"
    return f'<div class="{cls}"><label>{label}</label>{v}{e}</div>'


# --------------------------------------------------------------------------------------------
# Página 1: estrutura
# --------------------------------------------------------------------------------------------

def tab(icon, label, start=False, new=False):
    cls = " ".join(c for c in ("tab", "start" if start else "", "new" if new else "") if c)
    return f'<span class="{cls}">{ic(icon)}{label}</span>'


def pagina_1():
    def prof(name, orgs, tabs, new=False):
        cls = "prof new" if new else "prof"
        return f'<div class="{cls}"><div><b>{name}</b><br><span class="m">{orgs}</span></div><div class="tabs">{tabs}</div></div>'

    ep = '<span class="nwt">entidade pública</span>'
    perfis = (
        prof("Cidadão", "sem organização",
             tab("map", "Mapa", start=True, new=True) + tab("list", "As minhas participações", new=True), new=True)
        + prof("Operador", "cliente",
               tab("machine", "Máquinas", start=True) + tab("alert", "Ocorrências") + tab("map", "Mapa", new=True))
        + prof("Técnico", f"fabricante · {ep}",
               tab("alert", "Ocorrências", start=True) + tab("map", "Mapa", new=True) + tab("machine", "Máquinas"))
        + prof("Assistência", f"fabricante · {ep}",
               tab("alert", "Ocorrências", start=True) + tab("map", "Mapa", new=True) + tab("machine", "Máquinas")
               + tab("user", "Membros") + tab("org", "Organizações¹"))
        + prof("Gestor", f"cliente · fabricante · {ep}",
               tab("alert", "Ocorrências", start=True) + tab("map", "Mapa", new=True) + tab("machine", "Máquinas")
               + tab("user", "Membros") + tab("org", "Organizações¹"))
    )
    struct = f"""
<div class="struct">
  <div class="col"><h3>Arranque</h3>
    <div class="bx"><b>Abrir a app</b><br><span class="m">Há sessão guardada no telemóvel (DataStore)?</span></div>
    <div class="bx"><b>Sim</b>: abre a área do perfil<br><b>Não</b>: vai para a sessão</div>
  </div>
  <div class="carr">→</div>
  <div class="col"><h3>Sessão</h3>
    <div class="bx"><span class="vt">demo</span><b>Escolher tipo de utilizador</b><br>
      <span class="m"><span class="nwt">Cidadão</span> · Cliente · Fabricante · <span class="nwt">Entidade pública</span></span><br>
      → <b>Escolher perfil</b></div>
    <div class="bx"><span class="vt">full</span><b>Entrar</b><br><span class="m">email e palavra-passe</span></div>
    <div class="bx new"><span class="vt">full</span><b>Criar conta de cidadão</b><br><span class="m">o único registo aberto</span></div>
    <div class="bx"><span class="vt">full</span><b>Alterar palavra-passe temporária</b><br>
      <span class="m">1.º login de uma conta criada por um gestor</span></div>
  </div>
  <div class="carr">→</div>
  <div class="col"><h3>Área principal · barra inferior de cada perfil</h3>{perfis}
    <div class="fn">Realçado: o separador onde o perfil começa. ¹ Só no fabricante, que regista os clientes.</div>
  </div>
  <div class="carr">→</div>
  <div class="col"><h3>Detalhes e formulários</h3>
    <div class="bx new"><b>Mapa</b> → resumo do marcador → <b>Detalhe da ocorrência</b></div>
    <div class="bx new"><b>Reportar problema</b>, em 3 passos: onde · já foi reportado? · detalhes</div>
    <div class="bx new"><b>As minhas participações</b> → cronologia do estado</div>
    <div class="bx"><b>Ocorrências</b> → <b>Nova</b> e <b>Editar</b> (só o autor) · <b>Detalhe</b> →
      selecionar técnico, adicionar atualização</div>
    <div class="bx"><b>Máquinas</b> → <b>Detalhe da máquina</b> · <b>Nova máquina</b>
      <span class="nwt">com localização</span></div>
    <div class="bx"><b>Membros</b> → <b>Novo membro</b>, com palavra-passe temporária</div>
    <div class="bx"><b>Organizações</b> → <b>Nova organização</b> → conta do gestor criada</div>
  </div>
</div>"""

    vis = """
<table class="vis"><tr><th>Perfil</th><th>Ocorrências que vê, na lista e no mapa</th></tr>
<tr><td><span class="nwt">Cidadão</span></td><td>as suas participações; no mapa, as públicas em aberto, sem o nome de quem as reportou</td></tr>
<tr><td>Operador e gestor do cliente</td><td>as das máquinas da sua organização</td></tr>
<tr><td>Técnico</td><td>só as que lhe estão atribuídas</td></tr>
<tr><td>Assistência e gestor do fabricante</td><td>as das máquinas que fabrica, nos clientes que serve</td></tr>
<tr><td>Assistência e gestor da <span class="nwt">entidade pública</span></td><td>as do espaço público da sua área e as dos seus equipamentos</td></tr>
</table>"""
    dados = """
<div class="box2"><h4>O que muda nos dados</h4><ul>
<li><b>Ocorrência:</b> a máquina passa a ser opcional; ganha categoria e morada; sem máquina, a localização é obrigatória.</li>
<li><b>Organização:</b> novo tipo, entidade pública.</li>
<li><b>Utilizador:</b> novo perfil, cidadão, sem organização.</li>
<li><b>Apoio</b> (novo): «também me afeta», um por cidadão e ocorrência.</li>
<li><b>Máquina:</b> localização opcional.</li></ul></div>"""
    leg = """
<div class="box2"><h4>Legenda</h4>
<div class="lgi"><span class="bx sw1"></span>já existe (entregas de 27/10 e 08/11)</div>
<div class="lgi"><span class="bx new sw1"></span>novo na versão de 06/12</div>
<div class="lgi"><span class="vt">demo</span><span class="vt">full</span>só nessa variante da app</div>
<div class="lgi"><span class="n">1</span>nas páginas seguintes, notas sobre o ecrã</div>
<div class="fn" style="margin-top:2.5mm">Diagrama feito com o apoio de uma ferramenta de IA (Claude, da Anthropic), a partir do
código e das capturas de ecrã da app.</div></div>"""
    return page("1 · Estrutura da aplicação",
                "Do arranque até à área de cada perfil. Cada perfil tem a sua barra de navegação inferior, e os detalhes "
                "e formulários abrem por cima dela. A laranja e a tracejado está o que é novo na versão de 06/12: "
                "cidadãos, espaços públicos e o mapa de ocorrências.",
                struct + f'<div class="p1b">{vis}{dados}{leg}</div>')


# --------------------------------------------------------------------------------------------
# Página 2: entrada e sessão
# --------------------------------------------------------------------------------------------

def pagina_2():
    tipos = ('<div class="btnp nw">Cidadão</div><div class="btnp">Cliente</div>'
             '<div class="btnp">Fabricante</div><div class="btnp nw">Entidade pública</div>')
    p1 = phone("2.1", "Escolher tipo de utilizador", entry(tipos, "FixTag v0.3 · demo"),
               sub="variante demo", marks=mk(1, 0.5, 35.5))
    perfis = "".join(f'<div class="pl"><b>{n}</b> · {r}<br><span class="m">Município Demo</span></div>'
                     for n, r in (("Sofia Gestora", "Gestor"), ("Tiago Assistência", "Assistência"),
                                  ("Vasco Técnico", "Técnico"), ("Xavier Técnico", "Técnico")))
    dlg = f'<div class="dim"><div class="dlg"><h4>Escolha um perfil</h4>{perfis}</div></div>'
    p2 = phone("2.2", "Escolher perfil", entry(tipos, "FixTag v0.3 · demo") + dlg,
               sub="depois de tocar em Entidade pública")
    conta = (f'<div class="entry"><div class="row s">{ic("back")}<span class="h2">Criar conta</span></div>'
             '<div class="m">Conta de cidadão, para reportar problemas no espaço público e acompanhar o que '
             'acontece a cada um.</div>'
             + field("Nome", "Rui Cidadão")
             + field("Email", "rui@exemplo", err="Email inválido")
             + field("Palavra-passe", hint="Pelo menos 8 caracteres")
             + '<div class="ck"><i class="box on"></i><span>Li a política de privacidade: as fotos e a localização '
               'das minhas participações ficam visíveis para a entidade responsável e, sem o meu nome, no mapa '
               'público.</span></div>'
             '<div class="btnp">Criar conta</div><div class="foot">FixTag v0.3</div></div>')
    p3 = phone("2.3", "Criar conta de cidadão", conta, new=True, sub="variante full",
               marks=mk(2, 0.5, 53) + mk(3, 88, 37.5))
    login = entry(field("Email", hint="nome@exemplo.pt") + field("Palavra-passe", hint="••••••••")
                  + '<div class="btnp dis">Entrar</div>'
                  '<div class="link nw">É cidadão e ainda não tem conta?<br><b>Criar conta</b></div>')
    p4 = phone("2.4", "Entrar", login, sub="variante full", marks=mk(4, 0.5, 60))
    troca = entry('<div class="m">A sua conta ainda tem a palavra-passe temporária com que foi criada. Escolha uma '
                  'nova para continuar.</div>'
                  + field("Palavra-passe atual", hint="")
                  + field("Nova palavra-passe", hint="Pelo menos 8 caracteres")
                  + '<div class="btnp">Confirmar</div>')
    p5 = phone("2.5", "Alterar palavra-passe temporária", troca, sub="1.º login de uma conta criada por um gestor")
    flow = (f'<div class="flow">'
            f'<div class="grp"><h3>Variante demo · sem servidor</h3><div class="flow">{p1}{arrow("Entidade pública")}{p2}</div></div>'
            f'{sep()}'
            f'<div class="grp"><h3>Variante full · com servidor</h3><div class="flow">'
            f'{p3}{arrow("Criar conta", left=True)}{p4}{arrow("1.º login")}{p5}</div></div></div>')
    return page("2 · Entrada e sessão",
                "As duas variantes da app: a demo funciona sem servidor e escolhe-se um perfil dos dados de exemplo; "
                "a full entra com email e palavra-passe. O cidadão é o único perfil com registo aberto.",
                flow + notes([
                    (1, "Na variante demo escolhe-se o tipo e depois o perfil, sem palavra-passe. Os dados de exemplo "
                        "ganham um cidadão e uma entidade pública, o Município Demo."),
                    (2, "O consentimento diz o que fica partilhado e com quem: fotos e localização, com a entidade "
                        "responsável e, sem o nome do autor, no mapa público."),
                    (3, "Os erros aparecem junto ao campo, como nos formulários que a app já tem."),
                    (4, "As contas das organizações continuam a ser criadas por um gestor, com palavra-passe "
                        "temporária, que o primeiro login obriga a trocar (2.5)."),
                    (5, "Com a sessão guardada, a app abre diretamente na área do perfil: o cidadão no Mapa, o "
                        "operador em Máquinas e os restantes em Ocorrências."),
                ]))


# --------------------------------------------------------------------------------------------
# Página 3: cidadão, reportar um problema
# --------------------------------------------------------------------------------------------

def steps(on):
    names = ["1 Onde", "2 Já reportado?", "3 Detalhes"]
    out = []
    for k, n in enumerate(names):
        cls = "on" if k == on else ("done" if k < on else "")
        out.append(f'<span class="{cls}">{n}</span>')
    return f'<div class="steps">{"".join(out)}</div>'


def pagina_3():
    pins_publicos = [("ana", 22, 30), ("rec", 64, 38), ("rec", 44, 57), ("ana", 80, 63), ("rec", 30, 82),
                     ("me", 50, 47)]
    m1 = mapa(pins_publicos,
              f'<div class="srch">{ic("search")}Procurar morada</div>'
              '<div class="mch chips" style="top:3.7em"><span class="chip on">Em aberto</span>'
              '<span class="chip">Resolvidas</span><span class="chip">As minhas</span></div>'
              '<div class="lg" style="bottom:4.4em"><span><i class="dot rec"></i>Recebida</span>'
              '<span><i class="dot ana"></i>Em análise</span></div>'
              f'<div class="fab" style="bottom:4.2em">{ic("locate")}</div>')
    p1 = phone("3.1", "Mapa: o início do cidadão",
               appbar("Mapa", action="Sair") + body(m1 + f'<div class="pill fix">{ic("plus")} Reportar problema</div>',
                                                    "np")
               + nav(NAV_CIDADAO, 0),
               new=True, marks=mk(1, 0.5, 21.5) + mk(2, 0.5, 84.5))

    onde = body(
        steps(0)
        + f'<div class="cd row s nw">{ic("qr", "big")}<div><b>É num equipamento com etiqueta FixTag?</b><br>'
          '<span class="m">parquímetro, carregador, máquina de bilhetes…</span></div></div>'
        + '<div class="btno">Ler código QR</div><div class="or">ou marque o local no mapa</div>'
        + mapa([("rec", 25, 30), ("ana", 78, 70), ("me", 47, 58), ("here", 50, 52)], cls="sm", style="height:12em")
        + f'<div class="m">{ic("map")} Rua das Flores, 12 (aproximado) · precisão 8 m</div>'
        + '<div class="pill fix">Continuar</div>')
    p2 = phone("3.2", "Reportar: onde é?", appbar("Reportar problema", back=True) + onde,
               new=True, marks=mk(3, 3, 20))

    def proximo(title, cat, dist, estado, cls, afetados, nw=False):
        return (f'<div class="cd"><div class="row s" style="align-items:flex-start">'
                f'<div class="img" style="width:4em;height:4em"></div><div style="flex:1"><b>{title}</b><br>'
                f'<span class="m">{cat} · a {dist}</span><br><span class="bg {cls}">{estado}</span> '
                f'<span class="m">{afetados}</span></div></div>'
                f'<div class="btno{" nw" if nw else ""}">Também me afeta</div></div>')

    ja = body(
        steps(1)
        + '<div><b>Já foi reportado?</b><br><span class="m">2 ocorrências em aberto a menos de 150 m deste local.</span></div>'
        + proximo("Candeeiro apagado", "Iluminação pública", "40 m", "Em análise", "ana", "5 afetados", nw=True)
        + proximo("Banco partido", "Mobiliário urbano", "120 m", "Recebida", "rec", "1 afetado")
        + '<div class="pill fix">Não, é outro problema</div>')
    p3 = phone("3.3", "Reportar: já foi reportado?", appbar("Reportar problema", back=True) + ja,
               new=True, marks=mk(4, 0.5, 41.5))

    det = body(
        steps(2)
        + '<div class="st">Categoria</div><div class="chips nw"><span class="chip on">Iluminação</span>'
          '<span class="chip">Pavimento</span><span class="chip">Mobiliário urbano</span><span class="chip">Limpeza</span>'
          '<span class="chip">Sinalização</span><span class="chip">Outro</span></div>'
        + '<div class="st">Descrição</div>'
        + f'<div class="fl"><div class="in v">O candeeiro em frente ao n.º 12 está apagado há três noites {ic("mic")}</div></div>'
        + '<div class="st">Fotos</div>'
        + f'<div class="row s"><div class="img" style="width:4.4em;height:4.4em"></div>'
          f'<div class="add" style="width:4.4em;height:4.4em">{ic("camera")}</div></div>'
        + f'<div class="st">Local</div><div class="row"><span>{ic("map")} Rua das Flores, 12</span><span class="lnk">Alterar</span></div>'
        + '<div class="m">Encaminhada para <b>Município Demo</b></div>'
        + '<div class="pill fix">Enviar</div>')
    p4 = phone("3.4", "Reportar: detalhes", appbar("Reportar problema", back=True) + det,
               new=True, marks=mk(5, 89, 22))

    minhas = body(
        f'<div class="cd"><div class="row"><b>Candeeiro apagado</b><span class="m">{ic("cloud")} por enviar</span></div>'
        '<span class="m">Iluminação · Rua das Flores, 12 · agora</span></div>'
        '<div class="cd"><div class="row"><b>Buraco na estrada</b><span class="bg ana">Em análise</span></div>'
        '<span class="m">Pavimento · Av. Central · 12/11</span>'
        '<div class="tl"><div class="d"><i></i><span>Recebida · 12/11</span></div>'
        '<div class="c"><i></i><span>Em análise · 13/11<br><span class="m">«Reparação marcada para dia 20.»</span></span></div>'
        '<div class="p"><i></i><span class="m">Resolvida</span></div></div></div>'
        '<div class="cd"><div class="row"><b>Contentor cheio</b><span class="bg res">Resolvida</span></div>'
        '<span class="m">Limpeza · Praça Central · 02/11</span></div>'
        '<div class="snack">Participação guardada. É enviada quando houver ligação.</div>')
    p5 = phone("3.5", "As minhas participações",
               appbar("As minhas participações", action="Sair") + sync() + minhas + nav(NAV_CIDADAO, 1),
               new=True, marks=mk(6, 0.5, 19.5) + mk(7, 0.5, 41))

    flow = (f'<div class="flow">{p1}{arrow("Reportar problema")}{p2}{arrow("Continuar")}{p3}'
            f'{arrow("É outro problema")}{p4}{arrow("Enviar")}{p5}</div>')
    return page("3 · Cidadão: reportar um problema",
                "O fluxo principal da versão de 06/12. Qualquer pessoa reporta um problema no espaço público com "
                "fotos e localização, e acompanha o que lhe acontece.",
                flow + notes([
                    (1, "O mapa abre na posição do cidadão e mostra as ocorrências públicas em aberto, sem o nome de "
                        "quem as reportou. A cor do marcador é o estado."),
                    (2, "Uma única ação principal, sempre no mesmo sítio, como nos outros ecrãs da app."),
                    (3, "Um equipamento com etiqueta (QR) liga a participação à máquina, ao dono e ao fabricante. Sem "
                        "etiqueta, a ocorrência é de espaço público e fica só com a localização."),
                    (4, "Antes de criar uma ocorrência nova, a app mostra as que já estão abertas ali perto. «Também "
                        "me afeta» soma um apoio à que existe, em vez de a duplicar."),
                    (5, "No espaço público escolhe-se uma categoria em vez da máquina, e a entidade responsável sai da "
                        "localização. A gravidade e o técnico ficam para a triagem."),
                    (6, "Offline-first, como o resto da app: a participação fica guardada no telemóvel e é enviada "
                        "quando houver rede."),
                    (7, "Cada mudança de estado aparece na cronologia, com a mensagem da entidade."),
                ], cols=4))


# --------------------------------------------------------------------------------------------
# Página 4: mapa de ocorrências por perfil
# --------------------------------------------------------------------------------------------

def pagina_4():
    pins_gestao = [("crit", 24, 28), ("none", 46, 40), ("med", 68, 33), ("low", 34, 58), ("none", 78, 56),
                   ("med", 56, 70), ("cl", 22, 78, "4")]
    legenda = ('<div class="lg" style="bottom:.8em"><span><i class="dot crit"></i>Crítica</span>'
               '<span><i class="dot med"></i>Média</span><span><i class="dot low"></i>Baixa</span>'
               '<span><i class="dot none"></i>Por triar</span></div>')
    chips = ('<div class="mch chips" style="top:.8em"><span class="chip on">Em aberto</span>'
             '<span class="chip">Por triar</span><span class="chip">Sem técnico</span></div>')
    m1 = mapa(pins_gestao, chips + legenda
              + '<div class="hint" style="top:6.4em">2 sem localização · ver lista</div>'
              + f'<div class="fab" style="bottom:3.6em">{ic("locate")}</div>')
    p1 = phone("4.1", "Mapa da assistência",
               appbar("Mapa", action="Trocar perfil") + sync("Ligado", "Tudo enviado") + body(m1, "np")
               + nav(NAV_ENTIDADE, 1),
               new=True, sub="Tiago Assistência · Município Demo", marks=mk(1, 3, 19) + mk(2, 59, 29.5))

    sheet = ('<div class="sheet"><div class="row"><b class="t">Candeeiro apagado</b><span class="bg none">Por triar</span></div>'
             '<span class="m">Iluminação pública · Rua das Flores, 12</span>'
             '<span>Reportada por um cidadão · há 2 h · 5 afetados</span>'
             '<div class="row"><div class="btno" style="flex:1">Atribuir técnico</div>'
             '<div class="btnp" style="flex:1">Ver detalhe</div></div></div>')
    m2 = mapa([("crit", 24, 22), ("med", 68, 27), ("low", 34, 46), ("none", 78, 46), ("none big sel", 46, 34)],
              chips + sheet)
    p2 = phone("4.2", "Marcador selecionado",
               appbar("Mapa", action="Trocar perfil") + sync("Ligado", "Tudo enviado") + body(m2, "np")
               + nav(NAV_ENTIDADE, 1),
               new=True, marks=mk(3, 3, 60))

    det = body(
        '<div class="row"><b class="t">Candeeiro apagado</b><span class="bg none">Por triar</span></div>'
        '<span class="m">Iluminação pública · Rua das Flores, 12</span>'
        '<span>O candeeiro em frente ao n.º 12 está apagado há três noites</span>'
        '<div class="nw"><div class="st">Gravidade</div><div class="chips"><span class="chip">Baixa</span>'
        '<span class="chip on">Média</span><span class="chip">Crítica</span></div></div>'
        '<div class="row nw"><span class="m">Rui Cidadão · há 2 h</span><span class="bg ol">5 afetados</span></div>'
        '<div class="st">Técnico associado</div>'
        '<div class="row"><span>Ainda sem técnico atribuído</span><span class="btns">Selecionar</span></div>'
        '<div class="st">Fotos e local</div>'
        '<div class="row s"><div class="img" style="width:5em;height:4.6em"></div>'
        + mapa([("none", 50, 62)], cls="sm", style="flex:1;height:4.6em")
        + '</div><div class="pill fix">Adicionar atualização</div>')
    p3 = phone("4.3", "Detalhe de uma ocorrência de espaço público",
               appbar("Detalhe da ocorrência", back=True) + det + nav(NAV_ENTIDADE, 0),
               marks=mk(4, 89, 31))

    sheet_t = (f'<div class="sheet"><div class="row"><b class="t">Quinadora QP-135</b><span class="bg crit">Crítica</span></div>'
               '<span class="m">Metalúrgica Norte, S.A. · a 2,4 km</span>'
               f'<div class="btnp">{ic("nav")} Navegar</div></div>')
    m4 = mapa([("crit", 30, 30), ("lab", 35, 21, "1"), ("med", 70, 24), ("lab", 75, 15, "2"),
               ("low", 60, 52), ("lab", 65, 43, "3"), ("me", 45, 45)],
              '<div class="mch chips" style="top:.8em"><span class="chip on">Atribuídas a mim</span></div>' + sheet_t)
    p4 = phone("4.4", "Mapa do técnico",
               appbar("Mapa", action="Trocar perfil") + sync("Ligado", "Tudo enviado") + body(m4, "np")
               + nav(NAV_TECNICO, 1),
               new=True, sub="Bruno Técnico · Fabricante Demo", marks=mk(5, 88, 85))

    def linha(title, sev, cls, dist):
        return (f'<div class="cd"><div class="row"><b>{title}</b><span class="bg {cls}">{sev}</span></div>'
                f'<span class="m">a {dist} · atribuída a si</span></div>')

    off = body(
        '<div class="seg"><span>Mapa</span><span class="on">Lista</span></div>'
        f'<div class="banner">{ic("cloudoff")}<span>Sem ligação: o mapa não carrega. A lista mostra o que está '
        'guardado no telemóvel.</span></div>'
        + linha("Quinadora QP-135", "Crítica", "crit", "2,4 km")
        + linha("Compressor CP-90", "Média", "med", "5,1 km")
        + linha("Robot de soldadura RS-6", "Baixa", "low", "8,7 km"))
    p5 = phone("4.5", "Mapa sem ligação", appbar("Mapa", action="Trocar perfil") + sync("Sem ligação", "2 por enviar")
               + off + nav(NAV_TECNICO, 1),
               new=True, sub="o mesmo técnico, no terreno", marks=mk(6, 3, 21))

    flow = (f'<div class="flow">{p1}{arrow("toque num marcador")}{p2}{arrow("Ver detalhe")}{p3}{sep()}{p4}'
            f'{sep()}{p5}</div>')
    tabela = """
<table class="vis"><tr><th>Perfil</th><th>No mapa vê</th><th>Cor do marcador</th></tr>
<tr><td>Cidadão</td><td>as ocorrências públicas em aberto, sem o autor; as suas à parte</td><td>estado</td></tr>
<tr><td>Operador</td><td>as das máquinas da sua organização</td><td>gravidade</td></tr>
<tr><td>Técnico</td><td>só as que lhe estão atribuídas</td><td>gravidade</td></tr>
<tr><td>Assistência e gestor</td><td>todas as que a organização trata</td><td>gravidade; cinzento por triar</td></tr>
</table>"""
    return page("4 · Mapa de ocorrências por perfil",
                "Um novo separador em todos os perfis. O mapa é outra forma de ver a mesma lista de ocorrências, "
                "com as mesmas regras de visibilidade, e por isso mostra coisas diferentes a cada perfil.",
                flow + '<div class="below">' + tabela + notes([
                    (1, "Os filtros são os da lista e correm sobre a base de dados local (Room), por isso funcionam "
                        "sem rede."),
                    (2, "As ocorrências sem localização não aparecem no mapa. O aviso diz quantas são e abre a lista."),
                    (3, "O resumo do marcador dá acesso às ações mais comuns sem sair do mapa."),
                    (4, "As participações de cidadãos chegam sem gravidade: define-a quem faz a triagem. A entidade vê "
                        "o nome do cidadão, mas os outros cidadãos não."),
                    (5, "O técnico vê só o que lhe está atribuído. «Navegar» abre a app de navegação do telemóvel."),
                    (6, "Sem rede, o mapa passa a lista, com os dados que estão no telemóvel."),
                ], cols=2) + '</div>', new=True)


# --------------------------------------------------------------------------------------------
# Página 5: gestão de ocorrências (existente, com ajustes)
# --------------------------------------------------------------------------------------------

def pagina_5():
    s = "p38"

    def cartao(title, sub, sev, cls, desc, estado, quando, nw=False):
        return (f'<div class="cd{" nw" if nw else ""}"><div class="row" style="align-items:flex-start"><div><span class="t">{title}</span>'
                f'<br><span class="m">{sub}</span></div><span class="bg {cls}">{sev}</span></div>'
                f'<span>{desc}</span><div class="row"><span>{estado}</span><span class="m">{quando}</span></div></div>')

    lista = body(
        cartao("Candeeiro apagado", "Iluminação · Rua das Flores, 12", "Por triar", "none",
               "Apagado há três noites", "Recebida", "há 2 h · 5 afetados", nw=True)
        + cartao("Parquímetro PQ-12", "PQ-0012", "Média", "med", "Não aceita moedas de 1 €", "Em análise", "há 1 dia")
        + cartao("Buraco na estrada", "Pavimento · Av. Central", "Crítica", "crit", "Buraco fundo na faixa da direita",
                 "Em análise", "há 12 dias")
        + '<div class="pill fix">Nova ocorrência</div>')
    p1 = phone("5.1", "Ocorrências", appbar("Ocorrências", action="Trocar perfil") + sync() + lista
               + nav(NAV_ENTIDADE, 0), size=s, sub="assistência da entidade pública", marks=mk(1, 0.5, 17.5))

    def detalhe(tecnico="Vasco Técnico"):
        return body(
            '<div class="row" style="align-items:flex-start"><div><span class="t">Parquímetro PQ-12</span><br>'
            '<span class="m">PQ-0012</span></div><span class="bg med">Média</span></div>'
            '<span>Não aceita moedas de 1 €</span>'
            '<div class="st">Técnico associado</div>'
            f'<div class="row"><span>{tecnico}</span><span class="btns">Selecionar</span></div>'
            '<div class="st">Fotos</div><div class="row s"><div class="img" style="width:4.6em;height:4.6em"></div></div>'
            '<div class="st">Mensagens</div>'
            '<div class="msg"><div class="row"><span>Tiago Assistência <span class="bg med">Em análise</span></span>'
            '<span class="m">há 1 dia</span></div><span>Atribuída a Vasco Técnico</span></div>'
            '<div class="pill fix">Adicionar atualização</div>')

    p2 = phone("5.2", "Detalhe da ocorrência",
               appbar("Detalhe da ocorrência", back=True) + detalhe() + nav(NAV_ENTIDADE, 0),
               size=s, sub="a partir da lista ou do mapa")
    tecnicos = ('<div class="dim"><div class="dlg"><h4>Selecione um técnico</h4>'
                '<div class="radio"><i class="on"></i><span>Vasco Técnico · 2 em aberto</span></div>'
                '<div class="radio"><i></i><span>Xavier Técnico · 0 em aberto</span></div>'
                '<div class="acts"><span>Cancelar</span></div></div></div>')
    p3 = phone("5.3", "Selecionar técnico",
               appbar("Detalhe da ocorrência", back=True) + detalhe() + nav(NAV_ENTIDADE, 0) + tecnicos,
               size=s, sub="diálogo sobre 5.2", marks=mk(2, 1, 35))
    atualizacao = ('<div class="dim"><div class="dlg"><h4>Adicionar atualização</h4>'
                   + field("", "O técnico passa no local amanhã")
                   + '<div class="chips"><span class="chip">Manter estado</span><span class="chip on">Em análise</span>'
                     '<span class="chip">Resolvida</span></div>'
                     '<div class="acts"><span>Cancelar</span><span>Guardar</span></div></div></div>')
    p4 = phone("5.4", "Adicionar atualização",
               appbar("Detalhe da ocorrência", back=True) + detalhe() + nav(NAV_ENTIDADE, 0) + atualizacao,
               size=s, sub="diálogo sobre 5.2", marks=mk(3, 3, 53))

    def formulario(maquina, desc, sev_on, com_foto):
        sev = "".join(f'<span class="chip{" on" if n == sev_on else ""}">{n}</span>' for n in ("Baixa", "Média", "Crítica"))
        foto = '<div class="img" style="width:4.4em;height:4.4em"></div>' if com_foto else ""
        return body(
            '<div class="st">Máquina associada</div>'
            f'<div class="row"><div><span class="t">{maquina[0]}</span><br><span class="m">{maquina[1]}</span></div>'
            f'<span class="row s">{ic("qr")}<span class="btns">Selecionar</span></span></div>'
            '<div class="st">Descrição</div>'
            f'<div class="fl"><div class="in{" v" if desc else ""}">{desc or "Relate a ocorrência"} {ic("mic")}</div></div>'
            f'<div class="st">Gravidade</div><div class="chips">{sev}</div>'
            f'<div class="st">Fotos</div><div class="row s">{foto}<div class="add" style="width:4.4em;height:4.4em">{ic("camera")}</div></div>'
            f'<div class="row s"><span class="st">Localização</span>{ic("map")}</div>'
            '<div class="pill fix">Guardar</div>')

    p5 = phone("5.5", "Nova ocorrência",
               appbar("Nova ocorrência", back=True) + formulario(("Prensa hidráulica PH-200", "FT-0001"), "", "", False)
               + nav(NAV_OPERADOR, 0), size=s, sub="operador de um cliente", marks=mk(4, 86, 15))
    p6 = phone("5.6", "Editar ocorrência",
               appbar("Editar ocorrência", back=True)
               + formulario(("Prensa hidráulica PH-200", "FT-0001"), "Fuga hidráulica", "Crítica", True)
               + nav(NAV_OPERADOR, 0), size=s, sub="só o autor; modo escuro", dark=True, marks=mk(5, 88, 7))

    flow = (f'<div class="flow">{p1}{arrow("toque no cartão")}{p2}{arrow("Selecionar")}{p3}{sep()}{p4}{sep()}'
            f'{p5}{sep()}{p6}</div>')
    return page("5 · Gestão de ocorrências",
                "Ecrãs que já existem, com o que muda para receber as ocorrências de espaço público. "
                "Os nomes e os dados são os de exemplo.",
                flow + notes([
                    (1, "A lista junta ocorrências de máquinas e de espaço público. O cartão mostra a máquina (modelo "
                        "e n.º de série) ou a categoria e a morada. Ordena por gravidade e depois por data."),
                    (2, "Só a assistência e o gestor atribuem técnicos. O diálogo mostra quantas ocorrências em aberto "
                        "tem cada um."),
                    (3, "Uma atualização é uma mensagem e, se for caso disso, um novo estado. O histórico só cresce."),
                    (4, "O operador escolhe a máquina pelo QR ou pela lista. Gravidade, fotos, áudio e localização "
                        "ficam no mesmo formulário."),
                    (5, "O mesmo formulário edita a ocorrência, mas só para o autor. O tema segue o modo claro ou "
                        "escuro do sistema."),
                ]))


# --------------------------------------------------------------------------------------------
# Página 6: máquinas, membros e organizações (existente)
# --------------------------------------------------------------------------------------------

def pagina_6():
    s = "p38"

    def maquina(serie, modelo, hist, badge, cls):
        return (f'<div class="cd"><span class="m">{serie}</span><span class="t">{modelo}</span>'
                f'<div class="row"><span class="m">{hist}</span><span class="bg {cls}">{badge}</span></div></div>')

    lista = body(
        maquina("FT-0001", "Prensa hidráulica PH-200", "2 ocorrências em 30 dias", "1 em aberto", "crit")
        + maquina("FT-0002", "Torno CNC TC-450", "1 ocorrência em 30 dias", "1 em aberto", "med")
        + maquina("FT-0004", "Fresadora CNC FV-320", "1 ocorrência em 30 dias", "OK", "ok")
        + '<div class="pill fix">Nova máquina</div>')
    p1 = phone("6.1", "Máquinas", appbar("Máquinas", action="Trocar perfil") + sync() + lista + nav(NAV_CLIENTE, 2),
               size=s, sub="gestor de um cliente", marks=mk(1, 88, 22))

    det = body(
        '<span class="t">Prensa hidráulica PH-200</span><span class="m">FT-0001 · Fabricante Demo, S.A.</span>'
        '<span>2 ocorrências nos últimos 30 dias, 1 em aberto</span>'
        '<div class="nw"><div class="st">Localização</div>'
        + mapa([("crit", 50, 62)], cls="sm", style="height:5.6em")
        + '<span class="m">Pavilhão 2 · Cliente Demo, Lda.</span></div>'
        '<div class="st">Ocorrências</div>'
        '<div class="cd"><div class="row"><span>O pedal não responde</span><span class="bg crit">Crítica</span></div>'
        '<span class="m">Recebida · há 4 dias</span></div>'
        '<div class="cd"><div class="row"><span>Ruído no motor</span><span class="bg low">Baixa</span></div>'
        '<span class="m">Resolvida · 27/10</span></div>'
        '<div class="pill fix">Nova ocorrência</div>')
    p2 = phone("6.2", "Detalhe da máquina", appbar("Detalhes da máquina", back=True) + det + nav(NAV_CLIENTE, 2),
               size=s, marks=mk(2, 87, 33))

    nova = body(
        '<div class="st">Organização associada</div>'
        '<div class="row"><span>Cliente Demo, Lda.</span><span class="btns">Selecionar</span></div>'
        + field("Modelo", "Prensa hidráulica PH-200")
        + field("Número de série", "FT-0009", extra='<span class="m">= QR</span>')
        + '<div class="nw"><div class="st">Localização (opcional)</div>'
        + mapa([("here", 50, 60)], cls="sm", style="height:6em")
        + f'<div class="row"><span class="m">Pavilhão 2</span><span class="lnk">{ic("locate")} Usar a atual</span></div></div>'
        + '<div class="pill fix">Guardar</div>')
    p3 = phone("6.3", "Nova máquina", appbar("Nova máquina", back=True) + nova + nav(NAV_FABRICANTE, 2),
               size=s, sub="assistência do fabricante", marks=mk(3, 88, 33))

    def membro(nome, email, papel):
        return (f'<div class="cd"><div class="row"><span class="t">{nome}</span><span class="bg dark">{papel}</span></div>'
                f'<span class="m">{email}</span></div>')

    membros = body(
        membro("Bruno Técnico", "tecnico@fixtag.test", "Técnico")
        + membro("Carla Assistência", "assistencia@fixtag.test", "Assistência")
        + membro("Eva Técnica", "tecnico2@fixtag.test", "Técnico")
        + membro("Helena Gestora", "gestor@fixtag.test", "Gestor")
        + '<div class="pill fix">Novo membro</div>')
    p4 = phone("6.4", "Membros", appbar("Membros", action="Trocar perfil") + sync() + membros + nav(NAV_FABRICANTE, 3),
               size=s, sub="gestor do fabricante", marks=mk(4, 3, 82))

    orgs = body(
        '<div class="cd"><span>Cliente Demo, Lda.</span></div><div class="cd"><span>Metalúrgica Norte, S.A.</span></div>'
        f'<div class="cd"><div class="row"><span>Metalúrgica Sul, SA</span><span style="color:var(--crit)">{ic("trash")}</span></div></div>'
        '<div class="pill fix">Nova organização</div>')
    apagar = ('<div class="dim"><div class="dlg"><h4>Apagar?</h4><span>«Metalúrgica Sul, SA» ainda não foi enviada, por '
              'isso só existe neste dispositivo. Esta ação é irreversível.</span>'
              '<div class="acts"><span>Cancelar</span><span>Apagar</span></div></div></div>')
    p5 = phone("6.5", "Organizações: apagar",
               appbar("Organizações", action="Trocar perfil") + sync("Sem ligação", "3 por enviar") + orgs
               + nav(NAV_FABRICANTE, 4) + apagar, size=s, marks=mk(5, 1, 34))

    form = body(
        '<div class="st">Organização</div>' + field("Nome", "Metalúrgica Sul, SA") + field("NIF", "500123123")
        + '<div class="st">Gestor</div>' + field("Nome", "Paulo Gestor") + field("Email", "gestor.sul@exemplo.pt")
        + '<div class="pill fix">Guardar</div>')
    criada = ('<div class="dim"><div class="dlg"><h4>Conta criada</h4><span>Entregue estes dados ao gestor. A palavra-passe '
              'só aparece agora; no primeiro login, ele escolhe outra.</span>'
              '<span class="m">Email</span><span>gestor.sul@exemplo.pt</span>'
              '<span class="m">Palavra-passe temporária</span><span class="mono">••••••••••••</span>'
              '<div class="acts"><span>Copiar palavra-passe</span><span>Concluído</span></div></div></div>')
    p6 = phone("6.6", "Nova organização: conta criada",
               appbar("Nova organização", back=True) + form + nav(NAV_FABRICANTE, 4) + criada, size=s,
               marks=mk(6, 1, 25.5))

    flow = (f'<div class="flow">{p1}{arrow("toque no cartão")}{p2}{sep()}{p3}{sep()}{p4}{sep()}{p5}'
            f'{arrow("Nova organização")}{p6}</div>')
    return page("6 · Máquinas, membros e organizações",
                "Ecrãs que já existem. A única mudança é a localização da máquina, para que as suas ocorrências "
                "apareçam no mapa.",
                flow + notes([
                    (1, "Cada máquina mostra as ocorrências dos últimos 30 dias e um indicador do que está em aberto: "
                        "vermelho, amarelo ou verde."),
                    (2, "Novo: localização da máquina. As ocorrências criadas sem GPS herdam-na e passam a aparecer "
                        "no mapa."),
                    (3, "O número de série é o que o QR da etiqueta codifica. A localização é opcional."),
                    (4, "O gestor cria as contas da sua organização e a assistência cria técnicos."),
                    (5, "Apagar pede sempre confirmação e só é possível para o que ainda não foi enviado."),
                    (6, "Só o fabricante regista clientes. A palavra-passe temporária aparece uma única vez."),
                ]))


# --------------------------------------------------------------------------------------------
# Página 7: guia visual
# --------------------------------------------------------------------------------------------

def pagina_7():
    def sw(color, name, use):
        return f'<i style="background:{color}"></i><span><b>{name}</b> <code>{color}</code><br>{use}</span>'

    cores = (
        '<div class="sw">'
        + sw("#1A1B20", "Barra superior", "título dos ecrãs principais")
        + sw("#051944", "Ação principal", "o botão em pílula, no fundo de cada ecrã")
        + sw("#6750A4", "Primária (Material 3)", "entrada, «Selecionar», ações dos diálogos")
        + sw("#FEF7FF", "Fundo", "superfície dos ecrãs")
        + sw("#F3EDF7", "Cartões e navegação", "cartões, barra inferior")
        + '</div><div class="sw">'
        + sw("#9FA8DA", "Gravidade baixa", "")
        + sw("#FFC107", "Gravidade média", "")
        + sw("#B00020", "Gravidade crítica", "")
        + '</div>'
    )
    estados = (
        '<div class="kit">'
        '<div class="lbl">Gravidade (staff)</div><div class="chips"><span class="bg low">Baixa</span>'
        '<span class="bg med">Média</span><span class="bg crit">Crítica</span>'
        '<span class="bg none nw">Por triar</span></div>'
        '<div class="lbl">Estado, no mapa e nas participações do cidadão <span class="tag">NOVO</span></div>'
        '<div class="chips"><span class="bg rec">Recebida</span><span class="bg ana">Em análise</span>'
        '<span class="bg res">Resolvida</span></div>'
        '<div class="lbl">Máquinas: o que está em aberto</div><div class="chips"><span class="bg crit">1 em aberto</span>'
        '<span class="bg med">1 em aberto</span><span class="bg ok">OK</span></div>'
        '<div class="lbl">Sincronização</div><div class="slk">' + sync("Sem ligação", "3 por enviar") + '</div>'
        '<div class="chips"><span class="m">' + ic("cloud") + ' por enviar</span><span class="m">enviada</span>'
        '<span class="m" style="color:var(--crit)">falhou: tenta de novo</span></div>'
        '</div>'
        '<h3 style="margin-top:4mm">Tipografia</h3>'
        '<div class="ty"><div style="font-size:15pt;font-weight:500">Título do ecrã · 24sp</div>'
        '<div style="font-size:12pt">Título do cartão · 18–20sp</div>'
        '<div style="font-size:10pt">Texto · 16sp</div><div style="font-size:8pt" class="m">Legendas e etiquetas · 12–14sp</div>'
        '<div class="m" style="margin-top:1mm">Roboto, a fonte do sistema; escala do Material 3.</div></div>'
    )
    comp = (
        '<div class="kit comp">'
        '<div><div class="lbl">Barra superior e linha de estado</div>' + appbar("Ocorrências", action="Trocar perfil")
        + sync() + '</div>'
        '<div><div class="lbl">Cartão</div><div class="cd"><div class="row"><span class="t">Compressor CP-90</span>'
        '<span class="bg med">Média</span></div><span class="m">FT-0003</span><div class="row"><span>Recebida</span>'
        '<span class="m">há 4 dias</span></div></div></div>'
        '<div><div class="lbl">Escolha única e ação principal</div><div class="chips"><span class="chip">Baixa</span>'
        '<span class="chip on">Média</span><span class="chip">Crítica</span></div><div class="pill" style="margin-top:1.6mm">Guardar</div></div>'
        '<div><div class="lbl">Navegação inferior (2 a 5 destinos)</div>' + nav(NAV_OPERADOR, 0) + '</div>'
        '<div><div class="lbl">Marcadores, posição e grupo <span class="tag">NOVO</span></div>'
        + mapa([("crit", 15, 62), ("med", 30, 45), ("low", 45, 70), ("none", 58, 50), ("me", 72, 55), ("cl", 88, 50, "4")],
               cls="sm", style="height:12mm")
        + '</div>'
        '<div><div class="lbl">Passos e cronologia <span class="tag">NOVO</span></div>' + steps(1)
        + '<div class="tl"><div class="d"><i></i><span>Recebida · 12/11</span></div><div class="c"><i></i>'
          '<span>Em análise · 13/11</span></div><div class="p"><i></i><span class="m">Resolvida</span></div></div></div>'
        '</div>'
    )
    principios = """
<ul>
<li><b>Offline-first à vista.</b> As listas mostram se há ligação e quanto falta enviar; cada registo por enviar tem o seu indicador.</li>
<li><b>Uma ação principal por ecrã</b>, sempre no mesmo sítio: a pílula no fundo.</li>
<li><b>A cor nunca está sozinha.</b> Cada etiqueta de gravidade ou estado tem texto.</li>
<li><b>Confirmar antes de apagar</b> e mostrar os erros junto ao campo.</li>
<li><b>Fácil de usar no terreno.</b> Alvos de toque com pelo menos 48dp, descrição por voz (luvas) e QR em vez de escrever o n.º de série.</li>
<li><b>Privacidade do cidadão.</b> O mapa público não mostra quem reportou.</li>
<li><b>Modo claro e escuro</b>, conforme o sistema; textos em <code>strings.xml</code>, em português e inglês.</li>
</ul>"""
    escuro = (
        '<div class="kit"><div class="lbl">Modo escuro</div><div class="frame dark mini">'
        '<div class="bd"><div class="cd"><div class="row"><span class="t">Prensa hidráulica PH-200</span>'
        '<span class="bg crit">Crítica</span></div><span class="m">FT-0001</span><span>Fuga hidráulica</span>'
        '<div class="row"><span>Recebida</span><span class="m">há 2 dias</span></div></div>'
        '<div class="pill">Nova ocorrência</div></div></div></div>'
    )
    guide = (f'<div class="guide"><div><h3>Cores</h3>{cores}</div><div><h3>Etiquetas e estados</h3>{estados}</div>'
             f'<div><h3>Componentes</h3>{comp}</div><div><h3>Princípios</h3>{principios}{escuro}</div></div>')
    return page("7 · Guia visual",
                "O design segue o Material 3 (tema DayNight) que a app já usa. A cor fica reservada para o que é "
                "preciso ver depressa: gravidade, estado e o que ainda não foi enviado.",
                guide)


CSS = """
@page { size: A4 landscape; margin: 9mm 11mm 10mm;
  @bottom-left { content: "FixTag · Diagrama da estrutura e design · versão de 06/12"; font: 7pt 'Segoe UI', Arial, sans-serif; color: #5F6B7D; }
  @bottom-right { content: counter(page) " / " counter(pages); font: 7pt 'Segoe UI', Arial, sans-serif; color: #5F6B7D; } }
:root { --ink: #1F2733; --muted: #5F6B7D; --line: #CAC4D0; --surface: #FEF7FF; --card: #F3EDF7; --nav: #F3EDF7;
  --navpill: #E8DEF8; --dlg: #ECE6F0; --bar: #1A1B20; --pill: #051944; --primary: #6750A4; --low: #9FA8DA;
  --med: #FFC107; --crit: #B00020; --ok: #2E7D32; --rec: #6B78BF; --ana: #F28C28; --res: #2E7D32; --new: #E8762B;
  --logo: #F28C28; --txt: #1D1B20; }
* { box-sizing: border-box; }
html { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
body { margin: 0; font-family: 'Segoe UI', Roboto, Arial, sans-serif; color: var(--ink); background: #fff; }
.page { height: 190mm; display: flex; flex-direction: column; break-after: page; overflow: hidden; }
.page:last-child { break-after: auto; }
.head { display: flex; align-items: baseline; gap: 5mm; border-bottom: 1.2pt solid var(--new); padding-bottom: 1.6mm; margin-bottom: 3.5mm; }
.head h1 { font-size: 15pt; margin: 0; color: #14213D; white-space: nowrap; }
.head p { margin: 0; font-size: 8.4pt; color: var(--muted); line-height: 1.35; }
.tag { display: inline-block; background: var(--new); color: #fff; font-size: 6.3pt; font-weight: 700; letter-spacing: .05em;
  padding: .25mm 1.2mm; border-radius: .8mm; vertical-align: .5mm; line-height: 1.3; }
h1 .tag { font-size: 7pt; vertical-align: 1.2mm; }
.nwt { color: #B4530F; font-weight: 600; }

/* telemóvel */
.ph { flex: none; width: var(--w); }
.ph.p45 { --w: 45mm; font-size: 6pt; }
.ph.p38 { --w: 38mm; font-size: 5.1pt; }
.frame { position: relative; height: calc(var(--w) * 2.2); border: .9pt solid #3A3F4A; border-radius: 3.4mm; overflow: hidden;
  background: var(--surface); color: var(--txt); display: flex; flex-direction: column; box-shadow: 0 .5mm 1.6mm rgba(20,33,61,.16); line-height: 1.3; }
.cap { margin-top: 1.8mm; font-size: 7.2pt; line-height: 1.25; text-align: center; padding: 0 .5mm; }
.cap b { color: #14213D; }
.cap small { display: block; color: var(--muted); font-size: 6.4pt; }
.ic { width: 1.25em; height: 1.25em; vertical-align: -.25em; flex: none; }
.ic.big { width: 2.4em; height: 2.4em; }
.sb { flex: none; height: 2.3em; display: flex; justify-content: space-between; align-items: center; padding: 0 1.3em; font-size: .85em; }
.sbr { display: flex; gap: .4em; align-items: center; }
.sig { width: 1.1em; height: .8em; background: linear-gradient(to top right, transparent 50%, #333 50%); }
.bat { width: 1.5em; height: .75em; border-radius: .15em; background: #333; }
.ab { flex: none; background: var(--bar); color: #fff; display: flex; align-items: center; gap: .7em; padding: 1em 1.1em; }
.ab b { flex: 1; font-size: 1.42em; font-weight: 500; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.ab .act { font-size: .88em; font-weight: 600; white-space: nowrap; }
.sl { flex: none; display: flex; justify-content: space-between; padding: .55em 1.2em; font-size: .85em; background: #fff; color: #444; border-bottom: .4pt solid var(--line); }
.bd { flex: 1; position: relative; padding: .9em; display: flex; flex-direction: column; gap: .7em; overflow: hidden; min-height: 0; }
.bd.np { padding: 0; }
.bd > .pill.fix { position: absolute; left: .9em; right: .9em; bottom: .8em; z-index: 2; }
.bn { flex: none; display: flex; justify-content: space-around; background: var(--nav); padding: .55em .2em 1.1em; }
.bn > div { display: flex; flex-direction: column; align-items: center; gap: .2em; font-size: .8em; color: #49454F; }
.bn .ic { width: 3.3em; height: 1.8em; padding: .25em 1em; border-radius: 1em; }
.bn .on .ic { background: var(--navpill); }
.bn .on { font-weight: 700; color: #1D1B20; }
.bn .nw .ic { outline: .7pt dashed var(--new); outline-offset: -.1em; }

/* conteúdo */
.cd { background: var(--card); border: .5pt solid var(--line); border-radius: .55em; padding: .65em .8em; display: flex;
  flex-direction: column; gap: .3em; box-shadow: 0 .08em .25em rgba(0,0,0,.12); flex: none; }
.t { font-size: 1.2em; }
.m { color: #625B71; }
.row { display: flex; justify-content: space-between; align-items: center; gap: .5em; }
.row.s { justify-content: flex-start; }
.bg { display: inline-block; padding: .1em .5em; border-radius: .2em; font-size: .95em; white-space: nowrap; color: #000; line-height: 1.35; }
.bg.low { background: var(--low); } .bg.med { background: var(--med); } .bg.crit { background: var(--crit); color: #fff; }
.bg.ok { background: var(--ok); color: #fff; } .bg.dark { background: #1A1B20; color: #fff; }
.bg.none { background: #E6E1E8; color: #49454F; border: .4pt dashed #8E8796; }
.bg.rec { background: var(--rec); color: #fff; } .bg.ana { background: var(--ana); color: #fff; } .bg.res { background: var(--res); color: #fff; }
.bg.ol { background: #fff; border: .4pt solid #8E8796; color: #49454F; }
.pill { background: var(--pill); color: #fff; text-align: center; border-radius: 2em; padding: .55em; font-weight: 600;
  box-shadow: 0 .1em .3em rgba(0,0,0,.3); display: flex; align-items: center; justify-content: center; gap: .4em; }
.btnp { background: var(--primary); color: #fff; border-radius: 2em; text-align: center; padding: .6em; font-weight: 600;
  display: flex; align-items: center; justify-content: center; gap: .4em; }
.btnp.dis { background: #E3DFE6; color: #9A95A0; }
.btno { border: .6pt solid #79747E; border-radius: 2em; text-align: center; padding: .42em .6em; color: var(--primary); font-weight: 600; background: #fff; }
.btns { background: var(--primary); color: #fff; padding: .35em .8em; border-radius: .2em; font-weight: 600; white-space: nowrap; }
.lnk { color: var(--primary); font-weight: 600; white-space: nowrap; }
.link { text-align: center; color: #333; }
.link b { color: var(--primary); }
.chips { display: flex; flex-wrap: wrap; gap: .4em; }
.chip { border: .5pt solid #79747E; border-radius: .45em; padding: .2em .6em; background: var(--surface); white-space: nowrap; }
.chip.on { background: var(--navpill); border-color: var(--navpill); }
.chip.on::before { content: "✓ "; }
.st { color: #49454F; font-size: .92em; }
.fl { display: flex; flex-direction: column; gap: .15em; }
.fl label { font-size: .9em; color: #49454F; }
.fl .in { border-bottom: .6pt solid #49454F; padding: .25em 0; color: #8E8796; min-height: 1.75em; display: flex;
  justify-content: space-between; align-items: center; gap: .4em; }
.fl .in.v { color: var(--txt); }
.fl.err .in { border-color: var(--crit); }
.fl .er { color: var(--crit); font-size: .85em; }
.img { flex: none; border: .5pt solid #A9A3AE; border-radius: .3em; background-color: #E7E3EA;
  background-image: linear-gradient(to top right, transparent calc(50% - .35pt), #B3ADB8 calc(50% - .35pt), #B3ADB8 calc(50% + .35pt), transparent calc(50% + .35pt)),
    linear-gradient(to bottom right, transparent calc(50% - .35pt), #B3ADB8 calc(50% - .35pt), #B3ADB8 calc(50% + .35pt), transparent calc(50% + .35pt)); }
.add { flex: none; display: flex; align-items: center; justify-content: center; border: .6pt dashed #8E8796; border-radius: .3em; color: #625B71; }
.or { text-align: center; color: #79747E; font-size: .9em; }
.nw { outline: .8pt dashed var(--new); outline-offset: .18em; border-radius: .35em; }
.mono { font-family: Consolas, monospace; font-size: 1.2em; letter-spacing: .05em; }

/* entrada */
.entry { flex: 1; position: relative; padding: 1.8em 1.6em 1em; display: flex; flex-direction: column; gap: .7em; }
.logo { width: 3.3em; height: 3.3em; border-radius: .7em; background: #161616; color: var(--logo); display: flex;
  align-items: center; justify-content: center; align-self: center; flex: none; }
.logo .ic { width: 2em; height: 2em; }
.brand { font-size: 3em; font-weight: 300; line-height: 1.1; margin-top: .2em; }
.tagl { margin-bottom: .9em; color: #333; }
.foot { margin-top: auto; text-align: center; color: #555; font-size: .9em; }
.h2 { font-size: 1.6em; }
.ck { display: flex; gap: .5em; align-items: flex-start; font-size: .9em; color: #333; }
.box { flex: none; width: 1.25em; height: 1.25em; border: .6pt solid #49454F; border-radius: .2em; margin-top: .1em; font-style: normal; }
.box.on { background: var(--primary); border-color: var(--primary); }
.box.on::after { content: "✓"; color: #fff; display: block; text-align: center; font-size: .9em; line-height: 1.35em; }

/* diálogos e avisos */
.dim { position: absolute; inset: 0; background: rgba(28,27,32,.55); display: flex; align-items: center; justify-content: center; padding: 1.3em; z-index: 5; }
.dlg { background: var(--dlg); border-radius: 1.4em; padding: 1.2em 1.1em 1em; width: 100%; display: flex; flex-direction: column; gap: .6em; color: #1D1B20; }
.dlg h4 { margin: 0 0 .2em; font-size: 1.45em; font-weight: 400; }
.dlg .acts { display: flex; justify-content: flex-end; gap: 1.5em; color: var(--primary); font-weight: 600; margin-top: .3em; }
.pl { font-size: .95em; line-height: 1.3; }
.radio { display: flex; gap: .6em; align-items: center; }
.radio i { width: 1.1em; height: 1.1em; border-radius: 50%; border: .6pt solid #49454F; flex: none; }
.radio i.on { border: .33em solid var(--primary); }
.snack { position: absolute; left: .8em; right: .8em; bottom: .8em; background: #322F35; color: #F5EFF7; border-radius: .35em; padding: .55em .8em; z-index: 4; }
.banner { display: flex; gap: .5em; align-items: flex-start; background: #FFF4E5; border: .5pt solid #F3C58F; border-radius: .4em; padding: .5em .6em; color: #5C3A00; flex: none; }
.msg { border: .5pt solid var(--line); border-radius: .4em; padding: .5em .6em; background: #fff; display: flex; flex-direction: column; gap: .3em; flex: none; }
.seg { display: flex; border: .6pt solid #79747E; border-radius: 2em; overflow: hidden; flex: none; }
.seg span { flex: 1; text-align: center; padding: .35em; }
.seg .on { background: var(--navpill); font-weight: 700; }
.steps { display: flex; gap: .3em; flex: none; }
.steps span { flex: 1; text-align: center; font-size: .85em; padding-bottom: .3em; border-bottom: .3em solid #DDD8E1; color: #79747E; white-space: nowrap; }
.steps .on { border-color: var(--new); color: var(--txt); font-weight: 700; }
.steps .done { border-color: #8E8796; color: #49454F; }
.tl { display: flex; flex-direction: column; gap: .35em; margin-top: .2em; }
.tl > div { display: flex; gap: .5em; align-items: flex-start; }
.tl i { flex: none; width: .95em; height: .95em; border-radius: 50%; border: .16em solid var(--res); margin-top: .15em; }
.tl .d i { background: var(--res); } .tl .c i { border-color: var(--ana); background: var(--ana); } .tl .p i { border-color: #C9C4CF; }

/* mapa */
.map { position: relative; flex: 1; min-height: 0; overflow: hidden; background: #ECEEE8; }
.str { position: absolute; background: #fff; }
.str.v { top: 0; bottom: 0; } .str.h { left: 0; right: 0; }
.road { position: absolute; width: 1.1em; background: #FBEBC0; transform: rotate(28deg); }
.map.sm { flex: none; border-radius: .4em; border: .5pt solid #C9C4CF; }
.park { position: absolute; background: #D5E8CC; border-radius: 35%; }
.water { position: absolute; background: #C9DDF0; border-radius: 40%; transform: rotate(-8deg); }
.pin { position: absolute; width: 1.45em; height: 1.45em; margin: -1.45em 0 0 -.72em; border-radius: 50% 50% 50% 0;
  transform: rotate(-45deg); border: .4pt solid rgba(0,0,0,.35); box-shadow: 0 .1em .2em rgba(0,0,0,.25); }
.pin::after { content: ""; position: absolute; left: 31%; top: 31%; width: 38%; height: 38%; background: #fff; border-radius: 50%; }
.pin.crit { background: var(--crit); } .pin.med { background: var(--med); } .pin.low { background: var(--low); } .pin.none { background: #9E98A4; }
.pin.rec { background: var(--rec); } .pin.ana { background: var(--ana); } .pin.res { background: var(--res); }
.pin.here { background: var(--new); }
.pin.big, .pin.here { width: 2.3em; height: 2.3em; margin: -2.3em 0 0 -1.15em; }
.pin.sel { box-shadow: 0 0 0 .3em rgba(232,118,43,.45); }
.me { position: absolute; width: 1.1em; height: 1.1em; margin: -.55em 0 0 -.55em; border-radius: 50%; background: #1E88E5;
  border: .22em solid #fff; box-shadow: 0 0 0 .7em rgba(30,136,229,.2); }
.cl { position: absolute; width: 2.1em; height: 2.1em; margin: -1.05em 0 0 -1.05em; border-radius: 50%; background: #1A1B20; color: #fff;
  display: flex; align-items: center; justify-content: center; font-weight: 700; border: .2em solid #fff; font-style: normal; }
.plab { position: absolute; font-style: normal; font-weight: 700; background: #fff; border-radius: .3em; padding: 0 .35em; font-size: .9em; box-shadow: 0 .05em .2em rgba(0,0,0,.3); }
.srch { position: absolute; top: .8em; left: .8em; right: .8em; background: #fff; border-radius: 2em; padding: .45em .9em;
  box-shadow: 0 .1em .4em rgba(0,0,0,.25); color: #79747E; display: flex; gap: .5em; align-items: center; }
.mch { position: absolute; left: .8em; right: .8em; }
.mch .chip { background: #fff; box-shadow: 0 .05em .2em rgba(0,0,0,.2); }
.mch .chip.on { background: var(--navpill); }
.fab { position: absolute; right: .8em; width: 2.6em; height: 2.6em; border-radius: .8em; background: #fff; display: flex;
  align-items: center; justify-content: center; box-shadow: 0 .1em .35em rgba(0,0,0,.3); color: #1D1B20; }
.lg { position: absolute; left: .8em; background: rgba(255,255,255,.92); border-radius: .4em; padding: .3em .55em; font-size: .85em;
  display: flex; gap: .55em; align-items: center; flex-wrap: wrap; max-width: 70%; }
.dot { display: inline-block; width: .8em; height: .8em; border-radius: 50%; margin-right: .25em; vertical-align: -.05em; }
.dot.crit { background: var(--crit); } .dot.med { background: var(--med); } .dot.low { background: var(--low); } .dot.none { background: #9E98A4; }
.dot.rec { background: var(--rec); } .dot.ana { background: var(--ana); } .dot.res { background: var(--res); }
.hint { position: absolute; left: .8em; background: #1A1B20; color: #fff; border-radius: 2em; padding: .3em .8em; font-size: .85em; }
.sheet { position: absolute; left: 0; right: 0; bottom: 0; background: #fff; border-radius: 1.2em 1.2em 0 0; padding: .5em .9em .9em;
  box-shadow: 0 -.15em .7em rgba(0,0,0,.22); display: flex; flex-direction: column; gap: .4em; z-index: 3; }
.sheet::before { content: ""; width: 2.8em; height: .3em; border-radius: 1em; background: #C9C4CF; align-self: center; margin-bottom: .2em; }

/* modo escuro */
.frame.dark { --surface: #141218; --card: #211F26; --nav: #211F26; --navpill: #4A4458; --line: #49454F; --txt: #E6E0E9; background: #141218; }
.frame.dark .sig { background: linear-gradient(to top right, transparent 50%, #E6E0E9 50%); }
.frame.dark .bat { background: #E6E0E9; }
.frame.dark .ab { background: #1D1B20; }
.frame.dark .m, .frame.dark .st, .frame.dark .fl label { color: #CAC4D0; }
.frame.dark .fl .in { border-color: #CAC4D0; color: #CAC4D0; }
.frame.dark .fl .in.v { color: #E6E0E9; }
.frame.dark .chip { background: transparent; border-color: #938F99; color: #E6E0E9; }
.frame.dark .chip.on { background: #4A4458; border-color: #4A4458; }
.frame.dark .pill { border: .5pt solid #8FA3D1; }
.frame.dark .bn > div { color: #CAC4D0; }
.frame.dark .bn .on { color: #E6E0E9; }
.frame.dark .add { color: #CAC4D0; border-color: #938F99; }
.frame.dark .img { background-color: #2B2930; border-color: #49454F; }
.frame.dark .btns { background: #D0BCFF; color: #381E72; }
.frame.mini { height: auto; width: 100%; font-size: 7.3pt; box-shadow: none; border-radius: 2.4mm; }
.frame.mini .bd { flex: none; }

/* fluxos e notas */
.flow { display: flex; align-items: flex-start; justify-content: center; }
.grp > h3 { font-size: 8pt; margin: 0 0 2mm; color: #14213D; text-align: center; font-weight: 600; }
.arr { flex: none; width: 12mm; align-self: center; margin-bottom: 8mm; display: flex; flex-direction: column; align-items: center;
  gap: .8mm; font-size: 5.8pt; color: var(--muted); text-align: center; line-height: 1.15; }
.arr svg { width: 7.5mm; height: 2.4mm; stroke: var(--new); stroke-width: 1.6; fill: none; stroke-linecap: round; stroke-linejoin: round; }
.arr.l svg { transform: scaleX(-1); }
.sep { flex: none; align-self: stretch; border-left: .7pt dashed #B9B2C3; margin: 0 3mm 8mm; }
.n { display: inline-flex; align-items: center; justify-content: center; width: 1.6em; height: 1.6em; border-radius: 50%;
  background: var(--new); color: #fff; font-weight: 700; font-size: .95em; flex: none; line-height: 1; font-style: normal; }
.n.abs { position: absolute; z-index: 9; box-shadow: 0 0 0 .18em #fff; }
.notes { margin-top: 7mm; display: grid; gap: 1.8mm 7mm; font-size: 7.6pt; line-height: 1.33; padding-top: 3mm; }
.notes p { margin: 0; display: flex; gap: 1.8mm; align-items: flex-start; }
.notes .n { font-size: 6.8pt; }
.below { margin-top: 7mm; display: grid; grid-template-columns: 1fr 1.55fr; gap: 7mm; align-items: start; }
.below .notes { margin-top: 0; padding-top: 0; }
table.vis { border-collapse: collapse; font-size: 7.8pt; width: 100%; }
.vis th { background: #14213D; color: #fff; text-align: left; font-weight: 600; padding: .9mm 1.6mm; }
.vis td { border-bottom: .5pt solid #DDD6E3; padding: .9mm 1.6mm; vertical-align: top; }

/* página 1 */
.struct { display: grid; grid-template-columns: 40mm 7mm 57mm 7mm 1fr 7mm 68mm; align-items: start; }
.col h3 { font-size: 8.4pt; margin: 0 0 2.6mm; color: #14213D; text-transform: uppercase; letter-spacing: .05em; }
.bx { border: .7pt solid #9C95A6; border-radius: 2mm; padding: 2.3mm 2.7mm; background: #FBF9FC; font-size: 8.4pt; line-height: 1.35; margin-bottom: 3.2mm; }
.bx b { color: #14213D; }
.bx.new { border: 1pt dashed var(--new); background: #FFF6EE; }
.bx .m, .prof .m { font-size: 7.5pt; }
.vt { float: right; font-size: 6.6pt; color: #fff; background: #5F6B7D; border-radius: .8mm; padding: 0 1.1mm; margin-left: 1mm; line-height: 1.5; }
.carr { align-self: center; text-align: center; color: var(--new); font-size: 20pt; font-weight: 300; }
.prof { display: grid; grid-template-columns: 28mm 1fr; gap: 1.2mm 2.4mm; align-items: center; border: .7pt solid #9C95A6;
  border-radius: 2mm; padding: 2.3mm 2.6mm; margin-bottom: 3mm; background: #FBF9FC; font-size: 8.4pt; line-height: 1.32; }
.prof.new { border: 1pt dashed var(--new); background: #FFF6EE; }
.tabs { display: flex; flex-wrap: wrap; gap: 1.3mm; }
.tab { display: inline-flex; align-items: center; gap: .8mm; border: .5pt solid #B9B2C3; border-radius: 3mm; padding: .6mm 2mm; background: #fff; font-size: 7.6pt; }
.tab.start { background: #E8DEF8; border-color: #CFC2EA; font-weight: 600; }
.tab.new { border: .8pt dashed var(--new); }
.tab .ic { width: 1.15em; height: 1.15em; }
.fn { font-size: 7.2pt; color: var(--muted); }
.p1b { margin-top: auto; display: grid; grid-template-columns: 1.5fr 1fr .8fr; gap: 6mm; align-items: start; }
.box2 { font-size: 8pt; line-height: 1.38; }
.box2 h4 { margin: 0 0 1.6mm; font-size: 8.4pt; color: #14213D; text-transform: uppercase; letter-spacing: .05em; }
.box2 ul { margin: 0; padding-left: 3.6mm; } .box2 li { margin-bottom: .8mm; }
.lgi { display: flex; align-items: center; gap: 2mm; margin-bottom: 1.4mm; }
.lgi .sw1 { display: inline-block; width: 8mm; height: 4mm; margin: 0; padding: 0; }
.lgi .vt { float: none; margin: 0; }
.lgi .n { font-size: 6.4pt; }

/* página 7 */
.guide { display: grid; grid-template-columns: 1fr 1.05fr 1.2fr 1.1fr; gap: 7mm; flex: 1; font-size: 8.3pt; line-height: 1.4; }
.guide h3 { font-size: 8.6pt; color: #14213D; margin: 0 0 2.6mm; text-transform: uppercase; letter-spacing: .05em; }
.sw { display: grid; grid-template-columns: 9.5mm 1fr; gap: 2.4mm 3mm; align-items: center; margin-bottom: 5mm; }
.sw i { height: 8mm; border-radius: 1.2mm; border: .4pt solid rgba(0,0,0,.15); }
.sw code { font: 7.2pt Consolas, monospace; color: var(--muted); }
.kit { font-size: 7.3pt; display: flex; flex-direction: column; gap: 1.8mm; }
.kit .lbl { font-size: 7.6pt; color: var(--muted); margin-top: 1.4mm; }
.kit .ab, .kit .sl, .kit .bn { border-radius: 0; }
.comp { gap: 3mm; }
.comp > div > .lbl { margin-bottom: .8mm; }
.slk .sl { border: .4pt solid var(--line); }
.ty > div { margin-bottom: .8mm; }
.guide ul { margin: 0 0 3mm; padding-left: 4mm; } .guide li { margin-bottom: 1.5mm; }
.guide code { font: 7.4pt Consolas, monospace; }
"""


def wireframe():
    pages = [pagina_1(), pagina_2(), pagina_3(), pagina_4(), pagina_5(), pagina_6(), pagina_7()]
    return ('<!doctype html><html lang="pt-PT"><head><meta charset="utf-8">'
            '<title>FixTag: diagrama da estrutura e design</title>'
            f'<style>{CSS}</style></head><body>{"".join(pages)}</body></html>')


# --------------------------------------------------------------------------------------------
# Alojamento da base de dados: Markdown -> HTML
# --------------------------------------------------------------------------------------------

DOC_CSS = """
@page { size: A4; margin: 14mm 16mm 15mm;
  @bottom-left { content: "FixTag · Alojamento da base de dados"; font: 8pt 'Segoe UI', Arial, sans-serif; color: #5F6B7D; }
  @bottom-right { content: counter(page) " / " counter(pages); font: 8pt 'Segoe UI', Arial, sans-serif; color: #5F6B7D; } }
html { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
body { font-family: 'Segoe UI', Calibri, Arial, sans-serif; font-size: 9.2pt; line-height: 1.42; color: #1F2733; }
h1 { font-size: 19pt; line-height: 1.15; color: #14213D; margin: 0 0 2pt; }
h1 + p { color: #5F6B7D; margin-bottom: 12pt; }
h2 { font-size: 12.5pt; color: #14213D; border-bottom: 1.5pt solid #E8762B; padding-bottom: 2pt; margin: 13pt 0 5pt; break-after: avoid; }
h3 { font-size: 10.4pt; color: #14213D; margin: 9pt 0 3pt; break-after: avoid; }
p { margin: 0 0 6pt; }
ul, ol { margin: 0 0 6pt; padding-left: 16pt; }
li { margin-bottom: 2pt; }
a { color: #1F5BC6; text-decoration: none; }
code { font-family: Consolas, 'Courier New', monospace; font-size: 8.8pt; background: #F1EEE6; padding: 0 2pt; border-radius: 2pt; }
table { border-collapse: collapse; width: 100%; font-size: 8.3pt; margin: 4pt 0 8pt; }
.keep, .opt { break-inside: avoid; }
.keep td small { display: block; color: #5F6B7D; font-size: 7.6pt; line-height: 1.3; margin-top: 1pt; }
.keep th:first-child { width: 31%; } .keep th:last-child { width: 22%; }
th { background: #14213D; color: #F4F1EA; text-align: left; font-weight: 600; padding: 3.5pt 5pt; }
td { border-bottom: 0.5pt solid #D9D2C3; padding: 3.5pt 5pt; vertical-align: top; }
tr { break-inside: avoid; }
blockquote { margin: 6pt 0 10pt; padding: 5pt 10pt; border-left: 3pt solid #E8762B; background: #FBF3EC; }
blockquote p { margin: 0; }
.pc { display: grid; grid-template-columns: 1fr 1fr; gap: 9pt; margin: 2pt 0 6pt; break-inside: avoid; font-size: 8.8pt; line-height: 1.38; }
.pc > div { border-radius: 4pt; padding: 5pt 8pt; }
.pc .pro { background: #EEF6EE; border-left: 3pt solid #2E7D32; }
.pc .con { background: #FBEEEE; border-left: 3pt solid #B00020; }
.pc h4 { margin: 0 0 3pt; font-size: 9pt; color: #14213D; }
.pc ul { margin: 0; padding-left: 12pt; }
.fontes { font-size: 8.2pt; color: #3A4556; }
"""


def alojamento():
    text = (HERE / "alojamento-bd.md").read_text(encoding="utf-8")
    body_html = markdown.markdown(text, extensions=["tables", "sane_lists", "md_in_html"])
    return ('<!doctype html><html lang="pt-PT"><head><meta charset="utf-8">'
            '<title>FixTag: alojamento da base de dados</title>'
            f'<style>{DOC_CSS}</style></head><body>{body_html}</body></html>')


def main():
    jobs = [("wireframe", wireframe), ("alojamento-bd", alojamento)]
    exe = None if "--html" in sys.argv else browser()
    for name, build in jobs:
        src = HERE / f"{name}.html"
        src.write_text(build(), encoding="utf-8")
        print(f"HTML: {src}")
        if "--html" in sys.argv:
            continue
        if exe is None:
            print("Sem Edge nem Chrome: abrir o HTML no browser e imprimir para PDF, sem cabeçalhos nem rodapés.")
        elif print_pdf(exe, src, HERE / f"{name}.pdf"):
            print(f"PDF:  {HERE / f'{name}.pdf'}")
        else:
            print("O browser não gerou o PDF. Feche-o e tente outra vez, ou imprima o HTML à mão.")


if __name__ == "__main__":
    main()
