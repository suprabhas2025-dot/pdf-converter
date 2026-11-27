package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.FileHelper
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SnapPDF", appName)
    }

    @Test
    fun `file size formatting and savings calculation`() {
        assertEquals("512 B", FileHelper.formatBytes(512))
        assertEquals("2 KB", FileHelper.formatBytes(2048))
        assertEquals("1.50 MB", FileHelper.formatBytes(1_572_864))
        assertEquals(75, FileHelper.calculateSavingsPercent(1000L, 250L))
        assertEquals(0, FileHelper.calculateSavingsPercent(1000L, 1200L))
    }
}
