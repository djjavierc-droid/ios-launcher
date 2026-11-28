package com.ioslauncher.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import com.ioslauncher.app.model.AppEntry
import com.ioslauncher.app.model.Folder
import com.ioslauncher.app.model.LauncherState
import org.json.JSONArray
import org.json.JSONObject

/**
 * Acceso a las apps instaladas y persistencia del estado del launcher.
 * La lista se obtiene con queryIntentActivities (MAIN + LAUNCHER):
 * no necesita QUERY_ALL_PACKAGES ni ningún permiso especial.
 */
class AppRepository(private val context: Context) {

    fun loadApps(): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolve = pm.queryIntentActivities(intent, 0)
        return resolve.mapNotNull { info ->
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName) null // el propio launcher no se lista
            else AppEntry(
                packageName = pkg,
                label = info.loadLabel(pm)?.toString() ?: pkg,
                category = try {
                    pm.getApplicationInfo(pkg, 0).category
                } catch (_: PackageManager.NameNotFoundException) {
                    ApplicationInfo.CATEGORY_UNDEFINED
                },
            )
        }.sortedBy { it.label.lowercase() }
    }

    /** Icono original de cada app (el de la app, no de Apple), para dibujarlo dentro del squircle. */
    fun loadIcon(packageName: String): Drawable? = try {
        context.packageManager.getApplicationIcon(packageName)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    fun launch(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun appInfoIntent(packageName: String): Intent =
        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun uninstallIntent(packageName: String): Intent =
        Intent(Intent.ACTION_DELETE).apply {
            data = android.net.Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    // --- Persistencia (SharedPreferences + JSON manual, sin base de datos) ---

    fun loadState(): LauncherState {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_STATE, null) ?: return LauncherState()
        return try {
            val json = JSONObject(raw)
            val dock = json.optJSONArray("dock")?.toStringList() ?: emptyList()
            val folders = json.optJSONArray("folders")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val f = arr.optJSONObject(i) ?: return@mapNotNull null
                    Folder(
                        name = f.optString("name", "Carpeta"),
                        packages = f.optJSONArray("packages")?.toStringList() ?: emptyList(),
                    )
                }
            } ?: emptyList()
            LauncherState(dock = dock, folders = folders)
        } catch (_: Exception) {
            LauncherState()
        }
    }

    fun saveState(state: LauncherState) {
        val json = JSONObject()
        json.put("dock", JSONArray(state.dock))
        val folders = JSONArray()
        for (folder in state.folders) {
            val f = JSONObject()
            f.put("name", folder.name)
            f.put("packages", JSONArray(folder.packages))
            folders.put(f)
        }
        json.put("folders", folders)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_STATE, json.toString()).apply()
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }

    companion object {
        const val PREFS = "ios_launcher"
        const val KEY_STATE = "state"
    }
}
