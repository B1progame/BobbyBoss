package dev.bobbyboss.core.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CommandCaseTest {
    @Test
    void anyCapitalisationReachesTheCommand() {
        assertEquals("/bobby", CommandCase.fix("/Bobby"));
        assertEquals("/bobby Admin", CommandCase.fix("/BOBBY Admin"));
        assertEquals("/bobbyboss:bobby", CommandCase.fix("/BobbyBoss:Bobby"));
        assertEquals("/Bobbycar", CommandCase.fix("/Bobbycar"));
        assertEquals("/msg Bobby hi", CommandCase.fix("/msg Bobby hi"));
    }
}
