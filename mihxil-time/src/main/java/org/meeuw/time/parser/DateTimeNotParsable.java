package org.meeuw.time.parser;

import lombok.Getter;

import org.meeuw.math.exceptions.NotParsable;

@Getter
public class DateTimeNotParsable extends NotParsable {
    /**
     * Why it could not be parsed, or {@code null} if it could not even be split into words, see
     * {@link #DateTimeNotParsable(String, TokenMgrException, String)}.
     */
    private final ParseException parseException;

    public DateTimeNotParsable(String message, ParseException parseException, String value) {
        super(message + ":\t" + value, parseException.getCause(), value);
        this.parseException = parseException;
    }

    /**
     * If it could not be split into words: the parser then throws a {@link TokenMgrException}, which is an {@link Error}.
     *
     * @since 1.1
     */
    public DateTimeNotParsable(String message, TokenMgrException tokenMgrException, String value) {
        super(message + ":\t" + value, tokenMgrException, value);
        this.parseException = null;
    }


}
