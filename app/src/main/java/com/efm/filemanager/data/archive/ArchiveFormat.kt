package com.efm.filemanager.data.archive

/**
 * Archive container formats EFM understands. RAR's compression format is proprietary, so it is
 * read-only here -- there is no free, legal way to *write* a `.rar` file, only to read one (via
 * the open [junrar](https://github.com/junrar/junrar) library).
 */
enum class ArchiveFormat(
    val extension: String,
    val canCompress: Boolean,
) {
    ZIP("zip", canCompress = true),
    SEVEN_ZIP("7z", canCompress = true),
    RAR("rar", canCompress = false),
    ;

    companion object {
        /** The formats a new archive can be created in, for a format picker. */
        val compressible: List<ArchiveFormat> get() = entries.filter { it.canCompress }

        fun fromFileName(name: String): ArchiveFormat? {
            val extension = name.substringAfterLast('.', "").lowercase()
            return entries.find { it.extension == extension }
        }
    }
}
