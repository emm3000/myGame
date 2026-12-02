# Evidence brief: free model tiers for the AI service

Compiled 2026-12-02 for the amendment of ADR 059 (free-tier models alone). Verification rule: a claim is **verified** when it was read that day on the vendor's own page, in its terms, or in an unauthenticated metadata response of its API; every quoted sentence is verbatim. **Inferred** marks a reading the vendor does not state in a sentence. **Not published** marks a number or a behaviour no primary page gives. No completion or generation endpoint was called, and no account or key was created. Nothing here is legal advice.

Model ids and limits on a free tier move within weeks (section 3 shows it). The date above is part of every number below.

---

## 1. Groq (GroqCloud, `api.groq.com`)

### Free-plan chat models and their limits

The whole free-plan table for chat models (verified, https://console.groq.com/docs/rate-limits):

| Model id | Status | RPM | RPD | TPM | TPD |
|---|---|---|---|---|---|
| `openai/gpt-oss-120b` | Production | 30 | 1K | 8K | 200K |
| `openai/gpt-oss-20b` | Production | 30 | 1K | 8K | 200K |
| `qwen/qwen3.8-27b` | Preview | 30 | 1K | 8K | 200K |
| `openai/gpt-oss-safeguard-20b` | Preview | 3 | 1K | 2K | 200K |

- The page calls the table "a high level summary" and sends the reader to the organization's limits page for the exact numbers (verified).
- `llama-3.3-70b-versatile` and `llama-3.1-8b-instant` were shut down for free and developer use on 2026-08-16; Kimi, DeepSeek, `qwen/qwen3-32b`, Llama 4 and `groq/compound` are gone (verified, https://console.groq.com/docs/deprecations).
- Production: "They meet or exceed our high standards for speed, quality, and reliability." Preview: "intended for evaluation purposes only and should not be used in production environments as they may be discontinued at short notice." (verified, https://console.groq.com/docs/models)
- **Limits are per organization.** "Rate limits apply at the organization level, not individual users." A project's own limit "can only be set to values equal to or lower than your organization's limits" (verified, rate-limits and https://console.groq.com/docs/projects). A key belongs to a project; no per-key limit is documented.
- A second account is forbidden: use "beyond published parameters, rate limits, or use limitations, including by registering multiple accounts or orchestrating usage between multiple organizations" (verified, https://console.groq.com/docs/legal/ai-policy).
- Whether each model row is its own quota is **inferred** from the table being keyed by model id. Whether the day is a calendar day or a rolling 24 hours is **not published**.

### Staying at $0

- "To upgrade from the Free tier to the Developer tier, you'll need to provide a valid payment method" (verified, https://console.groq.com/docs/billing-faqs). Over a limit the API "returns a `429 Too Many Requests` HTTP status code" (verified, rate-limits).
- Spend limits, batch and flex are paid-only (verified, https://console.groq.com/docs/spend-limits, billing-faqs).
- No page says in a sentence that a free organization is never billed; that an organization with no payment method cannot be is **inferred**.
- The Developer row for `openai/gpt-oss-120b` reads 1K RPM, 500K RPD, 250K TPM: a response's limit headers tell the two plans apart (verified, rate-limits).

### What a response reports

- `usage`: `prompt_tokens`, `completion_tokens`, `total_tokens`, `completion_tokens_details.reasoning_tokens`, and timings (verified, https://console.groq.com/docs/api-reference). Also `system_fingerprint`, which "represents the backend configuration that the model runs with".
- Headers on every response: `x-ratelimit-limit-requests`, `x-ratelimit-remaining-requests`, `x-ratelimit-reset-requests`, each "Always refers to Requests Per Day (RPD)"; the three `-tokens` ones, each "Always refers to Tokens Per Minute (TPM)". `retry-after`, in seconds, only on a 429 (verified, rate-limits). No header reports RPM or TPD.
- The body of a 429 is **not published**.
- **No token-counting endpoint and no tokenizer guidance exist** (verified by the API reference's endpoint list and a search of https://console.groq.com/llms-full.txt).

### Structured output, reasoning, determinism

- `response_format` of type `json_schema` with `strict: true` is supported on `openai/gpt-oss-120b`, `openai/gpt-oss-20b` and `qwen/qwen3.8-27b`: "the model uses constrained decoding to guarantee that the output will always match your schema exactly." Not with streaming or tool use (verified, https://console.groq.com/docs/structured-outputs).
- `reasoning_effort` on the two gpt-oss models is `low`, `medium` or `high`, default `medium`; it cannot be turned off (verified, https://console.groq.com/docs/reasoning). That reasoning tokens count against `max_completion_tokens` and the token limits is **inferred** from `reasoning_tokens` sitting under `completion_tokens_details`.
- `seed`: "Determinism is not guaranteed". A `temperature` of 0 "will be converted to `1e-8`" (verified, api-reference and https://console.groq.com/docs/openai).
- Two Groq pages disagree on the default `temperature` and `top_p` (1 and 1 in the API reference, 0.6 and 0.95 on the reasoning page): a request should state both.

### Model ids and deprecation

- No snapshot or alias scheme is documented. "For some models, we may implement an automatic upgrade to the recommended replacement" (verified, deprecations).
- Notice: "commercially reasonable efforts to provide Customer with reasonable prior notice" (verified, Services Agreement 4.4, last modified 2026-06-22). The 2026 shutdowns gave 17 to 60 days; the one production pair got 60 (verified, deprecations; the day counts are ours).
- A removed id answers an error with code `model_decommissioned` or `model_not_found` (verified, https://console.groq.com/docs/changelog); its HTTP status is **not published**.

### Data terms

- "Groq is not permitted to use Inputs or Outputs for training or fine-tuning any AI Model Services or other models, unless explicitly granted permission or instructed by Customer." (verified, Services Agreement 4.2, https://console.groq.com/docs/legal/services-agreement)
- "By default, Groq does not retain customer data for inference requests." Logs for reliability or abuse "are retained for up to 30 days" (verified, https://console.groq.com/docs/your-data). Neither page tells the free plan from a paid one.
- A preview model is a Beta Service, to which "Groq's DPA and BAA do not apply" (verified, Services Agreement 3.6).
- No clause restricts benchmarking or publishing results; the word does not occur in the agreement or the acceptable-use policy (verified).

---

## 2. Gemini API (Google AI Studio keys)

The docs moved: `ai.google.dev/gemini-api/docs/<page>` now redirects to `aistudio.google.com/docs/<page>`.

### Free-tier text models

Free of charge on the pricing page's Standard tab (verified, https://aistudio.google.com/docs/pricing):

| Model id | Kind | Released | Note |
|---|---|---|---|
| `gemini-4-hydrogen` | stable | 2026-11-12 | thinking `low` to `xhigh`, default `high` |
| `gemini-3.8-flash` | stable | 2026-09-02 | |
| `gemini-3.6-flash` | stable | 2026-07-21 | |
| `gemini-3.5-flash-lite` | stable | 2026-07-21 | |
| `gemini-3.1-flash-lite` | stable | 2026-05-07 | shutdown 2027-05-07 |
| `gemini-3-flash-preview` | preview | 2025-12-17 | not in the structured-output list |
| `gemma-4-31b-it`, `gemma-4-26b-a4b-it` | open weights | | not in the structured-output list |

- **No Pro-class model is free.** "Gemini 4 Carbon is not available on the Free tier", and the same sentence for Argon and Neon; every cell of `gemini-3.1-pro-preview` reads "Not available" (verified, pricing).
- That `gemini-4-hydrogen` is the strongest free model is **inferred**: Google's upgrade table sends each Flash model to it (https://aistudio.google.com/docs/choosing-a-model).
- `gemini-decision-1`, on its own Decisions API, answers yes or no, a choice or a score, and is free at 200 RPM, 50,000 TPM and 10,000 RPD (verified, https://aistudio.google.com/docs/rate-limits).

### Limits

- **The per-model RPM, TPM and RPD of the text models are not published.** "Rate limits depend on a variety of factors (such as your usage tier) and can be viewed in Google AI Studio." (verified, rate-limits) The page that shows them, https://aistudio.google.com/rate-limit, needs a sign-in.
- The three dimensions are "Requests per minute (**RPM**)", "Tokens per minute (input) (**TPM**)" and "Requests per day (**RPD**)": TPM counts input tokens (verified).
- "Rate limits are applied per project, not per API key. Requests per day (**RPD**) quotas reset at midnight Pacific time." (verified)
- A failed request spends quota: "HTTP 4xx or 5xx error (request still counts against quota)" (verified, https://aistudio.google.com/docs/billing).
- The API terms make the limits a term: "You agree to, and will not attempt to circumvent, such limitations documented with each API." (verified, https://developers.google.com/terms)

### Staying at $0

- The free tier is a project with no billing account: moving up "means linking a billing account and prepaying to add a minimum of $5" (verified, billing). The free tier's spend cap reads "N/A"; over a limit the API answers a rate-limit error.
- "Upgrading a project to the paid tier doesn't unlock free-tier quota." (verified, https://aistudio.google.com/docs/troubleshooting)
- A project made outside AI Studio, or an additional one, may need phone verification and answers `403` `FREE_TIER_VERIFICATION_REQUIRED` until it has it (verified, https://aistudio.google.com/docs/verification).

### What a response reports

- `usageMetadata`: `promptTokenCount`, `candidatesTokenCount`, `thoughtsTokenCount`, `totalTokenCount`; and `modelVersion`, "The model version used to generate the response." (verified, https://aistudio.google.com/api-reference/generate-content/generate-content)
- `generateContent` answers every limit with one `429 RESOURCE_EXHAUSTED`; the newer Interactions API tells `rate_limit_exceeded` (per minute) from `quota_exceeded` (daily) (verified, https://aistudio.google.com/docs/api-errors). No `Retry-After`, `retryDelay` or rate-limit header is documented.
- `countTokens` counts the input only and needs a key. The billing FAQ says of it, under the name `GetTokens`: "not billed, and they don't count against inference quota" (verified; that the two names are one call is **inferred**).

### Thinking, structured output, determinism

- Thinking has no off on `gemini-4-hydrogen`. Its row of the levels table reads "On (high) | low, medium, high, xhigh", and the lowest level elsewhere, `minimal`, is "Not supported on Gemini 4 models or `gemini-3.8-flash`" (verified, https://aistudio.google.com/docs/thinking). The page's `generateContent` variant says it in a sentence: "You cannot disable thinking for Gemini 4 Carbon, Gemini 4 Argon, Gemini 4 Neon, or Gemini 4 Hydrogen." (verified, https://aistudio.google.com/docs/thinking?generate-content=true)
- `max_output_tokens` "sets the maximum number of tokens a response can generate, including thought tokens" (verified, https://aistudio.google.com/docs/thinking).
- Structured output is supported on every free Gemini text model but `gemini-3-flash-preview` and Gemma (verified, https://aistudio.google.com/docs/structured-output).
- `temperature`, `topP` and `topK`: "This field is no longer supported and is silently ignored on Gemini 3.6 Flash and newer models." (verified, generate-content reference) `seed` remains; no page promises that it makes text deterministic.

### Model ids and deprecation

- "Stable models usually don't change." No dated or numbered id exists to pin (verified, https://aistudio.google.com/docs/models).
- **A retired id can go on answering from another model.** "Effective December 1, 2026, the endpoint automatically routes API requests to `gemini-3.8-flash`", said of `gemini-2.5-pro` (verified, https://aistudio.google.com/docs/deprecations). Whether `modelVersion` then names the model that answered is **not published**.
- A shut-down id answers `404 NOT_FOUND`. A stable model's notice period is **not published**; a preview's is "at least 2 weeks".

### Data terms

Gemini API Additional Terms of Service, effective 2026-03-23 (verified, https://aistudio.google.com/docs/terms):

- "When you use Unpaid Services, including, for example, Google AI Studio and the unpaid quota on Gemini API, Google uses the content you submit to the Services and any generated responses to provide, improve, and develop Google products and services and machine learning technologies".
- "human reviewers may read, annotate, and process your API input and output." "**Do not submit sensitive, confidential, or personal information to the Unpaid Services.**"
- "You may use only Paid Services when making API Clients available to users in the European Economic Area, Switzerland, or the United Kingdom." The clause is about clients made available to users; a developer's own run serves none (**inferred**).
- No retention period is named for unpaid content; abuse monitoring keeps prompts and outputs 55 days on every tier (verified, https://aistudio.google.com/docs/usage-policies).
- No clause restricts benchmarking or publishing results. "You may not use the Services to develop models that compete with the Services".

---

## 3. OpenRouter (`:free` variants)

### Limits

| Credits ever purchased | Requests per minute | Requests per day |
|---|---|---|
| Less than 10 | 20 | 50 |
| At least 10 | 20 | 1000 |

(verified, https://openrouter.ai/docs/api_reference/limits)

- The day's count is a total across every free model, per account, per UTC day: "50 requests per day total" (verified, https://openrouter.ai/docs/faq).
- "Making additional accounts or API keys will not affect your rate limits, as we govern capacity globally." (verified, limits)
- No token limit is published. Whether a failed request counts is **not published**.

### The list and its churn

`GET https://openrouter.ai/api/v1/models`, which needs no key and calls no model, lists ten text `:free` ids (verified): `nvidia/nemotron-3.5-super-vl:free`, `nvidia/nemotron-3-ultra-550b-a55b:free`, `nvidia/nemotron-3.5-lightning:free`, `nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free`, `baidu/ernie-5.5-flash-preview:free`, `google/gemma-4-31b-it:free`, `google/gemma-4-26b-a4b-it:free`, `recursive/flint-v1.0:free`, `liquid/lfm-3-1.7b:free`, `scaledown/toolcall:free`.

- **`minimax/minimax-m3:free` does not exist**: `{"error":{"message":"Model not found: minimax/minimax-m3:free","code":404}}` (verified, `GET /api/v1/model/minimax/minimax-m3:free`). ADR 037 found the same on 2026-11-04.
- "Free model availability changes frequently." "OpenRouter may add or remove Models from the Service at any time." (verified, https://openrouter.ai/docs/guides/routing/routers/free-router and https://openrouter.ai/terms) No notice period exists; a `:free` id in OpenRouter's own sample output, created 2026-11-13, is gone from the catalog.
- Six of the ten were added in the last four months (verified, the `created` field).
- None is clearly stronger than a 120B open-weights model: this is **inferred** from parameter counts and an undocumented benchmark field of the same response.

### Substitution

- The default routes around a failure: OpenRouter will "fall back to other providers or GPUs if it receives a 5xx response code or if you are rate-limited" (verified, https://openrouter.ai/docs/api_reference/overview). A request pins one provider with `provider.only` and `allow_fallbacks: false`, and names no `models` list, preset or router.

### Data terms

- OpenRouter itself: "Prompt and completion are not logged by default." (verified, faq)
- The provider's policy rules: "Some Model Providers may use your Inputs and Outputs for model training or improvement." (verified, https://openrouter.ai/privacy) The four NVIDIA endpoints and Liquid's train on prompts (read from each model page's data, whose fields are undocumented).
- NVIDIA's trial terms, which OpenRouter's model page links: "you may only use the API Service for internal testing and evaluation purposes, not in production", and "you may not copy, sell, rent, sublicense, transfer or distribute or make available to others any portion of the API Service or Generated Content." (verified, NVIDIA API Trial Terms of Service, 1.4 and 4.2, https://assets.ngc.nvidia.com/products/api-catalog/legal/NVIDIA%20API%20Trial%20Terms%20of%20Service.pdf)

---

## 4. Vendors with no free tier today

- **Cerebras**: "Is there a permanently free tier? No." A trial of $5 in credits for 30 days, after a payment method (verified, https://inference-docs.cerebras.ai/support/rate-limits).
- **Mistral**: "Free mode includes a monthly allowance for trying Vibe and Studio, but no API usage." (verified, https://docs.mistral.ai/admin/billing-usage/usage-limits)
- **GitHub Models**: "As of July 30, 2026, GitHub Models has been fully retired." (verified, https://docs.github.com/en/github-models)

---

## 5. What stays unknown

1. The free limits of every Gemini text model: only a signed-in owner reads them.
2. Whether Groq's day and its per-model rows are what the table suggests: a calendar day or a rolling one, one quota per model id.
3. Whether a response names a substituted model: what Gemini's `modelVersion` reads when a re-routed id is answered by another model, and what Groq's `model` reads after an automatic upgrade.
4. Whether reasoning tokens count against Groq's token limits, stated nowhere in a sentence.
5. The body of a Groq 429, and how a `generateContent` 429 tells the minute from the day.
6. Which of the two plans a key is on, from the docs alone: the owner reads it in each console.
