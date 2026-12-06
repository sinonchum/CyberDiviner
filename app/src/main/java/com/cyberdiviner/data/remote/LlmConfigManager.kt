package com.cyberdiviner.data.remote

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import com.cyberdiviner.engine.Persona

/**
 * Manages persistence of LLM configuration and persona selection
 * using Jetpack DataStore.
 */
class LlmConfigManager(private val context: Context) {

    companion object {
        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("cyberdiviner_llm")

        private val KEY_API_KEY = stringPreferencesKey("api_key")
        private val KEY_PROVIDER = stringPreferencesKey("provider")
        private val KEY_MODEL_ID = stringPreferencesKey("model_id")
        private val KEY_BASE_URL = stringPreferencesKey("base_url")
        private val KEY_PERSONA_ID = stringPreferencesKey("persona_id")
        private val KEY_TEMPERATURE = stringPreferencesKey("temperature")
        private val KEY_INFERENCE_MODE = stringPreferencesKey("inference_mode")
        private val KEY_OFFLINE_MODEL_VARIANT = stringPreferencesKey("offline_model_variant")
        private val KEY_OFFLINE_MODEL_ENABLED = booleanPreferencesKey("offline_model_enabled")
        private val KEY_VISION_LLM_ENABLED = booleanPreferencesKey("vision_llm_enabled")
    }

    // ── Reactive streams (for UI) ───────────────────────────────────────────

    val apiKey: Flow<String> = context.dataStore.data.map { it[KEY_API_KEY] ?: "" }
    val provider: Flow<String> = context.dataStore.data.map { it[KEY_PROVIDER] ?: LlmProvider.OPENAI_COMPATIBLE.name }
    val modelId: Flow<String> = context.dataStore.data.map { it[KEY_MODEL_ID] ?: "deepseek-chat" }
    val baseUrl: Flow<String> = context.dataStore.data.map { it[KEY_BASE_URL] ?: "https://api.deepseek.com" }
    val personaId: Flow<String> = context.dataStore.data.map { it[KEY_PERSONA_ID] ?: Persona.DEFAULT.id }
    val temperature: Flow<Double> = context.dataStore.data.map {
        it[KEY_TEMPERATURE]?.toDoubleOrNull() ?: 0.7
    }
    val inferenceMode: Flow<String> = context.dataStore.data.map { it[KEY_INFERENCE_MODE] ?: "AUTO" }
    val offlineModelVariant: Flow<String> = context.dataStore.data.map { it[KEY_OFFLINE_MODEL_VARIANT] ?: "BASE_GEMMA_3_1B" }
    val offlineModelEnabled: Flow<Boolean> = context.dataStore.data.map { it[KEY_OFFLINE_MODEL_ENABLED] ?: false }
    val visionLlmEnabled: Flow<Boolean> = context.dataStore.data.map { it[KEY_VISION_LLM_ENABLED] ?: true }

    // ── Setters ─────────────────────────────────────────────────────────────

    suspend fun setApiKey(key: String) {
        context.dataStore.edit { it[KEY_API_KEY] = key }
    }

    suspend fun setProvider(provider: LlmProvider) {
        context.dataStore.edit { it[KEY_PROVIDER] = provider.name }
    }

    suspend fun setModelId(modelId: String) {
        context.dataStore.edit { it[KEY_MODEL_ID] = modelId }
    }

    suspend fun setBaseUrl(url: String) {
        context.dataStore.edit { it[KEY_BASE_URL] = url }
    }

    suspend fun setPersonaId(personaId: String) {
        context.dataStore.edit { it[KEY_PERSONA_ID] = personaId }
    }

    suspend fun setTemperature(temp: Double) {
        context.dataStore.edit { it[KEY_TEMPERATURE] = temp.toString() }
    }

    suspend fun setInferenceMode(mode: String) {
        context.dataStore.edit { it[KEY_INFERENCE_MODE] = mode }
    }

    suspend fun setOfflineModelVariant(variant: String) {
        context.dataStore.edit { it[KEY_OFFLINE_MODEL_VARIANT] = variant }
    }

    suspend fun setOfflineModelEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_OFFLINE_MODEL_ENABLED] = enabled }
    }

    suspend fun setVisionLlmEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_VISION_LLM_ENABLED] = enabled }
    }

    /**
     * Populate default provider settings only when keys have not yet been saved.
     * Never overwrites user-configured values across app restarts.
     */
    suspend fun initializeDefaultsIfUnset(
        defaultBaseUrl: String,
        defaultModelId: String,
        defaultProvider: LlmProvider
    ) {
        context.dataStore.edit { prefs ->
            if (prefs[KEY_BASE_URL].isNullOrBlank()) {
                prefs[KEY_BASE_URL] = defaultBaseUrl
            }
            if (prefs[KEY_MODEL_ID].isNullOrBlank()) {
                prefs[KEY_MODEL_ID] = defaultModelId
            }
            if (prefs[KEY_PROVIDER].isNullOrBlank()) {
                prefs[KEY_PROVIDER] = defaultProvider.name
            }
        }
    }

    // ── Config builder ──────────────────────────────────────────────────────

    /**
     * Build an [LlmConfig] from persisted settings.
     * Returns null if API key is not set.
     */
    suspend fun buildConfig(systemPrompt: String? = null): LlmConfig? {
        val key = apiKey.first().trim()
        if (key.isBlank()) return null

        val providerName = provider.first()
        val model = modelId.first().trim().ifBlank { "deepseek-chat" }
        val base = baseUrl.first().trim().ifBlank { null }
        val temp = temperature.first()

        val llmProvider = try {
            LlmProvider.valueOf(providerName)
        } catch (_: Exception) {
            LlmProvider.OPENAI
        }

        return LlmConfig(
            apiKey = key,
            model = LlmModel(
                provider = llmProvider,
                modelId = model,
                baseUrl = base
            ),
            temperature = temp,
            systemPrompt = systemPrompt
        )
    }
}
