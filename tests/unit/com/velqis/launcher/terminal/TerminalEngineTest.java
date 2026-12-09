package com.velqis.launcher.terminal;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class TerminalEngineTest {

    @Test
    public void recognisesCommands() {
        assertTrue(TerminalEngine.isCommand("help"));
        assertTrue(TerminalEngine.isCommand("  BATTERY  "));
        assertTrue(TerminalEngine.isCommand("open chrome"));
        assertTrue(TerminalEngine.isCommand("search calc"));
    }

    @Test
    public void quickScriptsAcceptShellStyleNames() {
        assertTrue(TerminalEngine.isCommand("./focus.sh"));
        assertTrue(TerminalEngine.isCommand("./Recon.sh"));
        assertTrue(TerminalEngine.isCommand("shield"));
    }

    @Test
    public void rejectsNonCommands() {
        assertFalse(TerminalEngine.isCommand(""));
        assertFalse(TerminalEngine.isCommand("   "));
        assertFalse(TerminalEngine.isCommand(null));
        assertFalse(TerminalEngine.isCommand("chrome"));
        assertFalse(TerminalEngine.isCommand("2+2"));
        assertFalse(TerminalEngine.isCommand("rm -rf /"));
    }

    @Test
    public void suggestsCloseCommands() {
        List<String> s = TerminalEngine.suggest("batery");
        assertTrue(s.contains("battery"));
        assertTrue(TerminalEngine.suggest("sett").contains("settings"));
        assertEquals(0, TerminalEngine.suggest("zzzzzzzz").size());
    }
}
