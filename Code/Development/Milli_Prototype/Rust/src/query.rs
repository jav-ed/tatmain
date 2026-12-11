use std::time::Instant;

use anyhow::{ensure, Context, Result};
use charabia::TokenizerBuilder;
use milli::progress::Progress;
use milli::search::new::matches::MatcherBuilder;
use milli::{Index, TermsMatchingStrategy};
use sha2::{Digest, Sha256};

use crate::model::{Answer, Hit, Query};

pub fn run(index: &Index, request: Query, provenance: bool) -> Result<Answer> {
    ensure!(!request.key.trim().is_empty(), "Query has no match key");
    let started = Instant::now();
    let txn = index.read_txn()?;
    let fields = index.fields_ids_map(&txn)?;
    let progress = Progress::quiet();
    let mut search = index.search(&txn, "tatmain-prototype", &fields, time::OffsetDateTime::now_utc(), &progress);
    search.query(request.key).limit(50).terms_matching_strategy(TermsMatchingStrategy::All)
        .exhaustive_number_hits(true).max_total_hits(None);
    let result = search.execute()?;
    ensure!(!result.degraded, "Search degraded; refuse to benchmark incomplete results");
    let target_candidate = request.target.map(|id| -> Result<bool> {
        let internal = index.external_documents_ids().get(&txn, &id.to_string())?.context("Unknown target ID")?;
        Ok(result.candidates.contains(internal))
    }).transpose()?;
    let mut tokenizer_builder = TokenizerBuilder::default();
    let tokenizer = tokenizer_builder.build();
    let matcher = MatcherBuilder::new(result.matching_words, tokenizer);
    let field_id = fields.id("id").context("Missing primary-key field")?;
    let key_id = fields.id("key").context("Missing match-key field")?;
    let hash_id = fields.id("plain_sha256").context("Missing source identity field")?;
    let mut hits = Vec::with_capacity(result.documents_ids.len());
    for internal in result.documents_ids {
        let document = index.document(&txn, internal)?;
        let id = serde_json::from_slice(document.get(field_id).context("Missing hit ID")?)?;
        let key: String = serde_json::from_slice(document.get(key_id).context("Missing hit key")?)?;
        let plain_sha256 = if provenance { serde_json::from_slice(document.get(hash_id).context("Missing source digest")?)? } else { String::new() };
        let bounds = matcher.build(&key, None).matches(&[]);
        let mut key_ranges = Vec::with_capacity(bounds.len());
        for bound in bounds {
            let end = bound.start.checked_add(bound.length).context("Match length overflow")?;
            ensure!(bound.length > 0 && end <= key.len() && key.is_char_boundary(bound.start) && key.is_char_boundary(end), "Match is not a whole UTF8 range");
            // JNI/Kotlin coordinates are UTF16. Original-cluster projection is verified on the Kotlin side.
            key_ranges.push([key[..bound.start].encode_utf16().count(), key[..end].encode_utf16().count()]);
        }
        ensure!(!key_ranges.is_empty(), "Matched document has no highlight bounds");
        let key_sha256 = if provenance { format!("{:x}", Sha256::digest(key.as_bytes())) } else { String::new() };
        hits.push(Hit { id, key_ranges, plain_sha256, key_sha256 });
    }
    Ok(Answer { id: request.id, total: result.candidates.len(), target_candidate, core_ms: started.elapsed().as_secs_f64() * 1000.0, hits })
}
