package com.efm.filemanager.domain.model

/** One widget's state within a [DashboardTemplate] -- position in [DashboardTemplate.widgets] becomes its sortOrder when applied. */
data class DashboardTemplateWidget(
    val type: DashboardWidgetType,
    val isEnabled: Boolean,
    val size: DashboardWidgetSize,
)

/**
 * Phase 19's built-in starting points -- an explicit alternative to a blank dashboard on first
 * use, not a locked layout: applying one just rewrites today's widget rows (enabled/order/size),
 * exactly as if the user had made each of those changes by hand in edit mode, so everything
 * stays freely customizable afterward. Every template must list every [DashboardWidgetType]
 * exactly once (checked in `DashboardTemplateTest`) -- applying one is a full rewrite, not a
 * partial one that could leave some widget's old state stale.
 */
enum class DashboardTemplate(
    val widgets: List<DashboardTemplateWidget>,
) {
    /**
     * Every widget enabled, DETAILED, in catalog order -- the same starting point
     * [com.efm.filemanager.data.dashboard.DashboardLayoutRepository.ensureSeeded] seeds for a brand-new install.
     */
    DEFAULT(
        DashboardWidgetType.entries.map { type -> DashboardTemplateWidget(type, isEnabled = true, size = DashboardWidgetSize.DETAILED) },
    ),
    CLEANUP_FOCUS(
        listOf(
            DashboardTemplateWidget(DashboardWidgetType.LOW_STORAGE, isEnabled = true, size = DashboardWidgetSize.DETAILED),
            DashboardTemplateWidget(DashboardWidgetType.DUPLICATES, isEnabled = true, size = DashboardWidgetSize.DETAILED),
            DashboardTemplateWidget(DashboardWidgetType.INSIGHTS, isEnabled = true, size = DashboardWidgetSize.DETAILED),
            DashboardTemplateWidget(DashboardWidgetType.STORAGE_SUMMARY, isEnabled = true, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.FAVORITES, isEnabled = false, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.QUICK_ACTIONS, isEnabled = false, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.VAULT_STATUS, isEnabled = false, size = DashboardWidgetSize.COMPACT),
        ),
    ),
    QUICK_ACCESS(
        listOf(
            DashboardTemplateWidget(DashboardWidgetType.QUICK_ACTIONS, isEnabled = true, size = DashboardWidgetSize.DETAILED),
            DashboardTemplateWidget(DashboardWidgetType.FAVORITES, isEnabled = true, size = DashboardWidgetSize.DETAILED),
            DashboardTemplateWidget(DashboardWidgetType.VAULT_STATUS, isEnabled = true, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.STORAGE_SUMMARY, isEnabled = true, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.LOW_STORAGE, isEnabled = true, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.DUPLICATES, isEnabled = false, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.INSIGHTS, isEnabled = false, size = DashboardWidgetSize.COMPACT),
        ),
    ),
    AT_A_GLANCE(
        listOf(
            DashboardTemplateWidget(DashboardWidgetType.STORAGE_SUMMARY, isEnabled = true, size = DashboardWidgetSize.DETAILED),
            DashboardTemplateWidget(DashboardWidgetType.LOW_STORAGE, isEnabled = true, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.DUPLICATES, isEnabled = false, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.INSIGHTS, isEnabled = false, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.FAVORITES, isEnabled = false, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.QUICK_ACTIONS, isEnabled = false, size = DashboardWidgetSize.COMPACT),
            DashboardTemplateWidget(DashboardWidgetType.VAULT_STATUS, isEnabled = false, size = DashboardWidgetSize.COMPACT),
        ),
    ),
}
