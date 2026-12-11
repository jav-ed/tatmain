# Cloudflare free usage and pricing

**Verified 2026-10-29:** Workers AI includes **10,000 free neurons each UTC day**, shared across its models. The allowance resets at 00:00 UTC. Whisper turbo uses **46.63 neurons per audio minute**. A 4196.336313-second Al-Ma'idah request therefore estimates **3261.25 neurons**, about one third of a fresh daily allowance. This estimate does not prove the account has that amount remaining.

The [pricing page](https://developers.cloudflare.com/workers-ai/platform/pricing/) owns free allocation and neuron rates. On Workers Free, exhausting the allowance blocks additional operations; on Workers Paid, excess is charged. No paid-plan upgrade or billing change is part of this workflow. The [model page](https://developers.cloudflare.com/workers-ai/models/whisper-large-v3-turbo/) lists $0.000513/audio minute: about $0.03588 for this recording **before free allowance**, not a confirmed charge. Do not describe that list-price estimate as money already owed, or claim free usage is exhausted without account evidence.

## Read account usage

```sh
just cloudflare-usage
just cloudflare-usage --whisper-seconds 4196.336313
```

`Code/Development/Cloudflare/usage.py` performs read-only GraphQL analytics requests using the [explicit Fnox account config](account.md). It performs no inference, plan upgrade or configuration change. Query only the selected account and the current UTC day, use a bounded response/timeout and refuse redirects. Authentication or missing data is a hard error or an explicit unavailable result, never an invented zero balance.

**Live account result, 2026-10-29:** secret injection succeeds. The selected account and schema are accessible, but `aiInferenceAdaptiveGroups` daily usage returns **not authorized for that account**. Account/schema access does not prove analytics-data access. This is a permission result, not a quota-exhaustion result. The current remaining free balance remains unknown. No inference request was made by these checks.

The owner can inspect the [Workers AI dashboard](https://dash.cloudflare.com/?to=/:account/ai). If automated usage monitoring becomes necessary, use a properly scoped analytics credential following [Cloudflare's analytics authentication](https://developers.cloudflare.com/analytics/graphql-api/getting-started/authentication/); do not broaden credentials or ask for a global API key merely to run Whisper. Inference can still work with a token that cannot read analytics.

## Schema and parsing gotchas

Verified against the live API on 2026-10-29:

- GraphQL's account type is lowercase `account`; `Account` is absent. Discover names rather than assuming them.
- Daily data is `aiInferenceAdaptiveGroups`, with `sum.totalNeurons` and `sum.totalAudioSeconds`; time bounds use `datetime_geq` and `datetime_lt` with `Time` variables. The helper does not group by model, so a permitted daily aggregate covers the account's inference usage.
- GraphQL can return HTTP 200 with a permission error. Inspect `errors`; HTTP success alone is insufficient.
- `errors: null` is a valid no-error response. It does not mean zero usage. Null/missing aggregate values likewise cannot become a zero balance.
- Analytics may lag and is not an invoice or a guarantee of free execution. Keep the observation time alongside reported values.

For a provider schema change, inspect only the relevant metadata:

```sh
just cloudflare-usage --inspect-type account --field-prefix aiInference
just cloudflare-usage --inspect-type AccountAiInferenceAdaptiveGroupsSum
```

Credentials never enter output. [Whisper execution](whisper.md) owns input limits; [retention](retention.md) owns duplicate protection, raw responses and explicit recovery.
