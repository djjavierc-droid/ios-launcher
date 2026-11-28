package com.ioslauncher.app.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherModelTest {

    private val apps = listOf(
        AppEntry("com.ejemplo.zeta", "Zeta", 4),
        AppEntry("com.ejemplo.alfa", "Álfa", 0),
        AppEntry("com.ejemplo.mapa", "Mapas", 6),
        AppEntry("com.ejemplo.sin", "Sin categoría", -1),
    )

    @Test fun `ordena por nombre ignorando tildes y mayusculas`() {
        val orden = LauncherModel.sortApps(apps).map { it.label }
        assertEquals(listOf("Álfa", "Mapas", "Sin categoría", "Zeta"), orden)
    }

    @Test fun `busqueda sin tildes encuentra con tildes`() {
        val r = LauncherModel.searchApps(apps, "alfa")
        assertEquals(listOf("Álfa"), r.map { it.label })
    }

    @Test fun `busqueda vacia devuelve todo ordenado`() {
        assertEquals(4, LauncherModel.searchApps(apps, "  ").size)
    }

    @Test fun `busqueda por paquete`() {
        val r = LauncherModel.searchApps(apps, "ejemplo.mapa")
        assertEquals(listOf("Mapas"), r.map { it.label })
    }

    @Test fun `biblioteca agrupa por categoria y Otras al final`() {
        val grupos = LauncherModel.groupByCategory(apps)
        assertEquals(listOf("Juegos", "Mapas", "Social", "Otras"), grupos.keys.toList())
        assertEquals(listOf("Zeta"), grupos["Social"]!!.map { it.label })
    }

    @Test fun `dock maximo 4 y sin duplicados`() {
        var s = LauncherState()
        for (p in listOf("a", "b", "c", "d", "e")) s = LauncherModel.addToDock(s, p)
        assertEquals(listOf("a", "b", "c", "d"), s.dock)
        s = LauncherModel.addToDock(s, "a")
        assertEquals(4, s.dock.size)
    }

    @Test fun `homeApps oculta dock y carpetas`() {
        val s = LauncherState(
            dock = listOf("com.ejemplo.zeta"),
            folders = listOf(Folder("Util", listOf("com.ejemplo.mapa"))),
        )
        val home = LauncherModel.homeApps(apps, s).map { it.packageName }
        assertEquals(listOf("com.ejemplo.alfa", "com.ejemplo.sin"), home)
    }

    @Test fun `crear carpeta saca la app del dock y no duplica`() {
        var s = LauncherState(dock = listOf("com.ejemplo.zeta"))
        s = LauncherModel.createFolder(s, "  ", "com.ejemplo.zeta")
        assertEquals(emptyList<String>(), s.dock)
        assertEquals("Carpeta", s.folders.single().name)
        assertEquals(listOf("com.ejemplo.zeta"), s.folders.single().packages)
    }

    @Test fun `sacar ultima app de carpeta elimina la carpeta`() {
        var s = LauncherState(folders = listOf(Folder("F", listOf("x"))))
        s = LauncherModel.removeFromFolder(s, "F", "x")
        assertTrue(s.folders.isEmpty())
    }

    @Test fun `renombrar rechaza vacio y duplicado`() {
        val s = LauncherState(folders = listOf(Folder("A"), Folder("B")))
        assertEquals(s, LauncherModel.renameFolder(s, "A", "  "))
        assertEquals(s, LauncherModel.renameFolder(s, "A", "B"))
        assertEquals("C", LauncherModel.renameFolder(s, "A", "C").folders[0].name)
    }
}
