#include <jni.h>
#include <string>
#include <vector>
#include <android/log.h>
#include <cstring>
#include "llama.h"

// Logcat
#define LOG_TAG "NATIVE_LIB"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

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

    // 2️⃣ Load model
    llama_model_params mparams = llama_model_default_params();
    mparams.use_mmap = true;
    mparams.use_mlock = false;

    llama_model* model = llama_load_model_from_file(model_path, mparams);
    if (!model) {
        return env->NewStringUTF("Model load failed");
    }

    // 3️⃣ Context (small for mobile)
    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = 128;
    cparams.n_batch = 128;

    llama_context* ctx = llama_new_context_with_model(model, cparams);
    if (!ctx) {
        llama_free_model(model);
        return env->NewStringUTF("Context failed");
    }

    // 4️⃣ Tokenize prompt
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

    // 5️⃣ Initial batch (prompt)
    llama_batch batch = llama_batch_init(128, 0, 1);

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

    // 6️⃣ Generate tokens
    std::string output;
    int cur_pos = n_tokens;

    const int max_tokens = 64;

    for (int step = 0; step < max_tokens; step++) {

        const float* logits = llama_get_logits(ctx);
        int vocab_size = llama_vocab_n_tokens(vocab);

        // Greedy selection
        int best = 0;
        for (int i = 1; i < vocab_size; i++) {
            if (logits[i] > logits[best]) best = i;
        }

        if (best == llama_vocab_eos(vocab)) break;

        // ✅ Proper token → UTF-8 decoding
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

            // ✅ Filter junk tokens
            bool hasAlpha = false;
            for (char c : piece) {
                if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                    hasAlpha = true;
                    break;
                }
            }

            if (hasAlpha) {
                output += piece;
            }
        }

        // Early stop if we already have enough text
        if (output.size() >= 64) break;

        // Prepare next batch (ONE token only)
        batch.token[0] = best;
        batch.pos[0] = cur_pos++;
        batch.seq_id[0][0] = 0;
        batch.n_seq_id[0] = 1;
        batch.logits[0] = true;
        batch.n_tokens = 1;

        llama_decode(ctx, batch);
    }

    // 7️⃣ Cleanup
    llama_batch_free(batch);
    llama_free(ctx);
    llama_free_model(model);

    env->ReleaseStringUTFChars(modelPath, model_path);
    env->ReleaseStringUTFChars(prompt, prompt_cstr);

    return env->NewStringUTF(output.c_str());
}
