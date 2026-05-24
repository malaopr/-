package org.example

import kotlinx.coroutines.*
import java.io.File
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption

data class DownloadStats(
    val totalTimeMs: Long,
    val successCount: Int,
    val failureCount: Int
)

object ImageDownloader {

    fun run(urls: List<String>, outputDir: String): DownloadStats = runBlocking {
        val outputFolder = File(outputDir).also { it.mkdirs() }

        var successCount = 0
        var failureCount = 0
        val total = urls.size
        val startTime = System.currentTimeMillis()

        val mutex = kotlinx.coroutines.sync.Mutex()
        var completed = 0

        val jobs = urls.mapIndexed { index, url ->
            async(Dispatchers.IO) {
                try {
                    val fileName = "image_${index + 1}.jpg"
                    val targetFile = outputFolder.resolve(fileName)

                    URL(url).openStream().use { input ->
                        Files.copy(input, targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    }

                    mutex.withLock {
                        completed++
                        successCount++
                        println("Downloaded $completed/$total — $fileName")
                    }

                    true
                } catch (e: Exception) {
                    mutex.withLock {
                        completed++
                        failureCount++
                        println("Failed    $completed/$total — url #${index + 1}: ${e.message}")
                    }
                    false
                }
            }
        }

        jobs.awaitAll()

        val totalTimeMs = System.currentTimeMillis() - startTime

        println("\n=== Статистика ===")
        println("Общее время:          ${totalTimeMs} мс")
        println("Успешно загружено:    $successCount / $total")
        println("Ошибок:               $failureCount / $total")

        DownloadStats(
            totalTimeMs = totalTimeMs,
            successCount = successCount,
            failureCount = failureCount
        )
    }
}

fun main() {
    val urls = List(10) { "https://picsum.photos/200/300?random=${it + 1}" }

    println("Начинаем загрузку ${urls.size} изображений...")
    println()

    val stats = ImageDownloader.run(urls, outputDir = "downloads")

    println()
    println("Программа завершена. Результаты сохранены в папке 'downloads'")
}