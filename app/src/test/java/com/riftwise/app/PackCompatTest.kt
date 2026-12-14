package com.riftwise.app

import com.riftwise.app.data.DataPackVerifier
import com.riftwise.app.domain.PackCompat
import com.riftwise.app.domain.PackStatus
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackCompatTest {
  @Test
  fun `newer pack that needs a newer app is not installed`() {
    val d = PackCompat.decide(packVersion = 10, minAppVersion = 23, installedVersion = 9, appVersionCode = 22)
    assertEquals(PackCompat.Decision.NeedsAppUpdate(10, 23, 22), d)
  }

  @Test
  fun `newer pack within the app version installs`() {
    assertEquals(PackCompat.Decision.Install, PackCompat.decide(10, 22, 9, 22))
    assertEquals(PackCompat.Decision.Install, PackCompat.decide(10, 0, 9, 22))
    assertEquals(PackCompat.Decision.Install, PackCompat.decide(10, 21, 0, 22))
  }

  @Test
  fun `an older or equal pack is never an app update prompt`() {
    assertEquals(PackCompat.Decision.NotNewer, PackCompat.decide(9, 99, 9, 22))
    assertEquals(PackCompat.Decision.NotNewer, PackCompat.decide(8, 99, 9, 22))
  }

  @Test
  fun `needsAppUpdate compares versionCodes`() {
    assertTrue(PackCompat.needsAppUpdate(23, 22))
    assertFalse(PackCompat.needsAppUpdate(22, 22))
    assertFalse(PackCompat.needsAppUpdate(0, 1))
  }

  @Test
  fun `minAppVersion is read from raw manifests, even unknown schemas`() {
    assertEquals(30, DataPackVerifier.readMinAppVersion("""{"schema":3,"packVersion":20,"minAppVersion":30}"""))
    assertEquals(20, DataPackVerifier.readPackVersion("""{"schema":3,"packVersion":20,"minAppVersion":30}"""))
    assertEquals(0, DataPackVerifier.readMinAppVersion("""{"schema":2,"packVersion":9}"""))
    assertEquals(0, DataPackVerifier.readMinAppVersion("not json"))
    assertEquals(0, DataPackVerifier.readMinAppVersion("""{"minAppVersion":-5}"""))
  }

  @Test
  fun `repo pack declares a minAppVersion this build satisfies`() {
    val text = File(TestData.packDir, "manifest.json").readText()
    val m = DataPackVerifier.parseManifest(text)
    assertEquals(DataPackVerifier.readMinAppVersion(text), m.minAppVersion)
    assertTrue("pack icons need v1.5.0 (21)", m.minAppVersion >= 21)
    assertFalse(PackCompat.needsAppUpdate(m.minAppVersion, BuildConfig.VERSION_CODE))
  }

  @Test
  fun `status codes round trip`() {
    assertEquals(PackStatus.Installed(9), PackStatus.parse(PackStatus.installed(9)))
    assertEquals(PackStatus.UpToDate(9), PackStatus.parse(PackStatus.upToDate(9)))
    assertEquals(PackStatus.NeedsAppUpdate(10, 23, 22), PackStatus.parse(PackStatus.needsApp(10, 23, 22)))
    assertEquals(PackStatus.Failed("HTTP 404"), PackStatus.parse(PackStatus.failed("HTTP 404")))
    assertEquals(PackStatus.Failed("bad: sig"), PackStatus.parse("failed:bad: sig"))
    assertEquals(PackStatus.Checking, PackStatus.parse("checking"))
    assertEquals(PackStatus.Reset, PackStatus.parse("reset"))
    assertEquals(PackStatus.NoUrl, PackStatus.parse("no-url"))
  }
}
