package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 验证扩充命令时，帮助与分派始终使用相同的注册表。 */
class CommandRegistryTest {
    private final CommandRegistry registry = new CommandRegistry();
    private int calls;

    @Test
    void registeringOnceAddsHelpAndDispatchTogether() {
        registry.register("count", command -> {
            calls++;
            return CommandResult.reply(command.getSecondWord());
        });
        assertEquals("count", registry.names());
        assertEquals("apple", registry.dispatch(new Command("count", "apple")).message());
        assertFalse(registry.dispatch(new Command("missing", null)).quit());
        assertEquals(1, calls);
    }

    @Test
    void duplicateDoesNotReplaceOriginalHandler() {
        registry.register("go", c -> CommandResult.reply("first"));
        assertThrows(IllegalArgumentException.class,
                () -> registry.register("go", c -> CommandResult.reply("second")));
        assertEquals("first", registry.dispatch(new Command("go", null)).message());
        assertEquals("go", registry.names());
    }

    @Test
    void helpUsesInsertionOrderAndIsLocalToOneSession() {
        registry.register("quit", c -> new CommandResult("bye", true));
        registry.register("go", c -> CommandResult.reply("go"));
        assertEquals("quit  go", registry.names());
        assertEquals("", new CommandRegistry().names());
    }

    @Test
    void rejectsMultiwordNames() {
        assertThrows(IllegalArgumentException.class,
                () -> registry.register("go east", c -> CommandResult.reply("ok")));
        assertEquals("", registry.names());
    }
}
