package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameCatalog
import com.example.data.ResourcePackManager
import com.example.model.BodyArchetype
import com.example.model.HairStyle3D
import com.example.model.OutfitStyle
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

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
  fun `resource pack json round trip and cache load registers beast fighter`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val source = GameCatalog.findFighter("fenrir_fang").copy(
      id = "dlc_kitsune_sakura",
      name = "Kitsune Sakura",
      visual = GameCatalog.findFighter("fenrir_fang").visual.copy(
        bodyArchetype = BodyArchetype.BEAST_CREATURE,
        outfitStyle = OutfitStyle.BATTLE_SKIRT,
        hairStyle = HairStyle3D.TWIN_TAILS,
        genderLabel = "Cewek Hewan"
      )
    )
    val json = ResourcePackManager.serializeFightersToJson(listOf(source))
    val parsed = ResourcePackManager.parseFightersFromJson(json, "pack_beast_kingdom")
    assertEquals(1, parsed.size)
    assertEquals(BodyArchetype.BEAST_CREATURE, parsed.first().visual.bodyArchetype)
    assertEquals(OutfitStyle.BATTLE_SKIRT, parsed.first().visual.outfitStyle)
    assertEquals(HairStyle3D.TWIN_TAILS, parsed.first().visual.hairStyle)

    val packDir = File(context.filesDir, "resource_packs").apply { mkdirs() }
    val packFile = File(packDir, "pack_beast_kingdom.json")
    packFile.writeText(json)
    try {
      val manager = ResourcePackManager(context)
      val unlocked = manager.loadAllCachedPacks()
      assertTrue(unlocked.any { it.contains("kitsune_sakura") })
      assertTrue(GameCatalog.fighters.any { it.name == "Kitsune Sakura" })
    } finally {
      packFile.delete()
      GameCatalog.clearDownloadedPacks()
    }
  }
}
