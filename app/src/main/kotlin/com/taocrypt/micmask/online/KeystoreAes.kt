package com.taocrypt.micmask.online

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * No. 49 (B19): única obtención de clave AES-256-GCM del Android
 * Keystore. Antes estaba clonada en OnlineEngine y en
 * FreeLlmEngineService, idéntica salvo el alias.
 *
 * Los alias son EXACTOS y no se renombran nunca: cambiarlos dejaría
 * indescifrables las claves ya guardadas de Dujani (claves de
 * proveedores en "online_keys" y la clave de cifrado del motor
 * FreeLLMAPI). Cada alias conserva su clave; no se fusionan entre sí.
 */
object KeystoreAes {
    /** Claves de proveedores Online (OnlineEngine). No renombrar. */
    const val ALIAS_ONLINE_KEYS = "micmask_online_keys"
    /** Clave que cifra la clave de la SQLite del motor FreeLLMAPI. No renombrar. */
    const val ALIAS_FREELLM_MOTOR = "micmask-freellmapi-motor"

    /** Clave existente del alias o una nueva con los mismos parámetros de siempre. */
    fun secretKey(alias: String): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }
}
