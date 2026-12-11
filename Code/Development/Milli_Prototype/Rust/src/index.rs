use std::{collections::HashSet, fs, path::Path};

use anyhow::{ensure, Context, Result};
use bumpalo::Bump;
use http_client::policy::IpPolicy;
use milli::progress::Progress;
use milli::update::new::indexer;
use milli::update::{IndexerConfig, MissingDocumentPolicy, Settings};
use milli::vector::RuntimeEmbedders;
use milli::{CreateOrOpen, Criterion, Index, MustStopProcessing};
use sha2::{Digest, Sha256};

pub fn open(path: &Path, create: bool) -> Result<Index> {
    ensure!(create || path.join("prototype.json").is_file(), "Prototype metadata is missing");
    let mut options = heed::EnvOpenOptions::new().read_txn_without_tls();
    // This is a virtual mapping ceiling, not a 2 GiB resident-memory allocation.
    options.map_size(2 * 1024 * 1024 * 1024);
    Ok(Index::new(options, path, CreateOrOpen::create_without_shards())?)
}

pub fn settings(index: &Index, ranked: bool) -> Result<()> {
    let mut txn = index.write_txn()?;
    let config = IndexerConfig::default();
    let mut update = Settings::new(&mut txn, index, &config);
    update.set_primary_key("id".into());
    update.set_searchable_fields(vec!["key".into()]);
    update.set_sortable_fields(HashSet::from(["id".into()]));
    update.set_authorize_typos(ranked);
    let mut criteria = vec![Criterion::Words];
    if ranked {
        criteria.extend([Criterion::Typo, Criterion::Proximity, Criterion::Attribute, Criterion::Exactness]);
    }
    criteria.push(Criterion::Asc("id".into()));
    update.set_criteria(criteria);
    update.execute(&MustStopProcessing::default(), &Progress::quiet(), &IpPolicy::deny_all_local_ips(), Default::default())?;
    txn.commit()?;
    Ok(())
}

pub fn build(data: &Path, path: &Path, expected: &str) -> Result<serde_json::Value> {
    ensure!(!path.exists(), "Index directory already exists; choose a new experiment output");
    let bytes = fs::read(data)?;
    ensure!(format!("{:x}", Sha256::digest(&bytes)) == expected, "Derived corpus SHA256 mismatch");
    fs::create_dir_all(path)?;
    let index = open(path, true)?;
    settings(&index, true)?;
    let file = fs::File::open(data)?;
    // The verified input is immutable while indexed. The mapping is derived keys, never source text.
    let payload = unsafe { memmap2::Mmap::map(&file)? };
    let rtxn = index.read_txn()?;
    let mut wtxn = index.write_txn()?;
    let old_fields = index.fields_ids_map(&rtxn)?;
    let mut new_fields = old_fields.clone();
    let mut operations = indexer::IndexOperations::new();
    operations.replace_documents(&payload, MissingDocumentPolicy::default())?;
    let arena = Bump::new();
    let stop = MustStopProcessing::default();
    let (changes, stats, primary_key) = operations.into_changes(
        &arena, &index, &rtxn, None, &mut new_fields, &stop, Progress::quiet(), None,
    )?;
    // Never expose an upstream error that could quote a document or query.
    ensure!(stats.into_iter().all(|stat| stat.error.is_none()), "Document ingestion rejected a derived record");
    let config = IndexerConfig { max_memory: Some(64 * 1024 * 1024), ..Default::default() };
    let pool = milli::ThreadPoolNoAbortBuilder::new().num_threads(2).build()?;
    indexer::index(
        &mut wtxn, &index, &pool, config.grenad_parameters(), &old_fields, new_fields,
        primary_key, &changes, RuntimeEmbedders::default(), &stop, &Progress::quiet(),
        &IpPolicy::deny_all_local_ips(), &Default::default(),
    )?;
    wtxn.commit()?;
    drop(rtxn);
    let rtxn = index.read_txn()?;
    let count = index.documents_ids(&rtxn)?.len();
    ensure!(count > 0, "No derived records were indexed");
    let metadata = serde_json::json!({"input_sha256": expected, "documents": count, "milli_revision": "731937cf5231e3e9ebbb858b94f65f9469b0f494"});
    fs::write(path.join("prototype.json"), serde_json::to_vec_pretty(&metadata)?).context("write metadata")?;
    Ok(metadata)
}
