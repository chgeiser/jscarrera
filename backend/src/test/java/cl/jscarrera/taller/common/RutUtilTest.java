package cl.jscarrera.taller.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class RutUtilTest {
    @Test
    void normalizesValidRut() {
        assertEquals("12345678-5", RutUtil.normalize("12.345.678-5"));
    }

    @Test
    void rejectsInvalidCheckDigit() {
        assertNull(RutUtil.normalize("12.345.678-9"));
    }
}