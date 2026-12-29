import org.meeuw.configuration.ConfigurationAspect;
import org.meeuw.math.text.spi.AlgebraicElementFormatProvider;

open module org.meeuw.test.physics {

    requires transitive org.junit.jupiter.api;
    requires transitive org.junit.jupiter.params;
    requires transitive org.junit.jupiter.engine;
    requires transitive net.jqwik.api;
    requires transitive org.assertj.core;
    requires transitive java.logging;

    requires org.meeuw.math;
    requires org.meeuw.math.parser;
    requires lombok;

    requires org.meeuw.math.abstractalgebra.test;
    requires org.meeuw.configuration;
    requires jakarta.validation;
    requires org.hibernate.validator;
    requires org.apache.logging.log4j;
    requires org.meeuw.physics;
    requires org.meeuw.functional;

    uses ConfigurationAspect;
    uses org.meeuw.math.FormulaEvaluator;
    uses AlgebraicElementFormatProvider;
    uses jakarta.validation.spi.ValidationProvider;
}
