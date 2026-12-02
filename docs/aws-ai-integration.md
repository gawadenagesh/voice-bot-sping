# AWS AI Cloud Integration

How `voice-bot-spring` integrates with Amazon Bedrock (chat) and Amazon Transcribe streaming
(speech-to-text), alongside the existing local Ollama and Whisper (`voice-bot-api`) providers.
Covers architecture, configuration, and the AWS console steps to provision credentials.

## Architecture

Both endpoints route to a provider implementation chosen per request, defaulting to a
configured provider if none is specified:

```
                                         ┌─ /api/v1/chat (provider=ollama)      → Ollama (:11434)
Flutter app → voice-bot-spring (:8080) ──┼─ /api/v1/chat (provider=bedrock)     → Amazon Bedrock
                                         ├─ /api/v1/transcribe (provider=whisper)    → voice-bot-api (:8000)
                                         └─ /api/v1/transcribe (provider=transcribe) → Amazon Transcribe streaming
```

- `ChatProvider` — `OllamaChatProvider` (local), `BedrockChatProvider` (Bedrock Converse API)
- `SttProvider` — `WhisperSttProvider` (proxy to `voice-bot-api`), `TranscribeSttProvider`
  (Amazon Transcribe streaming, fed via `AudioChunkPublisher`)
- `ChatService` / `SttService` are thin routers: they pick the provider named in the request
  (`ChatRequest.provider`, or `?provider=` on `/transcribe`), falling back to
  `voice-bot.default-chat-provider` / `voice-bot.default-stt-provider`. An unknown provider
  name returns `400 Bad Request`.

### Amazon Transcribe streaming constraint

Unlike Whisper, Transcribe's streaming API does **not** decode audio containers itself. The
uploaded file must already be raw PCM (signed 16-bit little-endian, mono) at
`voice-bot.transcribe.sample-rate-hz`. `whisper` still accepts whatever ffmpeg/Whisper can
decode (wav, mp3, webm, ...).

## Request examples

```http
POST /api/v1/chat
{"message": "hello", "provider": "bedrock", "model": "anthropic.claude-3-5-sonnet-20241022-v2:0"}
```

```http
POST /api/v1/transcribe?provider=transcribe
Content-Type: multipart/form-data; field "audio_file" = raw PCM16 mono audio
```

## Configuration (`src/main/resources/application.yml`)

| Property | Env var override | Default |
|---|---|---|
| `voice-bot.bedrock.region` | `VOICEBOT_BEDROCK_REGION` | `us-east-1` |
| `voice-bot.bedrock.model-id` | `VOICEBOT_BEDROCK_MODELID` | `anthropic.claude-3-5-sonnet-20241022-v2:0` |
| `voice-bot.bedrock.timeout-seconds` | `VOICEBOT_BEDROCK_TIMEOUTSECONDS` | `60` |
| `voice-bot.transcribe.region` | `VOICEBOT_TRANSCRIBE_REGION` | `us-east-1` |
| `voice-bot.transcribe.language-code` | `VOICEBOT_TRANSCRIBE_LANGUAGECODE` | `en-US` |
| `voice-bot.transcribe.sample-rate-hz` | `VOICEBOT_TRANSCRIBE_SAMPLERATEHZ` | `16000` |
| `voice-bot.transcribe.timeout-seconds` | `VOICEBOT_TRANSCRIBE_TIMEOUTSECONDS` | `30` |
| `voice-bot.default-chat-provider` | `VOICEBOT_DEFAULTCHATPROVIDER` | `ollama` |
| `voice-bot.default-stt-provider` | `VOICEBOT_DEFAULTSTTPROVIDER` | `whisper` |

Pick **one AWS region** and use it for both `voice-bot.bedrock.region` and
`voice-bot.transcribe.region` — it must be a region where you've enabled Bedrock model access.

AWS credentials themselves are never read from `application.yml`. They come from the AWS
SDK's standard credential resolution (env vars, `~/.aws/credentials`, SSO, instance/task
role) — see below for exactly which credentials each provider needs.

## Provisioning credentials in the AWS console

### Amazon Transcribe streaming — IAM access key/secret

Transcribe has no bearer-token auth; it needs a real IAM principal.

1. **IAM console → Users → Create user** (e.g. `voice-bot-transcribe`). Skip console access.
2. **Permissions → Add permissions → Create inline policy**, and use a minimal policy rather
   than a broad managed one:
   ```json
   {
     "Version": "2012-10-17",
     "Statement": [
       { "Effect": "Allow", "Action": "transcribe:StartStreamTranscription", "Resource": "*" }
     ]
   }
   ```
3. Open the user → **Security credentials → Create access key → "Application running
   outside AWS"**.
4. Copy the **Access key ID** and **Secret access key** — shown once. Save them in a secrets
   manager or password manager, not in the repo.
5. Export where the app runs:
   ```bash
   export AWS_ACCESS_KEY_ID=...
   export AWS_SECRET_ACCESS_KEY=...
   export AWS_REGION=<same region as voice-bot.transcribe.region>
   ```

### Amazon Bedrock — model access + API key

1. **Bedrock console → Model access** (left nav) → request/enable the model you intend to use
   (e.g. Anthropic Claude 3.5 Sonnet) in the chosen region. On-demand models are usually
   approved instantly.
2. **Bedrock console → API keys** → Generate API key:
   - **Long-term key** — recommended for a running service; doesn't expire until revoked.
   - *Short-term key* — expires in ~12h, meant for quick testing, not for a long-running
     server.
3. Export it:
   ```bash
   export AWS_BEARER_TOKEN_BEDROCK=bedrock-api-key-...
   ```
   No access key/secret is needed for Bedrock when using this bearer token — the AWS SDK
   picks it up automatically.

## Security notes

- Never commit AWS credentials (bearer tokens, access keys, secrets) to the repo or hardcode
  them in source — use environment variables, matching the rest of this project's secret
  handling.
- Prefer the Bedrock **long-term** API key for anything other than a quick manual test; the
  short-term kind expires in hours and will start failing chat requests silently once it does.
- Scope the Transcribe IAM policy to `transcribe:StartStreamTranscription` only, rather than
  attaching a full-access managed policy.
- Rotate/delete any credentials that were ever pasted into a plaintext file (e.g. `env.txt`)
  once replaced with the ones provisioned above.

## Docker / docker-compose

`docker-compose.yml` passes through `AWS_BEARER_TOKEN_BEDROCK`, `AWS_ACCESS_KEY_ID`,
`AWS_SECRET_ACCESS_KEY`, and `AWS_SESSION_TOKEN` from whatever is already exported in your
shell — set them there before `docker compose up`, rather than editing the compose file
itself.

## Testing

- `OllamaChatProviderTest`, `BedrockChatProviderTest` — unit tests, HTTP/SDK calls mocked.
- `ChatServiceTest`, `SttServiceTest` — provider routing and unknown-provider error path.
- `ChatControllerTest`, `TranscribeControllerTest`, `HealthControllerTest` — `MockMvc` slice
  tests with mocked services.
- `TranscribeSttProvider` (the real Amazon Transcribe streaming call) has no automated test —
  it needs live AWS credentials and network access, so it can only be exercised manually
  against a real AWS account once configured.
