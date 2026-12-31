package me.geyserextensionists.geyserdisplayentity.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextAlignTest {

    @Test
    void widthSkipsColorCodesAndCountsBold() {
        assertEquals(18, TextAlign.width("abc"));
        assertEquals(18, TextAlign.width("§cabc"));
        assertEquals(6 + 7 + 7, TextAlign.width("a§lbc"));
        assertEquals(2 + 3 + 4, TextAlign.width("il "));
    }

    @Test
    void centerAndSingleLineStayAsIs() {
        assertEquals("ab\nabcdef", TextAlign.align("ab\nabcdef", TextAlign.CENTER));
        assertEquals("hola", TextAlign.align("hola", TextAlign.LEFT));
    }

    @Test
    void padsShortLinesToTheWidest() {
        // "ab" is 12 px, "abcdef" is 36 px: 24 px = 6 spaces
        assertEquals("ab      \nabcdef", TextAlign.align("ab\nabcdef", TextAlign.LEFT));
        assertEquals("      ab\nabcdef", TextAlign.align("ab\nabcdef", TextAlign.RIGHT));
    }
}
