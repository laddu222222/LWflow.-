# LWflow – Google Gemini Model Pagination Fix

## Role

Act as a Senior Android/Kotlin Engineer specializing in API integrations, networking, and production-grade Android applications.

## Objective

Fix Google Gemini model discovery in the existing LWflow Android project. The current implementation requests the first page of models but does not fully retrieve subsequent pages. Implement reliable pagination while preserving the existing architecture and working functionality.

## First: Inspect the Existing Code

1. Locate the current Google Gemini model-discovery implementation.
2. Inspect the existing provider adapter, API client, model data classes, error handling, and connection flow.
3. Identify the exact request and response structures used by the current Google Models API integration.
4. Reuse the existing networking library, serialization approach, dependency injection, and project conventions.
5. Do not assume file names or rewrite the provider system without inspecting the source.

## Required Changes

### 1. Fetch Every Available Page

- Request the first page from Google's official Models API.
- Read `nextPageToken` from the response.
- When a non-empty `nextPageToken` is returned, request the next page using that token.
- Continue until the API returns no next-page token or an empty token.
- Use the correct pagination parameter and response field according to Google's current API documentation.
- Do not assume that setting `pageSize=100` returns every available model.

### 2. Merge and Deduplicate Models

- Combine models from all successfully retrieved pages.
- Deduplicate using the stable model identifier, preferably the canonical model name/ID returned by Google.
- Preserve useful metadata such as display name, supported generation methods, input/output capabilities, and other fields already used by LWflow.
- Do not replace valid API-returned model data with hardcoded model records.

### 3. Prevent Infinite Pagination

- Track previously seen page tokens.
- Stop safely if Google returns a repeated token.
- Add a sensible maximum-page safety limit.
- Handle empty pages and missing pagination tokens without crashing.
- Do not silently report a partial result as a complete model catalog if pagination failed.

### 4. Error Handling

- Handle HTTP errors, network failures, timeouts, malformed responses, and serialization errors.
- Preserve already fetched pages only if the existing app design supports partial results.
- Clearly distinguish complete results from partial results.
- Show a useful error state and allow the user to retry.
- Never mark a provider or model as successfully connected merely because model discovery started.

### 5. Model Availability and Verification

- Treat model discovery and model generation verification as separate operations.
- Use the model's returned supported methods/capabilities to determine which LWflow features it can support.
- Do not assume every listed model supports `generateContent`.
- When testing a model, use an API method supported by that model and the provider's current API documentation.
- Handle unavailable, restricted, deprecated, or unsupported models with accurate status messages.
- Remove reliance on outdated hardcoded Gemini model IDs where the live API can provide the current model catalog.

## Compatibility and Security

- Preserve the existing API-key connection flow and secure credential storage.
- Never log or expose API keys.
- Do not change unrelated providers or unrelated LWflow screens.
- Do not introduce a new networking library unless absolutely necessary.
- Keep the implementation compatible with the project's current Kotlin, Android, Gradle, and dependency versions.

## Testing Requirements

Add or update tests for:

1. A single-page response with no `nextPageToken`.
2. A multi-page response with several page tokens.
3. Duplicate model IDs across pages.
4. An empty page.
5. A missing or empty next-page token.
6. A repeated page token.
7. The maximum-page safety limit.
8. HTTP/API failure on a later page.
9. Malformed JSON or missing response fields.
10. Models with different supported generation methods.

Use mocked API responses for deterministic unit tests. Do not require a real API key for unit tests.

## Build and Verification

1. Run the relevant unit tests.
2. Run Kotlin compilation and the Android debug build if the environment permits.
3. Fix any compilation or test failures caused by the changes.
4. If the build cannot run because dependencies cannot be downloaded or the environment is unavailable, report that clearly. Do not claim the build passed.
5. Review the final diff to ensure unrelated files were not modified.

## Final Report

Provide:

- Root cause found in the existing implementation.
- Files changed and why.
- Pagination behavior before and after the fix.
- Tests added and their results.
- Build result: Passed / Failed / Not run, with the exact reason.
- Any remaining limitations.

## Strict Rules

- Inspect before editing.
- Make the smallest safe change.
- Preserve existing working functionality.
- Do not redesign the UI as part of this task.
- Do not invent API response fields or endpoints; verify them against Google's official documentation.
- Do not hardcode a fixed model count.
- Do not claim success without test/build evidence.
