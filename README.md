# SkinPort

Мод для Minecraft 1.7.10 (Forge), который добавляет поддержку скинов нового формата 1.8 (64×64, тонкие руки, дополнительные слои) и позволяет включать или выключать отдельные части модели игрока: плащ, куртку, рукава, штанины и шляпу.

Лицензия: MIT (см. `license.txt`).

## Сборка

Сборка: Gradle 9.2.1 с плагином RetroFuturaGradle 2.0.10 (`build.gradle`). Сам Gradle запускается на JDK 25, потому что классы плагина RFG скомпилированы под Java 25. Мод компилируется с Java toolchain 8 (`build.gradle`).

```sh
bash ./gradlew build
```

Для рабочей среды разработки (декомпилированный Minecraft и Forge): `bash ./gradlew setupDecompWorkspace`. Для запуска клиента и сервера в IDE: `runClient` и `runServer`.

Готовый jar появится в `build/libs/`. Для Windows есть `scripts/build.bat`.

Необязательная совместимость: если положить jar-файлы MorePlayerModels/CustomPlayerModels (`noppes.mpm`) и RenderPlayerAPI (`api.player.model`) в папку `libs/`, они подключатся при компиляции классов совместимости. Без них эти классы пропускаются, а мод использует стандартный рендерер.

## Запуск

Клиент и сервер работают на Java 27. Для этого нужны моды:

- [UniMixins](https://github.com/Max-Haswell/UniMixins) (модуль Mixin и GTNHMixins, либо комбинированный `-all` jar);
- [LWJGL3ify](https://github.com/Max-Haswell/LWJGL3ify) (даёт LWJGL3 и запуск на современной Java; для сервера нужен `java9args.txt`).

Рекомендуется также Hodgepodge. Сам мод SkinPort не использует рефлексию и `sun.*`-API, поэтому дополнительных настроек JVM для него нет.

## Релиз

Релизы собирает GitHub Actions (`.github/workflows/release.yml`). Чтобы опубликовать версию, создайте и отправьте тег вида `v<номер>`:

```sh
git tag v1
git push origin v1
```

Workflow соберёт мод и создаст GitHub release с приложенным jar. Версия в jar берётся из `version` в `build.gradle`.

## Источники скинов и плащей

Настраиваются в конфиге клиента (`config/skinport.cfg`, секция `client`):

| Ключ | По умолчанию | Что делает |
|---|---|---|
| `useMojang` | `true` | Скины и плащи из серверов Mojang |
| `useCrafatar` | `true` | Скины и плащи с crafatar.com |
| `useCustomServer` | `false` | Свой сервер: `hostCustomServer` + `/skins/(uuid\|username)` и `/capes/(uuid\|username)` |
| `useCustomServer2` | `false` | Свой сервер с шаблонами `hostCustomServer2Skin` / `hostCustomServer2Cape`, где `%name%`, `%uuid%`, `%auto%` заменяются значениями игрока |

Локальные скины, которые пользователь кладёт сам, читаются из папки `cachedImages/skins/` (по имени) и `cachedImages/skins/uuid/` (по UUID). Они имеют приоритет над внешними источниками, если найдены.

Встроенные Steve и Alex используются, если ни один источник не вернул скин.

## Приватность

Мод отправляет запросы к внешним сервисам для игроков, которых видит клиент:

- **Mojang** (`api.mojang.com`, сервер сессий): UUID и имя игрока, нужные для получения скина.
- **Crafatar** (`crafatar.com`): UUID игрока.
- **Свой сервер** (`useCustomServer`, `useCustomServer2`): имя и/или UUID игрока, в зависимости от настроек. Адрес сервера задаёт тот, кто настраивает мод, поэтому отключайте эти опции, если не доверяете серверу.

Отключить любой источник можно в конфиге. Запросы для игроков поблизости и в списке игроков выполняются клиентом постоянно, поэтому при включённых внешних источниках трафик есть всегда.

## Сетевые пакеты

Флаги видимых частей модели синхронизируются между клиентом и сервером пакетами `skinport` (Get0/Put0/Get1/Put1). Сервер принимает только известные биты флагов.

## Известные ограничения

- Obfuscated-имена методов Minecraft захардкожены в `init/forge/asm/ASMTransformer.java`, поэтому мод работает только с 1.7.10.
- Тестов пока нет.
