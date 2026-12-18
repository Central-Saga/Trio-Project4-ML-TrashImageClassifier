package com.trio.trashlens.audit

import java.io.File

/**
 * Utilitas bersama untuk test kontrak audit.
 *
 * Test berjalan dari direktori modul `android/app`, jadi path repo dihitung
 * relatif dari `user.dir`.
 */
object AuditPaths {
    val repoRoot: File by lazy {
        var dir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (!File(dir, "ml-contract").isDirectory) {
            val parent = dir.parentFile ?: break
            dir = parent
        }
        dir
    }

    val androidModule: File by lazy { File(repoRoot, "android/app") }

    val appMain: File by lazy { File(androidModule, "src/main") }

    val appTest: File by lazy { File(androidModule, "src/test") }

    val kotlinMain: File by lazy { File(appMain, "java/com/trio/trashlens") }

    fun mainSourceFiles(): List<File> {
        if (!kotlinMain.isDirectory) return emptyList()
        return kotlinMain
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .toList()
    }

    fun mainSourceText(): String = mainSourceFiles().joinToString("\n") { it.readText() }

    fun relativeToRepo(file: File): String =
        file.absoluteFile.toPath().let { path ->
            runCatching {
                path
                    .toString()
                    .removePrefix(repoRoot.absolutePath)
                    .replace('\\', '/')
                    .trimStart('/')
            }.getOrDefault(file.name)
        }
}

/** Membaca file sumber relatif terhadap root repo, gagal bila tidak ada. */
fun repoFile(relativePath: String): File {
    val file = File(AuditPaths.repoRoot, relativePath)
    check(file.exists()) { "File kontrak tidak ditemukan: $relativePath" }
    return file
}

/** Semua file Kotlin produksi. */
fun productionSources(): List<File> = AuditPaths.mainSourceFiles()

/** Teks gabungan semua file Kotlin produksi. */
fun productionSourceText(): String = AuditPaths.mainSourceText()
