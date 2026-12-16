# Conversion caching discussion notes

Date: 2026-11-13

These notes summarize the design discussion and source inspection. No caching implementation was requested or agreed upon.

## Context

The starting point is `ConverterServiceImpl.doConversion` in `listshop-conversion/conversion-service`. Conversion processors and scalers retrieve factors through `CustomConversionFactorRepository` and its implementation.

The criteria class in this checkout is `FactorCriteria` (initially referred to as `FoodCriteria` in the discussion).

Goal: reduce conversion latency and repeated database lookups, potentially using Caffeine.

## Cache design recommendations

- Parameterized queries do not prevent result caching. Query planning and caching returned results address different costs.
- Prefer an immutable criteria snapshot as the cache key. Complex criteria are viable keys; query repetition determines usefulness more than the number of filters.
- Do not use the current mutable `FactorCriteria` directly. It lacks value-based equality and contains an entity and mutable collections. `SingleUnitScaler` also mutates `fromDefaultSize` between lookups.
- A Java record can capture source unit ID, scalar filters, flags, and immutable copies of collections. Collections used for SQL `IN` predicates can be represented as sets.
- Include every result-affecting input, including conversion ID, bridge selection, default-size flags, and modifier matching. Preserve distinctions such as absent versus empty `toUnitIds`: the former omits a predicate; the latter supplies an empty `IN` condition.
- Initially, the record can serve only as a cache key while existing criteria drive query construction. This keeps the performance change focused, but requires tests and maintenance to keep the key aligned with predicates.
- Longer term, one immutable query input used for both querying and caching avoids drift. Builders could construct it, and fallback queries would create revised instances instead of mutating criteria.

A strict from/to-only eligibility rule could miss recurring generic queries. `DomainConverterProcessor` uses source unit, target domain, default-unit, and bridge filters; `ContextScaler` uses source unit, context, and domain. Measure workload repetition before choosing eligibility.

## Cache boundary and values

- `findAllFactors` retrieves forward and inverted factors. Caching only `findFactors` leaves the inverted query executing on every call.
- Cache the complete result of each public lookup operation. Keep `findFactors` and `findAllFactors` in separate caches or include operation mode in the key.
- Cache empty results where repeated misses and fallback lookups occur. Do not turn database failures into cached empty results.
- `SimpleConversionFactor` is mutable and references `UnitEntity`. An unmodifiable list alone does not make its values safe for sharing across requests. Prefer immutable value snapshots with an explicit approach to unit resolution.
- Bound memory usage and measure hit rate, load time, evictions, SQL count, and conversion latency. Caffeine supports bounds, expiration, loading, and statistics.
- Establish invalidation for factor and relevant unit metadata changes. Expiration duration, acceptable staleness, and coordination across application instances remain decisions for implementation planning.

Reference: [Caffeine documentation](https://github.com/ben-manes/caffeine/wiki/).

## FactorCriteria field audit

The audit traced fields through the builder, repository query construction, and production/test Java callers in this repository. Findings reflect the inspected checkout, not a guarantee about external consumers.

### No behavioral effect

| Field | Observed usage |
| --- | --- |
| `targetVolumeOnly` | Assigned through setter/builder; never read; no getter. |
| `bridgeToUnits` | Stored, retrieved, and copied by `FactorCriteria.from()`; never influences query selection or predicates. |
| `toModifier` | Stored, retrieved, and copied by `FactorCriteria.from()`; never used in predicates. |

No production or test callers set these outside criteria/builder plumbing. They can be omitted from a cache key representing current query behavior.

### Query support exists, but no callers set these

| Field | Implemented behavior |
| --- | --- |
| `toSize` | Filters the factor's `unitSize`. |
| `toDefaultSize` | Requires the factor's `unitDefault` flag. |
| `fromDomain` | Filters source unit `type`. |
| `sizeOrDefault` | Matches requested size or a default-size factor. |
| `toNotOneWay` | Excludes one-way target units. |

These five are dormant rather than ineffective. Retain them in a cache key if their query support remains, because setting them changes results.

### Remaining fields

The other 18 fields are populated by callers and consumed by query construction: `fromUnit`, `fromSize`, `fromModifier`, `toDomain`, `toContext`, `toUnitId`, `toUnitIds`, `conversionId`, `bridgeThroughMetric`, `toDefaultUnit`, `fromDefaultSize`, `exactModifierMatch`, `fromUnitType`, `fromUnitTypes`, `fromContext`, `markerOrNull`, `fromExcludeDomain`, and `fromNotOneWay`.

Additional observations:

- `toDefaultSize` and `fromDefaultSize` are ORed together to produce the same predicate. The repository already has a comment suggesting consolidation.
- `FactorCriteria.from()` has no callers and copies only a subset of fields. Do not use it as the cache-key snapshot factory.
- At inspection time, `isSimpleCriteria()` always returned false and the repository cache branch was a placeholder.

## Suggested validation for a future implementation

- Equivalent independently constructed criteria hit the same cache entry.
- Every result-affecting filter distinguishes relevant lookups.
- Mutating original criteria or collections after snapshot creation cannot change stored keys.
- Forward-only and forward-plus-inverted lookups never share incorrect results.
- Empty results, fallback queries, and concurrent access preserve behavior.
- Factor/unit updates invalidate affected data according to the chosen freshness policy.
- Representative workload measurements demonstrate reduced SQL and conversion latency.

Cache size, expiration duration, exact eligibility, value representation, and invalidation strategy have not yet been finalized.
