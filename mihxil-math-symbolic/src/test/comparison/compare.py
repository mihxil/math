"""Compares the solutions that the systems found with each other, for every field. See README.adoc

The solutions are filled in here, independent of the systems. All that are right together are the reference, so what is
missing is detected too.
"""
import cmath
import itertools
import json
import math
import re
import sys
from pathlib import Path

# the values that the scripts use for parameters, and for variables that are left free
VALUES = dict(a=3.37, b=1.68, c=1.99, d=2.3, p=2.61, q=2.92, r=3.23, m=3.54, x=3.85, y=4.16, z=4.47, k=4.78)
SYSTEMS = ('mihxil', 'symja', 'sympy', 'wolfram')
FIELDS = ('real', 'real-algebraic', 'complex', 'algebraic')
# only solutions of which the numbers are smaller than this are compared, if there are infinitely many
WINDOW = 6
PERIODS = [t * u for t in (math.pi, 2 * math.pi, *(2 * math.pi / math.log(n) for n in (2, 3, 5, 10))) for u in (1, 1j)]


def parse(numbers):
    """Also numbers like 2. and 1.5e(-7), which are not JSON"""
    numbers = re.sub(r'(\d)\.(?!\d)', r'\1.0', re.sub(r'e\((-?\d+)\)', r'e\1', numbers))
    return [[complex(*v) for v in solution] for solution in json.loads(numbers)]


def read(path):
    """The answer, its solutions, and those of its solutions with an integer n, for every problem"""
    result, problem = {}, None
    for line in path.read_text(encoding='utf-8').split('\n'):
        start = re.match(r'(?:solve|sys) (.*?)  \(\S+ ms\)$', line)
        if start:
            problem = result[start[1]] = {'answer': ''}
        elif problem is not None:
            kind, _, numbers = line.strip().partition(': ')
            if kind in ('numbers', 'families'):
                try:
                    problem[kind] = parse(numbers)
                except json.JSONDecodeError:
                    # not a number, like $InverseFunction(Sin,1) of Symja: counted as not solved
                    print(path, problem['answer'].strip(), file=sys.stderr)
            else:
                problem['answer'] += line
    return result


def real(function):
    def result(v):
        if isinstance(v, complex):
            raise ValueError('not real')
        return function(v)
    return result


REAL = {n: real(getattr(math, n)) for n in 'exp sin cos tan asin acos atan sinh cosh tanh'.split()} | dict(
    ln=real(math.log), abs=abs, sqrt=real(lambda v: 0. if -1e-5 < v < 0 else math.sqrt(v)))
COMPLEX = {n: getattr(cmath, n) for n in 'exp sin cos tan asin acos atan sinh cosh tanh sqrt'.split()} | dict(
    ln=cmath.log, abs=abs)


def holds(problem, values, is_real):
    """Whether the equations are right, and have a value"""
    for shift in (0,) if is_real else (0, 1e-9j, -1e-9j):  # different sides of a branch cut
        known = {k: v.real if is_real else v + shift for k, v in {**VALUES, **values}.items()}
        try:
            worst = 0
            for equation in problem.split('#')[0].split(';'):
                left, right = (eval(side.strip().replace('^', '**'), {}, {**(REAL if is_real else COMPLEX), **known})
                               for side in equation.split('='))
                if is_real and (isinstance(left, complex) or isinstance(right, complex)):
                    return False
                worst = max(worst, abs(left - right) / (1 + abs(left)))
            if worst < 1e-3:
                return True
        except (ArithmeticError, ValueError):
            return False
    return False


def same(s1, s2):
    return all(abs(a - b) < 1e-3 * (1 + abs(a)) for a, b in zip(s1, s2))


def contains(solutions, solution):
    return any(same(solution, other) for other in solutions)


def covers(solutions, solution, variables):
    """Whether it is one of the solutions, in which variables may have been left free"""
    def matches(other):
        fixed = [(a, b) for a, b, v in zip(other, solution, variables) if abs(a - VALUES[v]) > 1e-9]
        return fixed and same(*zip(*fixed))
    return any(map(matches, solutions))


def periodic(solutions, right):
    """Together with those that are a period further, as far as those are right too"""
    result = list(solutions)
    for solution in solutions:
        for period in PERIODS:
            for steps in itertools.product(range(-2, 3), repeat=len(solution)):
                shifted = [[v + sign * k * period for v, k in zip(solution, steps)] for sign in (1, -1)]
                if len(solution) < 3 and any(steps) and all(map(right, shifted)):
                    result += [[v + n * k * period for v, k in zip(solution, steps)] for n in range(-6, 7)]
    return [s for s in result if right(s)]


def verdicts(problem, answers, is_real, numeric):
    """For every system. Decimals are only an approximation in the answers of the systems in numeric"""
    variables = problem.split('#')[1].split(',') if '#' in problem else ['x']

    def right(solution):
        return holds(problem, dict(zip(variables, solution)), is_real)

    def usable(solution):
        return not is_real or all(abs(v.imag) < 1e-4 * (1 + abs(v)) for v in solution)

    good, found, bad = [], {}, {}
    for system, answer in answers.items():
        if 'numbers' not in answer:
            continue
        finite, families = ([s for s in answer.get(k, []) if usable(s)] for k in ('numbers', 'families'))
        bad[system] = [s for s in finite + families if not right(s)]
        found[system] = [s for s in finite + families if right(s)]
        for solution in found[system]:
            if (not contains(good, solution)
                    and (contains(finite, solution) or all(abs(v) < WINDOW for v in solution))):
                good.append(solution)
    for system, answer in answers.items():
        if system not in found:
            yield 'not solved'
        elif bad[system]:
            yield f'WRONG {len(bad[system])}: {bad[system][0]}'
        else:
            missing = [s for s in good if not covers(found[system], s, variables)]
            one_period = False
            if missing:
                further = periodic(found[system], right)
                one_period = all(contains(further, s) for s in missing)
            if missing and not one_period:
                yield f'MISSING {len(missing)} of {len(good)}: {missing[0]}'
            elif system in numeric and re.search(r'\d\.\d{3}', answer['answer']):  # not 0.5
                yield 'numeric'
            else:
                yield 'ok, one period' if one_period else 'ok'


def main(directory, fields):
    directory = Path(directory)
    for field in fields:
        is_real = field.startswith('real')
        files = {system: directory / system / f'{field}.txt' if system == 'mihxil' else
                 directory / system / ('real.txt' if is_real and system != 'symja' else 'complex.txt')
                 for system in SYSTEMS}
        answers = {system: read(file) for system, file in files.items()}
        score = {}
        # algebraic numbers are exact, though they may be written with decimals, and so is a Root of Mathematica
        numeric = ('symja', 'sympy') if 'algebraic' in field else ('mihxil', 'symja', 'sympy')
        print(f'=== {field}')
        for problem in answers['mihxil']:
            if not is_real and 'abs(' in problem:
                continue  # of which the complex solutions are curves
            kind = 'systems' if '#' in problem else 'equations'
            result = list(verdicts(problem, {s: answers[s].get(problem, {}) for s in SYSTEMS}, is_real, numeric))
            for system, verdict in zip(SYSTEMS, result):
                score.setdefault((kind, system), []).append(verdict)
            if set(result) != {'ok'}:
                print(problem, *(f'{s}: {v}' for s, v in zip(SYSTEMS, result) if v != 'ok'), sep='\n    ')
        for (kind, system), result in sorted(score.items()):
            right = [v for v in result if v.startswith('ok')]
            print(f'{field} {kind} {system}: {len(right)} of {len(result)}'
                  f' ({len(right) - right.count("ok")} with one period)')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2:] or FIELDS)
