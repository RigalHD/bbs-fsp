# Публикация BBS FSP на Modrinth и CurseForge

Всё, что нужно для страниц проекта, лежит в этой папке:

| Файл | Что это |
|---|---|
| `icon.png` | Иконка проекта 512×512 (исходник — `icon-source.jpg`) (Modrinth: icon, CurseForge: project avatar) |
| `description.md` | Описание страницы на английском (Markdown, подходит для обоих сайтов) |
| `gallery/*.png` | Скриншоты для галереи (из игровых тестов, лучше со временем заменить красивыми) |
| `../CHANGELOG.md` | Список изменений по версиям |
| `../dist/*.jar` | Файлы для загрузки (собираются `scripts/build-all.sh`) |

Иконка — авторский логотип; исходник в полном размере: `icon-source.jpg`. Если поменяешь его, пересохрани `icon.png` (512×512) и `src/main/resources/assets/bbs_fsp/icon.png` (128×128), например: `sips -s format png -z 512 512 publishing/icon-source.jpg --out publishing/icon.png`.

## Общие поля

- **Название:** BBS FSP
- **Slug / URL:** `bbs-fsp`
- **Краткое описание (summary):** `Unofficial BBS FS addon: paint pixel art over your films, animated graffiti, and Blockbench models with all their textures and animations.` (138 символов, влезает в лимиты обоих сайтов)
- **Лицензия:** MIT
- **Исходники:** https://github.com/RigalHD/bbs-fsp
- **Баг-трекер:** https://github.com/RigalHD/bbs-fsp/issues
- **Загрузчик:** Fabric; NeoForge — только 1.21.1 (см. оговорку под таблицей файлов)

## Modrinth

1. https://modrinth.com/dashboard/projects → Create a project, тип **Mod**.
2. Name `BBS FSP`, URL `bbs-fsp`, Summary из списка выше.
3. **Description:** вставить `description.md`.
4. **Icon:** `icon.png`.
5. **Settings → Tags:** категории **Utility** и **Decoration**.
6. **Environment:** Client side **Required**, Server side **Optional**.
7. **License:** MIT. **Links:** Source, Issues из списка выше.
8. **Gallery:** файлы из `gallery/`.
9. **Versions:** для каждого jar — отдельная версия (таблица ниже). Dependencies у каждой версии:
   - `BBS FS` (https://modrinth.com/mod/bbs-fs) — **Required**
   - `Fabric API` — **Required**
   - `IRLights` — **Optional** (по желанию: нужен только для света от светящейся краски)
10. Submit for review. Модерация Modrinth обычно занимает от нескольких часов до пары дней.

## CurseForge

1. https://authors.curseforge.com → Create Project → Minecraft → **Mods**.
2. Name `BBS FSP`, Summary из списка выше, Description из `description.md` (в редакторе выбрать Markdown).
3. **Main category:** **Utility & QoL**, дополнительная — **Cosmetic**.
4. **Avatar (logo):** `icon.png`.
5. **License:** MIT License.
6. **Source:** GitHub-ссылка, **Issues:** GitHub issues.
7. После создания проекта — Upload File для каждого jar (таблица ниже). У каждого файла:
   - Game versions: версия Minecraft, **Fabric**, Java (17 или 21, см. таблицу)
   - Release type: Release
   - Related projects: `BBS FS` (https://www.curseforge.com/minecraft/mc-mods/bbs-fs) — **Required Dependency**, `Fabric API` — **Required Dependency**
8. CurseForge проверяет каждый файл отдельно (обычно от минут до суток).

## Файлы версии 0.4.0

Название версии на обоих сайтах — как в столбце «Version name», номер версии — как в «Version number».

| Файл | Version number | Version name | Minecraft | Java | Нужна BBS FS |
|---|---|---|---|---|---|
| `bbs-fsp-0.4.0+bbs2.7-1.21.11.jar` | `0.4.0+bbs2.7-1.21.11` | BBS FSP 0.4.0 (BBS FS 2.7, MC 1.21.11) | 1.21.11 | 21 | 2.7 |
| `bbs-fsp-0.4.0+bbs2.6-1.21.11.jar` | `0.4.0+bbs2.6-1.21.11` | BBS FSP 0.4.0 (BBS FS 2.6.x, MC 1.21.11) | 1.21.11 | 21 | 2.6.x |
| `bbs-fsp-0.4.0+bbs2.7-1.21.1.jar` | `0.4.0+bbs2.7-1.21.1` | BBS FSP 0.4.0 (BBS FS 2.7, MC 1.21.1) | 1.21.1 | 21 | 2.7 |
| `bbs-fsp-0.4.0+bbs2.6-1.21.1.jar` | `0.4.0+bbs2.6-1.21.1` | BBS FSP 0.4.0 (BBS FS 2.6.x, MC 1.21.1) | 1.21.1 | 21 | 2.6.x |
| `bbs-fsp-0.4.0+bbs2.7-1.20.4.jar` | `0.4.0+bbs2.7-1.20.4` | BBS FSP 0.4.0 (BBS FS 2.7, MC 1.20.4) | 1.20.4 | 17 | 2.7 |
| `bbs-fsp-0.4.0+bbs2.6-1.20.4.jar` | `0.4.0+bbs2.6-1.20.4` | BBS FSP 0.4.0 (BBS FS 2.6.x, MC 1.20.4) | 1.20.4 | 17 | 2.6.x |
| `bbs-fsp-0.4.0+bbs2.7-1.20.1.jar` | `0.4.0+bbs2.7-1.20.1` | BBS FSP 0.4.0 (BBS FS 2.7, MC 1.20.1) | 1.20.1 | 17 | 2.7 |
| `bbs-fsp-0.4.0+bbs2.6-1.20.1.jar` | `0.4.0+bbs2.6-1.20.1` | BBS FSP 0.4.0 (BBS FS 2.6.x, MC 1.20.1) | 1.20.1 | 17 | 2.6.x |
| `bbs-fsp-0.4.0+bbs2.7-1.21.1-neoforge.jar` | `0.4.0+bbs2.7-1.21.1-neoforge` | BBS FSP 0.4.0 (NeoForge, BBS FS 2.7, MC 1.21.1) | 1.21.1 | 21 | 2.7 (порт на NeoForge) |

**NeoForge:** официальной BBS FS под NeoForge нет; этот jar работает только с портом BBS FS 2.7 на NeoForge (`../bbs-fs-builds/2.7-1.21.1-neoforge`). Пока порт не опубликован, NeoForge-файл на сайты не выкладывать — иначе игроку нечем будет удовлетворить зависимость. У NeoForge-файла на сайтах загрузчик — **NeoForge**, а зависимость Fabric API не нужна.

Сайты не умеют указать «нужна BBS FS именно 2.7», только «нужна BBS FS». Поэтому версия BBS FS записана в названии каждого файла, а в описании страницы есть таблица. Если игрок поставит не тот jar, Fabric сам не даст игре запуститься и напишет, какая BBS FS нужна.

**Changelog для каждой версии 0.4.0:** раздел `0.4.0` из `CHANGELOG.md`. Для первой публикации можно вставить раздел целиком.

## Перед публикацией

- [ ] Собрать свежие jar: `scripts/build-all.sh` (версия в `gradle.properties` должна совпадать с таблицей).
- [ ] Открыть jar в игре хотя бы на одной версии и проверить, что в Mod Menu видны иконка, автор и ссылки.
- [ ] По желанию — коротко написать Wemppy (автору BBS FS), что выходит аддон.
