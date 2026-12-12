#!/usr/bin/env python3
# TrackTwo - Copyright (C) 2026 rorenzo. Free software under the GNU GPL v3 or later: see LICENSE.txt.
"""Controllo dei collegamenti di TrackTwo: processo comune §6.2 e §6.3, formati dell'Appendice A.

Usage, from the repository root (Python 3 standard library only):
    python3 -I script/tracciabilita.py                  report, exit code 0
    python3 -I script/tracciabilita.py --check          exit code 1 on errors or stale gaps
    python3 -I script/tracciabilita.py --elenca-lacune  current findings in the form of lacune.json
    --root <dir> checks another tree (the unit tests use it).

Read: README.md (line «Deploy:»), docs/deploy.md, docs/progetto/{requisiti,architettura,test,decisioni,
todo,done}.md, specifiche/*.md, interfacce/*.md and *.openapi.yaml (JSON syntax), evidenze/RAP-*.md,
lacune.json; «SPEC-» comments in the code under app/src, script and .github.

A finding is (rule, element, condition): rule "6.2.<n>", "6.2" for a block or field that the models do not
recognise, "6.3" for consuntivo commits, "10" for the adoption list; element is an identifier, a path, a
matrix row written «<Componente cell> «<Funzione>»» or a todo activity. None of the three carries line
numbers, so that a gap can name a finding exactly; the location is printed apart.

docs/progetto/lacune.json (adoption, §10):
    {"baseline": "<commit>",
     "lacune": [{"regola": "6.2.<n>", "elemento": "<...>", "condizione": "<...>"}]}
- a listed gap exempts only the finding with the same regola, elemento and condizione: it is printed as a
  residual gap and does not fail; "regola" may also be "6.2" (format findings);
- a listed gap no longer found is an error: the list stays exact and can only shrink;
- every listed gap needs an open activity in todo.md that cites its element;
- "baseline" is the adoption commit: from it on, commits adding reports are checked (§6.3).
--elenca-lacune prints the current findings in this form, to start or review the list.

Phases (§6.3), computed with git on the working tree (HEAD plus uncommitted and untracked files):
- a report is current when its «Commit» is HEAD or one of its ancestors and from that commit to the working
  tree only consuntivo data changed: files added under docs/progetto/evidenze/ (existing RAP files
  untouched), todo.md, done.md, and, compared block by block, «Stato» (only among pianificato, parziale,
  implementato) and «Note» of requirements and «Ultimo esito» of procedures;
- consuntivo phase when a current report lists development-phase procedures, implementation phase
  otherwise: then the development procedures of implemented requirements are listed as «evidenze da
  rinnovare» and the outcome part of point 6 does not fail;
- every commit after the baseline that adds reports, and the uncommitted work if it adds some, must have one
  parent, change only consuntivo data, and keep its development-phase reports current.
Without git the phase is implementation and the history checks are skipped, saying so.
"""
import argparse
import json
import os
import re
import shutil
import subprocess
import sys
from dataclasses import dataclass, field
from pathlib import Path

DOCS = 'docs/progetto'
EVID = DOCS + '/evidenze/'
CODE_DIRS = ('app/src', 'script', '.github')
SOURCE_EXTS = {'.java', '.kt', '.xml', '.py', '.sh', '.gradle', '.toml', '.yml'}
PATH_EXTS = SOURCE_EXTS | {'.md', '.json', '.yaml', '.txt', '.properties', '.pro', '.png', '.svg', '.kts'}
TEST_FILE = re.compile(r'.+Tests?\.(java|kt)|test_.+\.py')
RAP_FILE = re.compile(r'RAP-\d{8}-\d+\.md')
HEX = re.compile(r'[0-9a-f]{7,40}')

ID_RE = {
    'PB': re.compile(r'PB-\d{3}'),
    'CSCI': re.compile(r'CSCI-[A-Z0-9]+(?:-[A-Z0-9]+)*'),
    'IF': re.compile(r'IF-\d{2}'),
    'SPEC': re.compile(r'SPEC-([A-Z0-9]+)-\d{2}'),
    'VER': re.compile(r'VER-\d{3}'),
    'RAP': re.compile(r'RAP-\d{8}-\d+'),
    'DEC': re.compile(r'DEC-\d{3}'),
}
COUNTED = {'requisiti.md': 'PB', 'architettura.md': 'IF', 'test.md': 'VER', 'decisioni.md': 'DEC'}
TOKEN = re.compile(r'(?<![\w-])(?:PB|CSCI|IF|SPEC|VER|RAP|DEC)-[A-Za-z0-9]+(?:-[A-Za-z0-9]+)*')
SPEC_COMMENT = re.compile(r'(?<![\w-])SPEC-[A-Z0-9]+-\d{2}\b')
COMMENT = re.compile(r'\s*(#|//|/\*|\*|<!--)')
HEADING = re.compile(r'^(#{1,6}) (\S+) · (.+)$')
FIELD = re.compile(r"^([A-ZÀ-Ý][\w'’ ,]{0,40}?): ?(.*)$")
COUNTER = re.compile(r'^Ultimo assegnato: (\S+?)\.?$')
PATH_TOKEN = re.compile(r'`([^`\s]+)`( \(previsto\))?')
LINK = re.compile(r'\[([^\]]+)\]\(([^)\s]+)\)')
DATE = r'\d{2}/\d{2}/\d{4}'
METHOD = re.compile(r'(?:test|analisi|ispezione|dimostrazione)(?:, (?:test|analisi|ispezione|dimostrazione))*'
                    r'; (automatica|manuale|esterna)')
ESITO = re.compile(r'(VER-\d{3}) (superata|fallita|non eseguita \(.+\)|riusata da (RAP-\d{8}-\d+))')
TRA_SIDE = r'(?:CSCI-[A-Z0-9-]+(?:, CSCI-[A-Z0-9-]+)*|esterno)'

CESS = ('Motivo', 'Commit di archiviazione', 'Successore')
# Per model: required fields, optional fields, descriptive (free text) fields.
MODELS = {
    'PB': (('Stato', 'Fonte', 'Specifica', 'Verifica'), ('Note',) + CESS, ('Fonte', 'Note', 'Motivo')),
    'CSCI': (('Responsabilità', 'Percorsi', 'Requisiti'), ('Dati', 'Stato') + CESS,
             ('Responsabilità', 'Dati', 'Motivo')),
    'IF': (('Tra', 'Tipo', 'Dati', 'Modo', 'Contratto', 'Requisiti'), ('Stato',) + CESS, ('Dati', 'Motivo')),
    'SPEC': (('Requisiti', 'Baseline', 'Scopo', 'Struttura', 'Interfacce', 'Dipendenze', 'Comportamento',
              'Limiti ed errori', 'Verifica'), ('Stato', 'Decisioni') + CESS,
             ('Scopo', 'Struttura', 'Interfacce', 'Dipendenze', 'Comportamento', 'Limiti ed errori', 'Motivo')),
    'VER': (('Scopo', 'Fase', 'Metodo', 'Requisiti', 'Come', 'Dove', 'Criterio', 'Ultimo esito'),
            ('Interfacce', 'Stato') + CESS, ('Come', 'Dove', 'Criterio', 'Motivo')),
    'RAP': (('Commit', 'Ambiente', 'Esiti', 'Test'), ('Anomalie', "Nota d'impatto"),
            ('Ambiente', 'Anomalie', "Nota d'impatto")),
    'DEC': (('Stato', 'Chi decide', 'Descrizione', 'Opzioni e impatti', 'Elementi toccati'),
            ('Prossimo passo', 'Decisione e motivo', 'Applicata in') + CESS,
            ('Descrizione', 'Opzioni e impatti', 'Prossimo passo', 'Decisione e motivo', 'Applicata in', 'Motivo')),
    'IFSPEC': (('Versione', 'Baseline', 'Operazioni o messaggi', 'Dati', 'Trasporto', 'Sequenze e stati',
                'Concorrenza, tempi e limiti', 'Sicurezza', 'Versioni e compatibilità', 'Verifica'),
               ('Contratto leggibile', 'Stato') + CESS,
               ('Operazioni o messaggi', 'Dati', 'Trasporto', 'Sequenze e stati', 'Concorrenza, tempi e limiti',
                'Sicurezza', 'Versioni e compatibilità', 'Motivo')),
    'DEPLOY': (('Commit', 'Artefatto', 'Modo', 'Chi', 'Autorizzazione', 'Esiti'), ('Non eseguito',),
               ('Artefatto', 'Chi', 'Autorizzazione', 'Esiti', 'Non eseguito')),
}
SPEC_STATES = rf'proposta|recuperata il {DATE}|superata|ritirata'
STATES = {
    'PB': r'proposto|pianificato|parziale|implementato|differito|non previsto|superato|ritirato',
    'CSCI': r'superato|ritirato', 'IF': r'superata|ritirata', 'VER': r'superata|ritirata',
    'SPEC': SPEC_STATES, 'IFSPEC': SPEC_STATES, 'DEC': rf'aperta|presa il {DATE}|superata|annullata',
}
INACTIVE = {'superato', 'superata', 'ritirato', 'ritirata', 'annullata'}
APPROVED = {'pianificato', 'parziale', 'implementato', 'differito'}
IF_TYPES = {'chiamata di libreria', 'canale', 'file', 'rete', 'interfaccia utente', 'API HTTP', 'API non HTTP'}
IF_MODES = {'sincrona', 'asincrona', 'non applicabile'}
CONTRACT_KEYS = ('versione', 'openapi', 'dettaglio', 'riservato', 'fonte', 'generato')
DEPLOY_SECTIONS = ('Ambienti e responsabilità', 'Deploy con CI/CD', 'Deploy senza CI/CD (emergenza)',
                   'Dopo il deploy', 'Segreti')
GONE = 'sparito rispetto alla storia del ramo'


@dataclass
class Element:
    kind: str
    id: str
    title: str
    file: str
    line: int
    fields: dict = field(default_factory=dict)
    links: dict = field(default_factory=dict)
    contract: tuple = field(default_factory=lambda: ('', {}, []))

    def get(self, name):
        return self.fields.get(name, '').strip()

    @property
    def state(self):
        return self.get('Stato')

    @property
    def active(self):
        return self.state not in INACTIVE

    @property
    def where(self):
        return f'{self.file}:{self.line}'


@dataclass
class Result:
    phase: str
    phase_why: str
    current: set
    errors: list
    residual: list
    stale: list
    renew: dict
    notes: list
    baseline: str

    @property
    def ok(self):
        return not self.errors and not self.stale


def split_blocks(lines, level, kind):
    """Split a register into the text outside the definitions and the definition blocks of one kind.

    A block starts at «#… ID · Title» of the given level and ends at the next heading of any level;
    headings inside code fences do not count (a shell comment is not a heading)."""
    outside, blocks, cur, fence = [], [], None, False
    for no, line in enumerate(lines, 1):
        if line.startswith('```'):
            fence = not fence
        elif not fence and re.match(r'#{1,6} ', line):
            m = HEADING.match(line)
            if m and len(m.group(1)) == level and ID_RE[kind].fullmatch(m.group(2)):
                cur = (m.group(2), m.group(3).strip(), no, [])
                blocks.append(cur)
                continue
            cur = None
        (cur[3] if cur else outside).append(line)
    return outside, blocks


def parse_fields(lines, kind):
    """Read «Campo: valore» lines; a continuation line belongs to the previous field.

    A continuation that looks like an unknown «Label: …» is accepted only inside descriptive fields: after a
    structured field it is an unrecognised field (§6.2, the check refuses what it does not recognise)."""
    required, optional, descriptive = MODELS[kind]
    fields, errors, cur = {}, [], None
    for line in lines:
        if not line.strip():
            continue
        m = FIELD.match(line)
        name = m.group(1).replace('’', "'") if m else None
        if name in required + optional:
            if name in fields:
                errors.append(f'campo «{name}» ripetuto')
            cur, fields[name] = name, m.group(2).strip()
        elif cur is None:
            errors.append(f'riga non riconosciuta «{line.strip()[:60]}»')
        elif m and cur not in descriptive:
            errors.append(f'campo non riconosciuto «{name}»')
        else:
            fields[cur] += '\n' + line.strip()
    return fields, errors + [f'manca il campo «{n}»' for n in required if n not in fields]


def split_requirement(body):
    """Requirement block: header fields up to the first blank line, description, then «Note:» to the end."""
    i = 0
    while i < len(body) and not body[i].strip():
        i += 1
    j = i
    while j < len(body) and body[j].strip():
        j += 1
    rest = body[j:]
    k = next((n for n, line in enumerate(rest) if line.startswith('Note:')), len(rest))
    return body[i:j] + rest[k:], '\n'.join(rest[:k]).strip()


def parse_esiti(value):
    """«Esiti» of a report: entries separated by «;» or new lines (not inside a «non eseguita (motivo)»)."""
    items, depth, cur = [], 0, ''
    for ch in value:
        depth += (ch == '(') - (ch == ')')
        if ch in ';\n' and depth == 0:
            items.append(cur)
            cur = ''
        else:
            cur += ch
    out, errors = {}, []
    for item in items + [cur]:
        item = item.strip().removeprefix('- ').strip().rstrip('.')
        if not item:
            continue
        m = ESITO.fullmatch(item)
        if not m:
            errors.append(f'esito non riconosciuto «{item[:60]}»')
        elif m.group(1) in out:
            errors.append(f'{m.group(1)} ripetuta negli esiti')
        else:
            out[m.group(1)] = m.group(2)
    return out, errors


def parse_contract(value):
    """«Contratto»: name, then «chiave: valore» parts in the model order; JSON strings may contain «;»."""
    chunks, cur, i = [], [], 0
    while i < len(value):
        if value[i] == '"':
            try:
                text, i = json.JSONDecoder().raw_decode(value, i)
            except ValueError:
                return value, {}, ['stringa JSON non valida nel contratto']
            cur.append(text)
            continue
        if value[i] == ';':
            chunks.append(''.join(cur))
            cur = []
        else:
            cur.append(value[i])
        i += 1
    chunks.append(''.join(cur))
    parts, errors, last = {}, [], -1
    for chunk in chunks[1:]:
        key, sep, val = chunk.partition(':')
        key = key.strip()
        if not sep or key not in CONTRACT_KEYS:
            errors.append(f'parte del contratto non riconosciuta «{chunk.strip()[:60]}»')
        elif CONTRACT_KEYS.index(key) <= last:
            errors.append(f'parte del contratto fuori ordine o ripetuta «{key}»')
        else:
            last, parts[key] = CONTRACT_KEYS.index(key), val.strip().strip('`')
    if not chunks[0].strip():
        errors.append('manca il nome del contratto')
    return chunks[0].strip(), parts, errors


def compare_register(old, new, kind):
    """Field-by-field comparison of two versions of requisiti.md or test.md: None when only consuntivo
    fields differ (§6.3); any other difference, even of form, is returned as the reason."""
    if old is None or new is None:
        return 'registro aggiunto o tolto'
    level = 4 if kind == 'PB' else 3
    o_out, o_blocks = split_blocks(old.splitlines(), level, kind)
    n_out, n_blocks = split_blocks(new.splitlines(), level, kind)
    if o_out != n_out:
        return 'testo fuori dai blocchi cambiato'
    if [b[:2] for b in o_blocks] != [b[:2] for b in n_blocks]:
        return 'blocchi aggiunti, tolti, spostati o rinominati'
    for ob, nb in zip(o_blocks, n_blocks):
        (o_state, o_rest), (n_state, n_rest) = strip_consuntivo(ob[3], kind), strip_consuntivo(nb[3], kind)
        if o_rest != n_rest:
            return f'{ob[0]}: cambiato un campo che non è di consuntivo'
        if o_state != n_state and not {o_state, n_state} <= {'pianificato', 'parziale', 'implementato'}:
            return f'{ob[0]}: passaggio di stato {o_state} → {n_state}'
    return None


def strip_consuntivo(body, kind):
    """Drop the consuntivo fields of a block: «Stato» and «Note» of a requirement, «Ultimo esito» of a
    procedure; trailing blank lines go too, so that adding a «Note» is not a change of form."""
    state, rest = None, []
    for line in body:
        if kind == 'PB' and line.startswith('Note:'):
            break
        if kind == 'PB' and state is None and line.startswith('Stato:'):
            state = line[6:].strip()
        elif not (kind == 'VER' and line.startswith('Ultimo esito:')):
            rest.append(line)
    while rest and not rest[-1].strip():
        rest.pop()
    return state, rest


def dev_procedures(text):
    return {b[0] for b in split_blocks(text.splitlines(), 3, 'VER')[1] if 'Fase: sviluppo' in map(str.strip, b[3])}


def report_from_text(text):
    blocks = split_blocks(text.splitlines(), 3, 'RAP')[1]
    if not blocks:
        return '', {}
    fields = parse_fields(blocks[0][3], 'RAP')[0]
    return fields.get('Commit', '').strip().strip('`'), parse_esiti(fields.get('Esiti', ''))[0]


def is_path(token):
    t = token[2:] if token.startswith('./') else token
    return bool(re.fullmatch(r'[\w.\-/]+', t)) and not t.startswith('/') and ('/' in t or Path(t).suffix in PATH_EXTS)


def paths_in(value, plain=False):
    """Repository paths of a field: in backticks, optionally followed by « (previsto)»; comma-separated
    plain paths are also accepted where the model writes them so («Percorsi»)."""
    if '`' in value or not plain:
        items = [(m.group(1), bool(m.group(2))) for m in PATH_TOKEN.finditer(value)]
    else:
        items = [(i.replace('(previsto)', '').strip(), '(previsto)' in i) for i in value.split(',')]
    return [(p.removeprefix('./'), f) for p, f in items if is_path(p)]


def first_path(value):
    m = LINK.search(value)
    if m:
        return m.group(2).split('#')[0]
    m = re.search(r'`([^`]+)`', value)
    return m.group(1) if m else (value.split() or [''])[0]


def rap_key(rap_id):
    _, day, n = rap_id.split('-')
    return day, int(n)


class Git:
    """The few git queries the check needs; «ok» is false without git or outside a repository root."""

    def __init__(self, root):
        self.root, self.ok = root, False
        if shutil.which('git'):
            top = self.run('rev-parse', '--show-toplevel')
            self.ok = bool(top) and Path(top.strip()).resolve() == root and self.run('rev-parse', '-q', '--verify',
                                                                                     'HEAD') is not None

    def run(self, *args):
        p = subprocess.run(['git', '-c', 'core.quotepath=off', '-C', str(self.root), *args],
                           capture_output=True, text=True, encoding='utf-8', errors='replace')
        return p.stdout if p.returncode == 0 else None

    def is_ancestor(self, commit, of='HEAD'):
        return self.run('merge-base', '--is-ancestor', commit, of) is not None

    def read(self, rev, path):
        if rev is None:
            p = self.root / path
            return p.read_text(encoding='utf-8') if p.is_file() else None
        return self.run('show', f'{rev}:{path}')

    def changes(self, old, new=None):
        """(status, path) from «old» to «new», or to the working tree with untracked files when new is None."""
        out = self.run('diff', '--name-status', '--no-renames', old, *([new] if new else [])) or ''
        res = [tuple(line.split('\t', 1)) for line in out.splitlines() if '\t' in line]
        if new is None:
            res += [('A', p) for p in (self.run('ls-files', '--others', '--exclude-standard') or '').splitlines()]
        return res


class Checker:
    def __init__(self, root):
        self.root = Path(root).resolve()
        self.git = Git(self.root)
        self.found = {}          # (rule, element, condition) -> location
        self.defs = {}           # identifier -> Element
        self.def_lines = set()   # (file, line) of the definition headings
        self.files = {}          # every .md under docs/progetto -> lines
        self.notes, self.skipped = [], set()  # comparisons not executed; (rule, element|condition) they cover
        self.renew, self.current, self.outcomes = {}, set(), {}
        self.phase, self.phase_why = 'implementazione', ''
        self.acts, self.gaps, self.baseline, self.cache = [], [], '', {}

    def add(self, rule, element, condition, where=''):
        self.found.setdefault((rule, element, condition), where)

    def of(self, kind):
        return [e for e in self.defs.values() if e.kind == kind]

    def exists(self, rel):
        return (self.root / rel).exists()

    def run(self):
        self.load()
        self.load_todo()
        self.load_gaps()
        self.link_fields()
        self.determine_phase()
        for rule in (self.rule1, self.rule2, self.rule3, self.rule4, self.rule5, self.rule6, self.rule7,
                     self.rule8, self.rule9, self.rule10, self.consuntivo_commits):
            rule()
        return self.result()

    # Loading -------------------------------------------------------------------------------------------

    @staticmethod
    def expected(rel):
        name = rel[len(DOCS) + 1:]
        if name in ('requisiti.md', 'test.md', 'decisioni.md'):
            return [(COUNTED[name], 4 if name == 'requisiti.md' else 3)]
        if name == 'architettura.md':
            return [('CSCI', 3), ('IF', 3)]
        if name.startswith('specifiche/'):
            return [('SPEC', 3)]
        return [('RAP', 3)] if name.startswith('evidenze/') and Path(name).name.startswith('RAP-') else []

    def load(self):
        base = self.root / DOCS
        for p in sorted(base.rglob('*.md')) if base.is_dir() else []:
            self.files[p.relative_to(self.root).as_posix()] = p.read_text(encoding='utf-8').splitlines()
        for name in ('requisiti.md', 'architettura.md', 'test.md', 'decisioni.md', 'todo.md', 'done.md'):
            if f'{DOCS}/{name}' not in self.files:
                self.add('6.2', f'{DOCS}/{name}', 'documento mancante')
        for rel, lines in self.files.items():
            expected = self.expected(rel)
            for kind, level in expected:
                for bid, title, no, body in split_blocks(lines, level, kind)[1]:
                    self.define(Element(kind, bid, title, rel, no), body)
            fence = False
            for no, line in enumerate(lines, 1):
                fence = fence != line.startswith('```')
                m = None if fence else HEADING.match(line)
                if m and TOKEN.fullmatch(m.group(2)) and (m.group(2).split('-')[0], len(m.group(1))) not in expected:
                    self.add('6.2', m.group(2), 'definizione fuori dal suo registro o di livello errato', f'{rel}:{no}')
            if expected == [('RAP', 3)] and [e.id for e in self.defs.values() if e.file == rel] != [Path(rel).stem]:
                self.add('6.2', rel, 'il rapporto deve definire solo il proprio identificativo, uguale al nome del file')

    def define(self, el, body):
        self.def_lines.add((el.file, el.line))
        if el.id in self.defs:
            self.add('6.2.1', el.id, 'definito più volte', el.where)
            return
        self.defs[el.id] = el
        if el.kind == 'PB':
            body, desc = split_requirement(body)
            if not desc:
                self.add('6.2', el.id, 'manca la descrizione', el.where)
        el.fields, errors = parse_fields(body, el.kind)
        for e in errors:
            self.add('6.2', el.id, e, el.where)
        self.check_values(el)

    def check_values(self, el):
        """Closed values of the models: states, cessation fields, types, methods, phases."""
        state, bad = el.state, []
        if 'Stato' in el.fields and not re.fullmatch(STATES[el.kind], state):
            bad.append(f'stato non ammesso «{state}»')
        if state in INACTIVE:
            bad += [f'manca il campo «{n}» di cessazione' for n in ('Motivo', 'Commit di archiviazione') if not el.get(n)]
        if el.kind == 'DEC':
            if state == 'aperta' and not el.get('Prossimo passo'):
                bad.append('decisione aperta senza «Prossimo passo»')
            if state.startswith('presa') and not el.get('Decisione e motivo'):
                bad.append('decisione presa senza «Decisione e motivo»')
            if 'Chi decide' in el.fields and el.get('Chi decide') not in ('PO', 'sviluppo'):
                bad.append('«Chi decide» non è PO né sviluppo')
        elif el.kind == 'VER':
            for name, allowed in (('Scopo', ('verifica', 'validazione')), ('Fase', ('sviluppo', 'collaudo', 'rilascio'))):
                if name in el.fields and el.get(name) not in allowed:
                    bad.append(f'«{name}» non ammesso «{el.get(name)}»')
            if 'Metodo' in el.fields and not METHOD.fullmatch(el.get('Metodo')):
                bad.append('«Metodo» non nella forma del modello')
        elif el.kind == 'IF':
            if 'Modo' in el.fields and el.get('Modo') not in IF_MODES:
                bad.append(f'«Modo» non ammesso «{el.get("Modo")}»')
            tra = el.get('Tra')
            if 'Tra' in el.fields and not (re.fullmatch(f'{TRA_SIDE} → {TRA_SIDE}', tra) and 'CSCI-' in tra):
                bad.append('«Tra» non nella forma del modello')
            if 'Tipo' in el.fields and el.get('Tipo') not in IF_TYPES:
                self.add('6.2.9', el.id, f'tipo non ammesso «{el.get("Tipo")}»', el.where)
            el.contract = parse_contract(el.get('Contratto'))
        elif el.kind == 'RAP':
            if 'Commit' in el.fields and not HEX.fullmatch(el.get('Commit').strip('`')):
                bad.append('«Commit» non è un identificativo di commit')
            if 'Test' in el.fields and not re.fullmatch(r'raccolti \d+, eseguiti \d+, saltati \d+\.?', el.get('Test')):
                bad.append('«Test» non nella forma «raccolti n, eseguiti n, saltati n»')
        for b in bad:
            self.add('6.2', el.id, b, el.where)

    def load_todo(self):
        """Open activities («- [ ] …»), with their indented continuation lines."""
        open_ = False
        for line in self.files.get(f'{DOCS}/todo.md', []):
            s = line.strip()
            if s.startswith('- [ ]'):
                self.acts.append(s[5:].strip())
                open_ = True
            elif open_ and s and line[:1] in ' \t' and not s.startswith('- '):
                self.acts[-1] += ' ' + s
            else:
                open_ = False

    def load_gaps(self):
        rel = f'{DOCS}/lacune.json'
        if not self.exists(rel):
            return
        try:
            data = json.loads((self.root / rel).read_text(encoding='utf-8'))
        except ValueError as exc:
            self.add('10', rel, f'non leggibile come JSON: {exc}')
            return
        if not isinstance(data, dict) or set(data) != {'baseline', 'lacune'} or not isinstance(data['lacune'], list):
            self.add('10', rel, 'forma diversa da {"baseline": …, "lacune": […]}')
            return
        self.baseline = str(data['baseline'])
        if not HEX.fullmatch(self.baseline) or (self.git.ok and not self.git.is_ancestor(self.baseline)):
            self.add('10', rel, f'baseline «{self.baseline}» non è un commit antenato di HEAD')
            self.baseline = ''
        for g in data['lacune']:
            ok = isinstance(g, dict) and set(g) == {'regola', 'elemento', 'condizione'} and all(
                isinstance(v, str) and v for v in g.values()) and re.fullmatch(r'6\.2(\.(10|[1-9]))?', g['regola'])
            key = (g['regola'], g['elemento'], g['condizione']) if ok else None
            if not ok or key in self.gaps:
                self.add('10', rel, f'lacuna malformata o ripetuta: {json.dumps(g, ensure_ascii=False)[:120]}')
            else:
                self.gaps.append(key)

    def id_list(self, el, name, kinds, none=None):
        """Identifiers of a list field, plain or as «[ID](file)» links; «none» is the word for an empty list."""
        value = el.get(name)
        if name not in el.fields or (none and value == none):
            return []
        out = []
        for item in re.split(r'[,\n]', value):
            item = item.strip()
            m = LINK.fullmatch(item)
            if m:
                item, target = m.group(1), m.group(2).split('#')[0]
                if not self.exists(os.path.normpath(os.path.join(os.path.dirname(el.file), target))):
                    self.add('6.2.4', el.id, f'collegamento a un file inesistente «{target}»', el.where)
            if any(ID_RE[k].fullmatch(item) for k in kinds):
                out.append(item)
            else:
                self.add('6.2', el.id, f'«{name}»: valore non riconosciuto «{item[:60]}»', el.where)
        return out

    def link_fields(self):
        for e in self.defs.values():
            if e.kind == 'PB':
                e.links['Specifica'] = self.id_list(e, 'Specifica', ('SPEC',), 'nessuna')
                e.links['Verifica'] = self.id_list(e, 'Verifica', ('VER',), 'nessuna')
            elif e.kind in ('CSCI', 'IF', 'SPEC') or (e.kind == 'VER' and not e.get('Requisiti').startswith('nessuno:')):
                e.links['Requisiti'] = self.id_list(e, 'Requisiti', ('PB',))
            if e.kind == 'SPEC':
                e.links['Verifica'] = self.id_list(e, 'Verifica', ('VER',), 'nessuna')
                e.links['Decisioni'] = self.id_list(e, 'Decisioni', ('DEC',))
            elif e.kind == 'VER':
                e.links['Interfacce'] = self.id_list(e, 'Interfacce', ('IF',))
            elif e.kind == 'DEC':
                e.links['Elementi toccati'] = self.id_list(e, 'Elementi toccati', tuple(ID_RE), 'nessuno')
            elif e.kind == 'RAP':
                self.outcomes[e.id], errors = parse_esiti(e.get('Esiti'))
                for err in errors:
                    self.add('6.2', e.id, err, e.where)

    # Phase (§6.3) --------------------------------------------------------------------------------------

    def consuntivo_reason(self, old, new=None):
        """None when from «old» to «new» (None: working tree) only consuntivo data changed, else the reason."""
        if (old, new) in self.cache:
            return self.cache[(old, new)]
        why = None
        for status, path in self.git.changes(old, new):
            if '__pycache__/' in path or path.endswith('.pyc'):
                continue  # bytecode written by Python while running the checks, never project content
            if path.startswith(EVID):
                if status != 'A' and RAP_FILE.fullmatch(Path(path).name):
                    why = f'rapporto esistente cambiato: {path}'
            elif path in (f'{DOCS}/requisiti.md', f'{DOCS}/test.md'):
                diff = compare_register(self.git.read(old, path), self.git.read(new, path),
                                        'PB' if path.endswith('requisiti.md') else 'VER')
                why = f'{path}: {diff}' if diff else None
            elif path not in (f'{DOCS}/todo.md', f'{DOCS}/done.md'):
                why = f'cambiato {path}'
            if why:
                break
        self.cache[(old, new)] = why
        return why

    def determine_phase(self):
        if not self.git.ok:
            self.notes.append('git non disponibile o radice fuori da un repository: fase trattata come implementazione;'
                              ' storia degli identificativi e commit di consuntivo non controllati')
            self.phase_why = 'git non disponibile'
            self.skipped.add(('6.2.1', GONE))
            return
        dev = {v.id for v in self.of('VER') if v.get('Fase') == 'sviluppo'}
        for rap in sorted(self.of('RAP'), key=lambda e: rap_key(e.id), reverse=True):
            commit = rap.get('Commit').strip('`')
            if not HEX.fullmatch(commit) or not self.git.is_ancestor(commit):
                continue
            why = self.consuntivo_reason(commit)
            if why is None:
                self.current.add(rap.id)
            elif not self.phase_why:
                self.phase_why = f'da {commit[:10]} di {rap.id}: {why}'
        if any(set(self.outcomes.get(r, {})) & dev for r in self.current):
            self.phase, self.phase_why = 'consuntivo', ''
        elif not self.phase_why:
            self.phase_why = 'nessun rapporto corrente con procedure della fase di sviluppo'

    def consuntivo_commits(self):
        """§6.3: every commit after the baseline that adds reports, and the uncommitted work if it adds some."""
        if not self.git.ok:
            return
        out = self.git.run('log', '--format=@%H %P', '--name-status', '--no-renames', '--diff-filter=A',
                           f'{self.baseline}..HEAD' if self.baseline else 'HEAD', '--', EVID) or ''
        commits = []
        for line in out.splitlines():
            if line.startswith('@'):
                commits.append((line[1:].split(), []))
            elif line.startswith('A\t') and commits and RAP_FILE.fullmatch(Path(line[2:]).name):
                commits[-1][1].append(line[2:])
        for hashes, raps in commits:
            if raps and len(hashes) != 2:
                self.add('6.3', hashes[0][:10], 'aggiunge rapporti ma non ha un solo genitore')
            elif raps:
                self.check_adding(hashes[0], hashes[1], raps)
        work = [p for s, p in self.git.changes('HEAD') if s == 'A' and p.startswith(EVID) and RAP_FILE.fullmatch(Path(p).name)]
        if work:
            self.check_adding(None, 'HEAD', work)

    def check_adding(self, commit, parent, raps):
        label = commit[:10] if commit else 'lavoro non registrato'
        why = self.consuntivo_reason(parent, commit)
        if why:
            self.add('6.3', label, f'aggiunge rapporti e cambia altro oltre ai dati di consuntivo ({why})')
        dev = dev_procedures(self.git.read(commit, f'{DOCS}/test.md') or '')
        for path in raps:
            cited, outcomes = report_from_text(self.git.read(commit, path) or '')
            if set(outcomes) & dev and (not HEX.fullmatch(cited) or not self.git.is_ancestor(cited, commit or 'HEAD')
                                        or self.consuntivo_reason(cited, commit)):
                self.add('6.3', label, f'{Path(path).stem} non è corrente nel commit che lo aggiunge')

    # Rules of §6.2 -------------------------------------------------------------------------------------

    def rule1(self):
        """References without definition, malformed identifiers, counters, identifiers gone from history."""
        for rel, lines in self.files.items():
            for no, line in enumerate(lines, 1):
                if COUNTER.match(line):
                    continue
                for m in TOKEN.finditer(line):
                    if (rel, no) in self.def_lines and m.start() == line.index(' ') + 1:
                        continue  # the identifier of the definition itself
                    self.reference(m.group(0), f'{rel}:{no}')
        limits = {}
        for rel, lines in self.files.items():
            series = COUNTED.get(rel[len(DOCS) + 1:])
            for no, line in enumerate(lines, 1):
                m = COUNTER.match(line)
                if not m:
                    continue
                value, kind = m.group(1), m.group(1).split('-')[0]
                key = num = None
                if value == 'nessuno' and series:
                    key, num = (series, None), 0
                elif kind in ID_RE and ID_RE[kind].fullmatch(value) and kind in (series, 'SPEC' if not series else None):
                    key = (kind, value.split('-')[1] if kind == 'SPEC' else None)
                    num = int(value.rsplit('-', 1)[1])
                if key is None or key in limits:
                    self.add('6.2.1', rel, f'contatore non riconosciuto o ripetuto «{value}»', f'{rel}:{no}')
                else:
                    limits[key] = num
            if series and (series, None) not in limits:
                self.add('6.2.1', rel, f'manca la riga «Ultimo assegnato: {series}-…»')
        for e in self.defs.values():
            key = (e.kind, e.id.split('-')[1] if e.kind == 'SPEC' else None)
            if key in limits and int(e.id.rsplit('-', 1)[1]) > limits[key]:
                self.add('6.2.1', e.id, "supera l'ultimo assegnato", e.where)
        self.history()

    def reference(self, token, where):
        kind, rest = token.split('-', 1)
        if any(c.islower() for c in rest):
            return  # a placeholder such as PB-nnn or RAP-aaaammgg-n, not a reference
        if not ID_RE[kind].fullmatch(token):
            self.add('6.2.1', token, 'identificativo malformato', where)
        elif token not in self.defs:
            self.add('6.2.1', token, 'rimando senza definizione', where)

    def history(self):
        """Identifiers defined in an ancestor commit of HEAD under docs/progetto and no longer defined."""
        if not self.git.ok:
            return
        revs = (self.git.run('rev-list', 'HEAD', '--', DOCS) or '').split()
        pattern = (r'^#{3,4} (PB-[0-9]{3}|CSCI-[A-Z0-9-]+|IF-[0-9]{2}|SPEC-[A-Z0-9]+-[0-9]{2}|VER-[0-9]{3}'
                   r'|RAP-[0-9]{8}-[0-9]+|DEC-[0-9]{3}) ')
        seen = {}
        for i in range(0, len(revs), 64):  # chunks keep the command line short
            for line in (self.git.run('grep', '-I', '-E', pattern, *revs[i:i + 64], '--', DOCS) or '').splitlines():
                m = re.search(r':#{3,4} (\S+) · ', line)
                if m and any(r.fullmatch(m.group(1)) for r in ID_RE.values()):
                    seen.setdefault(m.group(1), line[:10])
        for ident, rev in sorted(seen.items()):
            if ident not in self.defs:
                self.add('6.2.1', ident, GONE, f'definito in {rev}')

    def same(self, el, name, inverse):
        """Rule 2: a declared list equals its inverse side."""
        declared = set(el.links.get(name, []))
        if declared != inverse:
            parts = [f'mancano {", ".join(sorted(inverse - declared))}'] if inverse - declared else []
            parts += [f'in più {", ".join(sorted(declared - inverse))}'] if declared - inverse else []
            self.add('6.2.2', el.id, f'«{name}» non coincide con il lato inverso: {"; ".join(parts)}', el.where)

    def rule2(self):
        for r in self.of('PB'):
            self.same(r, 'Specifica', {s.id for s in self.of('SPEC') if r.id in s.links.get('Requisiti', [])})
            self.same(r, 'Verifica', {v.id for v in self.of('VER') if r.id in v.links.get('Requisiti', [])})
        for s in self.of('SPEC'):
            self.same(s, 'Decisioni', {d.id for d in self.of('DEC') if s.id in d.links.get('Elementi toccati', [])})
        for v in self.of('VER'):
            last = v.get('Ultimo esito')
            if last != 'non eseguita' and not ID_RE['RAP'].fullmatch(last):
                self.add('6.2', v.id, f'«Ultimo esito» non riconosciuto «{last[:60]}»', v.where)
            elif last in self.outcomes and v.id not in self.outcomes[last]:
                self.add('6.2.2', v.id, f'«Ultimo esito» {last} non elenca la procedura', v.where)
        for rap, outcomes in self.outcomes.items():
            e = self.defs[rap]
            for ver, outcome in outcomes.items():
                if outcome.startswith('riusata da '):
                    src = outcome.split()[-1]
                    if self.outcomes.get(src, {}).get(ver) != 'superata':
                        self.add('6.2.2', rap, f'{ver} riusata da {src}, dove non risulta superata', e.where)
                    if not e.get("Nota d'impatto"):
                        self.add('6.2', rap, "esito riusato senza «Nota d'impatto»", e.where)

    def rule3(self):
        for e in self.defs.values():
            if e.kind in ('CSCI', 'IF', 'SPEC', 'VER') and not e.links.get('Requisiti'):
                if not (e.kind == 'VER' and re.fullmatch(r'nessuno: \S.*', e.get('Requisiti'), re.S)):
                    self.add('6.2.3', e.id, 'non cita alcun requisito', e.where)

    def check_path(self, el, path, foreseen):
        if self.exists(path):
            return True
        if not (foreseen and any(path in a for a in self.acts)):
            extra = ' (previsto, senza attività aperta in todo.md)' if foreseen else ''
            self.add('6.2.4', el.id, f'percorso inesistente «{path}»{extra}', el.where)
        return False

    def rule4(self):
        for e in self.defs.values():
            if not e.active:
                continue  # ceased elements: their paths hold for the archiving commit
            if e.kind == 'CSCI':
                items = paths_in(e.get('Percorsi'), plain=True)
                if not items:
                    self.add('6.2', e.id, '«Percorsi» senza percorsi del codice', e.where)
            else:
                items = paths_in(e.get({'SPEC': 'Struttura', 'VER': 'Dove'}.get(e.kind, '-')))
            if e.kind == 'IF' and e.get('Tipo') != 'API non HTTP' and e.contract[1].get('dettaglio'):
                items = [(e.contract[1]['dettaglio'], False)]
            for p, foreseen in items:
                self.check_path(e, p, foreseen)
        self.spec_comments()

    def code_files(self):
        for d in CODE_DIRS:
            for p in sorted((self.root / d).rglob('*')) if (self.root / d).is_dir() else []:
                if not p.is_file() or '__pycache__' in p.parts or 'build' in p.relative_to(self.root).parts:
                    continue
                if p.suffix in SOURCE_EXTS or (not p.suffix and p.read_bytes()[:2] == b'#!'):
                    yield p.relative_to(self.root).as_posix()

    def spec_comments(self):
        """«SPEC-» comments in the code against the modules listed in «Struttura» (both directions).

        A listed file needs the comment; a listed directory only allows comments in the files under it."""
        listed = {s.id: [p for p, _ in paths_in(s.get('Struttura'))] for s in self.of('SPEC')}
        found, modules = {}, list(self.code_files())
        for module in modules:
            text = (self.root / module).read_text(encoding='utf-8', errors='replace')
            if 'SPEC-' in text:
                for line in text.splitlines():
                    if COMMENT.match(line):
                        found.setdefault(module, set()).update(SPEC_COMMENT.findall(line))
        for module, ids in found.items():
            for sid in sorted(ids):
                if sid not in self.defs:
                    self.add('6.2.1', sid, 'rimando senza definizione', module)
                elif not any(module == p.rstrip('/') or module.startswith(p.rstrip('/') + '/') for p in listed.get(sid, [])):
                    self.add('6.2.4', module, f'commento {sid} in un modulo che la specifica non elenca', module)
        for s in self.of('SPEC'):
            for p in listed[s.id] if s.active else []:
                if p in modules and s.id not in found.get(p, set()):
                    self.add('6.2.2', s.id, f'manca il commento {s.id} in testa a {p}', s.where)

    def count_tests(self, rel):
        p = self.root / rel
        if p.is_file():
            return 1
        return sum(1 for f in p.rglob('*') if f.is_file() and TEST_FILE.fullmatch(f.name)) if p.is_dir() else 0

    def rule5(self):
        for v in self.of('VER'):
            m = METHOD.fullmatch(v.get('Metodo'))
            if not v.active or not m or m.group(1) != 'automatica':
                continue
            where = v.get('Dove')
            if where.startswith('nessun test selezionato:'):
                if not where[24:].strip():
                    self.add('6.2.5', v.id, '«nessun test selezionato» senza motivo', v.where)
            elif not sum(self.count_tests(p) for p, _ in paths_in(where)):
                self.add('6.2.5', v.id, 'procedura automatica che non seleziona alcun test', v.where)

    def rule6(self):
        procs = {}
        for v in self.of('VER'):
            for r in v.links.get('Requisiti', []) if v.active else []:
                procs.setdefault(r, []).append(v)
        for r in self.of('PB'):
            mine = procs.get(r.id, [])
            if r.state in APPROVED and not mine:
                self.add('6.2.6', r.id, 'requisito approvato senza procedure', r.where)
            if r.state != 'implementato':
                continue
            dev = [v for v in mine if v.get('Fase') == 'sviluppo']
            if not dev:
                self.add('6.2.6', r.id, 'requisito implementato senza procedure della fase di sviluppo', r.where)
            for v in dev:
                if self.phase != 'consuntivo':
                    self.renew.setdefault(v.id, set()).add(r.id)
                    continue
                last = v.get('Ultimo esito')
                outcome = self.outcomes.get(last, {}).get(v.id, '')
                if last not in self.current:
                    self.add('6.2.6', v.id, f'«Ultimo esito» «{last}» non è un rapporto corrente', v.where)
                elif outcome != 'superata' and not outcome.startswith('riusata da '):
                    self.add('6.2.6', v.id, f'non superata né riusata in {last}', v.where)

    def rule7(self):
        for a in self.acts:
            if 'in attesa del po' in a.casefold() and not ID_RE['DEC'].search(a):
                self.add('6.2.7', a[:80], 'attività in attesa del PO senza decisione', f'{DOCS}/todo.md')

    def rule8(self):
        rel = f'{DOCS}/architettura.md'
        lines = self.files.get(rel)
        if lines is None:
            return
        start = next((i for i, line in enumerate(lines) if line.strip() == '## Matrice di progetto'), None)
        if start is None:
            self.add('6.2.8', rel, 'manca la sezione «## Matrice di progetto»')
            return
        table = []
        for no in range(start + 1, len(lines)):
            if re.match(r'#{1,2} ', lines[no]) or (table and not lines[no].startswith('|')):
                break  # the matrix is the first table of its section
            if lines[no].startswith('|'):
                table.append((no + 1, [c.strip() for c in lines[no].strip().strip('|').split('|')]))
        if len(table) < 2 or table[0][1] != ['Componente', 'Funzione', 'Progetto dedicato'] or not all(
                c and set(c) <= set('-: ') for c in table[1][1]):
            self.add('6.2.8', rel, 'intestazione della matrice diversa dal modello')
            return
        rows, comps_seen, specs_seen = set(), set(), set()
        for no, cells in table[2:]:
            where = f'{rel}:{no}'
            row = f'{cells[0]} «{cells[1] if len(cells) > 1 else ""}»'
            comps = [c.strip() for c in cells[0].split(',')]
            if len(cells) != 3 or not cells[1] or not all(ID_RE['CSCI'].fullmatch(c) for c in comps):
                self.add('6.2.8', row, 'riga non nella forma del modello', where)
                continue
            func, design = cells[1], cells[2]
            if all(c in self.defs and not self.defs[c].active for c in comps):
                continue  # rows of ceased components are not checked
            comps_seen.update(comps)
            for c in comps:
                if (c, func) in rows:
                    self.add('6.2.8', f'{c} «{func}»', 'funzione ripetuta nel componente', where)
                rows.add((c, func))
            if design == 'da scrivere':
                if not any(f'«{func}»' in a and any(c in a for c in comps) for a in self.acts):
                    self.add('6.2.8', row, '«da scrivere» senza attività aperta in todo.md', where)
            elif design.startswith('nessuno:'):
                if not design[8:].strip():
                    self.add('6.2.8', row, '«nessuno:» senza motivo', where)
            else:
                for item in [i.strip() for i in design.split(',')]:
                    m = LINK.fullmatch(item)
                    spec = self.defs.get(m.group(1)) if m else None
                    if not spec or spec.kind != 'SPEC' or not spec.active:
                        self.add('6.2.8', row, f'«Progetto dedicato» non ammesso «{item[:60]}»', where)
                    elif os.path.normpath(os.path.join(DOCS, m.group(2).split('#')[0])) != spec.file:
                        self.add('6.2.8', row, f'{spec.id} non collegata al file che la contiene', where)
                    else:
                        specs_seen.add(spec.id)
        for e in self.of('CSCI') + self.of('SPEC'):
            if e.active and e.id not in (comps_seen if e.kind == 'CSCI' else specs_seen):
                self.add('6.2.8', e.id, 'elemento attivo assente dalla matrice di progetto', e.where)

    def rule9(self):
        citing = {}
        for v in self.of('VER'):
            for i in v.links.get('Interfacce', []) if v.active else []:
                citing.setdefault(i, []).append(v)
        for e in self.of('IF'):
            name, parts, errors = e.contract
            kind = e.get('Tipo')
            if not e.active:
                continue
            for err in errors:
                self.add('6.2.9', e.id, err, e.where)
            if 'openapi' in parts and kind != 'API HTTP':
                self.add('6.2.9', e.id, '«openapi:» ammesso solo per «API HTTP»', e.where)
            if kind not in ('API HTTP', 'API non HTTP'):
                continue
            if not parts.get('versione'):
                self.add('6.2.9', e.id, 'manca «versione:» nel contratto', e.where)
            if not any(v.get('Fase') == 'sviluppo' for v in citing.get(e.id, [])):
                self.add('6.2.9', e.id, 'API non citata da alcuna procedura attiva della fase di sviluppo', e.where)
            if kind == 'API HTTP':
                self.check_openapi(e, parts)
            else:
                self.check_interface_spec(e, parts, {v.id for v in citing.get(e.id, [])})

    def check_openapi(self, e, parts):
        if 'riservato' in parts:
            if 'openapi' in parts:
                self.add('6.2.9', e.id, '«riservato:» sostituisce «openapi:», non si affianca', e.where)
            self.notes.append(f'{e.id}: confronto con il contratto riservato non eseguito (materiale solo locale)')
            self.skipped.add(('6.2.9', e.id))
            return
        path = parts.get('openapi')
        if not path or not (self.root / path).is_file():
            self.add('6.2.9', e.id, f'contratto OpenAPI mancante o inesistente «{path or ""}»', e.where)
            return
        try:
            doc = json.loads((self.root / path).read_text(encoding='utf-8'))
        except ValueError:
            self.add('6.2.9', e.id, f'{path} non è leggibile (sintassi JSON attesa)', e.where)
            return
        doc = doc if isinstance(doc, dict) else {}
        if not str(doc.get('openapi', '')).startswith('3.'):
            self.add('6.2.9', e.id, f'{path} non dichiara «openapi: 3.x»', e.where)
        version = (doc.get('info') if isinstance(doc.get('info'), dict) else {}).get('version')
        if version != parts.get('versione'):
            self.add('6.2.9', e.id, f'info.version «{version}» diversa dalla versione «{parts.get("versione")}»', e.where)

    def check_interface_spec(self, e, parts, procs):
        if 'riservato' in parts:
            self.add('6.2.9', e.id, '«riservato:» non ammesso per «API non HTTP»', e.where)
        path = parts.get('dettaglio')
        if not path or not (self.root / path).is_file():
            self.add('6.2.9', e.id, f'specifica di interfaccia mancante o inesistente «{path or ""}»', e.where)
            return
        lines = (self.root / path).read_text(encoding='utf-8').splitlines()
        head = next((i for i, line in enumerate(lines) if line.strip()), 0)
        spec = Element('IFSPEC', path, '', path, head + 1)
        m = re.match(r"# Specifica dell['’]interfaccia (IF-\d{2}) · \S", lines[head] if lines else '')
        if not m or m.group(1) != e.id:
            self.add('6.2.9', path, f'il titolo non è «# Specifica dell\'interfaccia {e.id} · …»', spec.where)
        spec.fields, errors = parse_fields(lines[head + 1:], 'IFSPEC')
        for err in errors:
            self.add('6.2.9', path, err, spec.where)
        self.check_values(spec)
        if spec.get('Versione') != parts.get('versione'):
            self.add('6.2.9', path, f'«Versione» «{spec.get("Versione")}» diversa da quella di {e.id}', spec.where)
        for name in MODELS['IFSPEC'][2]:
            if name in spec.fields and re.fullmatch(r'((non applicabile|rinvio):)?\s*', spec.get(name)):
                self.add('6.2.9', path, f'«{name}» vuoto o senza motivo', spec.where)
        readable = spec.get('Contratto leggibile').strip('`')
        if readable and not readable.startswith('riservato:') and not self.exists(readable):
            self.add('6.2.9', path, f'contratto leggibile inesistente «{readable}»', spec.where)
        spec.links['Verifica'] = self.id_list(spec, 'Verifica', ('VER',), 'nessuna')
        self.same(spec, 'Verifica', procs)

    def rule10(self):
        readme = self.root / 'README.md'
        values = [m.group(1).strip() for line in (readme.read_text(encoding='utf-8').splitlines() if readme.is_file() else [])
                  if (m := re.match(r'\s*(?:[-*]\s+)?Deploy:\s*(.*)$', line))]
        if not values:
            self.add('6.2.10', 'README.md', 'manca la riga «Deploy:»')
        elif values[0].startswith('non applicabile:'):
            if not values[0][16:].strip():
                self.add('6.2.10', 'README.md', '«Deploy: non applicabile» senza motivo')
        elif not (self.root / first_path(values[0])).is_file():
            self.add('6.2.10', 'README.md', f'il file di deploy «{first_path(values[0])}» non esiste')
        else:
            path, titles, fence = first_path(values[0]), [], False
            for line in (self.root / path).read_text(encoding='utf-8').splitlines():
                fence = fence != line.startswith('```')
                if not fence and line.startswith('## '):
                    titles.append(line[3:].strip())
            for t in DEPLOY_SECTIONS:
                if t not in titles:
                    self.add('6.2.10', path, f'manca la sezione «## {t}»')
            for t in titles:
                if t not in DEPLOY_SECTIONS:
                    self.add('6.2.10', path, f'sezione non prevista dal modello «## {t}»')
        lines = self.files.get(f'{DOCS}/done.md', [])
        for no, line in enumerate(lines, 1):
            if line.startswith('## ') and ' · Deploy · ' in line:
                where, end = f'{DOCS}/done.md:{no}', next((i for i in range(no, len(lines)) if lines[i].startswith('#')), len(lines))
                if not re.fullmatch(rf'## {DATE} · Deploy · .+ · .+', line):
                    self.add('6.2.10', line[3:], 'titolo della voce di deploy diverso dal modello', where)
                fields, errors = parse_fields(lines[no:end], 'DEPLOY')
                if 'Modo' in fields and fields['Modo'].strip() != 'senza CI/CD':
                    errors.append('«Modo» diverso da «senza CI/CD»')
                for err in errors:
                    self.add('6.2.10', line[3:], err, where)

    # Gaps and result -----------------------------------------------------------------------------------

    @staticmethod
    def mentions(activity, element):
        if ' «' in element:  # matrix row: one of its components and the function
            cells, func = element.split(' «', 1)
            return f'«{func}' in activity and any(c.strip() in activity for c in cells.split(','))
        return element in activity

    def result(self):
        gaps = set(self.gaps)
        errors = [(k, w) for k, w in sorted(self.found.items()) if k not in gaps]
        residual = [(k, w) for k, w in sorted(self.found.items()) if k in gaps]
        stale = [g for g in self.gaps if g not in self.found and (g[0], g[2]) not in self.skipped
                 and (g[0], g[1]) not in self.skipped]
        for g, _ in residual:  # §10: every gap is an open activity of todo.md
            if not any(self.mentions(a, g[1]) for a in self.acts):
                errors.append((('10', g[1], 'lacuna senza attività aperta in todo.md'), f'{DOCS}/lacune.json'))
        baseline = self.baseline or ((self.git.run('rev-parse', 'HEAD') or '').strip() if self.git.ok else '')
        return Result(self.phase, self.phase_why, self.current, errors, residual, stale, self.renew, self.notes, baseline)


def render(res, root):
    def fmt(key, where):
        return f'  [{key[0]}] {key[1]}: {key[2]}' + (f' ({where})' if where else '')

    out = [f'Controllo dei collegamenti (processo comune §6.2, §6.3) · {root}',
           f'Fase: {res.phase}' + (f' ({res.phase_why})' if res.phase_why else ''),
           'Rapporti correnti: ' + (', '.join(sorted(res.current)) or 'nessuno')]
    sections = (
        ('Errori', [fmt(k, w) for k, w in res.errors]
         + [f'  [{r}] {e}: lacuna non più presente, da togliere da lacune.json ({c})' for r, e, c in res.stale]),
        ('Lacune residue (non bloccano)', [fmt(k, w) for k, w in res.residual]),
        ('Evidenze da rinnovare', [f'  {v} (per {", ".join(sorted(rs))})' for v, rs in sorted(res.renew.items())]),
        ('Confronti non eseguiti e avvisi', [f'  {n}' for n in res.notes]),
    )
    for title, items in sections:
        out += ['', f'{title}: {len(items)}'] + items
    out += ['', 'Esito: ' + ('superato' if res.ok else 'non superato')]
    return '\n'.join(out)


def main(argv=None):
    ap = argparse.ArgumentParser(description='Controllo dei collegamenti del processo comune (§6.2, §6.3).')
    ap.add_argument('--root', default=str(Path(__file__).resolve().parent.parent), help='radice del repository')
    ap.add_argument('--check', action='store_true', help='esce con 1 se ci sono errori o lacune non più presenti')
    ap.add_argument('--elenca-lacune', action='store_true', help='stampa i rilievi correnti nella forma di lacune.json')
    args = ap.parse_args(argv)
    res = Checker(args.root).run()
    if args.elenca_lacune:
        gaps = [{'regola': r, 'elemento': e, 'condizione': c} for (r, e, c), _ in sorted(res.errors + res.residual)
                if r.startswith('6.2')]
        print(json.dumps({'baseline': res.baseline, 'lacune': gaps}, ensure_ascii=False, indent=2))
        return 0
    print(render(res, args.root))
    return 1 if args.check and not res.ok else 0


if __name__ == '__main__':
    sys.exit(main())
