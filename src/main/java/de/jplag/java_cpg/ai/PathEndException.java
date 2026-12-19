package de.jplag.java_cpg.ai;

/**
 * Thrown by the interpreter where the current path ends: after a return, a throw, a break or a call that never returns.
 * The state of the path was handed to its target before.
 */
final class PathEndException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    static final PathEndException INSTANCE = new PathEndException();

    private PathEndException() {
        super("the path ends", null, false, false);
    }

}
