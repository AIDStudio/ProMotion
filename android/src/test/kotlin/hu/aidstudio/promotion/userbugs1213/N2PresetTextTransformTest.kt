package hu.aidstudio.promotion.userbugs1213

import hu.aidstudio.promotion.compat.EffectMigration
import hu.aidstudio.promotion.editor.applyPreset
import hu.aidstudio.promotion.editor.applyPresetToLayers
import hu.aidstudio.promotion.effects.EffectCatalog
import hu.aidstudio.promotion.library.MediaAccess
import hu.aidstudio.promotion.library.PresetStore
import hu.aidstudio.promotion.library.addCommunityPreset
import hu.aidstudio.promotion.model.Scene
import hu.aidstudio.promotion.model.effects
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class N2PresetTextTransformTest {
    @get:Rule val tmp = TemporaryFolder()

    private val pack = File("../shared/assets/effects")
    private val catalog = EffectCatalog.parse { File(pack, it).inputStream() }
    private val migration = EffectMigration.parse(File(pack, "foreign.json").readText(), catalog)

    private val presetXml = """<scene title="TextFX" width="1080" height="1080" fps="30" totalTime="2000" type="preset" am="com.alightcreative.motion/5.0.273">
      <shape id="1" label="BG" startTime="0" endTime="2000" fillType="color" s=".rect"><property name="size" type="vec2" value="100,100" /></shape>
      <text id="2" label="Title" startTime="0" endTime="2000" size="48"><content>Hello</content>
        <effect id="com.alightcreative.effects.texttransform" locallyApplied="false">
          <property name="start" type="float" value="0.2" />
          <property name="end" type="float" value="0.8" />
        </effect>
      </text>
    </scene>"""

    @Test fun communityXmlPresetMigratesAndPastesTextTransformToTextLayer() {
        val store = PresetStore(tmp.newFolder("presets"))
        val xmlFile = tmp.newFile("textfx.xml").apply { writeText(presetXml) }
        val id = addCommunityPreset(xmlFile, store, MediaAccess.forPhone(tmp.root), migration)
        val saved = store.load(id)!!
        val source = saved.layerFor("text")!!
        assertEquals(listOf("absent.texttransform"), source.effects.map { it["id"] })

        val project = Scene.parse(
            """<scene title="p" width="1080" height="1080" fps="30" totalTime="2000">
              <text id="10" label="MyText" startTime="0" endTime="2000" size="36"><content>World</content></text>
            </scene>""",
        )
        val applied = applyPreset(project.layer(10L)!!, source, saved.id)
        assertEquals(listOf("absent.texttransform"), applied.effects.map { it["id"] })
    }

    @Test fun previouslySavedForeignPresetMigratesOnLoadAndAppliesToMultiSelection() {
        val store = PresetStore(tmp.newFolder("saved"))
        val id = store.save(Scene.parse(presetXml))
        val loaded = store.list(migration).single { it.id == id }
        val project = Scene.parse(
            """<scene title="p" width="1080" height="1080" fps="30" totalTime="2000">
              <text id="10" label="T1" startTime="0" endTime="2000" size="36"><content>A</content></text>
            </scene>""",
        )
        val updated = project.applyPresetToLayers(setOf(10L), loaded)
        assertEquals(listOf("absent.texttransform"), updated.layer(10L)!!.effects.map { it["id"] })
    }
}
