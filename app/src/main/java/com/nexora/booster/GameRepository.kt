package com.nexora.booster

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap

data class Game(
    val name: String,
    val pkg: String,
    val isGame: Boolean
)

object GameRepository {

    @Suppress("DEPRECATION")
    fun load(context: Context): List<Game> {

        val pm = context.packageManager

        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        return pm.queryIntentActivities(intent, 0)
            .mapNotNull { result ->

                runCatching {
                    val info = result.activityInfo.applicationInfo

                    if (info.packageName == context.packageName) {
                        null
                    } else {
                        Game(
                            name = result.loadLabel(pm).toString(),
                            pkg = info.packageName,
                            isGame = info.category ==
                                ApplicationInfo.CATEGORY_GAME ||
                                info.flags and
                                ApplicationInfo.FLAG_IS_GAME != 0
                        )
                    }
                }.getOrNull()
            }
            .distinctBy { it.pkg }
            .sortedBy { it.name.lowercase() }
    }

    fun icon(context: Context, pkg: String): Bitmap? {
        return runCatching {
            context.packageManager
                .getApplicationIcon(pkg)
                .toBitmap(112, 112)
        }.getOrNull()
    }

    fun launch(context: Context, game: Game): Boolean {
        return runCatching {

            val intent = context.packageManager
                .getLaunchIntentForPackage(game.pkg)
                ?: return false

            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
