# Bruno API Test Suite

Manual and CI contract tests for the Best Club Manager API. The collection covers the two required
endpoints, the bonus single-team endpoint, the pagination and sorting contract, and the error
contract.

## Layout

```
bruno/
├── environments/
│   └── local.bru                              local environment (http://localhost:8080)
│
├── teams/
│   ├── 01 - List teams (default pagination).bru
│   ├── 02 - List teams sorted by budget descending.bru
│   ├── 03 - List teams sorted by acronym ascending.bru
│   └── 04 - Get one team.bru
│
├── create/
│   ├── 01 - Create team with players.bru
│   ├── 02 - Create team without players.bru
│   └── 03 - Created team is retrievable.bru
│
└── errors/
    ├── 01 - 400 unsupported sort field.bru
    ├── 02 - 400 unsupported direction.bru
    ├── 03 - 400 negative page index.bru
    ├── 04 - 400 missing team name.bru
    ├── 05 - 400 invalid acronym.bru
    ├── 06 - 400 negative budget.bru
    ├── 07 - 409 duplicate acronym.bru
    ├── 08 - 404 unknown team.bru
    ├── 09 - 405 method not allowed.bru
    └── 10 - 415 unsupported media type.bru
```

## Prerequisites

1. Start the application:

   ```bash
   mvn spring-boot:run
   ```

   The default profile uses an in-memory H2 database seeded by Flyway, so every start begins from the
   same 12 teams. Waiting for `/actuator/health` to return `UP` is enough.

2. Install the Bruno CLI if you want to run the collection from a terminal:

   ```bash
   npm install -g @usebruno/cli@4
   ```

   On Windows PowerShell, call `npm.cmd` and `bru.cmd` instead, because the execution policy blocks the generated `.ps1` shims.

## Running the collection

Run from this directory, which the CLI uses as the collection root:

```bash
# Whole collection
bru run --env local

# One group
bru run teams --env local
bru run create --env local
bru run errors --env local

# A single request
bru run "teams/02 - List teams sorted by budget descending.bru" --env local

# JUnit report, as used by CI
bru run --env local --reporter-junit ../bruno-results.xml
```

The create requests generate a random three-letter acronym in a pre-request script, so the collection
can be replayed against a long-running application without hitting the uniqueness constraint.
`03 - Created team is retrievable` reads the identifier stored by `01 - Create team with players`,
therefore the `create` folder must be run in order (the default for a full collection run).

## Test groups

### Teams

- default pagination: `page=0`, `size=20`, server sort `name,asc` then `id,asc`;
- every team exposes a players array, an uppercase three-letter acronym and a numeric budget;
- sorting by budget descending returns non-increasing budgets and puts PSG first;
- sorting by acronym ascending returns non-decreasing acronyms;
- a single team returns its players and a valid position for each of them.

### Create

- a team with players returns `201`, a `Location` header, an uppercase acronym and both players;
- a team without players returns `201` and an empty players array;
- the created team can be fetched by its identifier.

### Errors

- `400` for an unsupported sort field, an unsupported direction, a negative page index, a missing
  name, an invalid acronym and a negative budget;
- `409` for a duplicate acronym;
- `404` for an unknown team;
- `405` for an unsupported HTTP method;
- `415` for an unsupported content type.

All error assertions check the RFC 9457 `detail` field and, where relevant, the `parameter` or
`errors` properties.
