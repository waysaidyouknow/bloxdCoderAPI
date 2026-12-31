package com.example.data.local

import android.content.Context

class TrainPromptStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCustomPrompt(): String? {
        val raw = prefs.getString(KEY_CUSTOM_PROMPT, null)?.trim()
        return raw?.takeIf { it.isNotEmpty() }
    }

    fun saveCustomPrompt(prompt: String?) {
        val clean = prompt?.trim()
        if (clean.isNullOrEmpty()) {
            prefs.edit().remove(KEY_CUSTOM_PROMPT).apply()
        } else {
            prefs.edit().putString(KEY_CUSTOM_PROMPT, clean).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "bloxd_coder_train_prompt"
        private const val KEY_CUSTOM_PROMPT = "custom_api_train_prompt"
    }
}
