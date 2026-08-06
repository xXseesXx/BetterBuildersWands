package portablejim.bbw.patterns.scripted;

import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

/**
 * Counts Lua instructions and enforces execution timeout.
 * 
 * This class is used as a debug hook that gets called periodically during script execution to prevent infinite loops
 * and enforce maximum execution time limits.
 * 
 * Thread Safety: Uses ThreadLocal to track execution context per thread.
 */
public class InstructionCounter extends VarArgFunction {

    // Maximum number of instructions before force-stopping
    private static final int MAX_INSTRUCTIONS = 1_000_000; // 1M instructions

    // Maximum execution time in milliseconds
    private static final long MAX_TIME_MS = 5; // 5ms timeout

    // Check timeout every N instructions (performance optimization)
    private static final int CHECK_INTERVAL = 1000;

    // Thread-local execution context
    private static final ThreadLocal<ExecutionContext> context = new ThreadLocal<>();

    /**
     * Execution context for tracking script execution state.
     */
    public static class ExecutionContext {

        long startTime;
        int instructionCount;
        boolean timedOut;

        public void reset() {
            startTime = System.nanoTime();
            instructionCount = 0;
            timedOut = false;
        }
    }

    /**
     * Begin tracking execution for the current thread. Must be called before executing a script.
     */
    public static void beginExecution() {
        ExecutionContext ctx = context.get();
        if (ctx == null) {
            ctx = new ExecutionContext();
            context.set(ctx);
        }
        ctx.reset();
    }

    /**
     * End tracking execution for the current thread. Should be called in a finally block after script execution.
     */
    public static void endExecution() {
        ExecutionContext ctx = context.get();
        if (ctx != null) {
            ctx.reset();
        }
    }

    /**
     * Check if the current execution has timed out.
     * 
     * @return true if timed out, false otherwise
     */
    public static boolean hasTimedOut() {
        ExecutionContext ctx = context.get();
        return ctx != null && ctx.timedOut;
    }

    /**
     * Called by LuaJ debug hook during script execution. This method is invoked periodically to check for timeout and
     * instruction limits.
     */
    @Override
    public Varargs invoke(Varargs args) {
        ExecutionContext ctx = context.get();
        if (ctx == null) {
            // No execution context - shouldn't happen but fail safe
            return LuaValue.NIL;
        }

        // Increment instruction count
        ctx.instructionCount++;

        // Check instruction limit
        if (ctx.instructionCount > MAX_INSTRUCTIONS) {
            throw new LuaError(
                    "Instruction limit exceeded (" + MAX_INSTRUCTIONS
                            + " instructions). "
                            + "Simplify your pattern script.");
        }

        // Check timeout every CHECK_INTERVAL instructions (performance optimization)
        if (ctx.instructionCount % CHECK_INTERVAL == 0) {
            long elapsed = System.nanoTime() - ctx.startTime;
            long elapsedMs = elapsed / 1_000_000;

            if (elapsedMs > MAX_TIME_MS) {
                ctx.timedOut = true;
                throw new LuaError(
                        "Execution timeout (" + elapsedMs
                                + "ms exceeded "
                                + MAX_TIME_MS
                                + "ms limit). Simplify your calculations or reduce loop iterations.");
            }
        }

        return LuaValue.NIL;
    }
}
