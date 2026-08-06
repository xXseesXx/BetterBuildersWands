package portablejim.bbw.patterns.scripted;

import org.luaj.vm2.LuaError;

/**
 * Exception thrown during script compilation or execution. Provides script name and line number information for better
 * error reporting.
 */
public class ScriptException extends Exception {

    private final String scriptName;
    private final int lineNumber;

    /**
     * Create a script exception with a message.
     * 
     * @param scriptName Name of the script that failed
     * @param message    Error message
     */
    public ScriptException(String scriptName, String message) {
        super(message);
        this.scriptName = scriptName;
        this.lineNumber = -1;
    }

    /**
     * Create a script exception wrapping a LuaError. Attempts to extract line number from the Lua error message.
     * 
     * @param scriptName Name of the script that failed
     * @param message    Error message
     * @param cause      The underlying LuaError
     */
    public ScriptException(String scriptName, String message, LuaError cause) {
        super(message, cause);
        this.scriptName = scriptName;
        this.lineNumber = extractLineNumber(cause);
    }

    /**
     * Extract line number from LuaError message. LuaJ typically formats errors as "scriptname:line: message"
     * 
     * @param error The LuaError to parse
     * @return Line number, or -1 if not found
     */
    private int extractLineNumber(LuaError error) {
        String msg = error.getMessage();
        if (msg != null && msg.contains(":")) {
            String[] parts = msg.split(":");
            if (parts.length >= 2) {
                try {
                    return Integer.parseInt(parts[1].trim());
                } catch (NumberFormatException e) {
                    return -1;
                }
            }
        }
        return -1;
    }

    /**
     * Get the name of the script that caused the error.
     * 
     * @return Script name
     */
    public String getScriptName() {
        return scriptName;
    }

    /**
     * Get the line number where the error occurred.
     * 
     * @return Line number, or -1 if unknown
     */
    public int getLineNumber() {
        return lineNumber;
    }

    @Override
    public String getMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append("Script error in '").append(scriptName).append("'");
        if (lineNumber > 0) {
            sb.append(" at line ").append(lineNumber);
        }
        sb.append(": ").append(super.getMessage());
        return sb.toString();
    }
}
