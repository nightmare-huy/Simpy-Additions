# Simpy Additions

Технологический мод для **Minecraft 1.21.1 (NeoForge)**, разработанный для сборки **ATM10: To The Sky (All The Mods 10 TTS)**.

- **Mod ID:** `simpyadditions`
- **Package:** `com.simpy.simpyadditions`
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

- [Коллаж блоков (крупный план + все 15 механизмов)](docs/screenshots/blocks_hd_showcase.png)
- [Коллаж ванильных GUI с реальными фото](docs/screenshots/gui_vanilla_showcase.png)
- [Крупный план HD-блоков](docs/screenshots/06_closeup_hd_blocks.png)
- [Все 15 блоков (5 тиров × 3 механизма)](docs/screenshots/01_all_machines_showcase.png)
- [3D-визуализация рабочей зоны ускорителя роста](docs/screenshots/02_growth_area_3d_box.png)
- [GUI ускорителя роста](docs/screenshots/03_gui_growth_accelerator.png)
- [GUI угольного генератора](docs/screenshots/04_gui_coal_generator.png)
- [GUI солнечной панели](docs/screenshots/05_gui_solar_panel.png)

---

## Компоненты мода

### 1. Механические ускорители роста (Growth Accelerators) — 5 тиров
Работают от FE-энергии. В каждый цикл ускоряют **все** растения в зоне `(2R + 1) × (2R + 1)` по горизонтали и от `-1` до `+2` по вертикали (`BlockPos.betweenClosed`).

| Тир | Название | Макс. радиус (зона) | Интервал | Макс. расход | Буфер |
| :-: | :--- | :---: | :---: | :---: | :---: |
| 1 | Basic Growth Accelerator | 1 (3×3) | 80 тиков (4.0 с) | 40 FE/t | 50,000 FE |
| 2 | Advanced Growth Accelerator | 2 (5×5) | 50 тиков (2.5 с) | 160 FE/t | 250,000 FE |
| 3 | Elite Growth Accelerator | 3 (7×7) | 30 тиков (1.5 с) | 640 FE/t | 1,000,000 FE |
| 4 | Ultimate Growth Accelerator | 5 (11×11) | 15 тиков (0.75 с) | 2,560 FE/t | 5,000,000 FE |
| 5 | Simpy Supreme Growth Accelerator | 7 (15×15) | 5 тиков (0.25 с) | 10,240 FE/t | 25,000,000 FE |

- **Динамическое энергопотребление:** `BaseCost * (CurrentRadius / MaxRadius)`.
- **Поддержка культур:** `CropBlock` (включая *Mystical Agriculture* даже при отключённой костной муке), `SaplingBlock`, `SugarCaneBlock`, `CactusBlock`, `NetherWartBlock`, `StemBlock`, `PitcherCropBlock`, `TorchflowerCropBlock`, `SweetBerryBushBlock` и любые модовые `BonemealableBlock` (с исключением декоративного распространения травы/мха).
- **GUI и визуализация:** шкала энергии с тултипом, кнопки радиуса `[-]` / `[+]`, кнопка `Show Working Area` (3D-бокс зоны покрытия через `RenderLevelStageEvent`), кнопка `Redstone Mode` (`Always` / `High` / `Low`).

### 2. Угольные генераторы (Coal Generators) — 5 тиров
Сжигают любое твёрдое топливо (`ItemStack.getBurnTime(RecipeType.SMELTING)`), поддерживают загрузку через воронки/трубы (`Capabilities.ItemHandler.BLOCK`) и автоматически выталкивают FE во все 6 сторон.

| Тир | Название | Выработка | Буфер | КПД топлива |
| :-: | :--- | :---: | :---: | :---: |
| 1 | Basic Coal Generator | 40 FE/t | 40,000 FE | 1.0x |
| 2 | Advanced Coal Generator | 160 FE/t | 160,000 FE | 1.2x |
| 3 | Elite Coal Generator | 640 FE/t | 640,000 FE | 1.5x |
| 4 | Ultimate Coal Generator | 2,560 FE/t | 2,500,000 FE | 2.0x |
| 5 | Simpy Supreme Coal Generator | 10,240 FE/t | 10,000,000 FE | 3.0x |

### 3. Солнечные панели (Solar Panels) — 5 тиров
Низкопрофильные панели (высота 6 пикселей). Генерируют FE днём при ясном небе (`level.isDay() && !level.isRaining() && level.canSeeSky(pos.above())`) и автоматически выталкивают энергию вниз и по 4 горизонтальным сторонам.

| Тир | Название | Выработка | Буфер |
| :-: | :--- | :---: | :---: |
| 1 | Basic Solar Panel | 20 FE/t | 20,000 FE |
| 2 | Advanced Solar Panel | 80 FE/t | 100,000 FE |
| 3 | Elite Solar Panel | 320 FE/t | 500,000 FE |
| 4 | Ultimate Solar Panel | 1,280 FE/t | 2,000,000 FE |
| 5 | Simpy Supreme Solar Panel | 5,120 FE/t | 10,000,000 FE |

---

## Сборка

Требуется **JDK 21** (или Gradle Foojay toolchain сам скачает JDK 21).

```bash
# Linux / macOS
./gradlew build

# Windows
gradlew.bat build
```

Готовый JAR-файл появится в `build/libs/simpyadditions-1.0.0.jar` — его можно напрямую скопировать в папку `mods/` сборки **ATM10 TTS**.

Для запуска тестового клиента:

```bash
./gradlew runClient
```
