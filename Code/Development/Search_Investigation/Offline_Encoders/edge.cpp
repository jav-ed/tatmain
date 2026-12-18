// EdgeVDB's native HNSW and exhaustive search share its distance kernel.
#include "hnsw_index.hpp"
#include <algorithm>
#include <chrono>
#include <filesystem>
#include <fstream>
#include <iostream>
#include <stdexcept>
#include <vector>
#include <sys/resource.h>

using namespace std;
using Clock = chrono::steady_clock;
using Hit = pair<float, uint64_t>;
constexpr int dim = 384, queries = 500, k = 10;
static_assert(edgevdb::EMBEDDING_DIM == dim);

double elapsed(Clock::time_point start) {
    return chrono::duration<double, milli>(Clock::now()-start).count();
}

vector<float> load(const string& path, int count) {
    vector<float> data(count * dim);
    ifstream input(path, ios::binary);
    if (!input.read(reinterpret_cast<char*>(data.data()), data.size()*sizeof(float)))
        throw runtime_error("Incomplete matrix: " + path);
    return data;
}

vector<Hit> exact(const vector<float>& rows, const float* query) {
    vector<Hit> top;
    top.reserve(k+1);
    for (size_t j=0; j<rows.size()/dim; j++) {
        float distance = edgevdb::cosineDistance(query, &rows[j*dim], dim);
        if (top.size()==k && distance>=top.back().first) continue;
        Hit candidate{distance, j};
        top.insert(lower_bound(top.begin(), top.end(), candidate), candidate);
        if (top.size()>k) top.pop_back();
    }
    return top;
}

void times(vector<double>& samples) {
    sort(samples.begin(), samples.end());
    cout << ",\"median_ms\":" << samples[samples.size()/2]
         << ",\"p95_ms\":" << samples[samples.size()*95/100];
}

void run(int count, string path, bool build) {
    auto probes = load("queries.f32", queries);
    auto rows = load("rows.f32", count);
    cout << "{\"rows\":" << count << ",\"matrix_bytes\":" << rows.size()*sizeof(float);
    if (build) {
        if (filesystem::exists(path)) throw runtime_error("Refusing to overwrite " + path);
        edgevdb::HNSWIndex index(path,16,200,64);
        index.seedLevelRng(20261213);
        auto start=Clock::now();
        for (int j=0; j<count; j++) index.insert(j, &rows[j*dim]);
        cout << ",\"build_ms\":" << elapsed(start);
        if (!index.save()) throw runtime_error("Failed to save " + path);
    }
    edgevdb::HNSWIndex index(path);
    auto start=Clock::now();
    if (!index.open() || index.size()!=size_t(count)) throw runtime_error("Invalid graph " + path);
    cout << ",\"open_ms\":" << elapsed(start) << ",\"graph_bytes\":" << filesystem::file_size(path);
    // Compare the reopened graph with the actual vectors, including on Android.
    for (int j=0; j<count; j++)
        if (memcmp(index.getEmbedding(j), &rows[j*dim], dim*sizeof(float)))
            throw runtime_error("Index and matrix differ at row " + to_string(j));
    vector<vector<Hit>> truth;
    vector<double> samples;
    for (int i=0; i<queries; i++) truth.push_back(exact(rows, &probes[i*dim]));
    cout << ",\"runs\":[";
    for (int ef : {0,16,32,64,128,256}) {
        int first=0, matched=0, three=0;
        samples.clear();
        for (int q=-20; q<queries*3; q++) {
            int i=(q+queries)%queries;
            auto query=&probes[i*dim];
            start=Clock::now();
            if (!ef) {
                auto result=exact(rows,query);
                double ms=elapsed(start);
                if (result!=truth[i]) throw runtime_error("Unstable exact search");
                if (q>=0) samples.push_back(ms);
                continue;
            }
            auto results=index.knnSearch(query,k,ef);
            double ms=elapsed(start);
            if (results.size()!=k) throw runtime_error("Missing top-ten candidates");
            if (q>=0) samples.push_back(ms);
            if (q<0 || q>=queries) continue;
            first += (results[0].first==truth[i][0].second);
            for (int a=0; a<k; a++)
                for (int b=0; b<k; b++)
                    if (results[a].first==truth[i][b].second) {
                        matched++;
                        if (a<3 && b<3) three++;
                    }
        }
        if (ef) cout << ",";
        cout << "{\"ef\":" << ef;
        times(samples);
        if (ef) cout << ",\"first\":" << first << ",\"matched3\":" << three
                     << ",\"matched10\":" << matched;
        cout << "}";
    }
    cout << "]}" << endl;
}

int main(int argc, char** argv) try {
    if (argc!=3 || (string(argv[1])!="build" && string(argv[1])!="query"))
        throw runtime_error("Expected edge build|query ROWS");
    int n=stoi(argv[2]);
    if (n!=6236 && n!=24944 && n!=49888) throw runtime_error("Unexpected source count");
    run(n,"graph-"+to_string(n),string(argv[1])=="build");
} catch (const exception& e) {
    cerr << e.what() << endl;
    return 1;
}
