# Common Toolkit (Forge 26.1.2) — Registro de cambios

Rama `minecraft/26.1.2/forge-64.1.4/production`. Historial independiente de las demás ramas.

## [0.0.0-beta.4] - 2027-01-02

### Fixed

- **El juego se cerraba al arrancar con el mod instalado.** `common_toolkit.mixins.json` declaraba `compatibilityLevel: JAVA_25`, un nivel que no reconoce el Mixin 0.8.7 que trae Forge 64.1.4; ahora declara `JAVA_21`.
- **Recursos del mod sin cargar.** Faltaba `pack.mcmeta` y Forge descartaba el paquete de recursos, con las traducciones dentro.
- **Generación de datos**: `DatagenModLoaderMixin` usa `CallbackInfoReturnable<Boolean>`, como exige el método al que se engancha.

### Changed

- **Compilación**: `compileJava` depende de `processResources`, para que el JAR no pueda salir sin clases.

## [0.0.0-beta.3] - 2026-12-04

### Changed

- **Descripción de CurseForge**: cabecera nueva (título sin `align`, subtítulo `h3`, insignias en un solo `p`, `hr`), filas de dependencias requeridas/opcionales y tabla de versiones al día; idéntica en las 12 líneas.

## [0.0.0-beta.2] - 2026-11-27

### Removed

- **Idiomas extra**: retirados `tr_tr` y `uk_ua`; el mod queda con `en_us` y los 12 idiomas estándar.

## [0.0.0-beta.1] - 2026-11-18

### Added

- **Primera versión para Forge 26.1.2**: port de Common Toolkit a este cargador y versión de Minecraft, a partir de la rama NeoForge correspondiente.
- **Traducciones**: textos de interfaz traducidos a los 12 idiomas estándar (es_es, es_mx, pt_br, fr_fr, de_de, it_it, ru_ru, pl_pl, ja_jp, ko_kr, zh_cn, zh_tw).
- **Descripciones y README**: tabla de versiones disponibles (Fabric, Forge y NeoForge para 1.21.1, 26.1.2, 26.2 y 26.3) sincronizada en todas las ramas.
