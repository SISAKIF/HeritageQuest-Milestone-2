package com.example.heritagequest

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Device-only demonstration accounts. No cloud privileges or identity verification. */
class LocalAccounts(private val store: Store) {
    interface Store {
        fun get(key: String): String?
        fun put(values: Map<String, String>): Boolean
    }
    data class Account(val id: String, val email: String, val admin: Boolean)
    data class Result(val account: Account? = null, val error: String? = null)
    private val random = SecureRandom()
    private fun normalize(email: String) = email.trim().lowercase(Locale.ROOT)
    private fun key(email: String) = "account:" + normalize(email)
    private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it.toInt() and 255) }
    private fun unhex(s: String): ByteArray = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    private fun hash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 600_000, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }
    private fun account(email: String, parts: List<String>) = Account(parts[0], normalize(email), parts[1] == "admin")
    @Synchronized fun register(email: String, password: String, confirmation: String): Result {
        MilestoneLogic.authError(email,password,confirmation)?.let { return Result(error=it) }
        if (email.length > 254 || password.length > 256) return Result(error="Input is too long.")
        if (store.get(key(email)) != null) return Result(error="An account already exists on this device.")
        val id = UUID.randomUUID().toString()
        val admin = store.get("first_account") == null
        val salt = ByteArray(16).also(random::nextBytes)
        val entry = listOf(id, if(admin) "admin" else "member", hex(salt), hex(hash(password,salt))).joinToString(":")
        val values = mutableMapOf(key(email) to entry, "session" to normalize(email))
        if(admin) values["first_account"] = id
        return if(store.put(values)) Result(Account(id,normalize(email),admin)) else Result(error="Could not save account.")
    }
    @Synchronized fun login(email: String, password: String): Result {
        if(MilestoneLogic.authError(email,password)!=null || email.length>254 || password.length>256) return Result(error="Invalid email or password.")
        val parts = store.get(key(email))?.split(":") ?: return Result(error="Invalid email or password.")
        val ok = runCatching { parts.size==4 && MessageDigest.isEqual(hash(password,unhex(parts[2])),unhex(parts[3])) }.getOrDefault(false)
        if(!ok) return Result(error="Invalid email or password.")
        return if(store.put(mapOf("session" to normalize(email)))) Result(account(email,parts)) else Result(error="Could not save session.")
    }
    @Synchronized fun current(): Account? {
        val email = store.get("session")?.takeIf{it.isNotEmpty()} ?: return null
        val parts = store.get(key(email))?.split(":") ?: return null
        return if(parts.size==4) account(email,parts) else null
    }
    @Synchronized fun logout(): Boolean = store.put(mapOf("session" to ""))
}
