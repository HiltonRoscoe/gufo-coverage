# gUFO coverage vocabulary

Shared vocabulary for a leaf-clause manifest and the coverage registry of each leaf. Version 0.1.0-SNAPSHOT.

Ontology IRI: `https://hiltonroscoe.com/ns/gufo/coverage#`

Prefix: `cov`

Source file: `ontology/gufo-coverage.ttl`. The jar copies that file to `com/hiltonroscoe/gufo/coverage/gufo-coverage.ttl`. Artifact `com.hiltonroscoe.gufo:gufo-coverage`.

The file declares two classes and their properties. It contains no manifest or registry individuals. `Clause` and `ClauseCoverage` are disjoint abstract individuals: each is a `gufo:AbstractIndividualType` and a subclass of `gufo:AbstractIndividual`. The file imports gUFO for that classification. It specializes no published document, legal, bibliographic, or requirements class.

## Terms

| Local name | Kind |
|---|---|
| `Clause` | class, abstract individual |
| `clauseNumber` | annotation property, no domain |
| `clauseTitle` | annotation property |
| `isNormative` | datatype property, range `xsd:boolean` |
| `parentClause` | annotation property |
| `owningPhase` | annotation property |
| `isLeaf` | datatype property, range `xsd:boolean` |
| `numericLimit` | datatype property, range `xsd:boolean` |
| `ClauseCoverage` | class, abstract individual |
| `status` | annotation property |
| `addressedBy` | annotation property |
| `shaclValidatedBy` | annotation property |
| `termEncodedBy` | annotation property |
| `regexEncodedBy` | annotation property |
| `nonAxiomatizationRationale` | annotation property |

`clauseNumber` is an annotation property because a domain class carries it and a domain class is not a `Clause`.

`status` is a plain string. The closed set is `encoded`, `shacl-encoded`, `term-encoded`, `regex-encoded`, `not-applicable`, and `recorded`.

- `encoded` uses `addressedBy` and names a term of the specification ontology.
- `shacl-encoded` uses `shaclValidatedBy` and names a shape.
- `term-encoded` uses `termEncodedBy` and names a glossary term.
- `regex-encoded` uses `regexEncodedBy` and names a content-model construct.
- `not-applicable` is valid only when the leaf has `numericLimit` true.
- `recorded` has a non-blank `nonAxiomatizationRationale`.

A manifest individual uses the local-name form `Clause-`. A registry individual uses `Coverage-`. Those individuals stay in the specification repository.

## Use from a specification ontology

A reasoned module does not `owl:imports` this ontology. Declare `clauseNumber` in the foundational module at `https://hiltonroscoe.com/ns/gufo/coverage#clauseNumber` and leave `Clause` and `ClauseCoverage` out of the reasoned graph.

The manifest and the registry use the `cov` IRIs. `addressedBy`, `shaclValidatedBy`, `termEncodedBy`, and `regexEncodedBy` point at IRIs in the specification ontology, the shape file, or the glossary.

`CoverageSpec` in `gufo-harness` takes the namespace of these terms. Pass `https://hiltonroscoe.com/ns/gufo/coverage#` once the manifest and the registry use that namespace. Existing specification repositories still declare the same local names in their own namespaces.

Conformance classes stay in the specification ontology. `leafDigest`, `coverageDigest`, and a grove `standard` qualifier stay in the repository that uses them.

## Event-B

Read with `skills/eventb-spec-reading/SKILL.md` in `gufo-spec-archetype`. The skill formalizes a behavioral sentence of the pinned edition under `references/`. This repository has no `references/` directory and no coverage leaf. The procedure records no clause number. With no clause, it selects no machine.

The only ontology document is `https://hiltonroscoe.com/ns/gufo/coverage#` (`ontology/gufo-coverage.ttl`). Its import closure is that document and gUFO. `cov:Clause` and `cov:ClauseCoverage` are abstract individual types. Each classifies a bookkeeping individual: a clause heading, or one registry row. That classification holds of the individual with no enabling condition and no after-state. Neither class is a `gufo:EventType`. `cov:status` documents the strings `encoded`, `shacl-encoded`, `term-encoded`, `regex-encoded`, `not-applicable`, and `recorded`. The closure contains no `owl:oneOf` of those strings, and the comment names no event that replaces one string with another.

Manifest individuals and registry individuals stay in the specification repository. This repository has no `eventb/` directory, no Camille text, and no Event-B coverage registry. The OWL module is the whole formalization, so this repository generates no proof obligations.

## Build

Java 25. OWL API 5.1.20 and HermiT 1.4.5.519 are test dependencies. The jar has no runtime dependency.

```powershell
.\mvnw.cmd test
```

## CI

GitHub Actions runs the same gate on every pull request and push to `main` (`gate / gate` is the required check). Local: `.\mvnw.cmd test` — identical to what CI runs.
