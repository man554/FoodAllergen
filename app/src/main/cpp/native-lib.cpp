#include <jni.h>
#include <string>
#include <android/log.h>
#include "llama.h"
#include <vector>
#include <chrono>

// Tag for Logcat
#define LOG_TAG "NATIVE_LIB"

// Convenience macro
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_foodallergenslm_MainActivity_echoFromNative(
        JNIEnv* env,
        jobject /* this */,
        jstring input
) {
    LOGI("echoFromNative() called");

    // Convert jstring -> std::string
    const char* cstr = env->GetStringUTFChars(input, nullptr);
    if (cstr == nullptr) {
        LOGE("Failed to get UTF chars");
        return env->NewStringUTF("");
    }

    std::string text(cstr);
    env->ReleaseStringUTFChars(input, cstr);

    LOGI("Received input: %s", text.c_str());

    // Echo back
    return env->NewStringUTF(text.c_str());
}

static bool backend_initialized = false;

extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_foodallergenslm_MainActivity_runInference(
        JNIEnv* env,
        jobject,
        jstring modelPath,
        jstring prompt
) {
    const char* model_path = env->GetStringUTFChars(modelPath, nullptr);
    const char* prompt_cstr = env->GetStringUTFChars(prompt, nullptr);

    if (!model_path || !prompt_cstr) {
        return env->NewStringUTF("Invalid input");
    }

    // 1️⃣ Init backend ONCE
    if (!backend_initialized) {
        llama_backend_init();
        backend_initialized = true;
    }

    // 2️⃣ Load model (mmap only)
    llama_model_params mparams = llama_model_default_params();
    mparams.use_mmap = true;
    mparams.use_mlock = false;

    llama_model* model = llama_load_model_from_file(model_path, mparams);
    if (!model) {
        return env->NewStringUTF("Model load failed");
    }

    // 3️⃣ Small context (CRITICAL)
    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = 128;        // 🔴 MUST be small
    cparams.n_batch = 128;

    llama_context* ctx = llama_new_context_with_model(model, cparams);
    if (!ctx) {
        llama_free_model(model);
        return env->NewStringUTF("Context failed");
    }

    // 4️⃣ Tokenize
    const llama_vocab* vocab = llama_model_get_vocab(model);

    std::vector<llama_token> tokens(128);
    int n_tokens = llama_tokenize(
            vocab,
            prompt_cstr,
            strlen(prompt_cstr),
            tokens.data(),
            tokens.size(),
            true,
            false
    );

    if (n_tokens <= 0) {
        llama_free(ctx);
        llama_free_model(model);
        return env->NewStringUTF("Tokenize failed");
    }

    // 5️⃣ Single batch (NO loop allocations)
    llama_batch batch = llama_batch_init(n_tokens, 0, 1);

    for (int i = 0; i < n_tokens; i++) {
        batch.token[i] = tokens[i];
        batch.pos[i] = i;
        batch.seq_id[i][0] = 0;
        batch.n_seq_id[i] = 1;
        batch.logits[i] = false;
    }

    batch.logits[n_tokens - 1] = true;
    batch.n_tokens = n_tokens;

    llama_decode(ctx, batch);

    // 6️⃣ Read ONE token only (classification-style)
    const float* logits = llama_get_logits(ctx);
    int vocab_size = llama_vocab_n_tokens(vocab);

    int best = 0;
    for (int i = 1; i < vocab_size; i++) {
        if (logits[i] > logits[best]) best = i;
    }

    const char* token_text = llama_vocab_get_text(vocab, best);

    std::string output = token_text ? token_text : "(null)";

    // 7️⃣ Cleanup
    llama_batch_free(batch);
    llama_free(ctx);
    llama_free_model(model);

    env->ReleaseStringUTFChars(modelPath, model_path);
    env->ReleaseStringUTFChars(prompt, prompt_cstr);

    return env->NewStringUTF(output.c_str());
}



