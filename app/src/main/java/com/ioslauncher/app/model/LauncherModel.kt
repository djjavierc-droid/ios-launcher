package com.ioslauncher.app.model

/**
 * Modelo puro del launcher (sin Android): toda la lógica de inicio,
 * búsqueda, biblioteca y carpetas vive aquí y se prueba en la JVM.
 *
 * Una app instalada.
 */
data class AppEntry(
    val packageName: String,
    val label: String,
    /** Categoría del sistema (ApplicationInfo.category) o -1 si no hay. */
    val category: Int = -1,
)

/** Una carpeta creada por el usuario en la pantalla de inicio. */
data class Folder(
    val name: String,
    val packages: List<String> = emptyList(),
)

/** Estado persistente del launcher: dock + carpetas. */
data class LauncherState(
    /** Paquetes fijados en el dock, en orden (máx. [MAX_DOCK]). */
    val dock: List<String> = emptyList(),
    val folders: List<Folder> = emptyList(),
) {
    companion object {
        const val MAX_DOCK = 4
        const val MAX_FOLDER_NAME = 20
    }
}

object LauncherModel {

    /** Ordena apps por nombre (ignorando mayúsculas y tildes), como la biblioteca iOS. */
    fun sortApps(apps: List<AppEntry>): List<AppEntry> =
        apps.sortedWith(compareBy { normalize(it.label) })

    /**
     * Búsqueda estilo Spotlight: coincide si la consulta aparece en el
     * nombre o en el paquete, sin distinguir mayúsculas ni tildes.
     * Consulta vacía -> todas las apps ordenadas.
     */
    fun searchApps(apps: List<AppEntry>, query: String): List<AppEntry> {
        val q = normalize(query)
        if (q.isBlank()) return sortApps(apps)
        return sortApps(apps).filter {
            normalize(it.label).contains(q) || normalize(it.packageName).contains(q)
        }
    }

    /** Quita tildes y pasa a minúsculas para comparar. */
    fun normalize(text: String): String {
        val sinTildes = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return sinTildes.lowercase()
    }

    /**
     * Biblioteca de apps: agrupa por categoría del sistema; las apps sin
     * categoría caen en "Otras". Cada grupo va ordenado por nombre.
     */
    fun groupByCategory(apps: List<AppEntry>): Map<String, List<AppEntry>> {
        val grupos = LinkedHashMap<String, MutableList<AppEntry>>()
        for (app in sortApps(apps)) {
            val nombre = categoryName(app.category)
            grupos.getOrPut(nombre) { mutableListOf() }.add(app)
        }
        // "Otras" siempre al final, como en la biblioteca de iOS.
        val ordenadas = LinkedHashMap<String, List<AppEntry>>()
        for ((k, v) in grupos) if (k != "Otras") ordenadas[k] = v
        grupos["Otras"]?.let { ordenadas["Otras"] = it }
        return ordenadas
    }

    /** Nombre en español de cada categoría de ApplicationInfo. */
    fun categoryName(category: Int): String = when (category) {
        0 -> "Juegos"       // CATEGORY_GAME
        1 -> "Audio"        // CATEGORY_AUDIO
        2 -> "Vídeo"        // CATEGORY_VIDEO
        3 -> "Imagen"       // CATEGORY_IMAGE
        4 -> "Social"       // CATEGORY_SOCIAL
        5 -> "Noticias"     // CATEGORY_NEWS
        6 -> "Mapas"        // CATEGORY_MAPS
        7 -> "Productividad" // CATEGORY_PRODUCTIVITY
        else -> "Otras"
    }

    /** Apps de la pantalla de inicio: todas menos las que están en el dock o en carpetas. */
    fun homeApps(apps: List<AppEntry>, state: LauncherState): List<AppEntry> {
        val ocultos = state.dock.toSet() +
            state.folders.flatMap { it.packages }.toSet()
        return sortApps(apps).filter { it.packageName !in ocultos }
    }

    /** Apps del dock, en orden, solo las que siguen instaladas. */
    fun dockApps(apps: List<AppEntry>, state: LauncherState): List<AppEntry> {
        val porPaquete = apps.associateBy { it.packageName }
        return state.dock.mapNotNull { porPaquete[it] }
    }

    /** Añade una app al dock (máx. 4); si ya está, no duplica. */
    fun addToDock(state: LauncherState, packageName: String): LauncherState {
        if (packageName in state.dock) return state
        if (state.dock.size >= LauncherState.MAX_DOCK) return state
        return state.copy(dock = state.dock + packageName)
    }

    fun removeFromDock(state: LauncherState, packageName: String): LauncherState =
        state.copy(dock = state.dock - packageName)

    /** Crea una carpeta con una app dentro. Nombre vacío -> "Carpeta". */
    fun createFolder(state: LauncherState, name: String, firstPackage: String): LauncherState {
        val limpio = name.trim().take(LauncherState.MAX_FOLDER_NAME).ifBlank { "Carpeta" }
        val sinDuplicados = state.copy(
            folders = state.folders.map {
                it.copy(packages = it.packages - firstPackage)
            },
            dock = state.dock - firstPackage,
        )
        return sinDuplicados.copy(
            folders = sinDuplicados.folders + Folder(limpio, listOf(firstPackage))
        )
    }

    fun addToFolder(state: LauncherState, folderName: String, packageName: String): LauncherState {
        val folders = state.folders.map { folder ->
            when {
                folder.name == folderName && packageName !in folder.packages ->
                    folder.copy(packages = folder.packages + packageName)
                folder.name == folderName -> folder
                else -> folder.copy(packages = folder.packages - packageName)
            }
        }
        return state.copy(folders = folders, dock = state.dock - packageName)
    }

    fun removeFromFolder(state: LauncherState, folderName: String, packageName: String): LauncherState {
        val folders = state.folders.mapNotNull { folder ->
            if (folder.name != folderName) folder
            else {
                val resto = folder.packages - packageName
                if (resto.isEmpty()) null else folder.copy(packages = resto)
            }
        }
        return state.copy(folders = folders)
    }

    fun renameFolder(state: LauncherState, oldName: String, newName: String): LauncherState {
        val limpio = newName.trim().take(LauncherState.MAX_FOLDER_NAME)
        if (limpio.isBlank()) return state
        if (state.folders.any { it.name == limpio && it.name != oldName }) return state
        return state.copy(
            folders = state.folders.map {
                if (it.name == oldName) it.copy(name = limpio) else it
            }
        )
    }
}
