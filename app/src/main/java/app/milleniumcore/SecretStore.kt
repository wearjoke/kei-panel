package app.milleniumcore

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Токен и ключи хранятся только зашифрованными (AES-256-GCM, ключ в Android Keystore
 * и не покидает защищённое хранилище). В открытом виде значения живут лишь в памяти.
 */
object SecretStore {
    private const val ALIAS = "millenium_core_aes"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun enc(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + ct, Base64.NO_WRAP)
    }

    private fun dec(s: String): String {
        val b = Base64.decode(s, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, b, 0, 12))
        return String(cipher.doFinal(b, 12, b.size - 12), Charsets.UTF_8)
    }

    private fun load(c: Context): JSONObject =
        try { JSONObject(P.secrets(c).readText()) } catch (_: Exception) { JSONObject() }

    @Synchronized
    fun get(c: Context, name: String): String? {
        val s = load(c).optString(name, "")
        if (s.isEmpty()) return null
        return try { dec(s) } catch (_: Exception) { null }
    }

    fun has(c: Context, name: String) = load(c).optString(name, "").isNotEmpty()

    @Synchronized
    fun set(c: Context, name: String, value: String) {
        val j = load(c)
        if (value.isBlank()) j.remove(name) else j.put(name, enc(value.trim()))
        atomicWrite(P.secrets(c), j.toString())
    }
}
