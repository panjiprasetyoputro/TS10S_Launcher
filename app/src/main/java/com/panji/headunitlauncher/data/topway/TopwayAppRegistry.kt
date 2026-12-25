package com.panji.headunitlauncher.data.topway

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

data class ResolvedTopwaySlot(
    val slot: TopwaySlot,
    val target: CandidateTarget?,
    val resolvedAppLabel: String?,
    val isOverride: Boolean,
)

class TopwayAppRegistry(private val context: Context) {

    private val packageManager = context.packageManager

    fun resolveAll(overrides: Map<TopwaySlot, CandidateTarget>): Map<TopwaySlot, ResolvedTopwaySlot> {
        return TopwaySlot.entries.associateWith { slot ->
            resolveSlot(slot, overrides[slot])
        }
    }

    fun resolveSlot(slot: TopwaySlot, override: CandidateTarget?): ResolvedTopwaySlot {
        if (override != null && isTargetResolvable(override)) {
            return ResolvedTopwaySlot(
                slot = slot,
                target = override,
                resolvedAppLabel = getAppLabel(override.packageName),
                isOverride = true,
            )
        }

        val autoTarget = resolveFirstAvailable(slot.defaultCandidates) { candidate ->
            isTargetResolvable(candidate)
        }

        return ResolvedTopwaySlot(
            slot = slot,
            target = autoTarget,
            resolvedAppLabel = autoTarget?.let { getAppLabel(it.packageName) },
            isOverride = false,
        )
    }

    fun launchSlot(slot: TopwaySlot, override: CandidateTarget?): Boolean {
        val resolved = resolveSlot(slot, override).target ?: return false
        return launchTarget(resolved)
    }

    fun launchTarget(target: CandidateTarget): Boolean {
        val intent = if (!target.activityClassName.isNullOrBlank()) {
            Intent().apply {
                component = ComponentName(target.packageName, target.activityClassName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            packageManager.getLaunchIntentForPackage(target.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } ?: return false

        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchSplitScreen(primaryPackage: String, secondaryPackage: String): Boolean {
        val primaryIntent = packageManager.getLaunchIntentForPackage(primaryPackage)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false
        val secondaryIntent = packageManager.getLaunchIntentForPackage(secondaryPackage)?.apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK,
            )
        }
        val launchedPrimary = runCatching {
            context.startActivity(primaryIntent)
            true
        }.getOrDefault(false)
        if (!launchedPrimary) return false
        if (secondaryIntent != null) {
            runCatching { context.startActivity(secondaryIntent) }
        }
        return true
    }

    private fun isTargetResolvable(candidate: CandidateTarget): Boolean {
        if (!isPackageInstalled(candidate.packageName)) return false
        if (candidate.activityClassName.isNullOrBlank()) {
            return packageManager.getLaunchIntentForPackage(candidate.packageName) != null
        }
        val component = ComponentName(candidate.packageName, candidate.activityClassName)
        return runCatching {
            packageManager.getActivityInfo(component, 0).exported
        }.getOrElse {
            val intent = Intent().apply { this.component = component }
            packageManager.resolveActivity(intent, 0) != null
        }
    }

    private fun isPackageInstalled(packageName: String): Boolean {
        return runCatching {
            packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }

    private fun getAppLabel(packageName: String): String {
        return runCatching {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(packageName)
    }

    companion object {
        internal fun resolveFirstAvailable(
            candidates: List<CandidateTarget>,
            isAvailable: (CandidateTarget) -> Boolean,
        ): CandidateTarget? = candidates.firstOrNull(isAvailable)
    }
}
