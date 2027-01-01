"""Solves the problems of the given files with SymPy. See README.adoc"""
import re
import signal
import sys
import time
import warnings

import sympy as sp

warnings.filterwarnings('ignore')

LIMIT = 10  # seconds of CPU time
POINTS = (-2.3, -1.3, -.9, -.4, .3, .6, 1.7, 2.9)
# values for parameters, and for variables that are left free
VALUES = dict(a=3.37, b=1.68, c=1.99, d=2.3, p=2.61, q=2.92, r=3.23, m=3.54, x=3.85, y=4.16, z=4.47, k=4.78)
FUNCTIONS = dict(ln=sp.log, abs=sp.Abs, **{n: getattr(sp, n) for n in (
    'exp sqrt sin cos tan asin acos atan sinh cosh tanh').split()})


class Timeout(Exception):
    pass


def on_timeout(*_):
    raise Timeout()


signal.signal(signal.SIGVTALRM, on_timeout)


def limited(function):
    """The result of the function, or a string if it fails"""
    signal.setitimer(signal.ITIMER_VIRTUAL, LIMIT)
    try:
        return function()
    except Timeout:
        return 'TIMEOUT'
    except Exception as e:
        return f'FAIL {type(e).__name__}: {str(e)[:110]}'
    finally:
        signal.setitimer(signal.ITIMER_VIRTUAL, 0)


def names(real):
    return {n: sp.Symbol(n, real=True) if real else sp.Symbol(n) for n in VALUES} | FUNCTIONS


def parse(string, known):
    exact = re.sub(r'(?<![\w.])(\d+)(?![\w.])', r'Integer(\1)', string.strip()).replace('^', '**')
    return eval(exact, {'Integer': sp.Integer}, known)


def parse_equation(string, known):
    left, right = string.split('=')
    return parse(left, known) - parse(right, known)


def check_integral(integral, expression, x):
    difference = sp.diff(integral, x) - expression
    result = []
    for point in POINTS:
        try:
            result.append('ok' if abs(sp.N(difference.subs(x, point))) < 1e-6 else f'WRONG at {point}')
        except TypeError:
            result.append('unchecked')
    return ', '.join(result)


def integral(problem):
    known = names(False)
    expression, x = parse(problem, known), known['x']
    result = limited(lambda: sp.integrate(expression, x))
    if isinstance(result, str):
        return result
    if result.has(sp.Integral):
        return f'FAIL {result}'
    return f'{result}   [{limited(lambda: check_integral(result, expression, x))}]'


def equation(problem):
    real, general = names(True), names(False)
    solutions = limited(lambda: sp.solve(parse_equation(problem, real), real['x']))
    return (f'solve: {solutions}\n      solveset: '
            f'{limited(lambda: sp.solveset(parse_equation(problem, general), general["x"], sp.S.Reals))}')


def holds(equations, solution, known):
    values = {known[n]: sp.Float(v) for n, v in VALUES.items()}
    for _ in range(3):  # solutions may be expressed in each other
        for variable, value in solution.items():
            values[variable] = sp.N(sp.sympify(value).subs(values))
    return all(abs(sp.N(e.subs(values))) < 1e-6 for e in equations)


def system(problem):
    known = names(True)
    equations, variables = problem.split('#')
    equations = [parse_equation(e, known) for e in equations.split(';')]
    solutions = limited(lambda: sp.solve(equations, [known[v] for v in variables.split(',')], dict=True))
    if isinstance(solutions, str):
        return solutions
    check = limited(lambda: ', '.join('ok' if holds(equations, s, known) else 'WRONG' for s in solutions))
    return f'{solutions}   [{check}]'


def complex_solutions(problem):
    """Equations and systems over the complex numbers. These are checked by compare_complex.py"""
    known = names(False)
    equations, variables = problem.split('#') if '#' in problem else (problem, 'x')
    equations = [parse_equation(e, known) for e in equations.split(';')]
    variables = [known[v] for v in variables.split(',')]
    # one equation must not be given as a system, because then it finds no CRootOfs
    system_or_equation = equations if len(equations) > 1 else equations[0]
    solutions = limited(lambda: sp.solve(system_or_equation, *variables, dict=True))
    if isinstance(solutions, str):
        return solutions
    numbers = []
    for solution in solutions:
        values = {known[n]: sp.Float(v) for n, v in VALUES.items()}
        for _ in variables:
            values.update({v: sp.N(e.subs(values)) for v, e in solution.items()})
        numbers.append([[complex(values[v]).real, complex(values[v]).imag] for v in variables])
    return f'{solutions}\n      numbers: {numbers}'


def polynomial(count, string):
    terms = (term.split(':') for term in string.split(';'))
    return sp.Poly({tuple(map(int, e.split(','))): int(c) for c, e in terms}, *sp.symbols('x y z t')[:int(count)])


def polynomials(kind, arguments):
    """A calculation, and a function to describe its result"""
    if kind == 'groebner':
        given = [sp.sympify(p.replace('^', '**')) for p in arguments[1].split(';')]
        return (lambda: sp.groebner(given, *sp.symbols(arguments[0]), order='lex'),
                lambda basis: f'{len(basis.exprs)} polynomials')
    first, *other = [polynomial(arguments[0], p) for p in arguments[1:]]
    if kind == 'polygcd':
        return lambda: sp.gcd(first, other[0]), lambda gcd: f'{len(gcd.terms())} terms'
    return lambda: sp.factor_list(first), lambda factors: f'{sum(k for _, k in factors[1])} factors'


def main(files):
    solvers = {
        'simplify': lambda p: limited(lambda: sp.simplify(parse(p, names(True)))),
        'factor': lambda p: limited(lambda: sp.factor(parse(p, names(True)))),
        'diff': lambda p: limited(lambda: sp.diff(parse(p, names(True)), sp.Symbol('x', real=True))),
        'int': integral, 'solve': equation, 'sys': system}
    if files[0] == '--complex':
        files = files[1:]
        solvers.update(solve=complex_solutions, sys=complex_solutions)
    for file in files:
        with open(file, encoding='utf-8') as lines:
            for line in lines:
                if not line.strip() or line.startswith('#'):
                    continue
                kind, problem, *arguments = line.rstrip('\n').split('|')
                if kind in solvers:
                    start = time.process_time()
                    answer = solvers[kind](problem)
                    used = time.process_time() - start
                else:
                    calculation, describe = polynomials(kind, arguments)
                    start = time.process_time()
                    result = limited(calculation)
                    used = time.process_time() - start
                    answer = result if isinstance(result, str) else describe(result)
                print(f'{kind} {problem}  ({used * 1000:.3f} ms)\n      {answer}', flush=True)


if __name__ == '__main__':
    main(sys.argv[1:])
