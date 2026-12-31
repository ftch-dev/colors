import dev.ftch.colors.Look
import dev.ftch.colors.Palette
import java.io.File
import kotlin.math.roundToInt

/** `FOLDER [FFMPEG…]`: writes all pictures there, and the videos too if ffmpeg is given. */
fun main(args: Array<String>) {
    val folder = File(args.first())
    val ffmpeg = args.drop(1)
    comparison().save(File(folder, "looks-a-b-c.png"))
    paletteSheet().save(File(folder, "palettes.png"))
    Look.entries.forEachIndexed { index, look ->
        val name = "${"abc"[index]}-${look.name.lowercase()}"
        stateSheet(look).save(File(folder, "$name-states.png"))
        releaseAndPullRequest(look).save(File(folder, "$name-release-and-pull-request.png"))
        if (ffmpeg.isNotEmpty()) {
            val stills = listOf(1.2f, 1.7f, 2.2f, 2.7f, 3.5f, 3.7f, 3.85f, 4.05f, 4.2f, 4.8f)
                .associateWith { File(folder, "stills/$name-${(it * 100).roundToInt()}.png") }
            video(look, Palette.Lagoon, File(folder, "$name.mp4"), ffmpeg, stills)
        }
    }
}
