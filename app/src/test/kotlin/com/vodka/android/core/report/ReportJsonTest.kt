package com.vodka.android.core.report

import com.vodka.android.core.model.DeviceClassifier
import com.vodka.android.core.model.DeviceReport
import com.vodka.android.core.model.VulkanProbeStatus
import com.vodka.android.core.model.fixtureCpu
import com.vodka.android.core.model.fixtureDevice
import com.vodka.android.core.model.fixtureDeviceInfo
import com.vodka.android.core.model.fixtureGpu
import com.vodka.android.core.model.fixtureMemory
import com.vodka.android.core.model.fixtureThermal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportJsonTest {

    private fun sampleReport(): DeviceReport {
        val cpu = fixtureCpu()
        val memory = fixtureMemory()
        val gpu = fixtureGpu(devices = listOf(fixtureDevice().copy(
            limits = mapOf("maxImageDimension2D" to 16384.0, "maxSamplerAnisotropy" to 16.0),
            features = mapOf("geometryShader" to true, "tessellationShader" to false),
            extensions = listOf("VK_KHR_swapchain", "VK_KHR_maintenance1"),
        )))
        val thermal = fixtureThermal()
        return DeviceReport(
            generatedAtEpochMs = 1_765_000_000_000L,
            appVersion = "0.1.0-research",
            device = fixtureDeviceInfo(),
            cpu = cpu,
            memory = memory,
            gpu = gpu,
            thermal = thermal,
            classification = DeviceClassifier.classify(cpu, memory, gpu, thermal),
        )
    }

    @Test
    fun encodeThenDecode_returnsTheSameReport() {
        val original = sampleReport()
        val decoded = ReportJson.decode(ReportJson.encode(original))
        assertEquals(original, decoded)
    }

    @Test
    fun encode_includesDefaultsAndTheHonestyNotice() {
        val text = ReportJson.encode(sampleReport())
        assertTrue(text.contains("\"schemaVersion\": 1"))
        assertTrue(text.contains("\"notice\""))
        assertTrue(text.contains("\"classification\""))
    }

    @Test
    fun encode_hasNoIdentifierKeys() {
        val text = ReportJson.encode(sampleReport())
        val keys = Regex("\"([^\"]+)\"\\s*:").findAll(text).map { it.groupValues[1].lowercase() }.toList()
        assertTrue(keys.isNotEmpty())
        val forbidden = listOf("serial", "imei", "advertis", "androidid", "accountname")
        for (key in keys) {
            assertFalse("unexpected identifier key: $key", forbidden.any { key.contains(it) })
        }
    }

    @Test
    fun decode_ignoresUnknownKeysFromNewerVersions() {
        val text = ReportJson.encode(sampleReport()).replaceFirst("{", "{\"futureField\": 123,")
        assertEquals(sampleReport(), ReportJson.decode(text))
    }

    @Test
    fun parseVulkan_readsAnOkProbe() {
        val json = """
            {
              "probeVersion": 1,
              "status": "ok",
              "error": null,
              "instanceVersion": 4206592,
              "instanceExtensions": ["VK_KHR_surface", "VK_KHR_android_surface"],
              "devices": [
                {
                  "name": "Test GPU",
                  "deviceType": 1,
                  "vendorId": 5045,
                  "deviceId": 123456,
                  "apiVersion": 4206592,
                  "driverVersion": 1,
                  "driverName": "TestDriver",
                  "driverInfo": "1.2.3",
                  "conformanceVersion": "1.3.7.2",
                  "limits": {"maxImageDimension2D": 16384, "maxSamplerAnisotropy": 16, "timestampPeriod": 52.0833},
                  "features": {"geometryShader": true, "tessellationShader": false},
                  "extensions": ["VK_KHR_swapchain"],
                  "memoryHeaps": [{"sizeBytes": 8589934592, "deviceLocal": true}],
                  "memoryTypeCount": 5,
                  "queueFamilies": [
                    {"queueCount": 1, "graphics": true, "compute": true, "transfer": true, "sparseBinding": false}
                  ]
                }
              ]
            }
        """.trimIndent()

        val report = ReportJson.parseVulkan(json)
        assertEquals("ok", report.status)
        assertNull(report.error)
        assertEquals(2, report.instanceExtensions.size)

        val device = report.primaryDevice
        assertEquals("Test GPU", device?.name)
        assertEquals(5045L, device?.vendorId)
        assertEquals("TestDriver", device?.driverName)
        assertEquals(16384.0, device?.limits?.get("maxImageDimension2D") ?: 0.0, 0.0)
        assertEquals(true, device?.features?.get("geometryShader"))
        assertEquals(8L * 1024L * 1024L * 1024L, device?.largestDeviceLocalHeapBytes)
        assertEquals(1, device?.queueFamilies?.size)
        assertEquals(true, device?.queueFamilies?.first()?.graphics)
    }

    @Test
    fun parseVulkan_readsAnUnavailableProbe() {
        val report = ReportJson.parseVulkan(
            """{"probeVersion":1,"status":"unavailable","error":"libvulkan.so could not be loaded"}""",
        )
        assertEquals("unavailable", report.status)
        assertEquals("libvulkan.so could not be loaded", report.error)
        assertTrue(report.devices.isEmpty())
        assertNull(report.primaryDevice)
    }

    @Test
    fun parseVulkan_toleratesMissingOptionalDriverFields() {
        val report = ReportJson.parseVulkan(
            """
            {"probeVersion":1,"status":"ok","error":null,"instanceVersion":4202496,"instanceExtensions":[],
             "devices":[{"name":"Old GPU","deviceType":2,"vendorId":1,"deviceId":2,"apiVersion":4198400,"driverVersion":3,
             "limits":{},"features":{},"extensions":[],"memoryHeaps":[],"memoryTypeCount":0,"queueFamilies":[]}]}
            """.trimIndent(),
        )
        val device = report.primaryDevice
        assertEquals("Old GPU", device?.name)
        assertNull(device?.driverName)
        assertNull(device?.conformanceVersion)
        assertNull(device?.largestDeviceLocalHeapBytes)
    }

    @Test
    fun fileName_hasAStableShape() {
        val name = ReportJson.fileName(0L)
        assertTrue(name.startsWith("vodka-android-report-"))
        assertTrue(name.endsWith(".json"))
        assertTrue(Regex("""vodka-android-report-\d{8}-\d{6}\.json""").matches(name))
    }

    @Test
    fun probeStatus_isStoredByName() {
        val text = ReportJson.encode(sampleReport())
        assertTrue(text.contains("\"probeStatus\": \"${VulkanProbeStatus.OK.name}\""))
    }
}
