package com.example.mycalc.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

class VaultStorage(private val context: Context) {

    private val vaultDir = File(context.filesDir, "vault")

    init {
        if (!vaultDir.exists()) {
            vaultDir.mkdir()
        }
    }

    private fun getSecretKey(key: String): SecretKeySpec {
        val keyBytes = key.toByteArray().copyOf(16)
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun encrypt(fileBytes: ByteArray, secretKey: SecretKeySpec): ByteArray {
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        return cipher.doFinal(fileBytes)
    }

    private fun decrypt(fileBytes: ByteArray, secretKey: SecretKeySpec): ByteArray {
        val cipher = Cipher.getInstance("AES")
        cipher.init(Cipher.DECRYPT_MODE, secretKey)
        return cipher.doFinal(fileBytes)
    }

    fun getFiles(category: String): List<VaultFile> {
        val categoryDir = File(vaultDir, category)
        if (!categoryDir.exists()) {
            return emptyList()
        }
        val files = categoryDir.listFiles() ?: return emptyList()
        return files.map { VaultFile(it.name, it.absolutePath, category) }
    }

    fun addFile(category: String, uri: Uri, secretCode: String): VaultFile {
        val categoryDir = File(vaultDir, category)
        if (!categoryDir.exists()) {
            categoryDir.mkdir()
        }
        val file = File(categoryDir, "${System.currentTimeMillis()}.enc")
        val inputStream = context.contentResolver.openInputStream(uri)!!
        val fileBytes = inputStream.readBytes()
        inputStream.close()
        val encryptedBytes = encrypt(fileBytes, getSecretKey(secretCode))
        val outputStream = FileOutputStream(file)
        outputStream.write(encryptedBytes)
        outputStream.close()
        return VaultFile(file.name, file.absolutePath, category)
    }

    fun getFile(path: String, secretCode: String): ByteArray {
        val file = File(path)
        val encryptedBytes = FileInputStream(file).readBytes()
        return decrypt(encryptedBytes, getSecretKey(secretCode))
    }
}