//! A real JNI call boundary, restricted to the isolated harness. No application module loads this library.
use std::collections::HashMap;
use std::panic::{catch_unwind, AssertUnwindSafe};
use std::sync::atomic::{AtomicI64, Ordering};
use std::sync::{Mutex, OnceLock};

use anyhow::{ensure, Context, Result};
use jni::objects::{JObject, JString};
use jni::sys::{jlong, jlongArray, jstring};
use jni::JNIEnv;
use milli::Index;

static ENGINES: OnceLock<Mutex<HashMap<i64, Index>>> = OnceLock::new();
static NEXT: AtomicI64 = AtomicI64::new(1);

fn engines() -> &'static Mutex<HashMap<i64, Index>> {
    ENGINES.get_or_init(|| Mutex::new(HashMap::new()))
}

// Handles are registry IDs, not raw pointers. A close racing a query cannot free an in-use index.
fn boundary<T: Copy>(env: &mut JNIEnv, phase: &str, empty: T, action: impl FnOnce(&mut JNIEnv) -> Result<T>) -> T {
    crate::install_redacted_panic_hook();
    match catch_unwind(AssertUnwindSafe(|| action(env))) {
        Ok(Ok(value)) => value,
        _ => {
            // Neither a Rust unwind nor an upstream error quoting a key may cross the Java boundary.
            let message = format!("Rust milli {phase} failed; source/query details redacted; inspect the prototype phase and protocol");
            let _ = env.throw_new("java/lang/IllegalStateException", message);
            empty
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_quran_milli_JniBridge_open(mut env: JNIEnv, _: JObject, path: JString, mode: JString) -> jlong {
    boundary(&mut env, "open", 0, |env| {
        let path: String = env.get_string(&path)?.into();
        let mode: String = env.get_string(&mode)?.into();
        ensure!(["strict", "ranked"].contains(&mode.as_str()), "Unknown native search mode");
        let index = crate::index::open(std::path::Path::new(&path), false)?;
        crate::index::settings(&index, mode == "ranked")?;
        let handle = NEXT.fetch_add(1, Ordering::Relaxed);
        ensure!(handle > 0, "Native handle overflow");
        engines().lock().map_err(|_| anyhow::anyhow!("Registry poisoned"))?.insert(handle, index);
        Ok(handle)
    })
}

#[no_mangle]
pub extern "system" fn Java_quran_milli_JniBridge_search(mut env: JNIEnv, _: JObject, handle: jlong, request: JString) -> jstring {
    boundary(&mut env, "search", std::ptr::null_mut(), |env| {
        let request: String = env.get_string(&request)?.into();
        let query = serde_json::from_str(&request)?;
        let guard = engines().lock().map_err(|_| anyhow::anyhow!("Registry poisoned"))?;
        let index = guard.get(&handle).context("Unknown or closed native engine handle")?;
        let response = serde_json::to_string(&crate::query::run(index, query, true)?)?;
        Ok(env.new_string(response)?.into_raw())
    })
}

#[no_mangle]
pub extern "system" fn Java_quran_milli_JniBridge_searchCompact(mut env: JNIEnv, _: JObject, handle: jlong, key: JString, target: jlong) -> jlongArray {
    boundary(&mut env, "compact search", std::ptr::null_mut(), |env| {
        ensure!(target >= -1, "Invalid target marker");
        let key: String = env.get_string(&key)?.into();
        let request = crate::model::Query { id: String::new(), key, target: if target == -1 { None } else { Some(target.try_into()?) } };
        let guard = engines().lock().map_err(|_| anyhow::anyhow!("Registry poisoned"))?;
        let index = guard.get(&handle).context("Unknown or closed native engine handle")?;
        let answer = crate::query::run(index, request, false)?;
        // One bounded primitive array avoids a JSON object tree on every UI query.
        let mut packed = vec![answer.total.try_into()?, (answer.core_ms * 1e6).round() as i64,
                              answer.target_candidate.map_or(-1, i64::from), answer.hits.len().try_into()?];
        for hit in answer.hits {
            packed.push(hit.id.into());
            packed.push(hit.key_ranges.len().try_into()?);
            for [start, end] in hit.key_ranges { packed.push(start.try_into()?); packed.push(end.try_into()?); }
        }
        let array = env.new_long_array(packed.len().try_into()?)?;
        env.set_long_array_region(&array, 0, &packed)?;
        Ok(array.into_raw())
    })
}

#[no_mangle]
pub extern "system" fn Java_quran_milli_JniBridge_close(mut env: JNIEnv, _: JObject, handle: jlong) {
    boundary(&mut env, "close", (), |_| {
        engines().lock().map_err(|_| anyhow::anyhow!("Registry poisoned"))?.remove(&handle).context("Unknown or closed native engine handle")?;
        Ok(())
    });
}
