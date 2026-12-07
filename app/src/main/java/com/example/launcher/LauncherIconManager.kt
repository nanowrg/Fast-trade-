package com.example.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.domain.model.AppIconStyle

/**
 * Safely switches the active launcher <activity-alias> across Pixel, OneUI, MIUI/HyperOS,
 * Nova, Niagara, and Lawnchair without creating duplicate icons or dropping home shortcuts.
 */
object LauncherIconManager {

  fun applyIconStyle(context: Context, style: AppIconStyle): Boolean {
    val appContext = context.applicationContext
    val pm = appContext.packageManager ?: return false
    val pkg = appContext.packageName

    val targetComponent = ComponentName(pkg, style.aliasClassName)
    val alreadyTargetEnabled = isAliasEnabled(pm, pkg, style)
    val othersAllDisabled =
      AppIconStyle.entries.filter { it != style }.none { isAliasEnabled(pm, pkg, it) }

    if (alreadyTargetEnabled && othersAllDisabled) {
      return false
    }

    // Enable the new alias FIRST so Android never observes zero LAUNCHER components
    // (prevents launchers from removing pinned home screen shortcuts).
    runCatching {
      pm.setComponentEnabledSetting(
        targetComponent,
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        PackageManager.DONT_KILL_APP,
      )
    }

    // Disable all other aliases afterwards.
    for (other in AppIconStyle.entries) {
      if (other == style) continue
      val otherComponent = ComponentName(pkg, other.aliasClassName)
      val currentSetting =
        runCatching { pm.getComponentEnabledSetting(otherComponent) }
          .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
      if (currentSetting != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
        runCatching {
          pm.setComponentEnabledSetting(
            otherComponent,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
          )
        }
      }
    }
    return true
  }

  fun syncIfNeeded(context: Context, desiredStyle: AppIconStyle) {
    applyIconStyle(context, desiredStyle)
  }

  private fun isAliasEnabled(
    pm: PackageManager,
    packageName: String,
    style: AppIconStyle,
  ): Boolean {
    val component = ComponentName(packageName, style.aliasClassName)
    val setting =
      runCatching { pm.getComponentEnabledSetting(component) }
        .getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
    return when (setting) {
      PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
      PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
      else -> style == AppIconStyle.DEFAULT
    }
  }
}
