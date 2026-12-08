# contracts/

Status: GENERATED / NOT EXECUTED. These files were written by hand from the design brief; nothing in this folder has been validated by a tool or run against a server yet.

This folder holds the machine-readable contracts of ParcelPath (a fictional parcel tracking API). Everything here is synthetic.

| File | What it is | Who reads it |
|---|---|---|
| `openapi-v1.yaml` | The complete REST contract (OpenAPI 3.0.3): paths, parameters, schemas, every error code, the `X-Courier-Token` and `X-Deadline-Ms` headers, examples for `PP-000050` | Humans, API tooling, the docs |
| `consumer-v1-tracking.json` | What the v1 partner system reads from `GET /api/v1/parcels/{id}/tracking` | `ContractChecker`, the unit tests, the lab tool `contract` |
| `consumer-v1-history.json` | What the v1 partner system reads from `GET /api/v1/parcels/{id}/history` | the same |

The gRPC contract is not in this folder: it is `backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto`.

## Consumer contract format

A consumer contract lists only the fields that consumer depends on, with a type. It is not a full schema.

```json
{
  "name": "partner-v1-tracking",
  "description": "free text",
  "required": {
    "parcelId": "string",
    "lastEvent": "object",
    "lastEvent.seq": "integer",
    "items[].seq": "integer",
    "nextCursor": "nullable-string"
  }
}
```

- Types: `string`, `integer`, `object`, `array`, `nullable-string` (a string or JSON `null`; the property must still be present).
- A dotted key (`lastEvent.seq`) descends into objects. `items[].seq` checks `seq` in every element of the array `items`; an empty array passes.
- `1.0` is not an `integer`, a JSON string `"45"` is not an `integer`.
- Properties of the actual response that the contract does not mention are ignored (tolerant reader). That is what allows the provider to add fields.
- `ContractChecker.check(contractJson, actualJson)` returns one readable failure per missing or wrongly typed field. Invalid JSON in either argument gives one failure and never throws.

## Evolution rules (additive only, ADR-012)

1. Adding a response property is allowed and must not require any consumer change. Example: v1.1 added `courierId`, `estimatedDelivery` and `weightGrams` to the tracking resource; the v1 consumer contracts do not list them and still pass.
2. Never rename, retype or remove a property that a consumer contract lists. A rename (`status` to `state`) is a breaking change and the checker reports it; the lab tool `contract --mutate` and scenario S04-11 demonstrate exactly that.
3. Never change the meaning of an existing value or the format of an existing string (timestamps stay UTC ISO-8601 with seconds and `Z`).
4. A breaking change needs a new version (`/api/v2/...`) next to the old one, not an edit of v1.
5. Request bodies are strict (unknown properties are rejected with `invalid_request`), so clients must only send documented properties. This is a known trade-off (known limitation 12).
6. The proto file follows the same rule with field numbers: never reuse or change a number, only add new numbers; unknown fields and unknown enum numbers are preserved by protobuf (proved by `ProtoCompatibilityTest`).

### How to add a response field

1. Add the property to the record in `core/api` (a new component at the end keeps the JSON order stable) and fill it in `TrackingService`.
2. Add it to the schema in `openapi-v1.yaml`, with a "Added in vX.Y" note, and raise `info.version`.
3. Add it to the proto (new number) and to the gRPC mapper if the same-result rule applies.
4. Do not add it to an existing `consumer-v1-*.json`. When a new consumer needs it, create `consumer-v2-*.json` for that consumer.
5. Run `bash scripts/test.sh --module core` (the contract checker tests must still pass against the old contract files) and scenario S04-11.

## How the files are used

- Unit tests: `ContractCheckerTest` (module `core`) reads the two consumer files through the system property `parcelpath.contracts.dir`, which surefire sets to this folder (`${project.basedir}/../../contracts`). It checks a hand-built current response (with the v1.1 additions) passes and that a removed field, a renamed field, a wrong type and a missing `nextCursor` are detected.
- HTTP behaviour: `HttpContractSuite` (module `core`) checks the REST behaviour of the OpenAPI document against a running runtime; both runtimes run it in their tests.
- Lab tool: `bash scripts/run-scenario.sh S04-11` runs `Cli contract --base URL --contracts contracts` against the MVC and the WebFlux runtime (contracts must hold on both) and then with `--mutate` (a renamed field must be detected).
- `openapi-v1.yaml` is documentation and the reference for client generators; the examples use `PP-000050` and contain no token.
