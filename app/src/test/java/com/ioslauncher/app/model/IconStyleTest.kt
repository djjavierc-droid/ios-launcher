package com.ioslauncher.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IconStyleTest {

    @Test fun `mismo paquete mismo degradado`() {
        assertEquals(
            IconStyle.gradientFor("com.ejemplo.app"),
            IconStyle.gradientFor("com.ejemplo.app"),
        )
    }

    @Test fun `degradado dentro de la paleta`() {
        val g = IconStyle.gradientFor("com.cualquier.paquete")
        assertTrue(g in IconStyle.PALETTE)
    }

    @Test fun `inicial primera letra en mayuscula`() {
        assertEquals("W", IconStyle.initialFor("whatsapp"))
        assertEquals("•", IconStyle.initialFor("   "))
    }

    @Test fun `radio squircle 22 por ciento`() {
        assertEquals(22f, IconStyle.cornerRadiusPx(100f), 0.001f)
    }
}
