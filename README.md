# Simply Additions (`simply-additions`)

Технологический мод от **Nightmare** для **Minecraft 1.21.1 (NeoForge)**, разработанный для сборки **ATM10: To The Sky (All The Mods 10 TTS)**.

- **Название / JAR:** `Simply Additions` (`simply-additions-<ver>-neoforge-1.21.1.jar`)
- **Автор:** `Nightmare`
- **Mod ID:** `simplyadditions` *(NeoForge не допускает дефис в `modId`; поддерживается авто-миграция миров со старого `simpyadditions:*` через `DeferredRegister.addAlias`)*
- **Package:** `com.nightmare.simplyadditions`
- **Minecraft:** `1.21.1`
- **Mod Loader:** `NeoForge 21.1.x` (Java 21, Official Mojang Mappings)

---

## Скриншоты из игры (Minecraft 1.21.1 NeoForge)

Текстуры выполнены **без неона и футуризма** — в материалах крафта каждого тира (**Железо → Золото → Алмаз → Незерит → Звезда Незера + Незерит**):
- **Солнечные панели** (`128×128`): реальное фото кремниевых фотоэлементов под стеклом с диагональным бликом, резиновым уплотнителем и рамкой из реальных фото-материалов со стыками под 45° и винтами.
- **Ускорители роста** (`128×128`): реалистичные мини-теплицы с рамами из материалов крафта, живыми зелёными ростками в почве за стеклом и 4-секционным верхним световым люком с тёплым солнцем.
- **Угольные генераторы** (`16×16`): классическая текстура ванильной печки, перекрашенная в материалы крафта тира.
- **Интерфейсы (GUI):** классический светло-серый стиль ванильного Minecraft (`#C6C6C6`) с реальными фото-виджетами.

![Обзор всех 15 блоков, 3D-зоны работы и GUI](docs/screenshots/preview_gallery.png)

![Часть 2: Металлургия, Энергоблоки и Сверхмощные кондуиты](docs/screenshots/part2_showcase_collage.png)

![Часть 3: Сборочные механизмы Simply (3 тира) и GUI 3×3](docs/screenshots/part3_assemblers_collage.png)

- [Коллаж Части 3 (3 тира Сборочных механизмов + GUI 3×3)](docs/screenshots/part3_assemblers_collage.png)
- [Все 3 Сборочных механизма в игре (активные CNC-камеры)](docs/screenshots/11_part3_assemblers.png)
- [GUI Ультимативного сборщика (T3 • 6.0x, сборка Supreme ускорителя)](docs/screenshots/12_gui_assembler.png)
- [Коллаж Части 2 (Обогатительная камера, Энергоблоки, Кондуиты, 3 GUI)](docs/screenshots/part2_showcase_collage.png)
- [Стенд Части 2 в игре (блоки, трубы, Ключ Simply и сплавы)](docs/screenshots/07_part2_showcase.png)
- [GUI обогатительной камеры](docs/screenshots/08_gui_enrichment_chamber.png)
- [GUI энергоблока Simplyrium (2G FE, 6 сторон)](docs/screenshots/09_gui_energy_cell.png)
- [GUI фильтра кондуита (9 слотов, WL/BL)](docs/screenshots/10_gui_conduit_filter.png)
- [Коллаж блоков Части 1 (крупный план + все 15 механизмов)](docs/screenshots/blocks_hd_showcase.png)
- [Коллаж ванильных GUI Части 1 с реальными фото](docs/screenshots/gui_vanilla_showcase.png)
- [Крупный план HD-блоков](docs/screenshots/06_closeup_hd_blocks.png)
- [Все 15 блоков (5 тиров × 3 механизма)](docs/screenshots/01_all_machines_showcase.png)
- [3D-визуализация рабочей зоны ускорителя роста](docs/screenshots/02_growth_area_3d_box.png)
- [GUI ускорителя роста](docs/screenshots/03_gui_growth_accelerator.png)
- [GUI угольного генератора](docs/screenshots/04_gui_coal_generator.png)
- [GUI солнечной панели](docs/screenshots/05_gui_solar_panel.png)

---

## Компоненты мода

### 1. Механические ускорители роста (Growth Accelerators) — 5 тиров
Работают от FE-энергии. В каждый цикл ускоряют **все** растения и **почкующиеся жеоды (GeOre, аметист, `#c:budding_blocks`)** в многоэтажной зоне `(2R + 1) × (2R + 1)` по горизонтали и масштабируемой по тиру высоте по вертикали (`BlockPos.betweenClosed`). Старшие тиры выращивают **сразу несколько стадий/граней кристаллов за один цикл** (до `6` на `Supreme`).

| Тир | Название | Макс. зона (X×Z×Y) | Высота (`Y`) | Интервал | Жеоды / цикл | Макс. расход | Буфер |
| :-: | :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| 1 | Basic Growth Accelerator | R1 (`3×3×4`) | `-1..+2` | 80 тиков (4.0 с) | до 1 стад. | 40 FE/t | 50,000 FE |
| 2 | Advanced Growth Accelerator | R2 (`5×5×6`) | `-2..+3` | 50 тиков (2.5 с) | до 1 стад. | 160 FE/t | 250,000 FE |
| 3 | Elite Growth Accelerator | R3 (`7×7×8`) | `-3..+4` | 30 тиков (1.5 с) | до 2 стад. | 640 FE/t | 1,000,000 FE |
| 4 | Ultimate Growth Accelerator | R5 (`11×11×11`) | `-4..+6` | 15 тиков (0.75 с) | до 3 стад. | 2,560 FE/t | 5,000,000 FE |
| 5 | Simply Supreme Growth Accelerator | R7 (`15×15×15`) | `-6..+8` | 5 тиков (0.25 с) | до 6 стад. | 10,240 FE/t | 25,000,000 FE |

- **Динамическое энергопотребление:** `BaseCost * (CurrentRadius / MaxRadius)`.
- **Поддержка культур и жеод:** `CropBlock` (включая *Mystical Agriculture* даже при отключённой костной муке), `SaplingBlock`, `SugarCaneBlock`, `CactusBlock`, `NetherWartBlock`, `StemBlock`, `PitcherCropBlock`, `TorchflowerCropBlock`, `SweetBerryBushBlock`, любые модовые `BonemealableBlock` (с исключением декоративного распространения травы/мха), а также **почкующиеся жеоды и кристаллы**: все блоки мода **GeOre** (`BuddingGeoreBlock`, `#geore:budding_geore`), ванильный `BuddingAmethystBlock` и любые блоки с тегом `#c:budding_blocks` (мягкая интеграция без миксинов, с уважением к конфигу `geore-common.toml` и пропуском уже полностью выросших кластеров `#c:clusters`).
- **GUI и визуализация:** шкала энергии с тултипом, кнопки радиуса `[-]` / `[+]`, кнопка `Show Working Area` (3D-бокс зоны покрытия через `RenderLevelStageEvent`), кнопка `Redstone Mode` (`Always` / `High` / `Low`).

### 2. Угольные генераторы (Coal Generators) — 5 тиров
Сжигают любое твёрдое топливо (`ItemStack.getBurnTime(RecipeType.SMELTING)`), поддерживают загрузку через воронки/трубы (`Capabilities.ItemHandler.BLOCK`) и автоматически выталкивают FE во все 6 сторон.

| Тир | Название | Выработка | Буфер | КПД топлива |
| :-: | :--- | :---: | :---: | :---: |
| 1 | Basic Coal Generator | 200 FE/t *(×5)* | 200,000 FE | 1.0x |
| 2 | Advanced Coal Generator | 800 FE/t *(×5)* | 800,000 FE | 1.2x |
| 3 | Elite Coal Generator | 3,200 FE/t *(×5)* | 3,200,000 FE | 1.5x |
| 4 | Ultimate Coal Generator | 15,360 FE/t *(×6)* | 15,000,000 FE | 2.0x |
| 5 | Simply Supreme Coal Generator | 102,400 FE/t *(×10)* | 100,000,000 FE | 3.0x |

### 3. Солнечные панели (Solar Panels) — 5 тиров
Низкопрофильные панели (высота 6 пикселей). Генерируют FE днём при ясном небе (`level.isDay() && !level.isRaining() && level.canSeeSky(pos.above())`) и автоматически выталкивают энергию вниз и по 4 горизонтальным сторонам.

| Тир | Название | Выработка | Буфер |
| :-: | :--- | :---: | :---: |
| 1 | Basic Solar Panel | 100 FE/t *(×5)* | 100,000 FE |
| 2 | Advanced Solar Panel | 400 FE/t *(×5)* | 500,000 FE |
| 3 | Elite Solar Panel | 1,600 FE/t *(×5)* | 2,500,000 FE |
| 4 | Ultimate Solar Panel | 7,680 FE/t *(×6)* | 12,000,000 FE |
| 5 | Simply Supreme Solar Panel | 51,200 FE/t *(×10)* | 100,000,000 FE |

### 4. Металлургия и Обогатительная камера (Часть 2)
Кастомный тип рецептов `simplyadditions:enrichment` (`Recipe<EnrichmentRecipeInput>`, `MapCodec` + `StreamCodec<RegistryFriendlyByteBuf, EnrichmentRecipe>`).
- **Обогатительная камера (`enrichment_chamber`):** `200 FE/t` | буфер `500,000 FE` | `60 тиков` (3.0 с) | **4 входных слота (2×2)** → 1 выходной (4 слота необходимы для рецептов `Void-Gold` и `Simplyrium` с 4 разными ингредиентами).
- **T1 `ferro_flux_alloy` (Ферро-флюсовый сплав):** `1× iron_ingot` + `1× copper_ingot` + `2× redstone`.
- **T2 `void_gold_alloy` (Войд-золотой сплав):** `1× ferro_flux_alloy` + `1× gold_ingot` + `1× ender_pearl` + `2× glowstone_dust`.
- **T3 `simplyrium_alloy` (Симплириум):** `1× void_gold_alloy` + `1× netherite_ingot` + `1× echo_shard` + `2× nether_star`.

### 5. Энергоблоки (Energy Storage Cells) — 3 тира
64-битное хранилище (`LongEnergyStorage`), синхронизация через 4×16-бит `ContainerData`, сохранение заряда и настроек сторон в предмете через `DataComponents` (`simplyadditions:stored_energy`, `simplyadditions:side_config` + `minecraft:copy_components` в loot table), тултип заряда и 6-сторонняя развёртка куба в GUI (`Input` [синий], `Output` [оранжевый], `Disabled` [серый]).

| Тир | Название | Ёмкость (`long`) | Макс. передача |
| :-: | :--- | :---: | :---: |
| 1 | Ferro-Flux Energy Cell | 10,000,000 FE | 50,000 FE/t |
| 2 | Void-Gold Energy Cell | 100,000,000 FE | 1,000,000 FE/t |
| 3 | Simplyrium Energy Cell | 2,000,000,000 FE (2G FE) | 20,000,000 FE/t |

### 6. Сверхмощные кондуиты (12 блоков: 3 тира × 4 типа) и `Simply Wrench`
Multipart-модели с динамическим `VoxelShape`, BFS-маршрутизация (до 512 узлов) с Round-Robin распределением. **Shift + ПКМ** пустой рукой или **ПКМ Ключом Simply (`simply_wrench`)** переключает сторону в режим `EXTRACT` (оранжевый фланец); **ПКМ** по стороне `EXTRACT` открывает **9-слотовый фильтр** (`Blacklist` / `Whitelist` + `Clear`). `Simply Wrench` также позволяет `Shift + ПКМ` снимать Энергоблоки с сохранением заряда.

| Тип | T1 (Ferro-Flux) | T2 (Void-Gold) | T3 (Simplyrium) |
| :--- | :---: | :---: | :---: |
| **Energy** | 64,000 FE/t | 1,024,000 FE/t | 2,147,483,647 FE/t (`MAX_VALUE`) |
| **Item** | 64 шт. / 10 тиков | 64 шт. / тик | 1,024 шт. (16 стаков) / тик |
| **Fluid** | 16,000 mB/t | 256,000 mB/t | `Integer.MAX_VALUE` mB/t |
| **Chemical (Mekanism soft dep)** | 16,000 mB/t | 256,000 mB/t | `Integer.MAX_VALUE` mB/t |

### 7. Сборочные механизмы (Simply Assemblers) — 3 тира и строгая прогрессия (Часть 3)
Кастомный тип рецептов **`simplyadditions:assembler`** (`ShapedRecipePattern` 3×3 + `energy_cost` + `process_time` + `required_tier`, сериализатор `AssemblerRecipeSerializer` с `MapCodec` и `StreamCodec`). Встроенная опциональная интеграция **JEI 1.21.1** (`SimplyJeiPlugin`: категории Сборщика и Обогатительной камеры, катализаторы, кликабельные области, кнопка `[+]`).

| Тир | ID блока | Буфер FE | Макс. потребление | Скорость сборки |
| :-: | :--- | :---: | :---: | :---: |
| 1 | `basic_assembler` | 1,000,000 FE | 500 FE/t | **1.0x** |
| 2 | `advanced_assembler` | 10,000,000 FE | 5,000 FE/t | **2.5x** |
| 3 | `ultimate_assembler` | 100,000,000 FE | 50,000 FE/t | **6.0x** |

- **На ванильном верстаке (строго БЕЗ кастомных сплавов — 7 стартовых рецептов):** `basic_coal_generator`, `basic_solar_panel`, `basic_growth_accelerator`, `ferro_flux_energy_cell` (T1 энергоблок), `enrichment_chamber`, `basic_assembler` и `simply_wrench`.
- **В Сборщике Тир 1 (`required_tier: 1`, `ferro_flux_alloy`, 8 рецептов):** кондуиты T1 (×8), механизмы T2 (`advanced_*`), `advanced_assembler`.
- **В Сборщике Тир 2 (`required_tier: 2`, `void_gold_alloy`, 9 рецептов):** кондуиты T2 (×8), `void_gold_energy_cell`, механизмы T3 (`elite_*`), `ultimate_assembler`.
- **В Сборщике Тир 3 (`required_tier: 3`, `simplyrium_alloy`, 11 рецептов):** кондуиты T3 (×8), `simplyrium_energy_cell`, механизмы T4 (`ultimate_*`) и T5 (`supreme_*`).
- **Логика работы:** строгая проверка `assembler.getTier() >= recipe.getRequiredTier()` (при нехватке тира в GUI отображается `Нужен Тир X!`), сглаженное точное списание `energyCost / realProcessTime` FE/тик, **пауза прогресса без сброса** при нехватке энергии.

---

## Автотесты (NeoForge GameTest)
В `SimplyAdditionsGameTests` реализованы **15 серверных `@GameTest` тестов** (6 для Части 1 + 5 для Части 2 + 3 для Части 3 + тест ускорения почкующихся жеод / тегов `geore:budding_geore`, `c:budding_blocks`, `c:clusters`).

```bash
./gradlew runGameTestServer
```

---

## Сборка

Требуется **JDK 21** (или Gradle Foojay toolchain сам скачает JDK 21).

```bash
# Linux / macOS
./gradlew build

# Windows
gradlew.bat build
```

Готовый JAR-файл появится в `build/libs/simplyadditions-1.0.0.jar` — его можно напрямую скопировать в папку `mods/` сборки **ATM10 TTS**.

Для запуска тестового клиента:

```bash
./gradlew runClient
```
