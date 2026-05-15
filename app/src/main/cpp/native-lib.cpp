#include <jni.h>
#include <string>
#include <vector>
#include <cstring>
#include <android/log.h>

#include "llama.h"

// =====================
// Logging
// =====================
#define LOG_TAG "NATIVE_LIB"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// =====================
// Backend state
// =====================
static bool backend_initialized = false;

// =====================
// Model detection
// =====================
bool is_gemma(const std::string &model_name) {
    return model_name.find("gemma") != std::string::npos;
}

// =====================
// Task prompt (REPLACES PromptBuilder.kt)
// =====================
std::string build_task_prompt(const std::string &ingredients) {
    return
            "You are an allergen classifier.\n\n"
            "Ingredients:\n"
            + ingredients + "\n\n"
                            "From this list ONLY:\n"
                            "milk, egg, peanut, tree nut, soy, wheat, sesame, fish, shellfish\n\n"
                            "Output rules:\n"
                            "- Output ONLY a comma-separated list of allergens from the allowed list\n"
                            "- If no allergens are present, output exactly: none\n"
                            "- Do NOT explain\n"
                            "- Do NOT add any other text\n";
}

// =====================
// Full prompt builder (headers only differ)
// =====================
std::string build_prompt(
        const std::string &model_name,
        const std::string &ingredients
) {
    std::string task = build_task_prompt(ingredients);

    if (is_gemma(model_name)) {
        LOGI("Using GEMMA headers");
        return
                "<bos>\n"
                "<start_of_turn>user\n"
                + task + "\n"
                         "<end_of_turn>\n"
                         "<start_of_turn>model\n";
    } else {
        LOGI("Using STANDARD headers");
        return
                "<|begin_of_text|>\n"
                "<|start_header_id|>system<|end_header_id|>\n"
                "You are a helpful assistant.\n"
                "<|eot_id|>\n"
                "<|start_header_id|>user<|end_header_id|>\n"
                + task + "\n"
                         "<|eot_id|>\n"
                         "<|start_header_id|>assistant<|end_header_id|>\n";
    }
}

// =====================
// JNI entry point
// =====================
extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_foodallergenslm_MainActivity_runInference(
        JNIEnv *env,
        jobject /* this */,
        jstring modelPath,
        jstring ingredientsInput
) {
    const char *model_path_c = env->GetStringUTFChars(modelPath, nullptr);
    const char *ingredients_c = env->GetStringUTFChars(ingredientsInput, nullptr);

    if (!model_path_c || !ingredients_c) {
        return env->NewStringUTF("Invalid input");
    }

    std::string model_name(model_path_c);
    std::string ingredients(ingredients_c);

    // =====================
    // Init backend ONCE
    // =====================
    if (!backend_initialized) {
        llama_backend_init();
        backend_initialized = true;
    }

    // =====================
    // Load model
    // =====================
    llama_model_params mparams = llama_model_default_params();
    mparams.use_mmap  = true;
    mparams.use_mlock = false;

    llama_model *model = llama_load_model_from_file(model_path_c, mparams);
    if (!model) {
        return env->NewStringUTF("Model load failed");
    }

    // =====================
    // Create context
    // =====================
    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx   = 512;
    cparams.n_batch = 512;

    llama_context *ctx = llama_new_context_with_model(model, cparams);
    if (!ctx) {
        llama_free_model(model);
        return env->NewStringUTF("Context creation failed");
    }

    // =====================
    // Build FINAL prompt
    // =====================
    std::string final_prompt = build_prompt(model_name, ingredients);

    LOGI("Final prompt length: %zu", final_prompt.length());

    // =====================
    // Tokenize
    // =====================
    const llama_vocab *vocab = llama_model_get_vocab(model);

    std::vector<llama_token> tokens(512);

    int n_tokens = llama_tokenize(
            vocab,
            final_prompt.c_str(),
            final_prompt.length(),
            tokens.data(),
            tokens.size(),
            true,
            false
    );

    if (n_tokens <= 0) {
        llama_free(ctx);
        llama_free_model(model);
        return env->NewStringUTF("Tokenization failed");
    }

    // =====================
    // Initial batch (prompt)
    // =====================
    llama_batch batch = llama_batch_init(512, 0, 1);

    for (int i = 0; i < n_tokens; i++) {
        batch.token[i]     = tokens[i];
        batch.pos[i]       = i;
        batch.seq_id[i][0] = 0;
        batch.n_seq_id[i]  = 1;
        batch.logits[i]    = false;
    }

    batch.logits[n_tokens - 1] = true;
    batch.n_tokens = n_tokens;

    llama_decode(ctx, batch);

    // =====================
    // Generation loop
    // =====================
    std::string output;
    int cur_pos = n_tokens;
    const int max_tokens = 32;

    for (int step = 0; step < max_tokens; step++) {

        const float *logits = llama_get_logits(ctx);
        int vocab_size = llama_vocab_n_tokens(vocab);

        // Greedy sampling
        int best = 0;
        for (int i = 1; i < vocab_size; i++) {
            if (logits[i] > logits[best]) {
                best = i;
            }
        }

        if (best == llama_vocab_eos(vocab)) {
            break;
        }

        char buf[64];
        int n = llama_token_to_piece(
                vocab,
                best,
                buf,
                sizeof(buf),
                0,
                false
        );

        if (n > 0) {
            std::string piece(buf, n);
            output += piece;
        }

        // Prepare next token
        batch.token[0]     = best;
        batch.pos[0]       = cur_pos++;
        batch.seq_id[0][0] = 0;
        batch.n_seq_id[0]  = 1;
        batch.logits[0]    = true;
        batch.n_tokens     = 1;

        llama_decode(ctx, batch);
    }

    // =====================
    // Cleanup
    // =====================
    llama_batch_free(batch);
    llama_free(ctx);
    llama_free_model(model);

    env->ReleaseStringUTFChars(modelPath, model_path_c);
    env->ReleaseStringUTFChars(ingredientsInput, ingredients_c);

    return env->NewStringUTF(output.c_str());
}
