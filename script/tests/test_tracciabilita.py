# TrackTwo - Copyright (C) 2026 rorenzo. Free software under the GNU GPL v3 or later: see LICENSE.txt.
"""Unit tests of script/tracciabilita.py on small fixture trees built in a temporary directory.

Run from the repository root: python3 -I -m unittest discover -s script/tests
Fixture texts write the specification identifier as a placeholder (@S1), replaced when the files are
written: a line of this file that starts like a comment must not carry a real identifier, or the check
of the repository would read it as a specification comment in an unlisted module.
"""
import contextlib
import importlib.util
import io
import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.dont_write_bytecode = True  # no __pycache__ next to the checker
_PATH = Path(__file__).resolve().parents[1] / 'tracciabilita.py'
_SPEC = importlib.util.spec_from_file_location('tracciabilita', _PATH)
T = importlib.util.module_from_spec(_SPEC)
sys.modules['tracciabilita'] = T  # dataclasses look the module up while the class is built
_SPEC.loader.exec_module(T)

S1 = 'SPEC-' + 'INFO-01'
ROW_REST = 'CSCI-INFO «resto del componente (utilità)»'

REQUISITI = """# Requisiti

Ultimo assegnato: PB-002

#### PB-001 · Informazioni online

Stato: parziale
Fonte: richiesta del PO del 01/12/2026
Specifica: @S1
Verifica: VER-001

Mostra le informazioni. Accettazione: il test passa.

#### PB-002 · Esportazione delle playlist

Stato: proposto
Fonte: richiesta del PO del 01/12/2026
Specifica: nessuna
Verifica: nessuna

Esporta le playlist in M3U.
"""

ARCHITETTURA = """# Architettura

Ultimo assegnato: IF-02

## Componenti

### CSCI-INFO · Informazioni online

Responsabilità: chiede e mostra le informazioni.
Percorsi: `app/src/main/java/Info.java`, `app/src/main/java/util/`
Requisiti: PB-001

## Interfacce

### IF-01 · Servizio web

Tra: CSCI-INFO → esterno
Tipo: API HTTP
Dati: ricerche per nome
Modo: sincrona
Contratto: web; versione: 1.0.0; openapi: docs/progetto/interfacce/web.openapi.yaml; fonte: "documentazione; v1"
Requisiti: PB-001

### IF-02 · Libreria pubblicata

Tra: CSCI-INFO → esterno
Tipo: API non HTTP
Dati: chiamate della libreria
Modo: asincrona
Contratto: libreria; versione: 2.0.0; dettaglio: docs/progetto/interfacce/libreria.md
Requisiti: PB-001

## Matrice di progetto

| Componente | Funzione | Progetto dedicato |
|---|---|---|
| CSCI-INFO | servizi online | [@S1](specifiche/info.md) |
| CSCI-INFO | resto del componente (utilità) | nessuno: requisiti e contratti bastano |
"""

SPECIFICA = """# Specifiche dei servizi online

Ultimo assegnato: @S1

### @S1 · Servizi online

Requisiti: PB-001
Baseline: abc1234
Stato: recuperata il 01/12/2026

Scopo: spiegare i servizi.
Struttura: `app/src/main/java/Info.java`, `app/src/main/java/util/`, classe `Info`
Interfacce: IF-01, IF-02
Dipendenze: usa la rete; è usata dalle schermate
Comportamento: chiede, poi mostra.
- prima la cache
- poi la rete
Limiti ed errori: nessun limite noto.
Verifica: VER-001
Decisioni: DEC-001
"""

TEST = """# Procedure

Ultimo assegnato: VER-002

### VER-001 · Test di unità

Scopo: verifica
Fase: sviluppo
Metodo: test; automatica
Requisiti: PB-001
Interfacce: IF-01, IF-02
Come: `./gradlew test`
Dove: `app/src/test/java/InfoTest.java`
Criterio: tutti i test superati
Ultimo esito: non eseguita

### VER-002 · Controllo dei collegamenti

Scopo: verifica
Fase: sviluppo
Metodo: analisi; automatica
Requisiti: nessuno: scopo tecnico, processo comune
Come: `python3 -I script/tracciabilita.py --check`
Dove: `script/check.py`
Criterio: nessun errore
Ultimo esito: non eseguita
"""

DECISIONI = """# Decisioni

Ultimo assegnato: DEC-001

### DEC-001 · Servizi online

Stato: presa il 01/12/2026
Chi decide: PO
Descrizione: quali servizi usare.
Opzioni e impatti: (1) web; (2) nessuno; raccomandazione: (1)
Decisione e motivo: web, senza chiavi.
Elementi toccati: PB-001, @S1
"""

LIBRERIA = """# Specifica dell'interfaccia IF-02 · Libreria pubblicata

Versione: 2.0.0
Baseline: abc1234

Operazioni o messaggi: apri, leggi, chiudi
Dati: testo UTF-8
Trasporto: chiamata nel processo
Sequenze e stati: apri prima di leggere
Concorrenza, tempi e limiti: non applicabile: un solo chiamante
Sicurezza: non applicabile: nessun dato riservato
Versioni e compatibilità: la maggiore cambia con le firme
Verifica: VER-001
"""

DEPLOY = ('# Deploy\n\n## Ambienti e responsabilità\nTelefono del PO.\n\n## Deploy con CI/CD\nNessun flusso.\n\n'
          '## Deploy senza CI/CD (emergenza)\nA mano.\n\n## Dopo il deploy\nProva.\n\n## Segreti\nNessuno.\n')

RAPPORTO = """### RAP-20261212-1 · Verifica dell'intervento

Commit: {commit}
Ambiente: Linux, Python 3
Esiti: VER-001 superata; VER-002 superata
Test: raccolti 1, eseguiti 1, saltati 0
"""


def project():
    return {
        'README.md': '# Prova\n\nDeploy: `docs/deploy.md`\n',
        'docs/deploy.md': DEPLOY,
        'docs/progetto/requisiti.md': REQUISITI,
        'docs/progetto/architettura.md': ARCHITETTURA,
        'docs/progetto/specifiche/info.md': SPECIFICA,
        'docs/progetto/test.md': TEST,
        'docs/progetto/decisioni.md': DECISIONI,
        'docs/progetto/todo.md': '# Lavoro da fare\n\n- [ ] Scrivere l\'esportazione · per PB-002 · chiusa quando: fatta\n',
        'docs/progetto/done.md': '# Lavoro fatto\n',
        'docs/progetto/interfacce/libreria.md': LIBRERIA,
        'docs/progetto/interfacce/web.openapi.yaml': json.dumps(
            {'openapi': '3.1.0', 'info': {'title': 'web', 'version': '1.0.0'}, 'paths': {}}),
        'app/src/main/java/Info.java': '// @S1: servizi online\nclass Info {}\n',
        'app/src/main/java/util/Helper.java': 'class Helper {}\n',
        'app/src/test/java/InfoTest.java': 'class InfoTest {}\n',
        'script/check.py': 'print("ok")\n',
    }


class Base(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.files = project()

    def edit(self, rel, old, new):
        self.assertIn(old, self.files[rel])
        self.files[rel] = self.files[rel].replace(old, new)

    def write(self):
        for rel, text in self.files.items():
            p = self.root / rel
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_text(text.replace('@S1', S1), encoding='utf-8')

    def check(self):
        self.write()
        return T.Checker(self.root).run()

    def assertFinding(self, res, rule, element, fragment=''):
        hits = [k for k, _ in res.errors if k[0] == rule and k[1] == element and fragment in k[2]]
        self.assertTrue(hits, f'manca [{rule}] {element} «{fragment}» in {[k for k, _ in res.errors]}')

    def assertNoFinding(self, res, rule, element):
        self.assertFalse([k for k, _ in res.errors if k[0] == rule and k[1] == element], res.errors)


class ValidProject(Base):
    def test_valid_minimal_project_passes(self):
        res = self.check()
        self.assertEqual(res.errors, [])
        self.assertTrue(res.ok)
        self.assertEqual(res.phase, 'implementazione')

    def test_cli_check_exit_codes(self):
        self.write()
        with contextlib.redirect_stdout(io.StringIO()) as out:
            self.assertEqual(T.main(['--root', str(self.root), '--check']), 0)
        self.assertIn('Esito: superato', out.getvalue())
        (self.root / 'README.md').write_text('# Prova\n', encoding='utf-8')
        with contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(T.main(['--root', str(self.root), '--check']), 1)
            self.assertEqual(T.main(['--root', str(self.root)]), 0)
        with contextlib.redirect_stdout(io.StringIO()) as out:
            T.main(['--root', str(self.root), '--elenca-lacune'])
        self.assertIn({'regola': '6.2.10', 'elemento': 'README.md', 'condizione': 'manca la riga «Deploy:»'},
                      json.loads(out.getvalue())['lacune'])


class Identifiers(Base):
    def test_missing_definition_and_malformed(self):
        self.files['docs/progetto/todo.md'] += '- [ ] Rivedere VER-009 e PB-01 · per PB-002 · chiusa quando: fatto\n'
        res = self.check()
        self.assertFinding(res, '6.2.1', 'VER-009', 'rimando senza definizione')
        self.assertFinding(res, '6.2.1', 'PB-01', 'malformato')

    def test_duplicate_identifier(self):
        self.files['docs/progetto/requisiti.md'] += ('\n#### PB-002 · Doppione\n\nStato: proposto\nFonte: PO\n'
                                                     'Specifica: nessuna\nVerifica: nessuna\n\nTesto.\n')
        self.assertFinding(self.check(), '6.2.1', 'PB-002', 'definito più volte')

    def test_identifier_over_counter(self):
        self.edit('docs/progetto/requisiti.md', 'Ultimo assegnato: PB-002', 'Ultimo assegnato: PB-001')
        res = self.check()
        self.assertFinding(res, '6.2.1', 'PB-002', "supera l'ultimo assegnato")
        self.assertNoFinding(res, '6.2.1', 'PB-001')

    def test_unknown_field_and_state(self):
        self.edit('docs/progetto/requisiti.md', 'Stato: proposto', 'Stato: realizzato, da verificare')
        self.edit('docs/progetto/test.md', 'Requisiti: PB-001\n', 'Requisiti: PB-001\nPriorità: alta\n')
        res = self.check()
        self.assertFinding(res, '6.2', 'PB-002', 'stato non ammesso')
        self.assertFinding(res, '6.2', 'VER-001', 'campo non riconosciuto «Priorità»')


class Links(Base):
    def test_requirement_procedure_mismatch(self):
        self.edit('docs/progetto/test.md', 'Requisiti: PB-001\n', 'Requisiti: PB-002\n')
        res = self.check()
        self.assertFinding(res, '6.2.2', 'PB-001', 'in più VER-001')
        self.assertFinding(res, '6.2.2', 'PB-002', 'mancano VER-001')
        self.assertFinding(res, '6.2.6', 'PB-001', 'approvato senza procedure')

    def test_decision_and_specification_sides(self):
        self.edit('docs/progetto/specifiche/info.md', 'Decisioni: DEC-001\n', '')
        self.assertFinding(self.check(), '6.2.2', S1, 'mancano DEC-001')

    def test_last_outcome_must_name_a_report_listing_the_procedure(self):
        self.files['docs/progetto/evidenze/RAP-20261212-1.md'] = RAPPORTO.format(commit='abc1234').replace(
            'VER-001 superata; ', '')
        self.edit('docs/progetto/test.md', 'Ultimo esito: non eseguita\n\n###', 'Ultimo esito: RAP-20261212-1\n\n###')
        self.assertFinding(self.check(), '6.2.2', 'VER-001', 'non elenca la procedura')


class Paths(Base):
    def test_non_existing_path(self):
        self.edit('docs/progetto/architettura.md', 'Percorsi: `app/src/main/java/Info.java`',
                  'Percorsi: `app/src/main/java/Info.java`, `app/src/main/java/Missing.java`')
        self.assertFinding(self.check(), '6.2.4', 'CSCI-INFO', 'percorso inesistente «app/src/main/java/Missing.java»')

    def test_foreseen_path_needs_an_open_activity(self):
        self.edit('docs/progetto/architettura.md', 'Percorsi: `app/src/main/java/Info.java`',
                  'Percorsi: `app/src/main/java/Info.java`, `app/src/main/java/Export.java` (previsto)')
        self.assertFinding(self.check(), '6.2.4', 'CSCI-INFO', 'previsto, senza attività')
        self.files['docs/progetto/todo.md'] += '- [ ] Scrivere `app/src/main/java/Export.java` · per PB-002 · chiusa quando: c\'è\n'
        self.assertNoFinding(self.check(), '6.2.4', 'CSCI-INFO')

    def test_spec_comment_in_unlisted_module(self):
        self.files['app/src/main/java/Other.java'] = '// @S1\nclass Other {}\n'
        self.files['app/src/main/java/util/Helper.java'] = '/* @S1 */\nclass Helper {}\n'  # under a listed directory
        res = self.check()
        self.assertFinding(res, '6.2.4', 'app/src/main/java/Other.java', f'commento {S1}')
        self.assertNoFinding(res, '6.2.4', 'app/src/main/java/util/Helper.java')

    def test_listed_module_without_comment(self):
        self.files['app/src/main/java/Info.java'] = 'class Info {}\n'
        self.assertFinding(self.check(), '6.2.2', S1, 'manca il commento')

    def test_automatic_procedure_selecting_no_test(self):
        self.edit('docs/progetto/test.md', 'Dove: `app/src/test/java/InfoTest.java`', 'Dove: `app/src/main/java/util/`')
        self.assertFinding(self.check(), '6.2.5', 'VER-001', 'non seleziona alcun test')
        self.edit('docs/progetto/test.md', 'Dove: `app/src/main/java/util/`', 'Dove: nessun test selezionato: prova a mano')
        self.assertNoFinding(self.check(), '6.2.5', 'VER-001')


class Matrix(Base):
    def test_bad_cell(self):
        self.edit('docs/progetto/architettura.md', 'nessuno: requisiti e contratti bastano', 'forse')
        self.assertFinding(self.check(), '6.2.8', ROW_REST, 'non ammesso «forse»')

    def test_da_scrivere_needs_an_open_activity(self):
        self.files['docs/progetto/architettura.md'] += '| CSCI-INFO | esportazione | da scrivere |\n'
        self.assertFinding(self.check(), '6.2.8', 'CSCI-INFO «esportazione»', 'senza attività aperta')
        self.files['docs/progetto/todo.md'] += ('- [ ] Scrivere la specifica · per CSCI-INFO «esportazione» · '
                                                'chiusa quando: la matrice cita la sua specifica\n')
        self.assertNoFinding(self.check(), '6.2.8', 'CSCI-INFO «esportazione»')

    def test_missing_matrix_and_spec_not_in_matrix(self):
        self.edit('docs/progetto/architettura.md', '| CSCI-INFO | servizi online | [@S1](specifiche/info.md) |\n', '')
        self.assertFinding(self.check(), '6.2.8', S1, 'assente dalla matrice')
        self.files['docs/progetto/architettura.md'] = self.files['docs/progetto/architettura.md'].split('## Matrice')[0]
        self.assertFinding(self.check(), '6.2.8', 'docs/progetto/architettura.md', 'manca la sezione')


class Contracts(Base):
    def test_http_contract_version_mismatch(self):
        self.files['docs/progetto/interfacce/web.openapi.yaml'] = json.dumps(
            {'openapi': '2.0', 'info': {'title': 'web', 'version': '1.1.0'}, 'paths': {}})
        res = self.check()
        self.assertFinding(res, '6.2.9', 'IF-01', 'info.version «1.1.0»')
        self.assertFinding(res, '6.2.9', 'IF-01', 'openapi: 3.x')

    def test_non_http_interface_spec(self):
        path = 'docs/progetto/interfacce/libreria.md'
        self.edit(path, 'Versione: 2.0.0', 'Versione: 2.1.0')
        self.edit(path, 'Verifica: VER-001', 'Verifica: nessuna')
        res = self.check()
        self.assertFinding(res, '6.2.9', path, '«Versione» «2.1.0»')
        self.assertFinding(res, '6.2.2', path, 'mancano VER-001')

    def test_api_without_development_procedure(self):
        self.edit('docs/progetto/test.md', 'Interfacce: IF-01, IF-02\n', 'Interfacce: IF-02\n')
        self.assertFinding(self.check(), '6.2.9', 'IF-01', 'non citata')


class DeployAndTodo(Base):
    def test_deploy_line_and_sections(self):
        self.edit('docs/deploy.md', '## Segreti', '## Credenziali')
        res = self.check()
        self.assertFinding(res, '6.2.10', 'docs/deploy.md', 'manca la sezione «## Segreti»')
        self.files['README.md'] = '# Prova\n\nDeploy: non applicabile: app solo locale\n'
        self.assertNoFinding(self.check(), '6.2.10', 'docs/deploy.md')

    def test_deploy_entry_of_done(self):
        self.files['docs/progetto/done.md'] += ('\n## 12/12/2026 · Deploy · 1.0.0 · telefono del PO\n\n'
                                                'Commit: abc1234\nModo: con CI/CD\n')
        res = self.check()
        element = '12/12/2026 · Deploy · 1.0.0 · telefono del PO'
        self.assertFinding(res, '6.2.10', element, 'manca il campo «Artefatto»')
        self.assertFinding(res, '6.2.10', element, '«Modo» diverso')

    def test_waiting_for_po_needs_a_decision(self):
        self.files['docs/progetto/todo.md'] += '- [ ] In attesa del PO: scegliere le lingue\n'
        res = self.check()
        self.assertTrue([k for k, _ in res.errors if k[0] == '6.2.7'], res.errors)


class Gaps(Base):
    def gaps(self, *entries):
        self.files['docs/progetto/lacune.json'] = json.dumps({'baseline': 'abc1234', 'lacune': [
            {'regola': r, 'elemento': e, 'condizione': c} for r, e, c in entries]})

    def test_listed_gap_is_residual_and_stale_gap_fails(self):
        self.files['docs/progetto/todo.md'] += '- [ ] Definire VER-009 · per PB-002 · chiusa quando: definita\n'
        self.gaps(('6.2.1', 'VER-009', 'rimando senza definizione'))
        res = self.check()
        self.assertTrue(res.ok, res.errors)
        self.assertEqual([k for k, _ in res.residual], [('6.2.1', 'VER-009', 'rimando senza definizione')])
        self.gaps(('6.2.1', 'VER-009', 'rimando senza definizione'), ('6.2.1', 'VER-008', 'rimando senza definizione'))
        res = self.check()
        self.assertEqual(res.stale, [('6.2.1', 'VER-008', 'rimando senza definizione')])
        self.assertFalse(res.ok)

    def test_gap_exempts_only_its_exact_condition(self):
        self.edit('docs/progetto/architettura.md', 'nessuno: requisiti e contratti bastano', 'forse')
        self.files['docs/progetto/todo.md'] += f'- [ ] Matrice · per {ROW_REST} · chiusa quando: corretta\n'
        self.gaps(('6.2.8', ROW_REST, '«Progetto dedicato» non ammesso «talvolta»'))
        res = self.check()
        self.assertFinding(res, '6.2.8', ROW_REST, '«forse»')
        self.assertEqual(len(res.stale), 1)

    def test_gap_needs_an_activity(self):
        self.files['docs/progetto/todo.md'] += '- [ ] Rivedere VER-009 · per PB-002 · chiusa quando: fatto\n'
        self.gaps(('6.2.1', 'PB-01', 'identificativo malformato'))
        self.files['docs/progetto/done.md'] += '\nPB-01 citato per errore.\n'
        self.assertFinding(self.check(), '10', 'PB-01', 'senza attività')


@unittest.skipUnless(shutil.which('git'), 'git non disponibile')
class Phases(Base):
    ENV = dict(os.environ, GIT_CONFIG_NOSYSTEM='1', GIT_CONFIG_GLOBAL=os.devnull, GIT_AUTHOR_NAME='prova',
               GIT_AUTHOR_EMAIL='prova@example.org', GIT_COMMITTER_NAME='prova', GIT_COMMITTER_EMAIL='prova@example.org')

    def git(self, *args):
        return subprocess.run(['git', '-C', str(self.root), *args], check=True, capture_output=True, text=True,
                              env=self.ENV).stdout.strip()

    def commit(self, message):
        self.write()
        self.git('add', '-A')
        self.git('commit', '-q', '-m', message)
        return self.git('rev-parse', 'HEAD')

    def consuntivo(self, verified, extra=None):
        """Consuntivo data only: report, state and note of PB-001, last outcomes, diary."""
        self.files['docs/progetto/evidenze/RAP-20261212-1.md'] = RAPPORTO.format(commit=verified)
        self.edit('docs/progetto/requisiti.md', 'Stato: parziale', 'Stato: implementato')
        self.edit('docs/progetto/requisiti.md', 'il test passa.\n', 'il test passa.\n\nNote:\n- nessun limite noto\n')
        self.files['docs/progetto/test.md'] = self.files['docs/progetto/test.md'].replace(
            'Ultimo esito: non eseguita', 'Ultimo esito: RAP-20261212-1')
        self.files['docs/progetto/done.md'] += '\n## 12/12/2026 · Informazioni online\n\nEvidenze: RAP-20261212-1\n'
        if extra:
            extra()
        return self.commit('consuntivo')

    def setUp(self):
        super().setUp()
        self.git('init', '-q')
        self.verified = self.commit('implementazione')

    def test_consuntivo_phase_then_implementation(self):
        self.consuntivo(self.verified)
        res = T.Checker(self.root).run()
        self.assertEqual(res.phase, 'consuntivo', res.errors)
        self.assertEqual(res.current, {'RAP-20261212-1'})
        self.assertTrue(res.ok, res.errors)
        (self.root / 'app/src/main/java/Info.java').write_text(f'// {S1}: servizi online\nclass Info {{ }}\n')
        res = T.Checker(self.root).run()
        self.assertEqual(res.phase, 'implementazione')
        self.assertEqual(res.renew, {'VER-001': {'PB-001'}})
        self.assertTrue(res.ok, res.errors)

    def test_consuntivo_commit_changing_other_data(self):
        self.consuntivo(self.verified, lambda: self.edit('docs/progetto/requisiti.md', 'Mostra le', 'Mostra ora le'))
        res = T.Checker(self.root).run()
        self.assertEqual(res.phase, 'implementazione')
        self.assertTrue([k for k, _ in res.errors if k[0] == '6.3' and 'PB-001' in k[2]], res.errors)

    def test_consuntivo_without_current_outcome(self):
        def keep_outcome():
            self.files['docs/progetto/test.md'] = self.files['docs/progetto/test.md'].replace(
                'Ultimo esito: RAP-20261212-1\n\n###', 'Ultimo esito: non eseguita\n\n###')
        self.consuntivo(self.verified, keep_outcome)
        res = T.Checker(self.root).run()
        self.assertEqual(res.phase, 'consuntivo')
        self.assertFinding(res, '6.2.6', 'VER-001', 'non è un rapporto corrente')

    def test_identifier_gone_from_history(self):
        self.files['docs/progetto/requisiti.md'] = REQUISITI.split('#### PB-002')[0]
        self.files['docs/progetto/todo.md'] = '# Lavoro da fare\n'
        self.write()
        self.assertFinding(T.Checker(self.root).run(), '6.2.1', 'PB-002', 'sparito')


if __name__ == '__main__':
    unittest.main()
