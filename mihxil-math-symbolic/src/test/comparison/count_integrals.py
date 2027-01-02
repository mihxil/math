"""Counts the integrals that the systems found, using their own numerical checks, and lists the others. See README.adoc

    python3 count_integrals.py ../../../target/comparison independent
"""
import re
import sys
from pathlib import Path

SYSTEMS = ('mihxil', 'symja', 'sympy', 'wolfram')


def read(path):
    """The answer for every integral, on one line"""
    result, problem = {}, None
    for line in path.read_text(encoding='utf-8').split('\n'):
        start = re.match(r'int (.*?)  \(\S+ ms\)$', line)
        if start:
            problem = start[1]
            result[problem] = ''
        elif problem is not None:
            # messages of Symja may be in between
            result[problem] += re.sub(r'(Integrate|Warning|PolynomialRemainder|PolynomialQuotient): .*', '', line).strip()
    return result


def verdict(system, answer):
    integral, _, check = answer.rpartition('   [')
    if re.match(r'FAIL|"?TIMEOUT', answer) or re.search(r'\b(Integrate|Int|Integral)[(\[]', integral):
        return 'not found'
    if system == 'symja':
        # the differences at a few points. In one of them there may be another branch, or the slope is not accurate
        number = r'\d+(?:\.\d*)?(?:\*10\^-?\d+)?'
        values = re.findall(number, check) if re.fullmatch(rf'\{{{number}(,{number})*}}]', check) else []
        right = sum(float(v.replace('*10^', 'e')) < 1e-3 for v in values)
        return 'ok' if right == 4 else 'CHECK'
    return 'ok' if check and not re.search('WRONG|UNCHECKED|unchecked|TIMEOUT|FAIL', check) else 'CHECK'


def main(directory, name):
    answers = {system: read(Path(directory) / system / f'{name}.txt') for system in SYSTEMS}
    verdicts = {s: {p: verdict(s, answers[s].get(p, 'FAIL')) for p in answers['mihxil']} for s in SYSTEMS}
    for problem in answers['mihxil']:
        lines = [f'{s}: {verdicts[s][problem]}' + (f' {answers[s][problem]}' if verdicts[s][problem] == 'CHECK' else '')
                 for s in SYSTEMS if verdicts[s][problem] != 'ok']
        if lines:
            print(problem, *lines, sep='\n    ')
    for system in SYSTEMS:
        values = [*verdicts[system].values()]
        print(f'{system}: {values.count("ok")} of {len(values)}, and {values.count("CHECK")} to check by hand')


if __name__ == '__main__':
    main(*sys.argv[1:])
