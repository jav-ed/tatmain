use serde::{Deserialize, Serialize};

/// Only disposable match keys and identity metadata enter milli; published text stays in Kotlin.
#[derive(Deserialize)]
#[serde(deny_unknown_fields)]
pub struct Query {
    pub id: String,
    pub key: String,
    pub target: Option<u32>,
}

#[derive(Serialize)]
pub struct Hit {
    pub id: u32,
    pub key_ranges: Vec<[usize; 2]>,
    pub plain_sha256: String,
    pub key_sha256: String,
}

#[derive(Serialize)]
pub struct Answer {
    pub id: String,
    pub total: u64,
    pub target_candidate: Option<bool>,
    pub core_ms: f64,
    pub hits: Vec<Hit>,
}
