package com.ioslauncher.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ioslauncher.app.data.AppRepository
import com.ioslauncher.app.model.AppEntry
import com.ioslauncher.app.model.Folder
import com.ioslauncher.app.model.IconStyle
import com.ioslauncher.app.model.LauncherModel
import com.ioslauncher.app.model.LauncherState

private enum class Page { HOME, LIBRARY }

/**
 * Pantalla principal estilo iOS: cuadrícula 4x6, dock, biblioteca,
 * búsqueda Spotlight, carpetas y gestos (deslizar abajo = buscar).
 * Iconos REDIBUJADOS (squircle + degradado propio + icono original de
 * cada app dentro); nada de recursos de Apple.
 */
@Composable
fun HomeScreen(repository: AppRepository) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(emptyList<AppEntry>()) }
    var state by remember { mutableStateOf(repository.loadState()) }
    var page by remember { mutableStateOf(Page.HOME) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var menuApp by remember { mutableStateOf<AppEntry?>(null) }
    var newFolderName by remember { mutableStateOf("") }
    var folderForNew by remember { mutableStateOf<AppEntry?>(null) }
    var openFolder by remember { mutableStateOf<Folder?>(null) }

    LaunchedEffect(Unit) { apps = repository.loadApps() }

    fun save(next: LauncherState) {
        state = next
        repository.saveState(next)
    }

    // Fondo estilo iOS: degradado propio (azul -> morado -> rosa suave).
    val wallpaper = Brush.verticalGradient(
        listOf(Color(0xFF5B8DEF), Color(0xFFAF52DE), Color(0xFFFF9F0A))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(wallpaper)
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount > 60) searchOpen = true
                }
            }
    ) {
        when {
            searchOpen -> SpotlightSearch(
                apps = apps,
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onClose = { searchOpen = false; searchQuery = "" },
                onLaunch = { repository.launch(it.packageName) },
            )
            page == Page.LIBRARY -> AppLibrary(
                apps = apps,
                onLaunch = { repository.launch(it.packageName) },
                onBack = { page = Page.HOME },
            )
            else -> HomeGrid(
                apps = LauncherModel.homeApps(apps, state),
                folders = state.folders,
                dockApps = LauncherModel.dockApps(apps, state),
                allApps = apps,
                onLaunch = { repository.launch(it.packageName) },
                onLongPress = { menuApp = it },
                onOpenFolder = { openFolder = it },
                onPageDots = { page = Page.LIBRARY },
            )
        }

        // Menú de pulsación larga sobre una app.
        menuApp?.let { app ->
            AppMenuDialog(
                app = app,
                inDock = app.packageName in state.dock,
                onDismiss = { menuApp = null },
                onAddToDock = { save(LauncherModel.addToDock(state, app.packageName)); menuApp = null },
                onRemoveFromDock = { save(LauncherModel.removeFromDock(state, app.packageName)); menuApp = null },
                onNewFolder = { folderForNew = app; menuApp = null },
                onInfo = { context.startActivity(repository.appInfoIntent(app.packageName)); menuApp = null },
                onUninstall = { context.startActivity(repository.uninstallIntent(app.packageName)); menuApp = null },
            )
        }

        // Crear carpeta con la app elegida.
        folderForNew?.let { app ->
            NewFolderDialog(
                name = newFolderName,
                onNameChange = { newFolderName = it },
                onConfirm = {
                    save(LauncherModel.createFolder(state, newFolderName, app.packageName))
                    newFolderName = ""
                    folderForNew = null
                },
                onDismiss = { folderForNew = null; newFolderName = "" },
            )
        }

        // Contenido de una carpeta.
        openFolder?.let { folder ->
            val folderApps = apps.filter { it.packageName in folder.packages }
            AlertDialog(
                onDismissRequest = { openFolder = null },
                title = { Text(folder.name) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (folderApps.isEmpty()) Text("Carpeta vacía")
                        for (a in folderApps) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                IosIcon(app = a, repository = repository, size = 48.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(a.label, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    save(LauncherModel.removeFromFolder(state, folder.name, a.packageName))
                                    openFolder = null
                                }) { Text("Sacar") }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { openFolder = null }) { Text("Cerrar") }
                },
            )
        }
    }
}

@Composable
private fun HomeGrid(
    apps: List<AppEntry>,
    folders: List<Folder>,
    dockApps: List<AppEntry>,
    allApps: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    onOpenFolder: (Folder) -> Unit,
    onPageDots: () -> Unit,
    repository: AppRepository = AppRepository(LocalContext.current),
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(Modifier.height(48.dp))
        // Píldora de búsqueda (abre Spotlight).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.35f))
                .clickable { /* la búsqueda se abre con el gesto o el botón */ }
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) { Text("Buscar", color = Color.White, fontSize = 15.sp) }
        Spacer(Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            // Carpetas primero, luego apps.
            items(folders) { folder ->
                FolderTile(folder = folder, onOpen = { onOpenFolder(folder) })
            }
            items(apps) { app ->
                AppTile(app = app, repository = repository,
                    onLaunch = { onLaunch(app) }, onLongPress = { onLongPress(app) })
            }
        }

        // Indicador de páginas estilo iOS: segunda página = biblioteca.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(7.dp).background(Color.White, RoundedCornerShape(50)))
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.size(7.dp)
                    .background(Color.White.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .clickable { onPageDots() }
            )
        }
        Spacer(Modifier.height(8.dp))

        // Dock estilo iOS (máx. 4 apps).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color.White.copy(alpha = 0.30f))
                .padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (dockApps.isEmpty()) {
                Text("Mantén pulsada una app para añadirla al Dock",
                    color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            for (app in dockApps) {
                AppTile(app = app, repository = repository, showLabel = false,
                    onLaunch = { onLaunch(app) }, onLongPress = { onLongPress(app) })
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AppTile(
    app: AppEntry,
    repository: AppRepository,
    showLabel: Boolean = true,
    onLaunch: () -> Unit,
    onLongPress: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.combinedClickable(onClick = onLaunch, onLongClick = onLongPress),
    ) {
        IosIcon(app = app, repository = repository, size = 60.dp)
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                app.label, color = Color.White, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FolderTile(folder: Folder, onOpen: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onOpen() },
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Color.White.copy(alpha = 0.35f))
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("▦", color = Color.White, fontSize = 22.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(folder.name, color = Color.White, fontSize = 12.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Icono squircle redibujado: degradado propio + icono original de la app dentro. */
@Composable
private fun IosIcon(app: AppEntry, repository: AppRepository, size: androidx.compose.ui.unit.Dp) {
    val (start, end) = IconStyle.gradientFor(app.packageName)
    val drawable = remember(app.packageName) { repository.loadIcon(app.packageName) }
    val bitmap = remember(drawable) { drawable?.toBitmap() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * IconStyle.CORNER_FRACTION))
            .background(Brush.linearGradient(listOf(Color(start), Color(end)))),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = app.label,
                modifier = Modifier.size(size * 0.78f),
            )
        } else {
            Text(
                IconStyle.initialFor(app.label), color = Color.White,
                fontSize = 24.sp, fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun Drawable.toBitmap(): Bitmap {
    val w = intrinsicWidth.takeIf { it > 0 } ?: 96
    val h = intrinsicHeight.takeIf { it > 0 } ?: 96
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, w, h)
    draw(canvas)
    return bmp
}

@Composable
private fun SpotlightSearch(
    apps: List<AppEntry>,
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
) {
    val results = LauncherModel.searchApps(apps, query)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF2F2F7))
            .padding(16.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Buscar apps") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                results.firstOrNull()?.let { onLaunch(it) }
            }),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onClose) { Text("Cancelar") }
        Spacer(Modifier.height(8.dp))
        for (app in results.take(20)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLaunch(app) }
                    .padding(vertical = 8.dp),
            ) {
                IosIcon(app = app, repository = AppRepository(LocalContext.current), size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Text(app.label, fontSize = 16.sp)
            }
        }
        if (results.isEmpty()) Text("Sin resultados para «$query»")
    }
}

@Composable
private fun AppLibrary(
    apps: List<AppEntry>,
    onLaunch: (AppEntry) -> Unit,
    onBack: () -> Unit,
) {
    val groups = LauncherModel.groupByCategory(apps)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF2F2F7))
            .padding(16.dp),
    ) {
        Text("Biblioteca de apps", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onBack) { Text("‹ Volver al inicio") }
        Spacer(Modifier.height(8.dp))
        for ((category, list) in groups) {
            Text(category, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            for (app in list) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLaunch(app) }
                        .padding(vertical = 6.dp),
                ) {
                    IosIcon(app = app, repository = AppRepository(LocalContext.current), size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(app.label, fontSize = 16.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (apps.isEmpty()) Text("No hay apps instaladas.")
    }
}

@Composable
private fun AppMenuDialog(
    app: AppEntry,
    inDock: Boolean,
    onDismiss: () -> Unit,
    onAddToDock: () -> Unit,
    onRemoveFromDock: () -> Unit,
    onNewFolder: () -> Unit,
    onInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.label) },
        text = {
            Column {
                if (inDock) TextButton(onClick = onRemoveFromDock) { Text("Quitar del Dock") }
                else TextButton(onClick = onAddToDock) { Text("Añadir al Dock") }
                TextButton(onClick = onNewFolder) { Text("Crear carpeta con esta app") }
                TextButton(onClick = onInfo) { Text("Información de la app") }
                TextButton(onClick = onUninstall) { Text("Desinstalar") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}

@Composable
private fun NewFolderDialog(
    name: String,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva carpeta") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                placeholder = { Text("Nombre de la carpeta") },
                singleLine = true,
            )
        },
        confirmButton = { Button(onClick = onConfirm) { Text("Crear") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
