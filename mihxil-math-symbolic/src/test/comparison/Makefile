# Runs the problems of the comparison, see README.adoc. The results are written to target/comparison of the module.
MODULE   = ../../..
OUT      = $(MODULE)/target/comparison
PROBLEMS = equations systems integrals other polynomials groebner
PYTHON   ?= python3
WOLFRAM  ?= wolframscript
JBANG    ?= jbang

# the classes of this checkout first, so a stale snapshot in the local repository is not used
CLASSES  = $(MODULE)/target/classes:$(MODULE)/../mihxil-algebra/target/classes:$(MODULE)/../mihxil-math-parser/target/classes:$(MODULE)/../mihxil-math/target/classes:$(MODULE)/../mihxil-configuration/target/classes

.DELETE_ON_ERROR:
.PHONY: help mihxil sympy wolfram symja
help: ## Show this help.
	@grep -E '^[a-z]+:.*?## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "%-10s %s\n", $$1, $$2}'

mihxil: $(PROBLEMS:%=$(OUT)/mihxil/%.txt) ## mihxil-math itself, as it is compiled now
sympy: $(PROBLEMS:%=$(OUT)/sympy/%.txt) ## SymPy, needs PYTHON with sympy
wolfram: $(PROBLEMS:%=$(OUT)/wolfram/%.txt) ## Mathematica, needs an activated Wolfram Engine
symja: $(PROBLEMS:%=$(OUT)/symja/%.txt) ## Symja, needs jbang

$(OUT)/classpath: $(MODULE)/pom.xml
	@mkdir -p $(@D)
	mvn -q -f $(MODULE)/pom.xml dependency:build-classpath -Dmdep.outputFile=$(abspath $@)

# always again, because the classes of mihxil-math may have changed
.PHONY: FORCE
$(OUT)/classes: MihxilComparison.java $(OUT)/classpath FORCE
	javac -nowarn -d $@ -cp "$(CLASSES):$$(cat $(OUT)/classpath)" $<

$(OUT)/mihxil/%.txt: problems/%.txt $(OUT)/classes FORCE
	@mkdir -p $(@D)
	java -Xmx2g -cp "$(OUT)/classes:$(CLASSES):$$(cat $(OUT)/classpath)" org.meeuw.math.symbolic.MihxilComparison $< > $@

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
