package de.jplag.java_cpg.ai.variables.values.numbers;

/**
 * A value of Java type long, in any number domain.
 * @author ujiqk
 * @version 1.0
 */
public interface ILongNumber extends INumberValue {

    /**
     * {@link #getValue()} loses precision above 2^53: use this method for the exact value.
     * @return the exact value. Only call if information is true.
     */
    long getLongValue();

}
