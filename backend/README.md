# Inventory Management API

The backend uses only the JDK and keeps its custom data structures in the default package.

## Run

From this directory, compile and start the API:

```text
javac *.java
java Main
```

The server listens on `http://localhost:8080` and allows browser requests from `http://localhost:5173`.

## API

- `GET /api/state` returns products, the max/min heap roots, all hash buckets, and the latest operation log.
- `POST /api/add?id=...&name=...&location=...&qty=...` creates a product or restocks its location.
- `POST /api/sell?id=...&location=...&qty=...` sells available units and rebuilds both sales heaps.

The initial inventory includes IDs `101` and `112`, which both hash to bucket `2` with capacity `11`.
