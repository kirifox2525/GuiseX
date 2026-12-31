package com.houvven.guise.device

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCatalogTest {
    private val catalog: DeviceCatalog by lazy {
        val file = sequenceOf(
            File("src/main/assets/devices.json"),
            File("app/src/main/assets/devices.json"),
        ).first(File::isFile)
        Json.decodeFromString<DeviceCatalog>(file.readText())
    }

    @Test
    fun mainlandListUsesExactBrandAndModel() {
        catalog.brands.forEach { brand ->
            val models = brand.models.map { it.model }.toSet()
            assertTrue(brand.key, models.containsAll(brand.mainlandModels))
        }
        val vivo = requireNotNull(catalog.brandByKey("vivo"))
        val ultra = vivo.models.filter { it.name == "X300 Ultra" }
        assertTrue(ultra.any { it.model == "V2562" })
        assertEquals(listOf("V2547A", "V2547DA"),
            ultra.filter { it.model in vivo.mainlandModels }.map { it.model })
        assertTrue(requireNotNull(catalog.brandByKey("google")).mainlandModels.isEmpty())
    }

    @Test
    fun modelsAreGroupedByFormFactor() {
        val priority = listOf("mob", "pad", "watch")
        catalog.brands.forEach { brand ->
            val ranks = brand.models.map { model ->
                priority.indexOf(model.type).takeIf { it >= 0 } ?: priority.size
            }
            assertEquals(brand.key, ranks.sorted(), ranks)
        }
        fun type(key: String, model: String) =
            requireNotNull(catalog.brandByKey(key)).models.single { it.model == model }.type

        assertEquals("mob", type("oneplus", "CPH2551"))
        assertEquals("pad", type("google", "C1502W"))
        assertEquals("pad", type("nokia", "TA-1392"))
        assertEquals("tv_hub", type("mitv", "MDZ-34-AA"))
        assertEquals("other", type("xiaomi", "FYJ01QP"))
        val samsung = requireNotNull(catalog.brandByKey("samsung"))
        assertTrue(samsung.models.filter { it.name.startsWith("Galaxy Tab") }.all { it.type == "pad" })
    }

    @Test
    fun flagshipFamiliesAndRecentGenerationsComeFirst() {
        fun checkOrder(key: String, vararg expected: String) {
            val names = requireNotNull(catalog.brandByKey(key)).models.map { it.name }
            expected.toList().zipWithNext { newer, older ->
                val last = names.lastIndexOf(newer)
                assertTrue("$key: $newer before $older", last >= 0 && last < names.indexOf(older))
            }
        }
        checkOrder("xiaomi", "Xiaomi 17 Ultra", "Xiaomi 17", "Xiaomi 15 Ultra", "REDMI K90", "REDMI K80", "Xiaomi Pad 8", "小米平板 2", "Xiaomi Watch 5")
        checkOrder("google", "Pixel 10 Pro XL", "Pixel 10", "Pixel 9 Pro", "Pixel Tablet", "Pixel Watch 4")
        checkOrder("samsung", "Galaxy S26 Ultra", "Galaxy S26", "Galaxy S25", "Galaxy A57 5G", "Galaxy A56 5G", "Galaxy Tab S11", "Galaxy Watch9")
        checkOrder("sony", "Xperia 1 VIII", "Xperia 1 VII", "Xperia 5 V", "Xperia 10 VII")
    }

    @Test
    fun reviewedModelsStayFiltered() {
        val models = catalog.brands.flatMap { it.models }.map { it.model }.toSet()
        assertTrue(models.containsAll(listOf("OWW261", "MDZ-30-AA", "L98MC-SMX")))
        assertTrue(models.intersect(setOf("OSCA-550A", "ASN-AL10", "OWW211")).isEmpty())
    }

    @Test
    fun catalogHasExpectedCompleteShape() {
        assertEquals(1, catalog.schemaVersion)
        assertEquals("a1fc3dc69476705cc685ba0b1bde1f2fffc2d7d2", catalog.sourceRevision)
        assertEquals(25, catalog.brands.size)
        assertEquals(7_436, catalog.brands.sumOf { it.models.size })
        assertEquals(catalog.brands.size, catalog.brands.map { it.key }.distinct().size)

        assertTrue(catalog.brands.none { it.key.equals("apple", ignoreCase = true) })

        catalog.brands.forEach { brand ->
            assertTrue(brand.key.isNotBlank())
            assertTrue(brand.displayName.isNotBlank())
            assertTrue(brand.buildBrand.isNotBlank())
            assertTrue(brand.manufacturer.isNotBlank())
            assertEquals(brand.models.size, brand.models.map { it.model }.distinct().size)
            brand.models.forEach { model ->
                assertTrue(model.model.isNotBlank())
                assertTrue(model.name.isNotBlank())
                assertTrue(model.model, ',' !in model.resolvedDevice())
            }
        }
    }

    @Test
    fun catalogKeepsMiPad2AndExcludesUnsupportedVariants() {
        val xiaomi = requireNotNull(catalog.brandByKey("xiaomi"))
        assertTrue(xiaomi.models.any { it.model == "2015716" })
        val samsung = requireNotNull(catalog.brandByKey("samsung"))
        assertTrue(samsung.models.none { it.model in setOf("SM-W700", "SCH-W699", "SCH-W799") })
        assertTrue(samsung.models.any { it.model == "SM-W2019" })
        val meizu = requireNotNull(catalog.brandByKey("meizu"))
        assertTrue(meizu.models.none { it.model in setOf("M8", "M8SE", "M460A") })
        assertTrue(meizu.models.any { it.model == "M810H" })
    }

    @Test
    fun reviewedCatalogCorrections() {
        fun brand(key: String) = requireNotNull(catalog.brandByKey(key))
        val xiaomi = brand("xiaomi").models.associateBy { it.model }
        for (sku in listOf("M2522W1", "M2609W1")) {
            assertEquals("watch", xiaomi.getValue(sku).type)
            assertEquals("Xiaomi Watch 6", xiaomi.getValue(sku).name)
        }
        val mitv = brand("mitv")
        for (size in listOf(43, 55, 65, 75)) {
            for (region in listOf("EU", "IN")) {
                val sku = "L${size}MC-FSM$region"
                assertEquals("tv", mitv.models.single { it.model == sku }.type)
                assertTrue(sku !in mitv.mainlandModels)
            }
        }
        assertEquals("POCO M8x 5G", xiaomi.getValue("26062PC92I").name)
        assertEquals("steppe", xiaomi.getValue("26062PC92I").resolvedDevice())
        assertEquals("aliothin", xiaomi.getValue("M2012K11AI").resolvedDevice())
        assertEquals("小米平板 2", xiaomi.getValue("2015716").name)
        assertTrue(brand("meizu").models.none { it.model == "M518Q" })
        assertTrue("A404ZT" !in brand("nubia").mainlandModels)
        assertTrue("SM-X840" !in brand("samsung").mainlandModels)
        assertTrue(brand("huawei").models.none { it.model in setOf("HD65EDIN", "LEB-AL00") })
        assertTrue(brand("google").models.any { it.model == "G0F3Y" && it.type == "watch" })
    }

    @Test
    fun secondGenerationTvSticksHaveDistinctLabels() {
        val sticks = requireNotNull(catalog.brandByKey("mitv")).models.associateBy { it.model }
        val hd = sticks.getValue("MDZ-34-AA")
        assertEquals("Xiaomi TV Stick HD", hd.name)
        assertEquals("2nd Gen", hd.versionName)
        assertEquals("4K (2nd Gen)", sticks.getValue("MDZ-33-AA").versionName)
    }

    @Test
    fun canonicalBuildIdentitiesAreIndependentFromDisplayNamesAndKeys() {
        val onePlus = requireNotNull(catalog.brandByKey("oneplus"))
        assertEquals("一加", onePlus.displayName)
        assertEquals("OnePlus", onePlus.buildBrand)
        assertEquals("OnePlus", onePlus.manufacturer)

        val oppo = requireNotNull(catalog.brandByKey("oppo"))
        assertEquals("OPPO", oppo.buildBrand)
        assertEquals("OPPO", oppo.manufacturer)

        val google = requireNotNull(catalog.brandByKey("google"))
        assertEquals("google", google.buildBrand)
        assertEquals("Google", google.manufacturer)

        val findX9Ultra = requireNotNull(oppo.models.firstOrNull { it.model == "PMA110" })
        assertEquals("", findX9Ultra.device)
        assertEquals("lighthouse", findX9Ultra.alias)
    }

    @Test
    fun buildDevicePrefersCodenameAliasesAndFallsBackSafely() {
        val xiaomi = requireNotNull(catalog.brandByKey("xiaomi"))
        val xiaomi14 = requireNotNull(xiaomi.models.firstOrNull { it.model == "23127PN0CC" })
        assertEquals("N3", xiaomi14.device)
        assertEquals("houji", xiaomi14.alias)
        assertEquals("houji", xiaomi14.resolvedDevice())

        val onePlus = requireNotNull(catalog.brandByKey("oneplus"))
        val onePlus12 = requireNotNull(onePlus.models.firstOrNull { it.model == "PJD110" })
        assertEquals("", onePlus12.device)
        assertEquals("waffle", onePlus12.alias)
        assertEquals("waffle", onePlus12.resolvedDevice())

        assertEquals(
            "legacy-device",
            DeviceModel(
                model = "model",
                name = "name",
                device = "legacy-device",
                code = "code",
                type = "mob",
            ).resolvedDevice(),
        )
    }
}
