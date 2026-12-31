package com.katarem.yourvitality.food.pro

import com.katarem.yourvitality.data.food.pro.AndroidProFoodModel
import com.katarem.yourvitality.data.food.pro.hasSha256
import com.katarem.yourvitality.domain.food.pro.ProFoodModelSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.RandomAccessFile

class AndroidProFoodModelTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val modelsDirectory: File by lazy { temporaryFolder.root.resolve("food/pro") }

    private fun model() = AndroidProFoodModel(modelsDirectory = modelsDirectory, ioDispatcher = Dispatchers.Unconfined)

    /** A file of the size of the real model, sparse so the test does not write 2.5 GB. */
    private fun writeModelOfExpectedSize(file: File) {
        file.parentFile.mkdirs()
        RandomAccessFile(file, "rw").use { it.setLength(ProFoodModelSpec.SIZE_BYTES) }
    }

    @Test
    fun aModelIsInstalledOnlyWhenItHasTheExpectedSize() {
        val model = model()
        val file = model.modelFile
        assertFalse(model.isInstalled())

        file.parentFile.mkdirs()
        file.writeText("truncated")
        assertFalse("a file of another size is not an installed model", model.isInstalled())

        RandomAccessFile(file, "rw").use { it.setLength(ProFoodModelSpec.SIZE_BYTES) }
        assertTrue(model.isInstalled())
    }

    @Test
    fun deleteRemovesTheModelAndAnyPartialDownload() =
        runBlocking {
            val model = model()
            writeModelOfExpectedSize(model.modelFile)
            val partial = modelsDirectory.resolve("${ProFoodModelSpec.FILE_NAME}.part")
            partial.writeText("half of it")

            model.delete()

            assertFalse(model.modelFile.exists())
            assertFalse(partial.exists())
            assertFalse(model.isInstalled())
        }

    @Test
    fun theModelLivesInsideTheAppDirectory() {
        assertEquals(modelsDirectory.resolve(ProFoodModelSpec.FILE_NAME).absolutePath, model().modelPath())
    }

    @Test
    fun aFileIsTheExpectedModelOnlyWhenItsSha256Matches() {
        val file = temporaryFolder.newFile("sample.bin")
        file.writeText("abc")
        val sha256OfAbc = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

        assertTrue(file.hasSha256(sha256OfAbc))
        assertFalse(file.hasSha256(ProFoodModelSpec.SHA256))
    }
}
