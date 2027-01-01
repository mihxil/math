"""Writes the problems of the given files in the syntax of Mathematica, as a script. See README.adoc"""
import json
import os
import re
import sys

FUNCTIONS = dict(sin='Sin', cos='Cos', tan='Tan', asin='ArcSin', acos='ArcCos', atan='ArcTan', sinh='Sinh', cosh='Cosh',
                 tanh='Tanh', exp='Exp', ln='Log', sqrt='Sqrt', abs='Abs')

COMPLEX = sys.argv[1] == '--complex'
FILES = sys.argv[2:] if COMPLEX else sys.argv[1:]


def wolfram(expression):
    """sin(x) = 1 is Sin[x] == 1"""
    result, closing, i = '', [], 0
    while i < len(expression):
        function = re.match(r'([a-z]+)\(', expression[i:])
        if function and function[1] in FUNCTIONS:
            result += FUNCTIONS[function[1]] + '['
            closing.append(']')
            i += len(function[0])
            continue
        character = expression[i]
        if character == '(':
            closing.append(')')
        elif character == ')':
            character = closing.pop()
        result += character
        i += 1
    return result.replace('=', '==')


def polynomial(string):
    terms = (term.split(':') for term in string.split(';'))
    return ' + '.join(f'({c})' + ''.join(f' {v}^{n}' for v, n in zip('xyzt', e.split(','))) for c, e in terms)


def command(kind, problem, *arguments):
    name = json.dumps(problem, ensure_ascii=False)
    if COMPLEX:
        equations, variables = problem.split('#') if kind == 'sys' else (problem, 'x')
        return f'complex["{kind}", {name}, {{{", ".join(map(wolfram, equations.split(";")))}}}, {{{variables}}}]'
    match kind:
        case 'solve':
            return f'solve[{name}, {wolfram(problem)}]'
        case 'int':
            return f'integral[{name}, {wolfram(problem)}]'
        case 'sys':
            equations, variables = problem.split('#')
            return f'system[{name}, {{{", ".join(map(wolfram, equations.split(";")))}}}, {{{variables}}}]'
        case 'groebner':
            return f'groebner[{name}, {{{arguments[1].replace(";", ", ")}}}, {{{arguments[0]}}}]'
        case 'polyfactor' | 'polygcd':
            return f'{kind}[{name}, {", ".join(map(polynomial, arguments[1:]))}]'
        case _:
            return f'expression["{kind}", {name}, {wolfram(problem)}]'


print(f'Get[{json.dumps(os.path.join(os.path.dirname(os.path.abspath(__file__)), "wolfram.wl"))}];')
for file in FILES:
    with open(file, encoding='utf-8') as lines:
        for line in lines:
            if line.strip() and not line.startswith('#'):
                print(command(*line.rstrip('\n').split('|')) + ';')
