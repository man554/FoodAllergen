package com.example.foodallergenslm.model

object AvailableModels {

    val MODELS = listOf(

        // LLaMA
        ModelConfig(
            displayName = "LLaMA-3.2-1B",
            assetFileName = "Llama-3.2-1B-Instruct-Q4_K_M.gguf"
        ),
        ModelConfig(
            displayName = "LLaMA-3.2-3B",
            assetFileName = "Llama-3.2-3B-Instruct-Q4_K_M.gguf"
        ),

        // Qwen
        ModelConfig(
            displayName = "Qwen2.5-0.5B",
            assetFileName = "qwen2.5-0.5b-instruct-q4_k_m.gguf"
        ),
        ModelConfig(
            displayName = "Qwen2.5-3B",
            assetFileName = "qwen2.5-3b-instruct-q4_k_m.gguf"
        ),

        // Phi
        ModelConfig(
            displayName = "Phi-3.5 Mini",
            assetFileName = "Phi-3.5-mini-instruct-Q4_K_M.gguf"
        ),
        ModelConfig(
            displayName = "Phi-3 Mini (4K)",
            assetFileName = "Phi-3-mini-4k-instruct-q4.gguf"
        ),

        // Gemma-based
        ModelConfig(
            displayName = "Vikhr-Gemma-2B",
            assetFileName = "Vikhr-Gemma-2B-instruct-Q4_K_M.gguf"
        ),
    )
}
