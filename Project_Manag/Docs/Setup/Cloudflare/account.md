# Cloudflare account and credentials

This is the **jav Gmail Cloudflare account**, identified by the owner when supplying the account ID and token. On `javPc`, both entries live in the private, age-encrypted `~/.config/fnox/cloudflare-ai.toml`, mode `0600`. Comments above both entries identify that account and their purpose:

| Environment variable | Purpose |
| --- | --- |
| `CLOUDFLARE_ACCOUNT_ID` | The jav Gmail Cloudflare account that runs this pilot. |
| `CLOUDFLARE_AI_TOKEN` | Runtime authentication for that account's Workers AI calls. Never put it in app source, public configuration, process arguments or output. |

The separate Caddy/DNS credential was preserved. This private AI config is outside the future public app repository; another contributor supplies their own credentials and age recipient. Read the [Fnox workflow](../../../../.agents/skills/secrets/Fnox/linker_Fnox.md) for identity setup, explicit config selection and mandatory comments.

The [official REST setup](https://developers.cloudflare.com/workers-ai/get-started/rest-api/) calls for a scoped token with **Workers AI Read and Edit** on the intended account. The token ran the selected model on 2026-10-27/28. On 2026-10-29 the daily analytics aggregate was denied even though account/schema queries worked; [usage](usage.md) owns that distinction. Remaining free usage is not confirmed. Use a scoped API token rather than a global API key.

To replace the token, run the hidden prompt and preserve/update its account comment immediately afterwards:

```sh
fnox set -c "$HOME/.config/fnox/cloudflare-ai.toml" -p age CLOUDFLARE_AI_TOKEN
```

Do not combine stdin with `--description`: Fnox's documented gotcha can lose the value. Never use `fnox get` in captured output to verify a secret; check successful environment injection or the intended API operation instead. A token disclosed in chat should be rotated after use.

The owner's requested [Cloudflare agent setup](https://developers.cloudflare.com/agent-setup/prompt.md) was fetched. The owner subsequently chose direct API access for this Python workflow. No Cloudflare MCP server, OAuth login, Worker deployment, `cf` CLI or global skill installation was needed or performed. When inspecting other MCP configuration, avoid raw listings: configured command arguments can contain plaintext credentials.
