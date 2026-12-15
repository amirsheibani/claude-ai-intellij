package ir.claudeai.settings

import com.intellij.credentialStore.CredentialAttributes
import com.intellij.credentialStore.Credentials
import com.intellij.credentialStore.generateServiceName
import com.intellij.ide.passwordSafe.PasswordSafe

/** Per-provider API key for local models, stored only in the IDE PasswordSafe. May block: never call on the EDT. */
object LocalProviderSecret {
    private fun attrs(name: String) = CredentialAttributes(generateServiceName("ClaudeAi", "local-provider:$name"))

    fun get(name: String): String? = PasswordSafe.instance.getPassword(attrs(name))?.takeIf { it.isNotBlank() }

    fun set(name: String, value: String?) {
        val v = value?.trim().orEmpty()
        PasswordSafe.instance.set(attrs(name), if (v.isEmpty()) null else Credentials("local-provider", v))
    }
}
