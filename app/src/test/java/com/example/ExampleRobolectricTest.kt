package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppPreferences
import com.example.model.JenisAsuransi
import com.example.model.KategoriKendaraan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `credit preferences default and reset to LCV and TLO`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = AppPreferences(context)
    prefs.clearCreditInput()

    val initial = prefs.loadCreditInput()
    assertEquals(KategoriKendaraan.LCV, initial.kategori)
    assertEquals(JenisAsuransi.TLO, initial.jenisAsuransi)

    prefs.saveCreditInput(
      initial.copy(
        kategori = KategoriKendaraan.PC,
        jenisAsuransi = JenisAsuransi.ALL_RISK
      )
    )
    val saved = prefs.loadCreditInput()
    assertEquals(KategoriKendaraan.PC, saved.kategori)
    assertEquals(JenisAsuransi.ALL_RISK, saved.jenisAsuransi)

    prefs.clearCreditInput()
    val reset = prefs.loadCreditInput()
    assertEquals(KategoriKendaraan.LCV, reset.kategori)
    assertEquals(JenisAsuransi.TLO, reset.jenisAsuransi)
  }
}
