package de.thomaskuenneth.smsrelay

import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class ArtworkTest {

    private val root = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "artwork/render_app_icon.py").exists() }

    private val generated = listOf(
        "artwork/app_icon.svg",
        "artwork/app_icon_monochrome.svg",
        "app/src/main/res/drawable/ic_launcher_background.xml",
        "app/src/main/res/drawable/ic_launcher_foreground.xml",
        "app/src/main/res/drawable/ic_launcher_monochrome.xml",
        "app/src/main/res/mipmap-anydpi/ic_launcher.xml",
        "app/src/main/res/mipmap-anydpi/ic_launcher_round.xml",
        "app/src/main/ic_launcher-playstore.png"
    )

    private val preview = listOf("artwork/GitHub social media preview.png")

    @Test
    fun `the script writes the icon files that are committed`() = reproduces("render_app_icon.py", generated)

    @Test
    fun `the script writes the social media preview that is committed`() =
        reproduces("render_github_preview.py", preview)

    private fun reproduces(script: String, generated: List<String>) {
        val before = generated.associateWith { digest(File(root, it)) }

        val render = ProcessBuilder("python", script)
            .directory(File(root, "artwork"))
            .redirectErrorStream(true)
        val process = try {
            render.start()
        } catch (e: java.io.IOException) {
            assumeTrue("python and ImageMagick are needed to run $script: ${e.message}", false)
            return
        }
        val output = process.inputStream.bufferedReader().readText()
        assumeTrue("$script needs ImageMagick on the path:\n$output", process.waitFor() == 0)

        generated.forEach { path ->
            assertEquals("$path differs from what the script writes", before[path], digest(File(root, path)))
        }
    }

    private fun digest(file: File) = MessageDigest.getInstance("SHA-256")
        .digest(file.readBytes())
        .joinToString("") { "%02x".format(it) }
}
