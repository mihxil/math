# Runs the problems of the comparison, see README.adoc. The results are written to target/comparison of the module.
MODULE   = ../../..
OUT      = $(MODULE)/target/comparison
PROBLEMS = integrals independent other polynomials groebner
# the fields of mihxil-math. The others only distinguish real and complex, and Symja not even that
FIELDS   = real complex real-algebraic algebraic
PYTHON   ?= python3
WOLFRAM  ?= wolframscript
JBANG    ?= jbang

# the classes of this checkout first, so a stale snapshot in the local repository is not used
CLASSES  = $(MODULE)/target/classes:$(MODULE)/../mihxil-algebra/target/classes:$(MODULE)/../mihxil-math-parser/target/classes:$(MODULE)/../mihxil-math/target/classes:$(MODULE)/../mihxil-configuration/target/classes

.DELETE_ON_ERROR:
.PHONY: help mihxil sympy wolfram symja compare
help: ## Show this help.
	@grep -E '^[a-z]+:.*## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "%-10s %s\n", $$1, $$2}'

mihxil: $(PROBLEMS:%=$(OUT)/mihxil/%.txt) $(FIELDS:%=$(OUT)/mihxil/%.txt) ## mihxil-math itself, as it is compiled now
sympy: $(PROBLEMS:%=$(OUT)/sympy/%.txt) $(OUT)/sympy/real.txt $(OUT)/sympy/complex.txt ## SymPy, needs PYTHON with sympy
wolfram: $(PROBLEMS:%=$(OUT)/wolfram/%.txt) $(OUT)/wolfram/real.txt $(OUT)/wolfram/complex.txt ## Mathematica, needs an activated Wolfram Engine
symja: $(PROBLEMS:%=$(OUT)/symja/%.txt) $(OUT)/symja/complex.txt ## Symja, needs jbang

compare: ## Compare the solutions of equations and systems of all systems
	$(PYTHON) compare.py $(OUT)

$(OUT)/all.txt: problems/equations.txt problems/systems.txt
	@mkdir -p $(@D)
	cat $^ > $@

# those with nothing but polynomials, fractions and roots, because the algebraic numbers don't have other functions
TRANSCENDENTAL = (exp|ln|sinh?|cosh?|tanh?|abs)\(|\^[a-z]|\^\([^)]*[a-z]
$(OUT)/all-algebraic.txt: $(OUT)/all.txt
	grep -Ev '$(TRANSCENDENTAL)' $< > $@

MIHXIL = java -Xmx2g -cp "$(OUT)/classes:$(CLASSES):$$(cat $(OUT)/classpath)" org.meeuw.math.symbolic.MihxilComparison

$(OUT)/mihxil/real.txt $(OUT)/mihxil/complex.txt: $(OUT)/mihxil/%.txt: $(OUT)/all.txt $(OUT)/classes FORCE
	@mkdir -p $(@D)
	$(MIHXIL) --field $* $< > $@

$(OUT)/mihxil/real-algebraic.txt $(OUT)/mihxil/algebraic.txt: $(OUT)/mihxil/%.txt: $(OUT)/all-algebraic.txt $(OUT)/classes FORCE
	@mkdir -p $(@D)
	$(MIHXIL) --field $* $< > $@

$(OUT)/sympy/real.txt $(OUT)/sympy/complex.txt: $(OUT)/sympy/%.txt: $(OUT)/all.txt sympy_comparison.py
	@mkdir -p $(@D)
	$(PYTHON) sympy_comparison.py --field $* $< > $@

$(OUT)/wolfram/real.txt $(OUT)/wolfram/complex.txt: $(OUT)/wolfram/%.txt: $(OUT)/all.txt wolfram_comparison.py wolfram.wl
	@mkdir -p $(@D)
	$(PYTHON) wolfram_comparison.py --field $* $< > $(@:.txt=.wl)
	$(WOLFRAM) -file $(@:.txt=.wl) > $@

$(OUT)/symja/complex.txt: $(OUT)/all.txt $(OUT)/symja/built
	$(JBANG) SymjaComparison.java $< > $@

$(OUT)/classpath: $(MODULE)/pom.xml
	@mkdir -p $(@D)
	mvn -q -f $(MODULE)/pom.xml dependency:build-classpath -Dmdep.outputFile=$(abspath $@)
	mvn -q -f $(MODULE)/../mihxil-math/pom.xml dependency:build-classpath -Dmdep.outputFile=$(abspath $@).optional
	(tr -d '\n' < $@; echo ":$$(cat $@.optional)") > $@.all && mv $@.all $@ # also big-math

# always again, because the classes of mihxil-math may have changed
.PHONY: FORCE
$(OUT)/classes: MihxilComparison.java $(OUT)/classpath FORCE
	javac -nowarn -d $@ -cp "$(CLASSES):$$(cat $(OUT)/classpath)" $<

$(OUT)/mihxil/%.txt: problems/%.txt $(OUT)/classes FORCE
	@mkdir -p $(@D)
	$(MIHXIL) $< > $@

$(OUT)/sympy/%.txt: problems/%.txt sympy_comparison.py
	@mkdir -p $(@D)
	$(PYTHON) sympy_comparison.py $< > $@

$(OUT)/wolfram/%.txt: problems/%.txt wolfram_comparison.py wolfram.wl
	@mkdir -p $(@D)
	$(PYTHON) wolfram_comparison.py $< > $(@:.txt=.wl)
	$(WOLFRAM) -file $(@:.txt=.wl) > $@

# built once, because jbang can't build the same script twice at the same time
$(OUT)/symja/built: SymjaComparison.java
	@mkdir -p $(@D)
	$(JBANG) build $<
	@touch $@

$(OUT)/symja/%.txt: problems/%.txt $(OUT)/symja/built
	$(JBANG) SymjaComparison.java $< > $@
