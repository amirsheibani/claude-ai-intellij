package ir.claudeai.settings

import com.intellij.credentialStore.CredentialAttributes
import com.intellij.credentialStore.Credentials
import com.intellij.credentialStore.generateServiceName
import com.intellij.ide.passwordSafe.PasswordSafe

/** Gateway API key, stored only in the IDE PasswordSafe. [get] may block: never call it on the EDT. */
object GatewaySecret {
    private val attrs get() = CredentialAttributes(generateServiceName("ClaudeAi", "gateway-api-key"))

    fun get(): String? = PasswordSafe.instance.getPassword(attrs)?.takeIf { it.isNotBlank() }

    fun set(value: String?) {
        val v = value?.trim().orEmpty()
        PasswordSafe.instance.set(attrs, if (v.isEmpty()) null else Credentials("gateway", v))
    }
}
