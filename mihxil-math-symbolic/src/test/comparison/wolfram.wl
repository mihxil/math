(* Solves the problems that wolfram_comparison.py wrote in the syntax of Mathematica. See README.adoc *)
SetOptions[$Output, PageWidth -> Infinity];
$Messages = {};
limit = 10;
points = {-23/10, -13/10, -9/10, -4/10, 3/10, 6/10, 17/10, 29/10};
(* values for parameters, and for variables that are left free *)
parameters = {a -> 337/100, b -> 168/100, c -> 199/100, d -> 23/10, p -> 261/100, q -> 292/100, r -> 323/100,
  m -> 354/100, k -> 478/100};
variables = {x -> 385/100, y -> 416/100, z -> 447/100};

show[e_] := StringTake[ToString[e, InputForm], UpTo[1000]];
report[kind_, name_, ms_, answer_] := Print[
  kind, " ", name, "  (", ToString[NumberForm[N[ms], {12, 3}]], " ms)\n      ", answer];
limited[f_] := Module[{t, r},
  {t, r} = Timing[TimeConstrained[f[], limit, "TIMEOUT"]]; {1000 t, r}];

(* solutions are checked by filling them in, for one of the values of the integers C[1].. in them *)
holds[equations_, solution_] := AnyTrue[{0, 1, -1}, Function[n, Module[{s = Normal[solution] /. C[_] -> n},
  s = (First[#] -> (Last[#] /. parameters /. variables)) & /@ s;
  TrueQ[Max[Abs[N[(equations /. Equal -> Subtract) /. s /. parameters /. variables, 20]]] < 10^-6]]]];
check[equations_, solutions_] := If[ListQ[solutions],
  TimeConstrained[If[AllTrue[solutions, holds[equations, #] &],
    If[solutions === {}, "NO SOLUTIONS", ToString[Length[solutions]] <> " ok"], "WRONG"],
    limit, "UNCHECKED"],
  "FAIL"];

solve[name_, equation_] := Module[{t, s}, {t, s} = limited[Solve[equation, x, Reals] &];
  report["solve", name, t, show[s] <> "   [" <> check[{equation}, s] <> "]"]];
system[name_, equations_, vars_] := Module[{t, s}, {t, s} = limited[Solve[equations, vars, Reals] &];
  report["sys", name, t, show[s] <> "   [" <> check[equations, s] <> "]" <>
    If[FreeQ[equations, a | b | c | d | p | q | r | m], "",
      "\n      Reduce: " <> show[limited[Reduce[equations, vars] &][[2]]]]]];

(* over the complex numbers. These are checked by compare_complex.py *)
json[number_] := "[" <> StringRiffle[ToString[#, CForm] & /@ {Re[number], Im[number]}, ", "] <> "]";
complex[kind_, name_, equations_, vars_] := Module[{t, s}, {t, s} = limited[Solve[equations, vars] &];
  report[kind, name, t, show[s] <> If[ListQ[s], "\n      numbers: [" <> StringRiffle[
    Function[solution,
      "[" <> StringRiffle[json /@ N[vars //. solution /. parameters /. variables], ", "] <> "]"] /@ s,
    ", "] <> "]", ""]]];

integral[name_, f_] := Module[{t, i}, {t, i} = limited[Integrate[f, x] &];
  report["int", name, t, show[i] <> "   [" <> If[i === "TIMEOUT" || ! FreeQ[i, Integrate], "FAIL",
    StringRiffle[If[TrueQ[Abs[N[D[i, x] - f /. x -> #, 20]] < 10^-6], "ok",
      "WRONG at " <> ToString[N[#]]] & /@ points, ", "]] <> "]"]];
expression[kind_, name_, f_] := Module[{t, e}, {t, e} = limited[Switch[kind,
  "simplify", FullSimplify[f, x \[Element] Reals], "factor", Factor[f], "diff", D[f, x]] &];
  report[kind, name, t, show[e]]];

(* the median of at most 5 runs, without what is cached *)
timed[kind_, name_, f_, describe_] := Module[{t, r, times = {}},
  While[Length[times] < 5 && Total[times] < 1000, ClearSystemCache[]; {t, r} = limited[f]; AppendTo[times, t]];
  report[kind, name, Median[times], If[r === "TIMEOUT", r, describe[r]]]];
terms[e_] := If[NumberQ[e], 1, Length[MonomialList[e]]];
polyfactor[name_, e_] := With[{f = Expand[e]}, timed["polyfactor", name, FactorList[f] &,
  ToString[Total[Select[#, ! NumberQ[First[#]] &][[All, 2]]]] <> " factors" <>
    If[Expand[Times @@ Power @@@ #] === f, "", "   [WRONG]"] &]];
polygcd[name_, e1_, e2_] := With[{f = Expand[e1], g = Expand[e2]},
  timed["polygcd", name, PolynomialGCD[f, g] &, ToString[terms[#]] <> " terms" &]];
groebner[name_, polynomials_, vars_] := timed["groebner", name, GroebnerBasis[polynomials, vars] &,
  ToString[Length[#]] <> " polynomials" &];
