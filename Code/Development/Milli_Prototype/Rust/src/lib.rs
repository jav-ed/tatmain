pub mod index;
pub mod model;
pub mod query;
mod bindings;

pub fn install_redacted_panic_hook() {
    static INSTALL: std::sync::Once = std::sync::Once::new();
    INSTALL.call_once(|| std::panic::set_hook(Box::new(|_| eprintln!("Rust prototype panic; source/query details redacted"))));
}
