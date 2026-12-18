// Use identical pre-tokenized help queries and check CPU output against the host.
#include <onnxruntime_cxx_api.h>
#include <algorithm>
#include <chrono>
#include <cmath>
#include <fstream>
#include <iostream>
#include <numeric>
#include <sys/resource.h>
#include <vector>

using namespace std;
using Clock = chrono::steady_clock;
struct Probe {
    vector<int64_t> ids;
    float expected[384];
};

double elapsed(Clock::time_point start) {
    return chrono::duration<double, milli>(Clock::now()-start).count();
}

vector<float> run(Ort::Session& session, Probe& probe, size_t count) {
    int64_t n = probe.ids.size();
    int64_t shape[] = {1,n};
    vector<int64_t> mask(n,1), types(n,0);
    vector<Ort::Value> tensors;
    auto info = Ort::MemoryInfo::CreateCpu(OrtArenaAllocator,OrtMemTypeDefault);
    for (auto data : {probe.ids.data(),mask.data(),types.data()})
        tensors.push_back(Ort::Value::CreateTensor<int64_t>(info,data,n,shape,2));
    const char* names[] = {"input_ids","attention_mask","token_type_ids"};
    Ort::AllocatorWithDefaultOptions allocator;
    auto name=session.GetOutputNameAllocated(0,allocator);
    const char* output=name.get();
    auto result=session.Run(Ort::RunOptions{nullptr},names,tensors.data(),count,&output,1);
    auto dims=result[0].GetTensorTypeAndShapeInfo().GetShape();
    if (dims!=vector<int64_t>{1,n,384}) throw runtime_error("Unexpected embedding shape");
    auto data=result[0].GetTensorData<float>();
    vector<float> out(384,0);
    for (int i=0;i<n;i++) for (int j=0;j<384;j++) out[j]+=data[384*i+j];
    float norm=sqrt(inner_product(out.begin(),out.end(),out.begin(),0.f));
    if (!isfinite(norm) || norm==0) throw runtime_error("Invalid pooled vector");
    for (auto& x:out) x/=norm;
    return out;
}

int main(int argc, char** argv) try {
    if (argc!=3) throw runtime_error("Expected inference MODEL INPUT");
    ifstream input(argv[2],ios::binary);
    vector<Probe> queries(25);
    for (auto& q:queries) {
        int64_t n;
        if (!input.read(reinterpret_cast<char*>(&n),8) || n<1 || n>512)
            throw runtime_error("Invalid synthetic query length");
        q.ids.resize(n);
        input.read(reinterpret_cast<char*>(q.ids.data()),8*n);
        input.read(reinterpret_cast<char*>(q.expected),sizeof(q.expected));
        if (!input) throw runtime_error("Incomplete synthetic query file");
    }
    auto start=Clock::now();
    Ort::Env env(ORT_LOGGING_LEVEL_ERROR,"study");
    Ort::SessionOptions options;
    options.SetIntraOpNumThreads(1);
    options.SetInterOpNumThreads(1);
    Ort::Session session(env,argv[1],options);
    auto load=elapsed(start);
    auto count=session.GetInputCount();
    if (count!=2 && count!=3) throw runtime_error("Expected two or three encoder inputs");
    vector<double> times;
    double lowest=1;
    for (int rep=0;rep<7;rep++) for (auto& q:queries) {
        start=Clock::now();
        auto embedding=run(session,q,count);
        double ms=elapsed(start);
        if (rep>0) times.push_back(ms);
        double cosine=inner_product(embedding.begin(),embedding.end(),q.expected,0.);
        if (!isfinite(cosine) || cosine<0.95) throw runtime_error("Host/ARM vector disagreement");
        lowest=min(lowest,cosine);
    }
    sort(times.begin(),times.end());
    rusage usage{};
    if (getrusage(RUSAGE_SELF,&usage)) throw runtime_error("No peak RSS");
    cout << "{\"runtime\":\"" << OrtGetApiBase()->GetVersionString() << "\",\"load_ms\":" << load
         << ",\"median_ms\":" << times[75] << ",\"p95_ms\":" << times[142]
         << ",\"samples\":" << times.size() << ",\"min_cosine\":" << lowest
         << ",\"peak_rss_kib\":" << usage.ru_maxrss << "}" << endl;
} catch (const exception& error) {
    cerr << error.what() << endl;
    return 1;
}
