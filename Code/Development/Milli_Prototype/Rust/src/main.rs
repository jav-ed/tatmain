use tatmain_milli_prototype::{index, query};

use std::io::{BufRead, Write};
use std::path::Path;
use std::time::Instant;

use anyhow::{ensure, Context, Result};

fn execute() -> Result<()> {
    let args: Vec<_> = std::env::args().collect();
    match args.get(1).map(String::as_str) {
        Some("build") => {
            ensure!(args.len() == 5, "Expected build DATA INDEX SHA256");
            let start = Instant::now();
            let metadata = index::build(Path::new(&args[2]), Path::new(&args[3]), &args[4]).context("index build")?;
            println!("{}", serde_json::json!({"kind":"build", "metadata":metadata, "elapsed_ms":start.elapsed().as_secs_f64()*1000.0, "peak_rss_kib":peak_rss()?}));
        }
        Some("serve") => {
            ensure!(args.len() == 4 && ["strict", "ranked"].contains(&args[3].as_str()), "Expected serve INDEX strict|ranked");
            let start = Instant::now();
            let index = index::open(Path::new(&args[2]), false).context("index open")?;
            index::settings(&index, args[3] == "ranked").context("search settings")?;
            let metadata: serde_json::Value = serde_json::from_slice(&std::fs::read(Path::new(&args[2]).join("prototype.json"))?)?;
            println!("{}", serde_json::json!({"kind":"ready", "pid":std::process::id(), "metadata":metadata, "open_ms":start.elapsed().as_secs_f64()*1000.0}));
            std::io::stdout().flush()?;
            for line in std::io::stdin().lock().lines() {
                let request = serde_json::from_str(&line?).context("request protocol")?;
                let answer = query::run(&index, request, true).context("native search or match projection")?;
                println!("{}", serde_json::to_string(&answer)?);
                std::io::stdout().flush()?;
            }
            eprintln!("{}", serde_json::json!({"kind":"native_exit", "peak_rss_kib":peak_rss()?}));
        }
        _ => anyhow::bail!("Expected build or serve"),
    }
    Ok(())
}

fn peak_rss() -> Result<i64> {
    let mut usage = std::mem::MaybeUninit::<libc::rusage>::uninit();
    ensure!(unsafe { libc::getrusage(libc::RUSAGE_SELF, usage.as_mut_ptr()) } == 0, "getrusage failed");
    Ok(unsafe { usage.assume_init() }.ru_maxrss)
}

fn main() {
    tatmain_milli_prototype::install_redacted_panic_hook();
    if let Err(failure) = execute() {
        // OS kind/errno are useful diagnostics and cannot contain a document or query.
        for cause in failure.chain() {
            if let Some(error) = cause.downcast_ref::<std::io::Error>() {
                eprintln!("Native IO failure: kind={:?}, errno={:?}", error.kind(), error.raw_os_error());
            }
        }
        // Outer operation context is static; upstream chains could quote imported keys or queries.
        eprintln!("Milli prototype failed in operation: {}. No document/query content logged.", failure.to_string());
        std::process::exit(1);
    }
}
