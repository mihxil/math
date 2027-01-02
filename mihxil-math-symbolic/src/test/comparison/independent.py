"""Takes a random sample of the integrals of the "independent test suites" of Rubi, in the syntax of the problems.

    git clone https://github.com/RuleBasedIntegration/MathematicaSyntaxTestSuite.git
    python3 independent.py MathematicaSyntaxTestSuite 200 2028 problems/integrals.txt problems/independent*.txt > new.txt

The arguments are the directory, the size, the seed, and files with problems to leave out. Integrals with parameters, or
with functions that the problems can't have, are left out too. See README.adoc
"""
import random
import re
import sys
from pathlib import Path

FUNCTIONS = dict(Sin='sin', Cos='cos', Tan='tan', ArcSin='asin', ArcCos='acos', ArcTan='atan', Sinh='sinh',
                 Cosh='cosh', Tanh='tanh', Exp='exp', Log='ln', Sqrt='sqrt')
RECIPROCAL = dict(Sec='Cos', Csc='Sin', Cot='Tan', Sech='Cosh', Csch='Sinh', Coth='Tanh')


def split(string):
    """At the commas that are not in brackets"""
    parts, depth = [''], 0
    for character in string:
        depth += (character in '([{') - (character in ')]}')
        if character == ',' and depth == 0:
            parts.append('')
        else:
            parts[-1] += character
    return [part.strip() for part in parts]


def closing(string, start):
    """The index of the bracket that closes the one at start"""
    depth = 0
    for i in range(start, len(string)):
        depth += (string[i] in '([') - (string[i] in ')]')
        if depth == 0:
            return i
    raise ValueError(string)


def convert(e):
    """Sqrt[x]*Sec[x] is sqrt(x)*(1/cos(x)), and None if it can't be written like that"""
    if not {*re.findall(r'([A-Za-z]+)\[', e)} <= {*FUNCTIONS, *RECIPROCAL}:
        return None
    if re.search(r'(?<![A-Za-z])(?!x\b|E\b)[A-Za-z]+\b(?!\[)', e) or re.search(r'Log\[[^\[\]]*,', e):
        return None
    while m := re.search(rf'\b({"|".join(RECIPROCAL)})\[', e):
        end = closing(e, m.end() - 1)
        e = f'{e[:m.start()]}(1/{RECIPROCAL[m[1]]}[{e[m.end():end]}]){e[end + 1:]}'
    while m := re.search(r'\bE\^', e):
        start = m.end()
        if e[start] == '(':
            end = closing(e, start)
            exponent = e[start + 1:end]
        else:
            function = re.match(r'[A-Za-z]+\[', e[start:])
            end = closing(e, start + function.end() - 1) if function else (
                start + re.match(r'-?\w+', e[start:]).end() - 1)
            exponent = e[start:end + 1]
        e = f'{e[:m.start()]}Exp[{exponent}]{e[end + 1:]}'
    if re.search(r'\bE\b', e):
        return None
    for name, function in FUNCTIONS.items():
        e = re.sub(rf'\b{name}\[', function + '(', e)
    return e.replace(']', ')').replace(' ', '')


def problems(directory):
    for file in sorted(Path(directory).glob('0 Independent test suites/*.m')):
        for line in file.read_text(encoding='utf-8', errors='replace').split('\n'):
            if line.startswith('{'):
                integrand, variable, *_ = split(line.strip().rstrip(',')[1:-1])
                converted = convert(integrand) if variable == 'x' else None
                if converted:
                    yield converted


def main(directory, size, seed, *known):
    skip = {line.strip().replace(' ', '') for file in known for line in open(file, encoding='utf-8')}
    usable = [p for p in dict.fromkeys(problems(directory)) if f'int|{p}' not in skip]
    print(len(usable), 'usable', file=sys.stderr)
    for problem in random.Random(int(seed)).sample(usable, int(size)):
        print(f'int|{problem}')


if __name__ == '__main__':
    main(*sys.argv[1:])
