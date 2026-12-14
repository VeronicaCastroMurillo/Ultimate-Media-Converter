package com.github.khangnt.mcp.worker

import android.content.Context
import android.net.Uri
import com.github.khangnt.mcp.APP_FILE_FOLDER
import com.github.khangnt.mcp.FFMPEG_LIB_FILE
import com.github.khangnt.mcp.FFMPEG_TEMP_OUTPUT_FILE
import com.github.khangnt.mcp.LEGACY_FFMPEG_FILE
import com.github.khangnt.mcp.exception.FFmpegBinaryPrepareException
import com.github.khangnt.mcp.db.job.Command
import com.github.khangnt.mcp.util.catchAll
import com.github.khangnt.mcp.util.escapeSingleQuote
import java.io.File
import java.io.FileNotFoundException

/**
 * Created by Khang NT on 1/1/18.
 * Email: khang.neon.1997@gmail.com
 */

data class CommandResolver(
        val command: Command,
        val execCommand: String,
        val sourceOutput: SourceOutputStream,
        val tempFile: File,
        val tempFileSourceInput: SourceInputStream
) {
    companion object {
        @Throws(FileNotFoundException::class)
        fun resolve(
                context: Context,
                jobTempDir: File,
                command: Command
        ): CommandResolver {

            val ffmpegPathResolved = FFmpegPathResolver.resolvePath(context)
            val execCommandBuilder = StringBuilder(ffmpegPathResolved.toString())

            command.inputs.forEachIndexed { index, input ->
                execCommandBuilder.append(" -i")
                val uri = Uri.parse(input)
                when (uri.scheme?.lowercase()) {
                    "file" -> execCommandBuilder.append(" '${formatFileUri(uri)}'")
                    "content", "http", "https" -> {
                        val preparedInput = makeInputTempFile(jobTempDir, index)
                        if (!preparedInput.exists()) {
                            throw FileNotFoundException("Some app data were deleted or moved.\n$preparedInput")
                        }
                        execCommandBuilder.append(" '${formatFileUri(Uri.fromFile(preparedInput))}'")
                    }
                    else -> {
                        throw IllegalArgumentException("Can't resolve input $input")
                    }
                }
            }

            execCommandBuilder.append(" ").append(command.args)

            val finalOutputUri = Uri.parse(command.output)
            if (finalOutputUri.scheme == "file") {
                val outputFolder = File(finalOutputUri.path).parentFile
                if (!outputFolder.exists() && !outputFolder.mkdirs()) {
                    throw FileNotFoundException("Output folder not found: $outputFolder")
                }
            }
            val sourceOutput = ContentResolverSource(context, finalOutputUri)

            // temp file to save ffmpeg output
            val tempFile = File(jobTempDir, FFMPEG_TEMP_OUTPUT_FILE)
            val tempOutputUri = Uri.fromFile(tempFile)
            val tempSourceInput = ContentResolverSource(context, tempOutputUri)
            execCommandBuilder.append(" -y -f ${command.outputFormat} '${formatFileUri(tempOutputUri)}'")

            return CommandResolver(command, execCommandBuilder.toString(),
                    sourceOutput, tempFile, tempSourceInput)
        }

        private fun formatFileUri(uri: Uri): String {
            return "file://${uri.path.orEmpty().escapeSingleQuote()}"
        }
    }

}

object FFmpegPathResolver {

    /**
     * FFmpeg is packaged as lib/<abi>/libffmpeg.so and extracted to nativeLibraryDir at install
     * time (legacy jniLibs packaging). Since Android 10 that is the only app location a binary
     * may be executed from; copying it to app storage and calling setExecutable no longer works.
     */
    @Throws(FFmpegBinaryPrepareException::class)
    fun resolvePath(context: Context): File {
        val ffmpegPath = File(context.applicationInfo.nativeLibraryDir, FFMPEG_LIB_FILE)
        if (!ffmpegPath.exists()) {
            throw FFmpegBinaryPrepareException("FFmpeg binary not found: $ffmpegPath", null)
        }
        // remove the copy left in app storage by versions that extracted ffmpeg from assets
        catchAll { File(context.getDir(APP_FILE_FOLDER, Context.MODE_PRIVATE), LEGACY_FFMPEG_FILE).delete() }
        return ffmpegPath
    }

}
