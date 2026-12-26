package com.glassframe.studio.icons

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Log
import androidx.core.content.res.ResourcesCompat
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class InstalledIconPack(
    val packageName: String,
    val label: String
)

data class LaunchableApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val componentKey: String,
    val iconBitmap: Bitmap?
)

/**
 * Discovers installed third-party Android Icon Packs (ADW / Nova / Apex / Go Launcher formats),
 * parses their res/xml/appfilter.xml mappings, and resolves icons for real installed apps.
 */
object IconPackManager {

    private const val TAG = "IconPackManager"

    private val ICON_PACK_INTENTS = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.anddoes.launcher.THEME",
        "com.teslacoilsw.launcher.THEME",
        "com.gau.go.launcherex.theme"
    )

    fun discoverIconPacks(context: Context): List<InstalledIconPack> {
        val pm = context.packageManager
        val found = linkedMapOf<String, InstalledIconPack>()
        for (action in ICON_PACK_INTENTS) {
            val resolved = runCatching {
                pm.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA)
            }.getOrDefault(emptyList())
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || found.containsKey(pkg)) continue
                val label = info.loadLabel(pm).toString()
                found[pkg] = InstalledIconPack(packageName = pkg, label = label)
            }
        }
        return found.values.sortedBy { it.label.lowercase() }
    }

    fun loadLaunchableApps(
        context: Context,
        iconPackPackage: String?,
        iconSizePx: Int = 144
    ): List<LaunchableApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            pm.queryIntentActivities(intent, 0)
        }.getOrDefault(emptyList())

        val packResources = iconPackPackage?.let {
            runCatching { pm.getResourcesForApplication(it) }.getOrNull()
        }
        val appFilterMap = if (iconPackPackage != null && packResources != null) {
            loadAppFilter(packResources, iconPackPackage)
        } else emptyMap()

        return resolved
            .filter { it.activityInfo != null }
            .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val act = info.activityInfo.name
                val componentKey = "ComponentInfo{$pkg/$act}"
                val label = info.loadLabel(pm).toString()

                val customDrawable = if (iconPackPackage != null && packResources != null) {
                    val drawableName = appFilterMap[componentKey]
                        ?: appFilterMap.entries.firstOrNull { it.key.startsWith("ComponentInfo{$pkg/") }?.value
                    drawableName?.let { loadDrawableByName(packResources, iconPackPackage, it) }
                } else null

                val finalDrawable = customDrawable ?: runCatching { info.loadIcon(pm) }.getOrNull()
                val bitmap = finalDrawable?.let { drawableToBitmap(it, iconSizePx) }

                LaunchableApp(
                    label = label,
                    packageName = pkg,
                    activityName = act,
                    componentKey = componentKey,
                    iconBitmap = bitmap
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(context: Context, app: LaunchableApp): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            val fallback = context.packageManager.getLaunchIntentForPackage(app.packageName)
            if (fallback != null) {
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(fallback); true }.getOrDefault(false)
            } else false
        }
    }

    private fun loadAppFilter(res: Resources, packPackage: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val xmlId = res.getIdentifier("appfilter", "xml", packPackage)
        if (xmlId != 0) {
            runCatching {
                val parser = res.getXml(xmlId)
                parseAppFilter(parser, map)
                parser.close()
            }.onFailure { Log.w(TAG, "Failed to parse xml/appfilter in $packPackage", it) }
            if (map.isNotEmpty()) return map
        }

        // Fallback: some icon packs place appfilter.xml inside assets/
        runCatching {
            res.assets.open("appfilter.xml").use { stream ->
                val factory = XmlPullParserFactory.newInstance()
                val parser = factory.newPullParser()
                parser.setInput(stream, "UTF-8")
                parseAppFilter(parser, map)
            }
        }
        return map
    }

    private fun parseAppFilter(parser: XmlPullParser, out: MutableMap<String, String>) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                    out[component] = drawable
                }
            }
            event = parser.next()
        }
    }

    private fun loadDrawableByName(res: Resources, packPackage: String, name: String): Drawable? {
        val id = res.getIdentifier(name, "drawable", packPackage)
        if (id == 0) return null
        return runCatching { ResourcesCompat.getDrawable(res, id, null) }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
