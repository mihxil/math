"""Compares the complex solutions that the systems found with each other. See README.adoc

The solutions are filled in here, independent of the systems. All that are right together are the reference, so what is
missing is detected too.
"""
import cmath
import json
import re
import sys
from pathlib import Path

# the values that the scripts use for parameters, and for variables that are left free
VALUES = dict(a=3.37, b=1.68, c=1.99, d=2.3, p=2.61, q=2.92, r=3.23, m=3.54, x=3.85, y=4.16, z=4.47, k=4.78)
SYSTEMS = ('mihxil', 'symja', 'sympy', 'wolfram')


def parse(numbers):
    """Also numbers like 2. and 1.5e(-7), which are not JSON"""
    numbers = re.sub(r'(\d)\.(?!\d)', r'\1.0', re.sub(r'e\((-?\d+)\)', r'e\1', numbers))
    return [[complex(*v) for v in solution] for solution in json.loads(numbers)]


def read(path):
    """The answer, and the solutions as lists of numbers, for every problem"""
    result, lines = {}, path.read_text(encoding='utf-8').split('\n')
    for i, line in enumerate(lines):
        problem = re.match(r'(?:solve|sys) (.*?)  \(\S+ ms\)$', line)
        if problem:
            numbers = lines[i + 2].strip() if i + 2 < len(lines) else ''
            solutions = None
            if numbers.startswith('numbers: '):
                solutions = parse(numbers[len('numbers: '):])
            result[problem[1]] = lines[i + 1].strip(), solutions
    return result


def residual(problem, values):
    known = {**VALUES, **values, 'sqrt': cmath.sqrt}
    worst = 0
    for equation in problem.split('#')[0].split(';'):
        left, right = (eval(side.strip().replace('^', '**'), {}, {k: complex(v) if isinstance(v, (int, float)) else v
                                                                 for k, v in known.items()})
                       for side in equation.split('='))
        worst = max(worst, abs(left - right) / (1 + abs(left)))
    return worst


def same(s1, s2):
    return all(abs(a - b) < 1e-3 * (1 + abs(a)) for a, b in zip(s1, s2))


def main(directory):
    answers = {system: read(Path(directory) / system / 'complex.txt') for system in SYSTEMS}
    score = {}
    for problem in answers['wolfram']:
        kind = 'systems' if '#' in problem else 'equations'
        variables = problem.split('#')[1].split(',') if '#' in problem else ['x']
        good, bad = [], {}
        for system in SYSTEMS:
            for solution in answers[system].get(problem, ('', None))[1] or []:
                try:
                    right = residual(problem, dict(zip(variables, solution))) < 1e-3
                except ZeroDivisionError:
                    right = False
                if not right:
                    bad.setdefault(system, []).append(solution)
                elif not any(same(solution, other) for other in good):
                    good.append(solution)
        verdicts = []
        for system in SYSTEMS:
            answer, solutions = answers[system].get(problem, ('not done', None))
            if solutions is None:
                verdict = 'not solved'
            elif system in bad:
                verdict = f'WRONG {len(bad[system])}'
            else:
                found = sum(any(same(s, other) for s in solutions) for other in good)
                verdict = 'ok' if found == len(good) else f'MISSING {len(good) - found} of {len(good)}'
                if verdict == 'ok' and re.search(r'\d\.\d', answer):
                    verdict = 'numeric'
            verdicts.append(verdict)
            score.setdefault((kind, system), []).append(verdict)
        if set(verdicts) != {'ok'}:
            print(problem, *(f'{s}: {v}' for s, v in zip(SYSTEMS, verdicts) if v != 'ok'), sep='\n    ')
    for (kind, system), verdicts in sorted(score.items()):
        print(f'{kind} {system}: {verdicts.count("ok")} of {len(verdicts)}')


if __name__ == '__main__':
    main(sys.argv[1])
