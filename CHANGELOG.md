# Common Toolkit (1.21.1) — Registro de cambios

Rama `minecraft/1.21.1/neoforge-21.1.259/production`. Historial independiente de la rama 26.2.

## [0.0.0-beta.9] - 2026-12-04

### Changed

- **Descripción de CurseForge**: cabecera nueva (título sin `align`, subtítulo `h3`, insignias en un solo `p`, `hr`), filas de dependencias requeridas/opcionales y tabla de versiones al día; idéntica en las 12 líneas.

## [0.0.0-beta.8] - 2026-11-27

### Removed

- **Idiomas extra**: retirados `tr_tr` y `uk_ua`; el mod queda con `en_us` y los 12 idiomas estándar.

## [0.0.0-beta.7] - 2026-11-18

### Added

- **Traducciones**: textos de interfaz traducidos a los 12 idiomas estándar (es_es, es_mx, pt_br, fr_fr, de_de, it_it, ru_ru, pl_pl, ja_jp, ko_kr, zh_cn, zh_tw).
- **Descripciones y README**: tabla de versiones disponibles (Fabric, Forge y NeoForge para 1.21.1, 26.1.2, 26.2 y 26.3) sincronizada en todas las ramas.

## [0.0.0-beta.6] - 2026-10-30

### Changed

- **Variables de CurseForge**: `docs/curseforge/project_vars.md` pasa a `docs/curseforge/project.env` (formato env: `PROJECT_ID`, `GAME_VERSIONS`, `RELEASE_TYPE`, `RELATIONS`). La documentación genérica se centraliza en `codex-docs/reference/CURSEFORGE.md` y los scripts de subida y consulta leen el nuevo fichero.
- **Sin cambios en el mod**: solo documentación y tooling. Versión **exenta de subida a CurseForge** (no hay JAR nuevo que publicar); se versiona por ser un cambio de proceso importante.

## [0.0.0-beta.5] - 2026-10-29

### Changed

- **Tokens de CurseForge**: el token de subida y la clave Core ya no se guardan en `docs/curseforge/project_vars.md`; se leen de las variables de entorno de usuario `API_MOD_UPLOAD_CURSEFORGE` y `API_MOD_GET_CURSEFORGE`. Los scripts de subida y consulta se han adaptado y la documentación se ha actualizado.
- **Sin cambios en el mod**: solo documentación y tooling. Versión **exenta de subida a CurseForge** (no hay JAR nuevo que publicar); se versiona por ser un cambio de proceso importante.

## [0.0.0-beta.4]

### Changed

- NeoForge bumped 21.1.249 → 21.1.259. New branch `minecraft/1.21.1/neoforge-21.1.259/production`.
  No API changes.

### Change

- **Licencia en el código publicado**: el snapshot público incluye ahora `NOTICE.md` (licencia MIT y atribución de Placebo) y `COPYING.LESSER` (LGPL-2.1); antes solo iban dentro del JAR.
- **Enlace del mod**: `displayURL` de `neoforge.mods.toml` apunta ahora al repositorio público de GitHub (`github.com/codex-skd/common-toolkit`).
- **Documentación**: el README y el CHANGELOG ya no citan ficheros de documentación interna que no forman parte del código publicado.

## [0.0.0-beta.3] - 2026-09-01

### Added

- **`GearSetRegistry.getRandomSet(RandomSource, float, List<GearSet.SetPredicate>)`** — sobrecarga que
  refleja la API de Placebo upstream, donde los datos de bosses/invasores guardan los gear sets como
  `List<SetPredicate>` (entradas tipo `"#mi_mod:mi_tag"` o un id de set). Los predicados se combinan con
  OR lógico. Sin esto, portar `BasicBossData` de Apotheosis 1.21 obligaba a reescribir su codec a
  `DynamicHolderSet`, rompiendo el parseo de los ficheros `apothic_invaders` / `apothic_elites` que usan
  refs de tag con prefijo `#`.

## [0.0.0-beta.2] - 2026-08-31

### Fixed

- **Crash en carga inicial** (`DatagenModLoaderMixin`): el `@Inject` apuntaba a `DatagenModLoader.begin` con una firma obsoleta de Forge (5 booleans + `Runnable` / `DataGenerator` / `Consumer`), incompatible con NeoForge 21.1.249 que usa `(Set, Path, Collection, Collection, Set, 6x boolean, String, File)`. Corregida la firma del mixin para coincidir con `net.neoforged.neoforge.data.loading.DatagenModLoader` real; elimina el `MixinApplyError: Invalid descriptor` que cerraba el juego al iniciar.

## [0.0.0-beta.1] - 2026-08-31

### Added

- **Port inicial a Minecraft 1.21.1 / NeoForge 21.1.249** (Java 21). Estrategia: **re-fork** desde el Placebo original para 1.21.1 (Placebo 9.9.2, NeoForge 21.1.187), reaplicando la identidad de Common Toolkit y las adiciones del fork 26.2 sobre la API 1.21.1 — no es un back-port del código 26.2.
- Paridad de funcionalidad con la rama 26.2: config declarativa, registros dinámicos JSON con sync a cliente, **sistema de tags dinámicos** (`dynreg/tag`), helper de red, gear sets, brewing mixes, creative tab filling, utilidades de color/codec.
- Sistema de perks cosméticos de Patreon: **no portado** (igual que en 26.2, ver `NOTICE.md`).

### Technical

- Logging unificado en SLF4J en todo el mod.
- `dynreg/tag/*` adaptado a la API 1.21.1 (`HolderSet`, `TagEntry.Lookup#element(ResourceLocation)`, `ResourceLocation.tryParse` nullable).
- `neoforge.mods.toml`: añadidos `modLoader`/`loaderVersion` (`loader_version_range=[1,)`), que la plantilla del 26.2 omite y 1.21.1 exige.
- `OptionalTemplateCodec` (dependía de `ItemStackTemplate`, inexistente en 1.21.1) descartado; `WeightedItemStack` usa `OptionalStackCodec` + `ItemStack` como en Placebo 1.21.1.
- Verificado: `./gradlew build` correcto; `./gradlew runServer` arranca sin errores de carga ni de mixin.
