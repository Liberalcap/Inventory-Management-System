# Inventory Management Dashboard

React + Vite frontend for the Core Java inventory API.

## Run

Start the backend from `backend/` with `javac *.java` followed by `java Main`. In a second terminal, run:

```text
npm install
npm run dev
```

Open `http://localhost:5173`. The dashboard polls `http://localhost:8080/api/state` every five seconds; the Java API enables CORS for this origin.
