# VignanVault Backend — Phase 4: File Management & Supabase Storage

## 1. Environment Variables

Configure the following environment variables in `backend/.env` (never commit `.env`):

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `SUPABASE_URL` | Yes (prod/dev) | `""` | Supabase project URL, e.g. `https://<project-ref>.supabase.co` |
| `SUPABASE_SERVICE_ROLE_KEY` | Yes (prod/dev) | `""` | Backend-only Supabase service role key (never expose to frontend) |
| `SUPABASE_BUCKET` | Yes | `vignanvault-resources` | Private Supabase Storage bucket name |
| `SUPABASE_SIGNED_URL_TTL_SECONDS` | No | `300` | Signed download URL expiration in seconds |
| `SUPABASE_CONNECT_TIMEOUT_MS` | No | `5000` | HTTP connect timeout for Supabase Storage API |
| `SUPABASE_READ_TIMEOUT_MS` | No | `30000` | HTTP read timeout for Supabase Storage API |
| `SUPABASE_OUTBOX_MAX_RETRIES` | No | `5` | Max retries for `storage_deletion_outbox` worker |
| `SUPABASE_OUTBOX_BATCH_SIZE` | No | `25` | Batch size per outbox poll |
| `SUPABASE_OUTBOX_RETRY_BASE_SECONDS` | No | `30` | Base exponential backoff delay in seconds |
| `MAX_FILE_SIZE_BYTES` | No | `52428800` | Max upload size per file in bytes (50 MB default) |

## 2. Supabase Bucket Setup

1. In Supabase Dashboard -> **Storage**, create a bucket named `vignanvault-resources` (or match `SUPABASE_BUCKET`).
2. Keep the bucket **Private** (Public = OFF).
3. Do not add anonymous/public `SELECT` policies on `storage.objects`; all uploads, downloads, signed URLs, and deletions are performed exclusively by the Spring Boot backend using `SUPABASE_SERVICE_ROLE_KEY`.

## 3. REST API Endpoints (`/api/v1`)

### Upload File
`POST /api/v1/offerings/{offeringId}/files` (`multipart/form-data`, Roles: `FACULTY` assigned or `ADMIN`)
- Parts/Params: `file` (required), `folderId` (optional UUID), `title` (optional), `topic` (optional), `description` (optional).
- Response (`201 Created`):
```json
{
  "id": "d290f1ee-6c54-4b01-90e6-d701748f0851",
  "offeringId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "folderId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "folderName": "Unit 1",
  "title": "Computer Networks Notes",
  "topic": "OSI Model",
  "description": "Lecture slides",
  "downloadCount": 0,
  "currentVersionId": "8f14e45f-ea36-4f5a-8a2b-1c2d3e4f5a6b",
  "currentVersionNumber": 1,
  "originalFilename": "ComputerNetworks.pdf",
  "mimeType": "application/pdf",
  "sizeBytes": 1048576,
  "checksumSha256": "...",
  "uploadedByName": "Prof. Rao",
  "createdAt": "2026-12-20T10:30:00Z",
  "updatedAt": "2026-12-20T10:30:00Z"
}
```

### List Files in Offering
`GET /api/v1/offerings/{offeringId}/files?folderId=&page=0&size=20&sortBy=updatedAt&sortDir=desc`
- Roles: Verified eligible `STUDENT`, assigned `FACULTY`, `ADMIN`.
- Response (`200 OK`): `PagedResponse<FileResponse>`.

### List Files in Folder
`GET /api/v1/folders/{folderId}/files?page=0&size=20&sortBy=updatedAt&sortDir=desc`
- Roles: Verified eligible `STUDENT`, assigned `FACULTY`, `ADMIN`.
- Response (`200 OK`): `PagedResponse<FileResponse>`.

### View File Details
`GET /api/v1/files/{fileId}`
- Roles: Verified eligible `STUDENT`, assigned `FACULTY`, `ADMIN`.
- Response (`200 OK`): `FileResponse`.

### Replace File (Create New Version)
`POST /api/v1/files/{fileId}/versions` (`multipart/form-data`, Roles: `FACULTY` assigned or `ADMIN`)
- Parts/Params: `file` (required), optional `title`, `topic`, `description`.
- Response (`201 Created`): `FileResponse` with incremented `currentVersionNumber`.

### View Version History
`GET /api/v1/files/{fileId}/versions` (Roles: `FACULTY` assigned or `ADMIN`)
- Response (`200 OK`): `List<FileVersionResponse>` ordered by `versionNumber DESC`.

### Restore Historical Version
`POST /api/v1/files/{fileId}/versions/{versionId}/restore` (Roles: `FACULTY` assigned or `ADMIN`)
- Creates a **new** version using the selected version's content and sets it as current.
- Response (`201 Created`): `FileResponse`.

### Soft-Delete File
`DELETE /api/v1/files/{fileId}` (Roles: `FACULTY` assigned or `ADMIN`)
- Marks file soft-deleted while preserving version history.
- Response (`204 No Content`).

### Generate Signed Download URL
`POST /api/v1/files/{fileId}/download-url` (Roles: Verified eligible `STUDENT`, assigned `FACULTY`, `ADMIN`)
- Response (`200 OK`):
```json
{
  "fileId": "d290f1ee-6c54-4b01-90e6-d701748f0851",
  "versionId": "8f14e45f-ea36-4f5a-8a2b-1c2d3e4f5a6b",
  "versionNumber": 1,
  "filename": "ComputerNetworks.pdf",
  "mimeType": "application/pdf",
  "sizeBytes": 1048576,
  "signedUrl": "https://<project>.supabase.co/storage/v1/object/sign/...",
  "expiresInSeconds": 300,
  "expiresAt": "2026-12-20T10:35:00Z",
  "trackingMode": "SIGNED_URL_REQUEST"
}
```
