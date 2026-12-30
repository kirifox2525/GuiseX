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
        val usage = countUsage(listOf(common), listOf(first, second).map { it.copy(appliedTemplateId = common.id) })
        assertEquals(2, usage.apps)
        assertEquals(1, usage.templates)
        assertEquals(2, usage.byTemplate["c"])
    }

    @Test
    fun exclusiveRequiresBothPackageAndParameters() {
        val templates = listOf(exclusive)
        val applied = first.copy(appliedTemplateId = exclusive.id)
        assertEquals(0, countUsage(templates, listOf(applied.copy(packageName = second.packageName))).templates)
        assertEquals(0, countUsage(templates, listOf(applied.copy(brand = "B"))).templates)
        assertEquals(1, countUsage(templates, listOf(applied)).templates)
    }

    @Test
    fun manualConfigurationDoesNotApplyIdenticalTemplates() {
        val usage = countUsage(listOf(common, exclusive), listOf(first))
        assertEquals(1, usage.apps)
        assertEquals(0, usage.templates)
    }

    @Test
    fun onlyExplicitlyAppliedIdsCountEvenWhenAppsAreDisabled() {
        val templates = listOf(common, exclusive)
        val applied = first.copy(appliedTemplateId = exclusive.id, enabled = false)
        val usage = countUsage(templates, listOf(applied))
        assertEquals(0, usage.apps)
        assertEquals(1, usage.templates)
        assertEquals(mapOf("c" to 0, "e" to 1), usage.byTemplate)
        assertEquals(2, countUsage(templates, listOf(applied, second.copy(appliedTemplateId = common.id))).templates)
        assertEquals(0, countUsage(listOf(common), listOf(applied)).templates)
        assertEquals(0, countUsage(templates, listOf(applied.copy(appliedTemplateId = null))).templates)
    }

    @Test
    fun attributionPersistsButDoesNotLeakIntoTemplatesOrParameterComparisons() {
        val applied = first.copy(appliedTemplateId = common.id)
        assertEquals(common.id, ModuleConfig.fromJson(applied.toJson()).appliedTemplateId)
        assertEquals(first.toJson(), applied.toTemplateJson())
        assertEquals(first.parameterSignature(), applied.parameterSignature())
    }

    @Test
    fun emptyListHasNoBadges() {
        val usage = countUsage(listOf(common, exclusive), emptyList())
        assertEquals(0, usage.apps)
        assertEquals(0, usage.templates)
    }
}
