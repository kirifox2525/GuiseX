package com.houvven.guise.ui.routing.launcher

import com.houvven.guise.db.Template
import com.houvven.guise.xposed.config.ModuleConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationUsageTest {
    private val first = ModuleConfig(packageName = "example.one", brand = "A")
    private val second = first.copy(packageName = "example.two")
    private val common = Template(id = "c", name = "Common", type = Template.Type.COMMON, configuration = first.toJson())
    private val exclusive = common.copy(id = "e", type = Template.Type.EXCLUSIVE, packageName = first.packageName)

    @Test
    fun multipleAppsOnlyCountCommonTemplateOnce() {
        val usage = countUsage(listOf(common), listOf(first, second))
        assertEquals(2, usage.apps)
        assertEquals(1, usage.templates)
        assertEquals(2, usage.byTemplate["c"])
    }

    @Test
    fun exclusiveRequiresBothPackageAndParameters() {
        val templates = listOf(exclusive)
        assertEquals(0, countUsage(templates, listOf(second)).templates)
        assertEquals(0, countUsage(templates, listOf(first.copy(brand = "B"))).templates)
        assertEquals(1, countUsage(templates, listOf(first)).templates)
    }

    @Test
    fun emptyListHasNoBadges() {
        val usage = countUsage(listOf(common, exclusive), emptyList())
        assertEquals(0, usage.apps)
        assertEquals(0, usage.templates)
    }
}
