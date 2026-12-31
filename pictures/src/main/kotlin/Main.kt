import dev.ftch.colors.Palette
import java.io.File

/** `FOLDER [FFMPEG…]`: writes all pictures there, and the video too if ffmpeg is given. */
fun main(args: Array<String>) {
    val folder = File(args.first())
    val ffmpeg = args.drop(1)
    overview().save(File(folder, "overview.png"))
    releaseAndPullRequest().save(File(folder, "release-and-pull-request.png"))
    if (ffmpeg.isNotEmpty()) video(Palette.Default, File(folder, "button.mp4"), ffmpeg)
}
