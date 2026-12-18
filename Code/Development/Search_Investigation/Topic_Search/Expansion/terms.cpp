// Only locally authored search prompts enter this process. No index, source text or judgments.
#include "llama.h"
#include <chrono>
#include <fstream>
#include <iostream>
#include <stdexcept>
#include <string>
#include <sys/resource.h>
#include <vector>

using Clock = std::chrono::steady_clock;
static double elapsed(Clock::time_point start) {
    return std::chrono::duration<double, std::milli>(Clock::now()-start).count();
}

// Stop after a single list of up to six words. No digits, fields, extra lines or document mode.
static const char* grammar = R"(root ::= " "? word (sep word){0,5} "\n"?
sep ::= " " | ", " | ","
word ::= [a-zA-ZäöüÄÖÜß\u0621-\u063a\u0641-\u065f\u0671-\u06d3]{1,24}
)";

static std::string format(const std::string& model, const std::string& query) {
    if (model=="qmd") {
        return "<|im_start|>user\n/no_think Expand this search query: "+query+
               "<|im_end|>\n<|im_start|>assistant\nlex:";
    }
    if (model=="gemma") {
        return "<start_of_turn>user\nGive up to six search keywords or synonyms in the user's language. "
               "Preserve the intent. Keywords only. No answers, quotations or references.\nSearch: "+query+
               "<end_of_turn>\n<start_of_turn>model\nKeywords:";
    }
    throw std::runtime_error("Expected qmd or gemma");
}

static void evaluate(llama_context* ctx, llama_batch_ext* batch, llama_token* ids, int n, int pos) {
    llama_batch_ext_clear(batch);
    for (int i=0;i<n;++i) {
        const auto row=llama_batch_ext_add_token(batch,0,ids[i]);
        const llama_pos offset=pos+i;
        llama_batch_ext_set_pos(batch,row,&offset);
    }
    llama_batch_ext_set_output_logits(batch,n-1,true);
    if (llama_process(ctx,LLAMA_PROCESS_TYPE_DECODE,batch))
        throw std::runtime_error("Model inference failed at position "+std::to_string(pos));
}

int main(int argc, char** argv) try {
    if (argc!=4) throw std::runtime_error("Expected MODEL NAME and INPUT");
    const auto start=Clock::now();
    llama_backend_init();
    auto mp=llama_model_default_params();
    mp.n_gpu_layers=0;
    auto model=llama_model_load_from_file(argv[1],mp);
    if (!model) throw std::runtime_error("Cannot load GGUF");
    auto vocab=llama_model_get_vocab(model);
    auto cp=llama_context_default_params();
    cp.n_ctx=512;
    cp.n_batch=384;
    cp.n_ubatch=384;
    cp.n_threads=cp.n_threads_batch=3;
    auto ctx=llama_init_from_model(model,cp);
    if (!ctx) throw std::runtime_error("Cannot create CPU context");
    auto batch=llama_batch_ext_init(ctx);
    auto chain=llama_sampler_chain_init(llama_sampler_chain_default_params());
    auto rules=llama_sampler_init_grammar(vocab,grammar,"root");
    if (!rules || !chain || !batch) throw std::runtime_error("Missing grammar, chain or batch");
    llama_sampler_chain_add(chain,rules);
    llama_sampler_chain_add(chain,llama_sampler_init_greedy());
    std::cout << "load_ms\t" << elapsed(start) << std::endl;
    std::ifstream input(argv[3]);
    if (!input) throw std::runtime_error("Missing query file");
    std::string line;
    while (std::getline(input,line)) {
        auto sep=line.find('\t');
        if (sep==std::string::npos || line.find('\t',sep+1)!=std::string::npos)
            throw std::runtime_error("Expected identifier and query");
        auto key=line.substr(0,sep);
        const auto tick=Clock::now();
        llama_memory_clear(llama_get_memory(ctx),true);
        llama_sampler_reset(chain);
        auto prompt=format(argv[2],line.substr(sep+1));
        std::vector<llama_token> ids(384);
        int n=llama_tokenize(vocab,prompt.c_str(),prompt.size(),ids.data(),ids.size(),true,true);
        if (n<=0 || n>384) throw std::runtime_error("Prompt does not fit: "+key);
        evaluate(ctx,batch,ids.data(),n,0);
        std::string terms;
        double first=0;
        int generated=0;
        while (true) {
            // llama_sampler_sample already accepts the token into the grammar.
            auto token=llama_sampler_sample(chain,ctx,-1);
            if (!generated) first=elapsed(tick);
            if (llama_vocab_is_eog(vocab,token)) break;
            char piece[256];
            int len=llama_token_to_piece(vocab,token,piece,sizeof(piece),0,false);
            if (len<=0 || generated>=64) throw std::runtime_error("Invalid token or limit exceeded: "+key);
            terms.append(piece,len);
            generated++;
            if (terms.back()=='\n') { terms.pop_back(); break; }
            evaluate(ctx,batch,&token,1,n++);
        }
        if (terms.empty()) throw std::runtime_error("Empty expansion: "+key);
        std::cout << key << '\t' << first << '\t' << elapsed(tick) << '\t' << generated << '\t' << terms << std::endl;
    }
    rusage usage{};
    if (getrusage(RUSAGE_SELF,&usage)) throw std::runtime_error("Missing peak memory");
    std::cout << "peak_kib\t" << usage.ru_maxrss << std::endl;
    llama_sampler_free(chain);
    llama_batch_ext_free(batch);
    llama_free(ctx);
    llama_model_free(model);
    llama_backend_free();
} catch (const std::exception& e) {
    std::cerr << e.what() << std::endl;
    return 1;
}
