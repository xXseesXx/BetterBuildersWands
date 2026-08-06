package portablejim.bbw.patterns.scripted;

/**
 * Exception thrown when a pattern file cannot be loaded or compiled.
 * <p>
 * This exception provides user-friendly error messages for common pattern loading issues such as:
 * <ul>
 * <li>Pattern file not found</li>
 * <li>File read errors (permissions, I/O errors)</li>
 * <li>Script compilation errors (syntax errors)</li>
 * <li>Invalid pattern format</li>
 * </ul>
 * 
 * @see PatternScriptLoader
 * @since 1.0.0
 */
public class PatternLoadException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Create a new pattern load exception with a message.
     * 
     * @param message Error message
     */
    public PatternLoadException(String message) {
        super(message);
    }

    /**
     * Create a new pattern load exception with a message and cause.
     * 
     * @param message Error message
     * @param cause   Underlying cause
     */
    public PatternLoadException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Get a user-friendly error message suitable for display in chat or logs.
     * 
     * @return Formatted error message
     */
    public String getUserMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append("[Better Builder's Wands] Pattern Load Error: ");
        sb.append(getMessage());

        // Include cause information if available
        Throwable cause = getCause();
        if (cause != null) {
            if (cause instanceof ScriptException) {
                ScriptException se = (ScriptException) cause;
                sb.append("\n  Script: ").append(se.getScriptName());
                if (se.getLineNumber() > 0) {
                    sb.append(" (line ").append(se.getLineNumber()).append(")");
                }
                sb.append("\n  ").append(se.getMessage());
            } else {
                sb.append("\n  Details: ").append(cause.getMessage());
            }
        }

        return sb.toString();
    }
}
