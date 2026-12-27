# FlashCam AI enhancement backend contract

The Android client never contains a third-party model/provider secret. It sends an image only after the user explicitly approves cloud enhancement.

## Android configuration

Set a private Gradle project property when building:

```properties
AI_API_BASE_URL=https://your-api.example.com/
```

Do not commit credentials, tokens, or provider API keys. The base URL must be HTTPS and end with a slash. If the property is blank, FlashCam keeps the locally processed image and the worker reports a local-only result.

## Endpoint

`POST /v1/photos/enhance` as multipart/form-data:

- `image`: JPEG image bytes
- `preset`: one of `CLASSIC_DIGI`, `Y2K_NIGHT`, `WARM_FILM`, `COOL_RETRO`
- `lighting`: current client hint (`AUTO`)

Return a JPEG image as the response body with a 2xx status. Non-2xx 5xx responses are retried by WorkManager; other non-2xx responses fail the job.

## Backend responsibilities

- Authenticate the app/user (add a short-lived user token to the Retrofit client before production).
- Keep provider credentials in server-side environment variables or a secret manager.
- Validate image type, size, and dimensions; rate-limit requests.
- Preserve identity and natural skin tones; do not invent scene details or alter faces.
- Return the enhanced JPEG bytes, not a public image URL.
- Delete temporary uploads according to a documented retention policy.
- Do not log raw image payloads or secrets.

The app saves the local retro result immediately and retains the original camera capture. A successful AI result is saved as an additional `FlashCam_AI_*.jpg` item, so the local and original versions remain available.
