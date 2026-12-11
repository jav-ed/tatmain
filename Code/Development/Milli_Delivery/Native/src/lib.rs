//! Register the unchanged experiment's JNI protocol and add on-device index import, without changing its source.
use std::ffi::c_void;
use std::panic::{catch_unwind, AssertUnwindSafe};
use std::path::Path;
use std::time::Instant;

use anyhow::Result;
use jni::objects::{JObject, JString};
use jni::sys::{jint, jlong, jlongArray, jstring, JavaVM, JNI_ERR, JNI_VERSION_1_6};
use jni::{JNIEnv, NativeMethod};

// Explicit references retain the existing registry implementation from the dependency's rlib.
// RegisterNatives exposes that implementation without duplicating it or changing the prior measured library.
extern "system" {
    #[link_name = "Java_quran_milli_JniBridge_open"]
    fn core_open(env: JNIEnv, object: JObject, path: JString, mode: JString) -> jlong;
    #[link_name = "Java_quran_milli_JniBridge_search"]
    fn core_search(env: JNIEnv, object: JObject, handle: jlong, request: JString) -> jstring;
    #[link_name = "Java_quran_milli_JniBridge_searchCompact"]
    fn core_compact(env: JNIEnv, object: JObject, handle: jlong, key: JString, target: jlong) -> jlongArray;
    #[link_name = "Java_quran_milli_JniBridge_close"]
    fn core_close(env: JNIEnv, object: JObject, handle: jlong);
}

#[no_mangle]
pub unsafe extern "system" fn JNI_OnLoad(vm: *mut JavaVM, _: *mut c_void) -> jint {
    tatmain_milli_prototype::install_redacted_panic_hook();
    let result = catch_unwind(AssertUnwindSafe(|| -> Result<()> {
        let vm = jni::JavaVM::from_raw(vm)?;
        let mut env = vm.get_env()?;
        let methods = [
            NativeMethod { name: "open".into(), sig: "(Ljava/lang/String;Ljava/lang/String;)J".into(), fn_ptr: core_open as *mut c_void },
            NativeMethod { name: "search".into(), sig: "(JLjava/lang/String;)Ljava/lang/String;".into(), fn_ptr: core_search as *mut c_void },
            NativeMethod { name: "searchCompact".into(), sig: "(JLjava/lang/String;J)[J".into(), fn_ptr: core_compact as *mut c_void },
            NativeMethod { name: "close".into(), sig: "(J)V".into(), fn_ptr: core_close as *mut c_void },
        ];
        env.register_native_methods("quran/milli/JniBridge", &methods)?;
        Ok(())
    }));
    match result {
        Ok(Ok(())) => JNI_VERSION_1_6,
        _ => { eprintln!("Delivery JNI registration failed; no source/query details logged"); JNI_ERR }
    }
}

#[no_mangle]
pub extern "system" fn Java_quran_milli_ImportBridge_build(mut env: JNIEnv, _: JObject, data: JString, index: JString, hash: JString) -> jstring {
    let result = catch_unwind(AssertUnwindSafe(|| -> Result<jstring> {
        let data: String = env.get_string(&data)?.into();
        let index: String = env.get_string(&index)?.into();
        let hash: String = env.get_string(&hash)?.into();
        let started = Instant::now();
        let metadata = tatmain_milli_prototype::index::build(Path::new(&data), Path::new(&index), &hash)?;
        let report = serde_json::json!({"metadata": metadata, "elapsed_ms": started.elapsed().as_secs_f64() * 1000.0});
        Ok(env.new_string(report.to_string())?.into_raw())
    }));
    match result {
        Ok(Ok(value)) => value,
        _ => {
            let _ = env.throw_new("java/lang/IllegalStateException", "Native module index import failed; source/query details redacted");
            std::ptr::null_mut()
        }
    }
}
