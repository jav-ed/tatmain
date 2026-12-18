// Anonymous index. No source vectors or query identifiers leave this process.
#include "hnsw_index.hpp"
#include <algorithm>
#include <cstdio>
#include <stdexcept>
#include <vector>

extern "C" int compare_index(int n, int count, float* rows, float* probes,
                             int* selected, int* output) try {
    constexpr int width=384;
    static_assert(edgevdb::EMBEDDING_DIM==width);
    edgevdb::HNSWIndex index(16,200,64);
    index.seedLevelRng(20261213);
    for (int j=0;j<n;j++) index.insert(j, &rows[j*width]);
    if (index.size()!=size_t(n)) throw std::runtime_error("Incomplete graph");
    using Hit=std::pair<float, int>;
    std::vector<Hit> exact(n);
    for (int i=0;i<count;i++) {
        const float* query=&probes[i*width];
        for (int j=0;j<n;j++)
            exact[j]={edgevdb::cosineDistance(query,&rows[j*width],width),j};
        std::partial_sort(exact.begin(),exact.begin()+10,exact.end());
        int* result=output+(i/(count/2))*24;
        for (int ef : {0,64,128,256}) {
            auto hits=ef ? index.knnSearch(query,10,ef) : std::vector<std::pair<uint64_t,float>>{};
            if (ef && hits.size()!=10) throw std::runtime_error("Missing top-ten candidates");
            for (int j=0;j<10;j++) {
                int id=ef ? int(hits[j].first) : exact[j].second;
                if (id==selected[i]) {
                    result[0]+=(j==0);
                    result[1]+=(j<3);
                    result[2]++;
                }
                for (int k=0;k<10;k++) if (exact[k].second==id) {
                    result[3]+=(j==0 && k==0);
                    result[4]+=(j<3 && k<3);
                    result[5]++;
                }
            }
            result+=6;
        }
    }
    return 0;
} catch (const std::exception& e) {
    fprintf(stderr,"%s\n",e.what());
    return 1;
}
